package kurumi.unshackle.feature.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.common.map
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.data.repository.TrackingRepository
import kurumi.unshackle.data.repository.UnshackleRepository
import kurumi.unshackle.domain.model.ADVANCED_FIELDS
import kurumi.unshackle.domain.model.DownloadJobRef
import kurumi.unshackle.domain.model.DownloadOptions
import kurumi.unshackle.domain.model.DownloadSelection
import kurumi.unshackle.domain.model.OptionField
import kurumi.unshackle.domain.model.OptionValues
import kurumi.unshackle.domain.model.Service
import kurumi.unshackle.domain.model.Title
import kurumi.unshackle.domain.model.TrackSummary
import kurumi.unshackle.domain.model.Tracks
import kurumi.unshackle.domain.model.TransportOptions
import kurumi.unshackle.domain.model.accessibleSelection
import kurumi.unshackle.domain.model.blankValues
import kurumi.unshackle.domain.model.buildDownloadRequest
import kurumi.unshackle.domain.model.buildTrackingPreset
import kurumi.unshackle.domain.model.canSelectTitle
import kurumi.unshackle.domain.model.coerceOptions
import kurumi.unshackle.domain.model.hasParts
import kurumi.unshackle.domain.model.mergedOver
import kurumi.unshackle.domain.model.reconcileSelection
import kurumi.unshackle.domain.model.isEpisodic
import kurumi.unshackle.domain.model.selectableEpisodeCodes
import kurumi.unshackle.domain.model.serviceFields
import kurumi.unshackle.domain.model.summarize
import kurumi.unshackle.domain.model.uniqueEpisodeTitles
import kurumi.unshackle.domain.model.wantedCode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import javax.inject.Inject

data class EpisodeItemUi(
    val code: String,
    val name: String,
    val accessible: Boolean,
    val access: String?,
)

data class EpisodeTracksUi(
    val code: String?,
    val name: String,
    val summary: TrackSummary,
)

data class DetailsUiState(
    val service: String = "",
    val titleId: String = "",
    val loading: Boolean = true,
    val loadError: AppError? = null,
    val titles: List<Title> = emptyList(),
    val header: String = "",
    val type: String = "",
    val year: Int? = null,
    val coverUrl: String? = null,
    val description: String? = null,
    val language: String? = null,
    val episodic: Boolean = false,
    val split: Boolean = false,
    val episodes: List<EpisodeItemUi> = emptyList(),
    val selected: Set<String> = emptySet(),
    val unseenCodes: Set<String> = emptySet(),
    val profiles: List<String> = emptyList(),
    val profilesLoaded: Boolean = false,
    val serviceDef: Service? = null,
    val serviceOptions: List<OptionField> = emptyList(),
    val serviceValues: OptionValues = OptionValues(),
    val advancedValues: OptionValues = OptionValues(),
    val tracksLoading: Boolean = false,
    val tracksError: AppError? = null,
    val loadedCodes: Set<String> = emptySet(),
    val trackSummary: TrackSummary? = null,
    val episodeTracks: List<EpisodeTracksUi> = emptyList(),
    val tracksStale: Boolean = false,
    val quality: Set<String> = emptySet(),
    val videoCodecs: Set<String> = emptySet(),
    val ranges: Set<String> = emptySet(),
    val audioLanguages: Set<String> = emptySet(),
    val subtitleLanguages: Set<String> = emptySet(),
    val starting: Boolean = false,
    val startError: AppError? = null,
    val startErrorRes: Int? = null,
    val startedJob: DownloadJobRef? = null,
    val availabilityRefreshing: Boolean = false,
    val tracked: Boolean = false,
    val trackId: String? = null,
    val unseenTracked: Int = 0,
    val trackStarting: Boolean = false,
    val trackError: AppError? = null,
) {
    val accessibleCodes: Set<String> get() = episodes.filter { it.accessible }.map { it.code }.toSet()
    val canStart: Boolean
        get() = !starting && !loading && loadError == null &&
            (if (episodic) selected.any { it in accessibleCodes } else titles.any(::canSelectTitle))
}

@HiltViewModel
class DetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: UnshackleRepository,
    private val trackingRepository: TrackingRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val service: String = savedStateHandle.get<String>("service").orEmpty()
    private val titleId: String = savedStateHandle.get<String>("titleId").orEmpty()
    private val initialProfile: String? = savedStateHandle.get<String>("profile")
    private val initialProxy: String? = savedStateHandle.get<String>("proxy")
    private val initialNoProxy: Boolean = savedStateHandle.get<Boolean>("noProxy") ?: false

    private val _state = MutableStateFlow(
        DetailsUiState(
            service = service,
            titleId = titleId,
            advancedValues = blankValues(ADVANCED_FIELDS)
                .withText("profile", initialProfile.orEmpty())
                .withText("proxy", initialProxy.orEmpty())
                .withFlag("no_proxy", initialNoProxy),
        ),
    )
    val state: StateFlow<DetailsUiState> = _state.asStateFlow()

    private var tracksJob: Job? = null
    private var observeTrackJob: Job? = null

    init {
        load()
    }

    fun load() {
        if (_state.value.loading && _state.value.titles.isNotEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, loadError = null) }
            coroutineScope {
                val titlesDeferred = async { repository.listTitles(service, titleId, transport()) }
                val servicesDeferred = async { repository.services() }
                val profilesDeferred = async { repository.profiles() }

                val titlesResult = titlesDeferred.await()
                val servicesResult = servicesDeferred.await()
                val profilesResult = profilesDeferred.await()

                if (titlesResult is AppResult.Failure) {
                    _state.update { it.copy(loading = false, loadError = titlesResult.error) }
                    return@coroutineScope
                }
                val titles = (titlesResult as AppResult.Success).value
                val serviceDef = (servicesResult as? AppResult.Success)?.value
                    ?.firstOrNull { it.tag == service }
                val optionFields = serviceFields(serviceDef?.cliParams)
                val profiles = (profilesResult as? AppResult.Success)?.value?.get(service).orEmpty()
                val profilesLoaded = profilesResult is AppResult.Success

                val uniqueEpisodes = uniqueEpisodeTitles(titles)
                    .sortedBy { wantedCode(it).orEmpty() }
                val accessible = selectableEpisodeCodes(titles).toSet()
                val first = titles.firstOrNull(::canSelectTitle) ?: titles.firstOrNull()
                val cached = restoreDownloadOptions(optionFields)

                _state.update { current ->
                    val currentAdvanced = current.advancedValues.mergedOver(cached.advancedValues)
                    val currentProfile = currentAdvanced.textValue("profile")
                    val chosenProfile = when {
                        !profilesLoaded -> currentProfile
                        profiles.isEmpty() -> ""
                        currentProfile in profiles -> currentProfile
                        "default" in profiles -> "default"
                        else -> profiles.first()
                    }
                    current.copy(
                        loading = false,
                        loadError = null,
                        titles = titles,
                        header = first?.seriesTitle ?: first?.name ?: titleId,
                        type = first?.type.orEmpty(),
                        year = first?.year,
                        coverUrl = titles.firstNotNullOfOrNull { it.coverUrl },
                        description = first?.description,
                        language = first?.language,
                        episodic = isEpisodic(titles),
                        split = hasParts(titles),
                        episodes = uniqueEpisodes.map { title ->
                            EpisodeItemUi(
                                code = wantedCode(title).orEmpty(),
                                name = title.name,
                                accessible = canSelectTitle(title),
                                access = title.availability?.access,
                            )
                        },
                        selected = accessible,
                        profiles = profiles,
                        profilesLoaded = profilesLoaded,
                        serviceDef = serviceDef,
                        serviceOptions = optionFields,
                        serviceValues = cached.serviceValues,
                        advancedValues = currentAdvanced.withText("profile", chosenProfile),
                    )
                }

                loadTracksForPreview()
                loadTrackedState()
            }
        }
    }

    fun refreshAvailability() {
        if (_state.value.availabilityRefreshing) return
        viewModelScope.launch {
            _state.update { it.copy(availabilityRefreshing = true) }
            val current = _state.value
            val result = repository.listTitles(
                service,
                titleId,
                transport(),
                coerceOptions(current.serviceOptions, current.serviceValues),
            )
            if (result is AppResult.Failure) {
                _state.update { it.copy(availabilityRefreshing = false, loadError = result.error) }
                return@launch
            }
            val titles = (result as AppResult.Success).value
            val uniqueEpisodes = uniqueEpisodeTitles(titles).sortedBy { wantedCode(it).orEmpty() }
            val accessible = selectableEpisodeCodes(titles).toSet()
            val first = titles.firstOrNull(::canSelectTitle) ?: titles.firstOrNull()
            _state.update { state ->
                state.copy(
                    availabilityRefreshing = false,
                    loadError = null,
                    titles = titles,
                    header = first?.seriesTitle ?: first?.name ?: state.header,
                    type = first?.type.orEmpty().ifBlank { state.type },
                    year = first?.year ?: state.year,
                    coverUrl = titles.firstNotNullOfOrNull { it.coverUrl } ?: state.coverUrl,
                    description = first?.description ?: state.description,
                    episodic = isEpisodic(titles),
                    split = hasParts(titles),
                    episodes = uniqueEpisodes.map { title ->
                        EpisodeItemUi(
                            code = wantedCode(title).orEmpty(),
                            name = title.name,
                            accessible = canSelectTitle(title),
                            access = title.availability?.access,
                        )
                    },
                    selected = reconcileSelection(state.selected, titles),
                    tracksStale = true,
                )
            }
            loadTracksForPreview()
        }
    }

    fun toggleEpisode(code: String) {
        val current = _state.value
        if (current.episodes.none { it.code == code && it.accessible }) return
        val selected = if (code in current.selected) current.selected - code else current.selected + code
        _state.update {
            it.copy(
                selected = selected,
                tracksStale = it.episodic && selected != it.loadedCodes,
            )
        }
    }

    fun selectAllEpisodes() {
        _state.update {
            it.copy(
                selected = it.accessibleCodes,
                tracksStale = it.episodic && it.accessibleCodes != it.loadedCodes,
            )
        }
    }

    fun clearEpisodes() {
        _state.update { it.copy(selected = emptySet(), tracksStale = it.episodic) }
    }

    fun loadSelectedTracks() {
        val current = _state.value
        if (!current.episodic) {
            loadTracks(listOf(null))
            return
        }
        val codes = current.selected.sorted()
        if (codes.isEmpty()) return
        loadTracks(codes)
    }

    fun setProfile(profile: String) {
        updateAdvancedText("profile", profile)
    }

    fun toggleQuality(value: String) = toggleSet(_state.value.quality, value) { updated ->
        _state.update { it.copy(quality = updated) }
    }

    fun toggleCodec(value: String) = toggleSet(_state.value.videoCodecs, value) { updated ->
        _state.update { it.copy(videoCodecs = updated) }
    }

    fun toggleRange(value: String) = toggleSet(_state.value.ranges, value) { updated ->
        _state.update { it.copy(ranges = updated) }
    }

    fun toggleAudioLanguage(value: String) = toggleSet(_state.value.audioLanguages, value) { updated ->
        _state.update { it.copy(audioLanguages = updated) }
    }

    fun toggleSubtitleLanguage(value: String) = toggleSet(_state.value.subtitleLanguages, value) { updated ->
        _state.update { it.copy(subtitleLanguages = updated) }
    }

    fun updateAdvancedText(key: String, value: String) {
        _state.update { it.copy(advancedValues = it.advancedValues.withText(key, value)) }
    }

    fun updateAdvancedFlag(key: String, value: Boolean) {
        _state.update { it.copy(advancedValues = it.advancedValues.withFlag(key, value)) }
    }

    fun updateAdvanced(values: OptionValues) {
        _state.update { it.copy(advancedValues = values) }
    }

    fun updateServiceValues(values: OptionValues) {
        _state.update { it.copy(serviceValues = values) }
    }

    fun startDownload() {
        val current = _state.value
        if (current.starting || !current.canStart) return
        viewModelScope.launch {
            _state.update { it.copy(starting = true, startError = null, startErrorRes = null) }
            val wanted = if (current.episodic) {
                accessibleSelection(current.selected, current.titles).sorted()
            } else emptyList()
            if (current.episodic && wanted.isEmpty()) {
                _state.update {
                    it.copy(
                        starting = false,
                        startError = null,
                        startErrorRes = kurumi.unshackle.R.string.details_error_no_episode,
                    )
                }
                return@launch
            }
            if (!current.episodic && current.titles.none(::canSelectTitle)) {
                _state.update {
                    it.copy(
                        starting = false,
                        startError = null,
                        startErrorRes = kurumi.unshackle.R.string.details_no_access,
                    )
                }
                return@launch
            }
            val selection = DownloadSelection(
                wanted = wanted,
                quality = current.quality.sortedByDescending { it.toIntOrNull() ?: 0 },
                vcodec = current.videoCodecs.toList(),
                range = current.ranges.toList(),
                audioLanguages = current.audioLanguages.toList(),
                subtitleLanguages = current.subtitleLanguages.toList(),
            )
            val body = buildDownloadRequest(
                service = service,
                titleId = titleId,
                selection = selection,
                advancedFields = ADVANCED_FIELDS,
                advancedValues = current.advancedValues,
                serviceOptionFields = current.serviceOptions,
                serviceOptionValues = current.serviceValues,
                transport = transport(),
            )
            when (val result = repository.download(body)) {
                is AppResult.Failure -> _state.update {
                    it.copy(starting = false, startError = result.error, startErrorRes = null)
                }
                is AppResult.Success -> {
                    cacheDownloadOptions()
                    _state.update {
                        it.copy(starting = false, startedJob = result.value)
                    }
                }
            }
        }
    }

    fun consumeStartedJob() {
        _state.update { it.copy(startedJob = null) }
    }

    fun startTracking(label: String, baseline: Boolean) {
        val current = _state.value
        if (current.tracked || current.trackStarting) return
        _state.update { it.copy(trackStarting = true, trackError = null) }
        viewModelScope.launch {
            val selection = DownloadSelection(
                quality = current.quality.toList(),
                vcodec = current.videoCodecs.toList(),
                range = current.ranges.toList(),
                audioLanguages = current.audioLanguages.toList(),
                subtitleLanguages = current.subtitleLanguages.toList(),
            )
            val preset = buildTrackingPreset(
                selection = selection,
                advancedValues = current.advancedValues,
                serviceOptionFields = current.serviceOptions,
                serviceOptionValues = current.serviceValues,
            )
            val seed = current.episodes.map { it.code to it.name }
            val result = trackingRepository.addSeriesTrack(
                service = service,
                titleId = titleId,
                label = label,
                preset = preset,
                remote = settingsRepository.settings.value.remoteServer.takeIf { it.isNotBlank() },
                seedCodes = seed,
                baseline = baseline,
                coverUrl = current.coverUrl,
                seriesTitle = current.header,
            )
            when (result) {
                is AppResult.Failure -> _state.update {
                    it.copy(trackStarting = false, trackError = result.error)
                }
                is AppResult.Success -> {
                    cacheDownloadOptions()
                    _state.update {
                        it.copy(
                            tracked = true,
                            trackId = result.value,
                            trackError = null,
                            trackStarting = false,
                        )
                    }
                    observeTracked(result.value)
                }
            }
        }
    }

    fun dismissTrackError() {
        _state.update { it.copy(trackError = null) }
    }

    private suspend fun loadTrackedState() {
        val remote = settingsRepository.settings.value.remoteServer.takeIf { it.isNotBlank() }
        val track = trackingRepository.findTrack(service, titleId, remote)
        _state.update { it.copy(tracked = track != null, trackId = track?.id) }
        if (track != null) observeTracked(track.id)
    }

    private fun observeTracked(trackId: String) {
        observeTrackJob?.cancel()
        observeTrackJob = viewModelScope.launch {
            combine(
                trackingRepository.observeTrack(trackId),
                trackingRepository.observeItems(trackId),
            ) { track, items ->
                val unseen = items.filter { it.seenAt == null && it.goneAt == null }
                Triple(track != null, unseen.size, unseen.map { it.code }.toSet())
            }.collect { (exists, count, codes) ->
                _state.update {
                    it.copy(
                        tracked = exists,
                        unseenTracked = count,
                        unseenCodes = codes,
                    )
                }
            }
        }
    }

    private fun loadTracksForPreview() {
        val current = _state.value
        if (!current.episodic) {
            loadTracks(listOf(null))
            return
        }
        val code = current.episodes.firstOrNull { it.accessible }?.code
        if (code != null) loadTracks(listOf(code)) else {
            _state.update { it.copy(tracksLoading = false, trackSummary = null) }
        }
    }

    private fun loadTracks(codes: List<String?>) {
        if (codes.isEmpty()) return
        tracksJob?.cancel()
        tracksJob = viewModelScope.launch {
            _state.update { it.copy(tracksLoading = true, tracksError = null) }
            val current = _state.value
            val extras = coerceOptions(current.serviceOptions, current.serviceValues)
            val semaphore = Semaphore(4)
            val results = coroutineScope {
                codes.map { code ->
                    async {
                        semaphore.withPermit {
                            code to repository.listTracks(service, titleId, code, transport(), extras)
                        }
                    }
                }.awaitAll()
            }
            val failure = results.firstNotNullOfOrNull { (_, result) ->
                (result as? AppResult.Failure)?.error
            }
            if (failure != null) {
                _state.update { it.copy(tracksLoading = false, tracksError = failure) }
                return@launch
            }
            val loaded = results.mapNotNull { (code, result) ->
                (result as? AppResult.Success)?.value?.let { tracks -> code to tracks }
            }
            if (loaded.isEmpty()) {
                _state.update { it.copy(tracksLoading = false) }
                return@launch
            }
            val combined = summarize(loaded.first().second, loaded.drop(1).map { it.second })
            val episodeTracks = loaded.map { (code, tracks) ->
                EpisodeTracksUi(code, tracks.title.name, summarize(tracks))
            }
            val loadedCodes = codes.filterNotNull().toSet()
            _state.update {
                it.copy(
                    tracksLoading = false,
                    tracksError = null,
                    trackSummary = combined,
                    episodeTracks = episodeTracks,
                    loadedCodes = loadedCodes,
                    tracksStale = it.episodic && it.selected != loadedCodes,
                    quality = emptySet(),
                    videoCodecs = emptySet(),
                    ranges = emptySet(),
                    audioLanguages = emptySet(),
                    subtitleLanguages = emptySet(),
                )
            }
        }
    }

    private suspend fun restoreDownloadOptions(fields: List<OptionField>): DownloadOptions {
        val cached = settingsRepository.downloadOptions(service)
        val keys = fields.mapTo(mutableSetOf()) { it.key }
        var serviceValues = blankValues(fields)
        cached.text.forEach { (key, value) ->
            if (key in keys) serviceValues = serviceValues.withText(key, value)
        }
        return DownloadOptions(
            serviceValues = serviceValues,
            advancedValues = cached.mergedOver(blankValues(ADVANCED_FIELDS)),
        )
    }

    private suspend fun cacheDownloadOptions() {
        val current = _state.value
        settingsRepository.saveDownloadOptions(
            service,
            OptionValues(
                text = current.serviceValues.text + current.advancedValues.text,
                flags = current.serviceValues.flags + current.advancedValues.flags,
            ),
        )
    }

    private fun transport(): TransportOptions {
        val values = _state.value.advancedValues
        return TransportOptions(
            profile = values.textValue("profile").trim().ifBlank { null },
            proxy = values.textValue("proxy").trim().ifBlank { null },
            noProxy = values.enabled("no_proxy"),
            remote = settingsRepository.settings.value.remoteServer.takeIf { it.isNotBlank() },
        )
    }

    private fun toggleSet(current: Set<String>, value: String, set: (Set<String>) -> Unit) {
        set(if (value in current) current - value else current + value)
    }
}

package kurumi.unshackle.data.repository

import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.common.safeApiCall
import kurumi.unshackle.core.network.ChartTitleNode
import kurumi.unshackle.core.network.ContentNode
import kurumi.unshackle.core.network.HomeModuleNode
import kurumi.unshackle.core.network.HomeModulesApi
import kurumi.unshackle.core.network.HomeModulesQuery
import kurumi.unshackle.core.network.DetailNode
import kurumi.unshackle.core.network.JustWatchApi
import kurumi.unshackle.core.network.JustWatchQueries
import kurumi.unshackle.core.network.OfferNode
import kurumi.unshackle.core.network.TitleNode
import kurumi.unshackle.core.network.TitlesEnvelope
import kurumi.unshackle.domain.model.DiscoverOffer
import kurumi.unshackle.domain.model.DiscoverTitle
import kurumi.unshackle.domain.model.DiscoverTitleDetail
import kurumi.unshackle.domain.model.StreamingChart
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DiscoveryRepository @Inject constructor(
    private val api: JustWatchApi,
    private val homeApi: HomeModulesApi,
) {
    private data class ListEntry(val at: Long, val value: List<DiscoverTitle>)
    private data class DetailEntry(val at: Long, val value: DiscoverTitleDetail)
    private data class ChartEntry(val at: Long, val value: List<StreamingChart>)

    private val chartCache = HashMap<String, ChartEntry>()
    private val heroListCache = HashMap<String, ListEntry>()
    private val listCache = HashMap<String, ListEntry>()
    private val detailCache = HashMap<String, DetailEntry>()

    fun country(): String = Locale.getDefault().country
        .takeIf { it.length == 2 }
        ?.uppercase(Locale.ROOT)
        ?: DEFAULT_REGION

    suspend fun popularMovies(): AppResult<List<DiscoverTitle>> =
        list(country(), objectType = "MOVIE", trending = false)

    suspend fun popularSeries(): AppResult<List<DiscoverTitle>> =
        list(country(), objectType = "SHOW", trending = false)

    suspend fun trendingMovies(): AppResult<List<DiscoverTitle>> =
        list(country(), objectType = "MOVIE", trending = true)

    suspend fun trendingSeries(): AppResult<List<DiscoverTitle>> =
        list(country(), objectType = "SHOW", trending = true)

    suspend fun heroTitles(): AppResult<List<DiscoverTitle>> {
        val country = country()
        val key = "hero:$country"
        heroListCache[key]?.takeIf { fresh(it.at, LIST_TTL) }?.let { return AppResult.Success(it.value) }
        return safeApiCall {
            val movies = api.popularTitles(
                titlesBody(
                    country = country,
                    query = JustWatchQueries.TRENDING,
                    filter = buildJsonObject {
                        putJsonArray("objectTypes") { add("MOVIE") }
                    },
                    first = HERO_PER_TYPE,
                ),
            ).titles()
            val shows = api.popularTitles(
                titlesBody(
                    country = country,
                    query = JustWatchQueries.TRENDING,
                    filter = buildJsonObject {
                        putJsonArray("objectTypes") { add("SHOW") }
                    },
                    first = HERO_PER_TYPE,
                ),
            ).titles()
            val merged = mergeHero(movies.take(HERO_PER_TYPE), shows.take(HERO_PER_TYPE))
            heroListCache[key] = ListEntry(System.currentTimeMillis(), merged)
            merged
        }
    }

    suspend fun dailyCharts(): AppResult<List<StreamingChart>> {
        val country = country()
        val key = "daily:$country"
        chartCache[key]?.takeIf { fresh(it.at, LIST_TTL) }?.let { return AppResult.Success(it.value) }
        return safeApiCall {
            val envelope = homeApi.homeModules(
                buildJsonObject {
                    put("operationName", HomeModulesQuery.OPERATION)
                    put("query", HomeModulesQuery.QUERY)
                    putJsonObject("variables") {
                        put("platform", "WEB")
                        put("includeUnreleasedEpisodes", false)
                        put("excludeTextRecommendationTitle", false)
                        put("includeStandaloneModules", false)
                        put("withPastEvents", true)
                        put("withOffers", true)
                        put("fullPath", "/")
                        put("site", "www")
                        put("country", country)
                        put("language", "en")
                        put("locale", "en-$country")
                        putJsonObject("watchNowFilter") {
                            putJsonArray("packages") { }
                            put("withFallback", true)
                        }
                        putJsonArray("packages") { }
                    }
                },
            )
            envelope.errors?.firstOrNull()?.message?.let {
                throw AppError.InvalidResponse(serverMessage = it)
            }
            val charts = envelope.data?.urlV2?.node?.modules.orEmpty().charts()
            chartCache[key] = ChartEntry(System.currentTimeMillis(), charts)
            charts
        }
    }

    suspend fun search(query: String): AppResult<List<DiscoverTitle>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return AppResult.Success(emptyList())
        val country = country()
        val key = "search:$country:${trimmed.lowercase(Locale.ROOT)}"
        listCache[key]?.takeIf { fresh(it.at, SEARCH_TTL) }?.let { return AppResult.Success(it.value) }
        return safeApiCall {
            val envelope = api.popularTitles(
                titlesBody(
                    country = country,
                    query = JustWatchQueries.POPULAR,
                    filter = buildJsonObject {
                        put("searchQuery", trimmed)
                        put("includeTitlesWithoutUrl", true)
                    },
                    first = 20,
                ),
            )
            val titles = envelope.titles()
            listCache[key] = ListEntry(System.currentTimeMillis(), titles)
            titles
        }
    }

    suspend fun detail(id: String, region: String = country()): AppResult<DiscoverTitleDetail> {
        val country = region.takeIf { it.isNotBlank() }?.uppercase(Locale.ROOT) ?: country()
        val key = "$country:$id"
        detailCache[key]?.takeIf { fresh(it.at, DETAIL_TTL) }?.let { return AppResult.Success(it.value) }
        return safeApiCall {
            val envelope = api.titleDetail(
                buildJsonObject {
                    put("query", JustWatchQueries.DETAIL)
                    putJsonObject("variables") {
                        put("nodeId", id)
                        put("country", country)
                        put("language", "en")
                    }
                },
            )
            envelope.errors?.firstOrNull()?.message?.let {
                throw AppError.InvalidResponse(serverMessage = it)
            }
            val node = envelope.data?.node ?: throw AppError.NotFound()
            val title = node.toTitle() ?: throw AppError.NotFound()
            val detail = DiscoverTitleDetail(title = title, offers = node.offers.orEmpty().toOffers())
            detailCache[key] = DetailEntry(System.currentTimeMillis(), detail)
            detail
        }
    }

    private suspend fun list(
        country: String,
        objectType: String,
        trending: Boolean,
    ): AppResult<List<DiscoverTitle>> {
        val key = "$country:$objectType:$trending"
        listCache[key]?.takeIf { fresh(it.at, LIST_TTL) }?.let { return AppResult.Success(it.value) }

        val body = titlesBody(
            country = country,
            query = if (trending) JustWatchQueries.TRENDING else JustWatchQueries.POPULAR,
            filter = buildJsonObject {
                putJsonArray("objectTypes") { add(objectType) }
            },
            first = LIST_SIZE,
        )
        val result = safeApiCall {
            val titles = api.popularTitles(body).titles()
            listCache[key] = ListEntry(System.currentTimeMillis(), titles)
            titles
        }
        if (trending && result is AppResult.Failure) {
            return list(country, objectType, trending = false)
        }
        return result
    }

    private fun TitlesEnvelope.titles(): List<DiscoverTitle> {
        errors?.firstOrNull()?.message?.let {
            throw AppError.InvalidResponse(serverMessage = it)
        }
        return data?.popularTitles?.edges.orEmpty().mapNotNull { it.node.toTitle() }
    }

    private fun TitleNode.toTitle(): DiscoverTitle? {
        val content = content ?: return null
        if (id.isBlank()) return null
        return DiscoverTitle(
            id = id,
            objectType = objectType,
            title = content.title?.takeIf { it.isNotBlank() } ?: return null,
            year = content.originalReleaseYear,
            posterUrl = image(content.posterUrl),
            backdropUrl = image(content.backdrops?.firstOrNull()?.backdropUrl),
            genres = content.genres.orEmpty().mapNotNull { it.translation?.takeIf(String::isNotBlank) },
            synopsis = content.shortDescription?.takeIf { it.isNotBlank() },
            productionCountries = content.productionCountries.orEmpty().filter(String::isNotBlank),
            runtime = content.runtime,
        )
    }

    private fun DetailNode.toTitle(): DiscoverTitle? {
        val content: ContentNode = content ?: return null
        val nodeId = id ?: return null
        return DiscoverTitle(
            id = nodeId,
            objectType = objectType.orEmpty(),
            title = content.title?.takeIf { it.isNotBlank() } ?: return null,
            year = content.originalReleaseYear,
            posterUrl = image(content.posterUrl),
            backdropUrl = image(content.backdrops?.firstOrNull()?.backdropUrl),
            genres = content.genres.orEmpty().mapNotNull { it.translation?.takeIf(String::isNotBlank) },
            synopsis = content.shortDescription?.takeIf { it.isNotBlank() },
            productionCountries = content.productionCountries.orEmpty().filter(String::isNotBlank),
            runtime = content.runtime,
        )
    }

    private fun List<OfferNode>.toOffers(): List<DiscoverOffer> = mergeOffers(this)

    companion object {
        fun mergeOffers(offers: List<OfferNode>): List<DiscoverOffer> {
            val rank = listOf("FLATRATE", "FREE", "ADS", "RENT", "BUY")
            val byPackage = LinkedHashMap<Int, DiscoverOffer>()
            val sorted = offers.filter { it.standardWebURL != null && it.packageInfo?.packageId != null }
                .sortedBy { offer ->
                    val index = rank.indexOf(offer.monetizationType.orEmpty())
                    if (index == -1) rank.size else index
                }
            for (offer in sorted) {
                val pkg = offer.packageInfo ?: continue
                val packageId = pkg.packageId ?: continue
                val url = offer.standardWebURL ?: continue
                val monetization = offer.monetizationType ?: "FLATRATE"
                val existing = byPackage[packageId]
                if (existing != null) {
                    byPackage[packageId] = existing.copy(
                        monetization = existing.monetization + monetization,
                        price = existing.price ?: offer.priceLabel(),
                        videoQualities = existing.videoQualities + offer.videoQualityLabels(),
                        audioQualities = existing.audioQualities + offer.audioQualityLabels(),
                        audioLanguages = existing.audioLanguages + offer.audioLanguages.orEmpty(),
                        subtitleLanguages = existing.subtitleLanguages + offer.subtitleLanguages.orEmpty(),
                    )
                    continue
                }
                byPackage[packageId] = DiscoverOffer(
                    url = url,
                    packageId = packageId,
                    packageName = pkg.clearName ?: pkg.technicalName ?: "Unknown",
                    iconUrl = image(pkg.icon),
                    monetization = listOf(monetization),
                    price = offer.priceLabel(),
                    videoQualities = offer.videoQualityLabels(),
                    audioQualities = offer.audioQualityLabels(),
                    audioLanguages = offer.audioLanguages.orEmpty(),
                    subtitleLanguages = offer.subtitleLanguages.orEmpty(),
                )
            }
            return byPackage.values.map { offer ->
                offer.copy(
                    monetization = offer.monetization.distinct(),
                    videoQualities = offer.videoQualities.distinct(),
                    audioQualities = offer.audioQualities.distinct(),
                    audioLanguages = offer.audioLanguages.distinct(),
                    subtitleLanguages = offer.subtitleLanguages.distinct(),
                )
            }
        }

        private fun image(path: String?): String? = when {
            path.isNullOrBlank() -> null
            path.startsWith("http") -> path
            else -> "https://images.justwatch.com" + path.replace(JPG_SUFFIX, WEBP_SUFFIX)
        }

        private fun OfferNode.priceLabel(): String? {
            val value = retailPrice?.trim().orEmpty()
            if (value.isEmpty()) return null
            val code = currency?.trim().orEmpty()
            if (code.isEmpty() || value.any { !it.isDigit() && it !in ". ," }) return value
            return "$code $value"
        }

        private val RESOLUTION_RANK = mapOf("4K" to 4, "HD" to 3, "SD" to 2)


        private fun OfferNode.videoQualityLabels(): List<String> = buildList {
            presentationType?.trim()?.takeIf(String::isNotEmpty)?.let { type ->
                val label = when (type.uppercase(Locale.ROOT)) {
                    "SD" -> "SD"
                    "HD" -> "HD"
                    "_4K", "4K" -> "4K"
                    "CANVAS" -> null
                    else -> readableLabel(type)
                }
                label?.let(::add)
            }
            videoTechnology.orEmpty().forEach { tech ->
                val label = when (tech.uppercase(Locale.ROOT)) {
                    "DOLBY_VISION" -> "Dolby Vision"
                    "HDR10_PLUS" -> "HDR10+"
                    "HDR10" -> "HDR10"
                    "HLG" -> "HLG"
                    else -> readableLabel(tech)
                }
                label?.let(::add)
            }
        }

        private fun readableLabel(value: String): String? =
            value.replace('_', ' ')
                .lowercase(Locale.ROOT)
                .replaceFirstChar { it.uppercase() }
                .trim()
                .takeIf(String::isNotEmpty)

        internal fun mergeHero(
            movies: List<DiscoverTitle>,
            shows: List<DiscoverTitle>,
        ): List<DiscoverTitle> = buildList {
            val size = maxOf(movies.size, shows.size)
            for (index in 0 until size) {
                shows.getOrNull(index)?.let(::add)
                movies.getOrNull(index)?.let(::add)
            }
        }.distinctBy { it.id }.take(HERO_PER_TYPE * 2)

        internal fun List<HomeModuleNode>.charts(): List<StreamingChart> {
            val chart = firstOrNull { it.type == CHART_MODULE } ?: return emptyList()
            return chart.packagesWithTitles.orEmpty().mapNotNull { entry ->
                val pkg = entry.packageInfo ?: return@mapNotNull null
                val name = pkg.clearName?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                val titles = entry.titlesWithTrend.orEmpty()
                    .mapNotNull { it.title?.toChartTitle() }
                if (titles.isEmpty()) return@mapNotNull null
                StreamingChart(
                    packageName = name,
                    packageIcon = image(pkg.icon),
                    titles = titles.take(CHART_TITLES),
                )
            }
        }

        private fun ChartTitleNode.toChartTitle(): DiscoverTitle? {
            val content = content ?: return null
            if (id.isBlank()) return null
            return DiscoverTitle(
                id = id,
                objectType = objectType,
                title = content.title?.takeIf(String::isNotBlank) ?: return null,
                year = content.originalReleaseYear,
                posterUrl = image(content.posterUrl),
                backdropUrl = image(content.backdrops?.firstOrNull()?.backdropUrl),
                genres = content.genres.orEmpty().mapNotNull { it.translation?.takeIf(String::isNotBlank) },
                synopsis = content.shortDescription?.takeIf(String::isNotBlank),
                productionCountries = content.productionCountries.orEmpty().filter(String::isNotBlank),
                runtime = content.runtime,
            )
        }

        fun sortVideoQualities(values: List<String>): List<String> {
            val cleaned = values.map(String::trim).filter(String::isNotEmpty).distinct()
            val resolutions = cleaned.filter { it in RESOLUTION_RANK }.sortedByDescending { RESOLUTION_RANK[it] }
            val extras = cleaned.filterNot { it in RESOLUTION_RANK }
            return resolutions + extras
        }

        private fun OfferNode.audioQualityLabels(): List<String> = buildList {
            videoTechnology.orEmpty().forEach { tech ->
                val label = when (tech.uppercase(Locale.ROOT)) {
                    "DOLBY_ATMOS" -> "Dolby Atmos"
                    "DOLBY_DIGITAL_PLUS" -> "Dolby Digital Plus"
                    "DOLBY_DIGITAL" -> "Dolby Digital"
                    "DTS_X" -> "DTS:X"
                    "DTS_HD_MA" -> "DTS-HD MA"
                    else -> return@forEach
                }
                add(label)
            }
        }

        private const val CHART_MODULE = "MAIN_TOP_3_PER_PACKAGE_TODAY"
        const val LIST_SIZE = 16
        private const val HERO_PER_TYPE = 4

        private const val CHART_TITLES = 3
        private const val DEFAULT_REGION = "US"
        private const val JPG_SUFFIX = ".jpg"
        private const val WEBP_SUFFIX = ".webp"
        private const val LIST_TTL = 6 * 60 * 60_000L
        private const val SEARCH_TTL = 10 * 60_000L
        private const val DETAIL_TTL = 60 * 60_000L
    }

    private fun titlesBody(
        country: String,
        query: String,
        filter: JsonObject,
        first: Int,
    ) = buildJsonObject {
        put("query", query)
        putJsonObject("variables") {
            put("country", country)
            put("language", "en")
            put("filter", filter)
            put("first", first)
            put("profile", "S332")
        }
    }

    private fun fresh(at: Long, ttl: Long) = System.currentTimeMillis() - at < ttl
}

package kurumi.unshackle.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kurumi.unshackle.core.common.AppJson
import kurumi.unshackle.domain.model.AppSettings
import kurumi.unshackle.domain.model.CachedOptions
import kurumi.unshackle.domain.model.OptionValues
import kurumi.unshackle.domain.model.SearchEntry
import kurumi.unshackle.domain.model.ThemeMode
import kurumi.unshackle.domain.model.toCached
import kurumi.unshackle.domain.model.toValues
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val secureKeyStore: SecureKeyStore,
    @ApplicationContext context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _apiKey = MutableStateFlow("")
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    @Volatile private var cachedBaseUrl: String = ""
    @Volatile private var cachedApiKey: String = ""

    init {
        scope.launch {
            dataStore.data
                .catch { emit(emptyPreferences()) }
                .collect { preferences ->
                    val url = normalizeBaseUrl(preferences[Keys.API_URL].orEmpty())
                    val encrypted = preferences[Keys.API_KEY].orEmpty()
                    val key = if (encrypted.isBlank()) "" else secureKeyStore.decrypt(encrypted).orEmpty()
                    val remote = preferences[Keys.REMOTE].orEmpty()
                    cachedBaseUrl = url
                    cachedApiKey = key
                    _apiKey.value = key
                    _settings.value = AppSettings(
                        apiUrl = url,
                        hasApiKey = key.isNotBlank(),
                        remoteServer = remote,
                        themeMode = ThemeMode.from(preferences[Keys.THEME_MODE]),
                        trackingIntervalMinutes = (preferences[Keys.TRACKING_INTERVAL] ?: 360)
                            .coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES),
                        trackingNotifications = preferences[Keys.TRACKING_NOTIFICATIONS] ?: true,
                    )
                    _ready.value = true
                }
        }
    }

    suspend fun ensureLoaded() {
        ready.first { it }
    }

    fun currentBaseUrl(): String = cachedBaseUrl

    fun currentApiKey(): String = cachedApiKey

    fun isConfigured(): Boolean = cachedBaseUrl.isNotBlank()

    val searchHistory: Flow<List<SearchEntry>> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> decodeHistory(preferences[Keys.SEARCH_HISTORY]) }

    suspend fun saveConnection(apiUrl: String, apiKey: String, remoteServer: String) {
        val normalizedUrl = normalizeBaseUrl(apiUrl)
        val normalizedKey = apiKey.trim()
        val normalizedRemote = remoteServer.trim()
        cachedBaseUrl = normalizedUrl
        cachedApiKey = normalizedKey
        _settings.value = _settings.value.copy(
            apiUrl = normalizedUrl,
            hasApiKey = normalizedKey.isNotBlank(),
            remoteServer = normalizedRemote,
        )
        _apiKey.value = normalizedKey
        dataStore.edit { preferences ->
            preferences[Keys.API_URL] = normalizedUrl
            preferences[Keys.REMOTE] = normalizedRemote
            if (normalizedKey.isBlank()) {
                preferences.remove(Keys.API_KEY)
            } else {
                preferences[Keys.API_KEY] = secureKeyStore.encrypt(normalizedKey)
            }
        }
    }

    suspend fun setTheme(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name.lowercase() }
    }

    suspend fun setTrackingInterval(minutes: Int) {
        dataStore.edit {
            it[Keys.TRACKING_INTERVAL] = minutes.coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES)
        }
    }

    suspend fun setTrackingNotifications(enabled: Boolean) {
        dataStore.edit { it[Keys.TRACKING_NOTIFICATIONS] = enabled }
    }

    suspend fun addSearchEntry(service: String, query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        dataStore.edit { preferences ->
            val current = decodeHistory(preferences[Keys.SEARCH_HISTORY])
            val next = (listOf(SearchEntry(service, trimmed)) + current.filterNot {
                it.service == service && it.query.equals(trimmed, ignoreCase = true)
            }).take(MAX_HISTORY)
            preferences[Keys.SEARCH_HISTORY] = AppJson.encodeToString(next)
        }
    }

    suspend fun clearSearchHistory() {
        dataStore.edit { it.remove(Keys.SEARCH_HISTORY) }
    }

    suspend fun downloadOptions(service: String): OptionValues {
        val raw = dataStore.data.catch { emit(emptyPreferences()) }
            .first()[Keys.downloadOptions(service)]
            ?: return OptionValues()
        return runCatching { AppJson.decodeFromString<CachedOptions>(raw) }
            .getOrDefault(CachedOptions())
            .toValues()
    }

    suspend fun saveDownloadOptions(service: String, values: OptionValues) {
        if (service.isBlank()) return
        dataStore.edit {
            it[Keys.downloadOptions(service)] = AppJson.encodeToString(values.toCached())
        }
    }

    private fun decodeHistory(raw: String?): List<SearchEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { AppJson.decodeFromString<List<SearchEntry>>(raw) }.getOrDefault(emptyList())
    }

    private object Keys {
        val API_URL = stringPreferencesKey("api_url")
        val API_KEY = stringPreferencesKey("api_key_encrypted")
        val REMOTE = stringPreferencesKey("remote_server")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TRACKING_INTERVAL = intPreferencesKey("tracking_interval_minutes")
        val TRACKING_NOTIFICATIONS = booleanPreferencesKey("tracking_notifications")
        val SEARCH_HISTORY = stringPreferencesKey("search_history")
        fun downloadOptions(service: String) =
            stringPreferencesKey("download_options_${service.lowercase()}")
    }

    companion object {
        const val MIN_INTERVAL_MINUTES = 15
        const val MAX_INTERVAL_MINUTES = 7 * 24 * 60
        private const val MAX_HISTORY = 8

        fun normalizeBaseUrl(value: String): String {
            var url = value.trim()
            if (url.isEmpty()) return ""
            while (url.endsWith("/")) url = url.dropLast(1)
            if (url.endsWith("/api")) url = url.removeSuffix("/api")
            return url
        }
    }
}

fun createSettingsDataStore(context: Context): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        produceFile = { context.preferencesDataStoreFile("unshackle_settings") },
    )

package kurumi.unshackle.domain.model

import kotlinx.serialization.Serializable

enum class ThemeMode {
    SYSTEM, DARK, LIGHT;

    companion object {
        fun from(value: String?): ThemeMode = when (value?.lowercase()) {
            "dark" -> DARK
            "light" -> LIGHT
            "system" -> SYSTEM
            else -> SYSTEM
        }
    }
}

data class AppSettings(
    val apiUrl: String = "",
    val hasApiKey: Boolean = false,
    val remoteServer: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val trackingIntervalMinutes: Int = 360,
    val trackingNotifications: Boolean = true,
) {
    val isConfigured: Boolean get() = apiUrl.isNotBlank()
}

@Serializable
data class SearchEntry(
    val service: String = "",
    val query: String = "",
)

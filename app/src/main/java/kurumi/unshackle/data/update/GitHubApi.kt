package kurumi.unshackle.data.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET

interface GitHubApi {
    @GET("repos/arakurumi/unshackle-app/releases/latest")
    suspend fun latestRelease(): GitHubRelease
}

@Serializable
data class GitHubRelease(
    @SerialName("tag_name") val tagName: String = "",
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAsset> = emptyList(),
) {
    val apk: GitHubAsset? get() = assets.firstOrNull { APK_PATTERN.matches(it.name) }

    val version: String get() = tagName.removePrefix("v").trim()

    val checksum: String? get() = apk?.digest?.removePrefix("sha256:")?.takeIf(String::isNotBlank)

    fun isUsable(): Boolean = !draft && !prerelease && apk != null
}

private val APK_PATTERN = Regex("""^unshackle-.*\.apk$""")

@Serializable
data class GitHubAsset(
    val name: String = "",
    val size: Long = 0,
    @SerialName("browser_download_url") val downloadUrl: String = "",
    val digest: String? = null,
)

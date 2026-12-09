package kurumi.unshackle.data.update

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.common.safeApiCall
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class UpdateRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: GitHubApi,
    @Named("update") private val client: OkHttpClient,
) {
    suspend fun latest(): AppResult<GitHubRelease> = safeApiCall { api.latestRelease() }

    suspend fun download(
        release: GitHubRelease,
        onProgress: (Float) -> Unit,
    ): AppResult<File> = safeApiCall {
        val asset = release.apk ?: throw AppError.NotFound(serverMessage = "APK asset missing")
        val dir = File(context.cacheDir, UPDATE_DIR).apply { mkdirs() }
        dir.listFiles().orEmpty().forEach(File::delete)
        val target = File(dir, asset.name)
        client.newCall(Request.Builder().url(asset.downloadUrl).build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw AppError.Server(response.code, serverMessage = response.message)
            }
            val body = response.body
            val total = body.contentLength().takeIf { it > 0 } ?: asset.size
            FileOutputStream(target).use { out ->
                body.byteStream().use { source ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var written = 0L
                    while (true) {
                        val read = source.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        written += read
                        onProgress(if (total > 0) written.toFloat() / total else UNKNOWN_PROGRESS)
                    }
                }
            }
        }
        if (!target.matches(release.checksum)) {
            target.delete()
            throw AppError.InvalidResponse(serverMessage = "Checksum mismatch")
        }
        target
    }

    private fun File.matches(expected: String?): Boolean =
        expected == null || expected.equals(sha256(), ignoreCase = true)

    private fun File.sha256(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHex()
    }

    private fun ByteArray.toHex(): String {
        val hex = StringBuilder(size * 2)
        forEach { hex.append(HEX_DIGITS[(it.toInt() shr 4) and 0xF]).append(HEX_DIGITS[it.toInt() and 0xF]) }
        return hex.toString()
    }

    private companion object {
        const val UPDATE_DIR = "updates"
        const val BUFFER_SIZE = 64 * 1024
        const val UNKNOWN_PROGRESS = -1f
        val HEX_DIGITS = "0123456789abcdef".toCharArray()
    }
}

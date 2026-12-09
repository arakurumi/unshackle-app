package kurumi.unshackle

import kurumi.unshackle.data.update.GitHubAsset
import kurumi.unshackle.data.update.GitHubRelease
import kurumi.unshackle.data.update.Version
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {

    @Test
    fun `parses tags with and without v prefix`() {
        assertEquals(Version(1, 2, 0).toString(), Version.parse("v1.2.0").toString())
        assertEquals(Version(1, 2, 0).toString(), Version.parse("1.2.0").toString())
        assertEquals(Version(1, 2, 0).toString(), Version.parse("v1.2.0-beta1").toString())
        assertEquals(Version(2, 0, 0).toString(), Version.parse("v2.0").toString())
    }

    @Test
    fun `rejects malformed tags`() {
        assertNull(Version.parse(""))
        assertNull(Version.parse("v"))
        assertNull(Version.parse("latest"))
        assertNull(Version.parse("v1.x.0"))
    }

    @Test
    fun `compares numerically not lexically`() {
        assertTrue(Version.isNewer("v1.10.0", "1.9.0"))
        assertTrue(Version.isNewer("v1.1.1", "1.1.0"))
        assertFalse(Version.isNewer("v1.1.0", "1.1.0"))
        assertFalse(Version.isNewer("v1.0.9", "1.1.0"))
    }

    @Test
    fun `ignores unknown versions`() {
        assertFalse(Version.isNewer("nightly", "1.1.0"))
        assertFalse(Version.isNewer("v1.2.0", ""))
    }

    @Test
    fun `picks the apk asset and skips the checksum sidecar`() {
        val release = GitHubRelease(
            tagName = "v1.2.0",
            assets = listOf(
                GitHubAsset(
                    name = "unshackle-v1.2.0.apk.sha256",
                    downloadUrl = "https://example.com/sha",
                    digest = null,
                ),
                GitHubAsset(
                    name = "unshackle-v1.2.0.apk",
                    downloadUrl = "https://example.com/apk",
                    digest = "sha256:abc123",
                ),
            ),
        )

        assertEquals("unshackle-v1.2.0.apk", release.apk?.name)
        assertEquals("https://example.com/apk", release.apk?.downloadUrl)
        assertEquals("abc123", release.checksum)
        assertEquals("1.2.0", release.version)
    }

    @Test
    fun `returns no apk when only the sidecar is published`() {
        val release = GitHubRelease(
            tagName = "v1.2.0",
            assets = listOf(GitHubAsset(name = "unshackle-v1.2.0.apk.sha256")),
        )

        assertNull(release.apk)
        assertNull(release.checksum)
        assertFalse(release.isUsable())
    }
}

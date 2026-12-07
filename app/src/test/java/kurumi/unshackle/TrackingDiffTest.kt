package kurumi.unshackle.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackingDiffTest {
    @Test
    fun `new codes are added and absent codes are marked gone`() {
        val diff = diffEpisodeCodes(
            current = setOf("S01E01", "S01E02", "S01E03"),
            existing = mapOf(
                "S01E01" to false,
                "S01E02" to false,
                "S01E09" to false,
            ),
        )
        assertEquals(listOf("S01E03"), diff.added)
        assertEquals(listOf("S01E09"), diff.gone)
        assertEquals(emptyList<String>(), diff.returning)
    }

    @Test
    fun `a returned code is un-gone but not reported as new`() {
        val diff = diffEpisodeCodes(
            current = setOf("S01E01", "S01E02"),
            existing = mapOf("S01E01" to false, "S01E02" to true),
        )
        assertEquals(emptyList<String>(), diff.added)
        assertEquals(listOf("S01E02"), diff.returning)
        assertEquals(emptyList<String>(), diff.gone)
    }

    @Test
    fun `unchanged listings produce no changes`() {
        val diff = diffEpisodeCodes(
            current = setOf("S01E01", "S01E02"),
            existing = mapOf("S01E01" to false, "S01E02" to false),
        )
        assertEquals(EpisodeDiff(emptyList(), emptyList(), emptyList()), diff)
    }
}

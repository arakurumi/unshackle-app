package kurumi.unshackle

import kurumi.unshackle.core.common.formatDurationMinutes
import kurumi.unshackle.core.common.formatDurationSeconds
import kurumi.unshackle.core.common.formatEta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormattersTest {
    @Test
    fun `duration reads in hours and minutes`() {
        assertEquals("0 min", formatDurationMinutes(0))
        assertEquals("45 min", formatDurationMinutes(45))
        assertEquals("1 h", formatDurationMinutes(60))
        assertEquals("2 h 7 min", formatDurationMinutes(127))
        assertEquals("1 h 30 min", formatDurationMinutes(90))
    }

    @Test
    fun `duration in seconds hides the zero part`() {
        assertEquals("0 min", formatDurationSeconds(0))
        assertEquals("45 sec", formatDurationSeconds(45))
        assertEquals("5 min", formatDurationSeconds(300))
        assertEquals("1 h 5 min", formatDurationSeconds(3900))
        assertEquals("2 h", formatDurationSeconds(7200))
    }

    @Test
    fun `eta accepts seconds, clocks and plain text`() {
        assertEquals("5 min", formatEta("300"))
        assertEquals("5 min", formatEta("300s"))
        assertEquals("1 min", formatEta("1:30"))
        assertEquals("1 h", formatEta("1:00:00"))
        assertEquals("about 3 min", formatEta("about 3 min"))
        assertNull(formatEta(null))
        assertNull(formatEta("  "))
    }
}

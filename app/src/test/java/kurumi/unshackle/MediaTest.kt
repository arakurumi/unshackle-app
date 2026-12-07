package kurumi.unshackle.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaTest {
    private fun episode(season: Int, number: Int, part: Int? = null, name: String = "Ep") = Title(
        type = "episode",
        name = name,
        id = "id-$season-$number-${part ?: 0}",
        season = season,
        number = number,
        part = part,
    )

    @Test
    fun `wanted code pads season and number`() {
        assertEquals("S01E02", wantedCode(episode(1, 2)))
        assertEquals("S01E02.3", wantedCode(episode(1, 2, 3)))
        assertNull(wantedCode(Title(type = "movie", name = "Film", id = "m")))
    }

    @Test
    fun `episode progress matches output files including split parts`() {
        val progress = episodeProgress(
            listOf("S01E01", "S01E01.2", "S01E02"),
            listOf(
                "/downloads/Show/Show.S01E01.1080p.mkv",
                "/downloads/Show/Show.S01E01.Part.2.1080p.mkv",
            ),
        )
        assertEquals(setOf("S01E01", "S01E01.2"), progress?.done)
        assertEquals("S01E02", progress?.current)
    }

    @Test
    fun `part code does not match a resolution suffix`() {
        val progress = episodeProgress(
            listOf("S01E01.2"),
            listOf("/downloads/Show/Show.S01E01.2160p.mkv"),
        )
        assertTrue(progress!!.done.isEmpty())
    }

    @Test
    fun `summarize merges tracks and ranks ranges`() {
        val tracks = Tracks(
            title = episode(1, 1),
            video = listOf(
                VideoTrack(codec = "h264", codecDisplay = "H.264", height = 1080, range = "SDR"),
                VideoTrack(codec = "hevc", codecDisplay = "H.265", height = 2160, range = "DV"),
            ),
            audio = listOf(
                AudioTrack(codec = "aac", codecDisplay = "AAC", language = "en", isOriginal = true),
                AudioTrack(codec = "eac3", codecDisplay = "E-AC-3", language = "es", atmos = true),
            ),
            subtitles = listOf(SubtitleTrack(codec = "srt", language = "en")),
        )
        val summary = summarize(tracks)
        assertEquals(listOf(2160, 1080), summary.heights)
        assertEquals(listOf("DV", "SDR"), summary.ranges)
        assertEquals(listOf("en", "es"), summary.audioLanguages)
        assertEquals(listOf("en"), summary.originalAudioLanguages)
        assertTrue(summary.atmos)
        assertEquals(1, summary.subtitleCount)
    }

    @Test
    fun `availability filters denied episodes`() {
        val allowed = episode(1, 1)
        val denied = episode(1, 2).copy(availability = TitleAvailability(access = "denied"))
        assertEquals(listOf("S01E01"), selectableEpisodeCodes(listOf(allowed, denied)))
        assertEquals(listOf("S01E01"), accessibleSelection(listOf("S01E01", "S01E02"), listOf(allowed, denied)))
        assertFalse(accessibleSelection(listOf("S01E02"), listOf(allowed, denied)).isNotEmpty())
    }

    @Test
    fun `reconcile keeps an explicit pick explicit and the empty default empty`() {
        val allowed = episode(1, 1)
        val denied = episode(1, 2).copy(availability = TitleAvailability(access = "denied"))
        val titles = listOf(allowed, denied)
        assertEquals(emptySet<String>(), reconcileSelection(emptyList(), titles))
        assertEquals(setOf("S01E01"), reconcileSelection(listOf("S01E01", "S01E02"), titles))
        assertEquals(setOf("S01E02"), reconcileSelection(listOf("S01E02"), titles))
        assertEquals(setOf("S01E09"), reconcileSelection(listOf("S01E09"), titles))
    }

    @Test
    fun `job view classifies active and terminal jobs`() {
        val active = Job(jobId = "a", status = "downloading", progress = 42.5, totalTracks = 3, completedTracks = 1)
        val view = jobView(active)
        assertTrue(view.active)
        assertEquals(Tone.ACCENT, view.tone)
        assertEquals(42.5, view.progress!!.percent, 0.001)

        val failed = jobView(Job(jobId = "b", status = "failed", error = "boom"))
        assertTrue(failed.finished)
        assertTrue(failed.retryable)
        assertEquals(Tone.RED, failed.tone)
        assertEquals("boom", failed.error)
        assertNull(failed.progress)
    }
}

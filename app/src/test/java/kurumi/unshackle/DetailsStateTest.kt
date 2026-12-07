package kurumi.unshackle.feature.details

import kurumi.unshackle.domain.model.Title
import kurumi.unshackle.domain.model.TitleAvailability
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailsStateTest {
    private fun episode(code: String, denied: Boolean = false) = EpisodeItemUi(
        code = code,
        name = code,
        accessible = !denied,
        access = if (denied) "denied" else null,
    )

    @Test
    fun `episodic state can start only with an accessible selected episode`() {
        val base = DetailsUiState(
            loading = false,
            episodic = true,
            episodes = listOf(episode("S01E01"), episode("S01E02", denied = true)),
            selected = setOf("S01E01"),
            titles = listOf(Title(name = "Show", season = 1, number = 1)),
        )
        assertTrue(base.canStart)
        assertFalse(base.copy(selected = setOf("S01E02")).canStart)
        assertFalse(base.copy(selected = emptySet()).canStart)
        assertFalse(base.copy(starting = true).canStart)
        assertFalse(base.copy(loadError = kurumi.unshackle.core.common.AppError.Network()).canStart)
    }

    @Test
    fun `movie state needs an accessible title`() {
        val accessible = DetailsUiState(
            loading = false,
            episodic = false,
            titles = listOf(Title(name = "Movie", type = "movie")),
        )
        assertTrue(accessible.canStart)
        assertFalse(
            accessible.copy(
                titles = listOf(
                    Title(
                        name = "Movie",
                        type = "movie",
                        availability = TitleAvailability(access = "denied"),
                    ),
                ),
            ).canStart,
        )
    }
}

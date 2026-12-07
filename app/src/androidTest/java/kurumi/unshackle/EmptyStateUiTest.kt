package kurumi.unshackle

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import kurumi.unshackle.core.designsystem.EmptyState
import kurumi.unshackle.core.designsystem.GroupSurface
import kurumi.unshackle.core.designsystem.UnshackleTheme
import kurumi.unshackle.domain.model.AppSettings
import org.junit.Rule
import org.junit.Test

class EmptyStateUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyState_showsTitleAndDescription() {
        composeRule.setContent {
            UnshackleTheme(AppSettings(themeMode = kurumi.unshackle.domain.model.ThemeMode.DARK)) {
                GroupSurface {
                    EmptyState(
                        title = "Belum ada unduhan",
                        description = "Mulai unduhan dari halaman detail judul.",
                    )
                }
            }
        }
        composeRule.onNodeWithText("Belum ada unduhan").assertIsDisplayed()
        composeRule.onNodeWithText("Mulai unduhan dari halaman detail judul.").assertIsDisplayed()
    }
}

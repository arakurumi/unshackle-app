package kurumi.unshackle.core.designsystem

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf

val LocalChromeCollapsed = staticCompositionLocalOf<MutableState<Boolean>> {
    mutableStateOf(false)
}

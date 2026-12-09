package kurumi.unshackle.core.designsystem

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kurumi.unshackle.domain.model.AppSettings
import kurumi.unshackle.domain.model.ThemeMode

object Space {
    val hairline = 1.dp
    val xxs = 3.dp
    val xs = 6.dp
    val s = 10.dp
    val m = 14.dp
    val l = 18.dp
    val xl = 22.dp
    val xxl = 28.dp
    val huge = 40.dp

        val gutter = 16.dp
}

object Radius {
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val sheet = 24.dp
}

object Dims {
    val button = 46.dp

    val field = 46.dp

    val iconButton = 36.dp

    val chip = 30.dp

    val row = 48.dp

    val rowTall = 58.dp

    val navBar = 56.dp

    val touchTarget = 48.dp

    val posterWidth = 92.dp
    val posterHeight = 138.dp
}

object Skeleton {
    val title = 14.dp
    val body = 10.dp
    val label = 8.dp
    val badge = 12.dp
    val dot = 6.dp
    val icon = 16.dp
    val gap = 6.dp
    val tightGap = 4.dp

    val typeRow = 19.dp
    val typeRowGap = 5.dp
    val chipGap = 6.dp

    const val sample = 5
    const val gridCards = 9
    const val posterCards = 6
}

@Immutable
data class Palette(
    val canvas: Color,
    val surface: Color,
    val raised: Color,
    val elevated: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val isDark: Boolean,
)

private val DarkPalette = Palette(
    canvas = Color(0xFF000000),
    surface = Color(0xFF0B0B0C),
    raised = Color(0xFF141416),
    elevated = Color(0xFF1C1C1E),
    hairline = Color(0x12FFFFFF),
    hairlineStrong = Color(0x24FFFFFF),
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFF9C9CA1),
    textTertiary = Color(0xFF66666B),
    accent = Color(0xFFFFFFFF),
    onAccent = Color(0xFF000000),
    success = Color(0xFF8FD8AE),
    warning = Color(0xFFD8C48F),
    danger = Color(0xFFE59AA4),
    isDark = true,
)

private val LightPalette = Palette(
    canvas = Color(0xFFF5F5F7),
    surface = Color(0xFFFFFFFF),
    raised = Color(0xFFEFEFF1),
    elevated = Color(0xFFE3E3E6),
    hairline = Color(0x14000000),
    hairlineStrong = Color(0x26000000),
    textPrimary = Color(0xFF0A0A0B),
    textSecondary = Color(0xFF6E6E73),
    textTertiary = Color(0xFF9A9AA0),
    accent = Color(0xFF0A0A0B),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF2F7A55),
    warning = Color(0xFF7A6216),
    danger = Color(0xFFB03A47),
    isDark = false,
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

val LocalReduceMotion = staticCompositionLocalOf { false }

private fun darkScheme(palette: Palette) = darkColorScheme(
    primary = palette.accent,
    onPrimary = palette.onAccent,
    primaryContainer = palette.accent.copy(alpha = 0.16f),
    onPrimaryContainer = palette.accent,
    secondary = palette.textSecondary,
    onSecondary = palette.canvas,
    secondaryContainer = palette.raised,
    onSecondaryContainer = palette.textPrimary,
    tertiary = palette.textSecondary,
    onTertiary = palette.canvas,
    background = palette.canvas,
    onBackground = palette.textPrimary,
    surface = palette.surface,
    onSurface = palette.textPrimary,
    surfaceVariant = palette.raised,
    onSurfaceVariant = palette.textSecondary,
    surfaceContainerLowest = palette.canvas,
    surfaceContainerLow = palette.surface,
    surfaceContainer = palette.raised,
    surfaceContainerHigh = palette.elevated,
    surfaceContainerHighest = palette.elevated,
    outline = palette.hairlineStrong,
    outlineVariant = palette.hairline,
    error = palette.danger,
    onError = Color(0xFF1A0508),
    errorContainer = palette.danger.copy(alpha = 0.14f),
    onErrorContainer = palette.danger,
    inverseSurface = palette.textPrimary,
    inverseOnSurface = palette.canvas,
    surfaceTint = Color.Transparent,
    scrim = Color(0xFF000000),
)

private fun lightScheme(palette: Palette) = lightColorScheme(
    primary = palette.accent,
    onPrimary = palette.onAccent,
    primaryContainer = palette.accent.copy(alpha = 0.12f),
    onPrimaryContainer = palette.accent,
    secondary = palette.textSecondary,
    onSecondary = Color.White,
    secondaryContainer = palette.raised,
    onSecondaryContainer = palette.textPrimary,
    tertiary = palette.textSecondary,
    onTertiary = Color.White,
    background = palette.canvas,
    onBackground = palette.textPrimary,
    surface = palette.surface,
    onSurface = palette.textPrimary,
    surfaceVariant = palette.raised,
    onSurfaceVariant = palette.textSecondary,
    surfaceContainerLowest = palette.surface,
    surfaceContainerLow = palette.raised,
    surfaceContainer = palette.raised,
    surfaceContainerHigh = palette.elevated,
    surfaceContainerHighest = palette.elevated,
    outline = palette.hairlineStrong,
    outlineVariant = palette.hairline,
    error = palette.danger,
    onError = Color.White,
    errorContainer = palette.danger.copy(alpha = 0.12f),
    onErrorContainer = palette.danger,
    inverseSurface = Color(0xFF22282F),
    inverseOnSurface = palette.textPrimary,
    surfaceTint = Color.Transparent,
    scrim = Color(0xFF000000),
)

private fun textStyle(
    size: Int,
    weight: FontWeight,
    lineHeight: Int,
    tracking: Double = 0.0,
) = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.sp,
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    ),
)

private val UnshackleTypography = Typography(
    displayLarge = textStyle(32, FontWeight.ExtraBold, 37, -0.9),
    displayMedium = textStyle(27, FontWeight.Bold, 33, -0.7),
    displaySmall = textStyle(23, FontWeight.Bold, 29, -0.5),
    headlineLarge = textStyle(23, FontWeight.Bold, 29, -0.5),
    headlineMedium = textStyle(20, FontWeight.Bold, 26, -0.3),
    headlineSmall = textStyle(18, FontWeight.Bold, 24, -0.2),
    titleLarge = textStyle(18, FontWeight.SemiBold, 24, -0.2),
    titleMedium = textStyle(16, FontWeight.Medium, 22, 0.0),
    titleSmall = textStyle(15, FontWeight.SemiBold, 21, 0.0),
    bodyLarge = textStyle(16, FontWeight.Normal, 23, 0.0),
    bodyMedium = textStyle(15, FontWeight.Normal, 21, 0.1),
    bodySmall = textStyle(13, FontWeight.Normal, 19, 0.1),
    labelLarge = textStyle(15, FontWeight.SemiBold, 20, 0.0),
    labelMedium = textStyle(13, FontWeight.Medium, 18, 0.1),
    labelSmall = textStyle(11, FontWeight.Medium, 15, 0.2),
)

private val UnshackleShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.xs),
    small = RoundedCornerShape(Radius.sm),
    medium = RoundedCornerShape(Radius.md),
    large = RoundedCornerShape(Radius.lg),
    extraLarge = RoundedCornerShape(Radius.xl),
)

@Composable
fun UnshackleTheme(
    settings: AppSettings,
    content: @Composable () -> Unit,
) {
    val dark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (dark) DarkPalette else LightPalette
    val view = LocalView.current
    val reduceMotion = systemReduceMotion()

    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(
        LocalPalette provides palette,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(
            colorScheme = if (dark) darkScheme(palette) else lightScheme(palette),
            typography = UnshackleTypography,
            shapes = UnshackleShapes,
        ) {
            Surface(color = palette.canvas, content = content)
        }
    }
}

@Composable
private fun systemReduceMotion(): Boolean {
    val context = LocalContext.current
    var disabled by remember { mutableStateOf(!ValueAnimator.areAnimatorsEnabled()) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                disabled = !ValueAnimator.areAnimatorsEnabled()
            }
        }
        try {
            context.contentResolver.registerContentObserver(
                android.provider.Settings.Global.getUriFor(
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                ),
                false,
                observer,
            )
        } catch (_: SecurityException) {
            // Best effort: the initial animator state is still applied.
        }
        onDispose {
            try {
                context.contentResolver.unregisterContentObserver(observer)
            } catch (_: IllegalArgumentException) {
                // Already unregistered.
            }
        }
    }
    return disabled
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

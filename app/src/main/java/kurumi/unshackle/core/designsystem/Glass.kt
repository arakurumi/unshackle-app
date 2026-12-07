package kurumi.unshackle.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.isRenderEffectSupported

val LocalBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

@Composable
fun rememberAppBackdrop(): LayerBackdrop = rememberLayerBackdrop()

fun Modifier.appBackdropSource(backdrop: LayerBackdrop): Modifier = layerBackdrop(backdrop)

val LocalBackdropSamplingBlocked = staticCompositionLocalOf { false }

private val renderEffectsSupported: Boolean by lazy {
    runCatching { isRenderEffectSupported() }.getOrDefault(false)
}

@Composable
private fun fallbackEdge(palette: Palette): Brush = Brush.verticalGradient(
    if (palette.isDark) {
        listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))
    } else {
        listOf(Color.Black.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.03f))
    },
)

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radius.xl),
    blurRadius: Dp = 26.dp,
    tintAlpha: Float = 0.42f,
    elevation: Dp = 18.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalPalette.current
    val backdrop = LocalBackdrop.current
    val glass = backdrop != null && renderEffectsSupported && !LocalBackdropSamplingBlocked.current
    val tint = palette.surface.copy(alpha = tintAlpha)

    val material = Modifier
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.28f),
            spotColor = Color.Black.copy(alpha = 0.40f),
            clip = false,
        )
        .then(
            if (glass) {
                Modifier.drawBackdrop(
                    backdrop = backdrop!!,
                    shape = { shape },
                    effects = { blur(blurRadius.toPx()) },
                    highlight = { Highlight.Default },
                    shadow = { null },
                    onDrawSurface = { drawRect(tint) },
                )
            } else {
                Modifier
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                palette.elevated.copy(alpha = 0.94f),
                                palette.surface.copy(alpha = 0.96f),
                            ),
                        ),
                    )
                    .border(1.dp, fallbackEdge(palette), shape)
            },
        )

    Box(modifier.then(material), content = content)
}

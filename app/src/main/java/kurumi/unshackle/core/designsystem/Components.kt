package kurumi.unshackle.core.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import kurumi.unshackle.R
import kurumi.unshackle.domain.model.Tone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().background(LocalPalette.current.canvas), content = content)
}

@Composable
fun navigationBarContentPadding(): PaddingValues = PaddingValues(
    bottom = Dims.navBar + Space.l + Space.xl +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
)

@Composable
fun ScrollableStatePane(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = navigationBarContentPadding(),
    ) {
        item {
            Box(Modifier.fillParentMaxHeight(), contentAlignment = Alignment.Center) {
                content()
            }
        }
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier, strong: Boolean = false) {
    val palette = LocalPalette.current
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(if (strong) palette.hairlineStrong else palette.hairline),
    )
}



enum class ButtonVariant { PRIMARY, SECONDARY, DANGER, GHOST }

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    variant: ButtonVariant = ButtonVariant.PRIMARY,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val palette = LocalPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) 0.98f else 1f,
        animationSpec = tween(120),
        label = "buttonScale",
    )
    val shape = RoundedCornerShape(percent = 50)
    val dimmed = !enabled && !loading
    val container = when (variant) {
        ButtonVariant.PRIMARY -> if (dimmed) palette.raised else palette.accent
        ButtonVariant.SECONDARY -> if (palette.isDark) palette.raised else palette.elevated
        ButtonVariant.DANGER -> palette.danger.copy(alpha = if (palette.isDark) 0.12f else 0.10f)
        ButtonVariant.GHOST -> Color.Transparent
    }
    val contentColor = when (variant) {
        ButtonVariant.PRIMARY -> if (dimmed) palette.textSecondary else palette.onAccent
        ButtonVariant.SECONDARY -> if (dimmed) palette.textTertiary else palette.textPrimary
        ButtonVariant.DANGER -> if (dimmed) palette.textTertiary else palette.danger
        ButtonVariant.GHOST -> if (dimmed) palette.textTertiary else palette.accent
    }
    val border = when (variant) {
        ButtonVariant.PRIMARY, ButtonVariant.SECONDARY -> BorderStroke(1.dp, palette.hairlineStrong)
        ButtonVariant.GHOST -> BorderStroke(1.dp, palette.hairlineStrong)
        else -> null
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = Dims.button)
            .clip(shape)
            .background(container)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(
                enabled = enabled && !loading,
                interactionSource = interaction,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = Space.l),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = contentColor,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LocalPalette.current.textSecondary,
) {
    val palette = LocalPalette.current
    GlassSurface(
        modifier = modifier
            .size(Dims.iconButton)
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        blurRadius = 16.dp,
        tintAlpha = if (palette.isDark) 0.42f else 0.56f,
        elevation = 0.dp,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.align(Alignment.Center).size(18.dp),
        )
    }
}

@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    icon: ImageVector? = null,
) {
    val palette = LocalPalette.current
    val color = when {
        !enabled -> palette.textTertiary
        danger -> palette.danger
        else -> palette.accent
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.xs))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.xs, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
fun GlassChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(percent = 50)
    val container = when {
        !enabled -> palette.raised.copy(alpha = 0.6f)
        selected -> palette.accent.copy(alpha = 0.16f)
        else -> palette.raised
    }
    val contentColor = when {
        !enabled -> palette.textTertiary
        selected -> palette.accent
        else -> palette.textSecondary
    }
    Row(
        modifier = modifier
            .clip(shape)
            .background(container)
            .then(
                if (selected) Modifier.border(1.dp, palette.accent.copy(alpha = 0.35f), shape)
                else Modifier.border(1.dp, palette.hairline, shape),
            )
            .clickable(
                enabled = enabled,
                role = Role.Checkbox,
                onClick = onClick,
            )
            .heightIn(min = Dims.chip)
            .padding(horizontal = Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SegmentedControl(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val outer = RoundedCornerShape(Radius.sm)
    val inner = RoundedCornerShape(Radius.sm - 2.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(outer)
            .background(palette.raised)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { (value, label) ->
            val active = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(inner)
                    .background(if (active) palette.surface else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onSelect(value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (active) palette.textPrimary else palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
    editable: Boolean = enabled,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onImeAction: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    supportingText: String? = null,
) {
    val palette = LocalPalette.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val state = rememberControlledTextFieldState(value, onValueChange)
    val lineLimits = if (singleLine) {
        TextFieldLineLimits.SingleLine
    } else {
        TextFieldLineLimits.MultiLine(minHeightInLines = minLines, maxHeightInLines = maxLines)
    }

    Column(modifier) {
        if (label != null) FieldLabel(label)
        BasicTextField(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            enabled = editable,
            readOnly = enabled && !editable,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
            cursorBrush = SolidColor(palette.accent),
            lineLimits = lineLimits,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onImeAction?.let { action -> KeyboardActionHandler { action() } },
            interactionSource = interaction,
            decorator = { innerTextField ->
                FieldDecoration(
                    focused = focused && editable,
                    enabled = enabled,
                    isError = isError,
                    singleLine = singleLine,
                    empty = state.text.isBlank(),
                    placeholder = placeholder,
                    leadingIcon = leadingIcon,
                    trailing = trailing,
                    innerTextField = innerTextField,
                )
            },
        )
        if (supportingText != null) {
            Text(
                supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) palette.danger else palette.textTertiary,
                modifier = Modifier.padding(start = 2.dp, top = 6.dp),
            )
        }
    }
}

@Composable
private fun FieldLabel(label: String) {
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = LocalPalette.current.textTertiary,
        modifier = Modifier.padding(start = 2.dp, bottom = 6.dp),
    )
}

@Composable
private fun rememberControlledTextFieldState(
    value: String,
    onValueChange: (String) -> Unit,
): TextFieldState {
    val state = rememberTextFieldState(value)
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != currentValue) currentOnValueChange(text)
        }
    }
    LaunchedEffect(value) {
        if (state.text.toString() != value) state.setTextAndPlaceCursorAtEnd(value)
    }
    return state
}

@Composable
private fun FieldDecoration(
    focused: Boolean,
    enabled: Boolean,
    isError: Boolean,
    singleLine: Boolean,
    empty: Boolean,
    placeholder: String?,
    leadingIcon: ImageVector?,
    trailing: (@Composable () -> Unit)?,
    innerTextField: @Composable () -> Unit,
) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(Radius.sm)
    val borderColor = when {
        isError -> palette.danger.copy(alpha = 0.7f)
        focused -> palette.accent.copy(alpha = 0.7f)
        else -> palette.hairline
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (singleLine) Dims.field else 0.dp)
            .clip(shape)
            .background(palette.raised)
            .border(1.dp, borderColor, shape)
            .then(if (singleLine) Modifier else Modifier.padding(vertical = 12.dp))
            .padding(horizontal = Space.m)
            .alpha(if (enabled) 1f else 0.6f),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
    ) {
        if (leadingIcon != null) {
            Icon(
                leadingIcon,
                contentDescription = null,
                tint = if (focused) palette.accent else palette.textTertiary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
        }
        Box(Modifier.weight(1f)) {
            if (empty && placeholder != null) {
                Text(
                    placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textTertiary,
                    maxLines = if (singleLine) 1 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            innerTextField()
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun GlassSecretField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    revealed: Boolean = false,
    enabled: Boolean = true,
    editable: Boolean = enabled,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    supportingText: String? = null,
) {
    val palette = LocalPalette.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val state = rememberControlledTextFieldState(value, onValueChange)
    Column(modifier) {
        if (label != null) FieldLabel(label)
        FieldDecoration(
            focused = focused && editable,
            enabled = enabled,
            isError = isError,
            singleLine = true,
            empty = state.text.isBlank(),
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            trailing = trailing,
            innerTextField = {
                BasicSecureTextField(
                    state = state,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = enabled,
                    readOnly = enabled && !editable,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                    textObfuscationMode = if (revealed && editable) TextObfuscationMode.Visible
                    else TextObfuscationMode.Hidden,
                    cursorBrush = SolidColor(palette.accent),
                    interactionSource = interaction,
                )
            },
        )
        if (supportingText != null) {
            Text(
                supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) palette.danger else palette.textTertiary,
                modifier = Modifier.padding(start = 2.dp, top = 6.dp),
            )
        }
    }
}

@Composable
fun GlassSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
) {
    val palette = LocalPalette.current
    GlassTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        leadingIcon = Icons.Rounded.Search,
        keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
        onImeAction = onSearch,
        trailing = if (value.isNotEmpty()) {
            {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_clear),
                    tint = palette.textTertiary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(role = Role.Button) { onValueChange("") },
                )
            }
        } else null,
    )
}

data class PickerOption(
    val value: String,
    val label: String,
    val subtitle: String? = null,
)

@Composable
fun GlassSelectField(
    label: String,
    value: String?,
    options: List<PickerOption>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
    supportingText: String? = null,
    sheetTitle: String = label,
) {
    var open by remember { mutableStateOf(false) }
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(Radius.sm)
    val selectedLabel = options.firstOrNull { it.value == value }?.label ?: value ?: ""
    Column(modifier) {
        FieldLabel(label)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.6f)
                .clip(shape)
                .background(palette.raised)
                .border(1.dp, palette.hairline, shape)
                .clickable(
                    enabled = enabled,
                    role = Role.DropdownList,
                ) { open = true }
                .heightIn(min = Dims.field)
                .padding(horizontal = Space.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                selectedLabel.ifBlank { placeholder },
                style = MaterialTheme.typography.bodyLarge,
                color = if (selectedLabel.isBlank()) palette.textTertiary else palette.textPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                Icons.Rounded.ArrowDropDown,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(20.dp),
            )
        }
        if (supportingText != null) {
            Text(
                supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textTertiary,
                modifier = Modifier.padding(start = 2.dp, top = 6.dp),
            )
        }
    }

    if (open) {
        GlassBottomSheet(onDismiss = { open = false }) {
            Text(
                sheetTitle,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                modifier = Modifier.padding(bottom = Space.xs),
            )
            options.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.sm))
                        .clickable(role = Role.Button) {
                            onSelect(option.value)
                            open = false
                        }
                        .heightIn(min = Dims.row)
                        .padding(horizontal = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                        )
                        if (option.subtitle != null) {
                            Text(
                                option.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textTertiary,
                            )
                        }
                    }
                    if (option.value == value) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(Space.xs))
        }
    }
}

@Composable
fun GlassSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    val palette = LocalPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .heightIn(min = if (description != null) Dims.rowTall else Dims.row)
            .padding(vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = Space.m)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
            if (description != null) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                checkedBorderColor = palette.accent,
                uncheckedThumbColor = palette.textTertiary,
                uncheckedTrackColor = Color.Transparent,
                uncheckedBorderColor = palette.hairlineStrong,
            ),
        )
    }
}

@Composable
fun StatusBadge(
    text: String,
    tone: Tone,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val color = when (tone) {
        Tone.GREEN -> palette.success
        Tone.RED -> palette.danger
        Tone.ACCENT -> palette.accent
        Tone.AMBER -> palette.warning
        Tone.NEUTRAL -> palette.textTertiary
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (tone == Tone.NEUTRAL) palette.textSecondary else color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SectionOverline(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = LocalPalette.current.textTertiary,
        modifier = modifier,
    )
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val palette = LocalPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextAction(actionLabel, onAction)
        }
    }
}

@Composable
fun StandardPageHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionIcon: ImageVector? = null,
    actionContentDescription: String? = null,
    onAction: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val palette = LocalPalette.current
    Column(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = Space.gutter)
            .padding(top = Space.xs),
    ) {
        Row(
            Modifier.fillMaxWidth().height(Dims.touchTarget),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.displayLarge,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (actionIcon != null && onAction != null) {
                GlassIconButton(
                    icon = actionIcon,
                    contentDescription = actionContentDescription.orEmpty(),
                    onClick = onAction,
                )
            }
            actions()
        }
        Spacer(Modifier.height(Space.xs))
    }
}


@Composable
fun GlassProgressBar(
    progress: Float?,
    modifier: Modifier = Modifier,
    height: Dp = 3.dp,
) {
    val palette = LocalPalette.current
    val reduceMotion = LocalReduceMotion.current
    val shape = RoundedCornerShape(height / 2)
    val animated by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(if (reduceMotion) 0 else 420),
        label = "progress",
    )
    val transition = rememberInfiniteTransition(label = "indeterminate")
    val pulse by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "pulse",
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(palette.hairline),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = if (progress == null) pulse else animated
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .background(palette.accent),
        )
    }
}

@Composable
private fun shimmerSweep(): Float {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "skeletonSweep",
    )
    return progress
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(Radius.xs),
) {
    val palette = LocalPalette.current
    val progress = shimmerSweep()
    val density = LocalDensity.current
    val widthPx = with(density) { 420.dp.toPx() }
    val heightPx = with(density) { 120.dp.toPx() }
    val start = progress * (widthPx * 2) - widthPx
    Box(
        modifier
            .clip(shape)
            .background(palette.raised.copy(alpha = 0.55f))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.elevated.copy(alpha = 0.85f),
                        Color.Transparent,
                    ),
                    start = Offset(start, 0f),
                    end = Offset(start + widthPx, heightPx * 0.35f),
                ),
            ),
    )
}

@Composable
fun SkeletonText(
    style: TextStyle,
    modifier: Modifier = Modifier,
    lines: Int = 1,
    widths: List<Float> = listOf(1f),
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(Radius.xs),
) {
    val density = LocalDensity.current
    val fontSize = style.fontSize
    val lineHeight = style.lineHeight
    val bar = if (fontSize != TextUnit.Unspecified) {
        with(density) { fontSize.toDp() }
    } else {
        Skeleton.title
    }
    val lineGap = if (fontSize != TextUnit.Unspecified && lineHeight != TextUnit.Unspecified) {
        with(density) { lineHeight.toDp() - fontSize.toDp() }.coerceAtLeast(0.dp)
    } else {
        Skeleton.gap
    }
    Column(modifier) {
        repeat(lines) { index ->
            if (index > 0) Spacer(Modifier.height(lineGap))
            val width = widths.getOrElse(index) { widths.last() }.coerceIn(0.01f, 1f)
            ShimmerBox(Modifier.fillMaxWidth(width).height(bar), shape)
        }
    }
}

@Composable
fun LoadingState(text: String, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = Space.l),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(
            color = palette.accent,
            strokeWidth = 2.dp,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = palette.textTertiary)
    }
}

@Composable
fun EmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Inbox,
    action: (@Composable () -> Unit)? = null,
) {
    val palette = LocalPalette.current
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = Space.xxl, horizontal = Space.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(Dims.touchTarget)
                .clip(CircleShape)
                .background(palette.raised),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.textTertiary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(Space.m))
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            description,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textTertiary,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(Space.m))
            action()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalPalette.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.textPrimary,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = Radius.lg, topEnd = Radius.lg),
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .padding(top = Space.s, bottom = Space.xs)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(palette.hairlineStrong),
                )
            }
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.l)
                .navigationBarsPadding()
                .padding(bottom = Space.xl),
        ) { content() }
    }
}

@Composable
fun GlassDialog(
    onDismiss: () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 340.dp)
                .clip(RoundedCornerShape(Radius.lg))
                .background(palette.elevated)
                .border(1.dp, palette.hairline, RoundedCornerShape(Radius.lg))
                .padding(Space.l),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            Spacer(Modifier.height(Space.s))
            content()
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancelLabel: String = stringResource(R.string.action_cancel),
    destructive: Boolean = false,
    busy: Boolean = false,
) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(Radius.lg)
    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .clip(shape)
                .background(palette.elevated)
                .border(1.dp, palette.hairline, shape),
        ) {
            Column(Modifier.padding(horizontal = Space.l, vertical = Space.l)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
            Hairline()
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(Dims.button)
                    .clickable(enabled = !busy, role = Role.Button, onClick = onDismiss),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        cancelLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.accent,
                    )
                }
            }
            Hairline()
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(Dims.button)
                    .clickable(enabled = !busy, role = Role.Button, onClick = onConfirm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent,
                        )
                    } else {
                        Text(
                            confirmLabel,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (destructive) palette.danger else palette.accent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val palette = LocalPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = Space.m, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
            )
            Spacer(Modifier.width(Space.s))
        }
        Column(Modifier.weight(1f)) {
            if (title != null) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        actions()
    }
}

@Composable
fun GroupSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .background(LocalPalette.current.surface),
        content = content,
    )
}

@Composable
fun SettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalPalette.current
    Column(modifier.fillMaxWidth()) {
        SectionOverline(title, Modifier.padding(start = 4.dp, bottom = Space.xs))
        if (description != null) {
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textTertiary,
                modifier = Modifier.padding(start = 4.dp, bottom = Space.xs),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.md))
                .background(palette.surface),
            content = content,
        )
    }
}

@Composable
fun InsetHairline(modifier: Modifier = Modifier, leading: Dp = Space.m) {
    Hairline(modifier.padding(start = leading))
}

@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    onClick: (() -> Unit)? = null,
    danger: Boolean = false,
    titleColor: Color? = null,
    value: String? = null,
    chevron: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = LocalPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (description != null) Dims.rowTall else Dims.row)
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier,
            )
            .padding(horizontal = Space.m, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(Space.s))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = titleColor ?: if (danger) palette.danger else palette.textPrimary,
            )
            if (description != null) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (value != null) {
            Spacer(Modifier.width(Space.s))
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing?.invoke()
        if (chevron) {
            Spacer(Modifier.width(Space.xxs))
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun LabelValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
) {
    val palette = LocalPalette.current
    Row(
        modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textTertiary,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = if (mono) {
                MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            } else {
                MaterialTheme.typography.bodySmall
            },
            color = palette.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.4f).padding(start = Space.m),
        )
    }
}

@Composable
fun QrCodeView(
    text: String,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, text) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                val matrix = MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, 640, 640)
                val width = matrix.width
                val height = matrix.height
                val pixels = IntArray(width * height)
                for (y in 0 until height) {
                    for (x in 0 until width) {
                        pixels[y * width + x] =
                            if (matrix.get(x, y)) android.graphics.Color.BLACK
                            else android.graphics.Color.WHITE
                    }
                }
                android.graphics.Bitmap
                    .createBitmap(pixels, width, height, android.graphics.Bitmap.Config.ARGB_8888)
                    .asImageBitmap()
            }.getOrNull()
        }
    }
    val onQr = Color.Black
    val image = bitmap
    if (image == null) {
        ShimmerBox(modifier.size(size), RoundedCornerShape(Radius.sm))
        return
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(Radius.sm))
            .background(onQr)
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Image(
            bitmap = image,
            contentDescription = stringResource(R.string.cd_qr_code),
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun CoverImage(
    url: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(Radius.sm),
) {
    val palette = LocalPalette.current
    if (url.isNullOrBlank()) {
        Box(
            modifier.clip(shape).background(palette.raised),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.BrokenImage,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(22.dp),
            )
        }
        return
    }
    AsyncImage(
        model = url,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(shape),
    )
}

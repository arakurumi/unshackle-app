package kurumi.unshackle.feature.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kurumi.unshackle.core.designsystem.Hairline
import kurumi.unshackle.core.designsystem.GlassSelectField
import kurumi.unshackle.core.designsystem.GlassSwitchRow
import kurumi.unshackle.core.designsystem.GlassTextField
import kurumi.unshackle.core.designsystem.PickerOption
import kurumi.unshackle.domain.model.FieldType
import kurumi.unshackle.domain.model.OptionField
import kurumi.unshackle.domain.model.OptionValues

@Composable
fun OptionFields(
    fields: List<OptionField>,
    values: OptionValues,
    onChange: (OptionValues) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        fields.forEach { field ->
            when (field.type) {
                FieldType.BOOL -> GlassSwitchRow(
                    title = field.label,
                    description = field.help,
                    checked = values.enabled(field.key),
                    onCheckedChange = { onChange(values.withFlag(field.key, it)) },
                )
                FieldType.CHOICE -> GlassSelectField(
                    label = field.label,
                    value = values.textValue(field.key).takeIf { it.isNotBlank() },
                    options = field.choices.map { PickerOption(it, it) },
                    onSelect = { onChange(values.withText(field.key, it)) },
                    placeholder = field.placeholder.orEmpty(),
                )
                else -> GlassTextField(
                    value = values.textValue(field.key),
                    onValueChange = { onChange(values.withText(field.key, it)) },
                    label = field.label,
                    placeholder = field.placeholder,
                    supportingText = field.help,
                    keyboardOptions = when (field.type) {
                        FieldType.INT -> KeyboardOptions(keyboardType = KeyboardType.Number)
                        FieldType.NUM -> KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        else -> KeyboardOptions.Default
                    },
                )
            }
        }
    }
}

@Composable
fun AdvancedOptionGroups(
    fields: List<OptionField>,
    values: OptionValues,
    onChange: (OptionValues) -> Unit,
    modifier: Modifier = Modifier,
) {
    val groups = fields.groupBy { it.group ?: "Options" }
    Column(modifier) {
        groups.entries.forEachIndexed { index, (group, groupFields) ->
            if (index > 0) Hairline(Modifier.padding(vertical = 2.dp))
            AdvancedGroup(group, groupFields, values, onChange)
        }
    }
}

@Composable
private fun AdvancedGroup(
    name: String,
    fields: List<OptionField>,
    values: OptionValues,
    onChange: (OptionValues) -> Unit,
) {
    var expanded by rememberSaveable(name) { mutableStateOf(false) }
    val activeCount = fields.count { field ->
        if (field.type == FieldType.BOOL) {
            values.enabled(field.key) != field.defaultBool
        } else {
            val raw = values.textValue(field.key).trim()
            raw.isNotEmpty() && raw != field.defaultValue
        }
    }
    val accent = kurumi.unshackle.core.designsystem.LocalPalette.current.accent
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(vertical = 12.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                name,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            if (activeCount > 0) {
                Text(
                    activeCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp).rotate(if (expanded) 180f else 0f),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(Modifier.padding(bottom = 10.dp)) {
                OptionFields(fields, values, onChange)
            }
        }
    }
}

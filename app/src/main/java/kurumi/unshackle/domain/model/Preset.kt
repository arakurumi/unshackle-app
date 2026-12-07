package kurumi.unshackle.domain.model

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private val SELECTOR_KEYS = setOf("wanted", "quality", "vcodec", "range", "a_lang", "s_lang")

private fun JsonObject.strings(key: String): List<String> {
    val element = this[key] as? JsonArray ?: return emptyList()
    return element.mapNotNull { it.jsonPrimitive.contentOrNull }.filter { it.isNotBlank() }
}

fun JsonObject.toDownloadSelection(): DownloadSelection = DownloadSelection(
    quality = strings("quality"),
    vcodec = strings("vcodec"),
    range = strings("range"),
    audioLanguages = strings("a_lang"),
    subtitleLanguages = strings("s_lang"),
)

fun JsonObject.toAdvancedValues(): OptionValues =
    ADVANCED_FIELDS.valuesFrom(this)

fun JsonObject.presetExtras(): JsonObject = JsonObject(
    filterKeys { key ->
        key !in SELECTOR_KEYS && key !in ADVANCED_KEYS && key != "service" &&
            key != "title_id" && key != "remote" && key != "client_name"
    },
)

private fun List<OptionField>.valuesFrom(preset: JsonObject): OptionValues {
    var values = OptionValues()
    forEach { field ->
        val element = preset[field.key] ?: return@forEach
        if (field.type == FieldType.BOOL) {
            values = values.withFlag(field.key, element.jsonPrimitive.booleanOrNull == true)
            return@forEach
        }
        val raw = element.jsonPrimitive.contentOrNull?.takeIf { it.isNotBlank() } ?: return@forEach
        values = values.withText(field.key, raw)
    }
    return values
}

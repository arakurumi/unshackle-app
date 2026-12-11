package kurumi.unshackle.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

enum class FieldType { BOOL, INT, NUM, TEXT, CSV, CHOICE }

data class OptionField(
    val key: String,
    val type: FieldType,
    val label: String,
    val help: String? = null,
    val placeholder: String? = null,
    val choices: List<String> = emptyList(),
    val defaultValue: String = "",
    val defaultBool: Boolean = false,
    val group: String? = null,
)

data class OptionValues(
    val text: Map<String, String> = emptyMap(),
    val flags: Set<String> = emptySet(),
) {
    fun textValue(key: String): String = text[key].orEmpty()
    fun enabled(key: String): Boolean = key in flags

    fun withText(key: String, value: String): OptionValues =
        copy(text = text + (key to value))

    fun withFlag(key: String, enabled: Boolean): OptionValues =
        copy(flags = if (enabled) flags + key else flags - key)
}

data class DownloadOptions(
    val serviceValues: OptionValues = OptionValues(),
    val advancedValues: OptionValues = OptionValues(),
)

fun blankValues(fields: List<OptionField>): OptionValues {
    var values = OptionValues()
    fields.forEach { field ->
        if (field.type == FieldType.BOOL) {
            if (field.defaultBool) values = values.withFlag(field.key, true)
        } else if (field.defaultValue.isNotBlank()) {
            values = values.withText(field.key, field.defaultValue)
        }
    }
    return values
}

fun OptionValues.mergedOver(defaults: OptionValues): OptionValues = OptionValues(
    text = defaults.text + text,
    flags = defaults.flags + flags,
)

@Serializable
data class CachedOptions(
    val text: Map<String, String> = emptyMap(),
    val flags: List<String> = emptyList(),
)

fun OptionValues.toCached(): CachedOptions = CachedOptions(text, flags.toList())

fun CachedOptions.toValues(): OptionValues = OptionValues(text, flags.toSet())

fun coerceOptions(
    fields: List<OptionField>,
    values: OptionValues,
): Map<String, JsonElement> {
    val output = linkedMapOf<String, JsonElement>()
    fields.forEach { field ->
        if (field.type == FieldType.BOOL) {
            val enabled = values.enabled(field.key)
            if (enabled != field.defaultBool) output[field.key] = JsonPrimitive(enabled)
            return@forEach
        }
        val raw = values.textValue(field.key).trim()
        if (raw.isEmpty() || raw == field.defaultValue) return@forEach
        when (field.type) {
            FieldType.INT -> raw.toIntOrNull()?.let { output[field.key] = JsonPrimitive(it) }
            FieldType.NUM -> raw.toDoubleOrNull()?.let { output[field.key] = JsonPrimitive(it) }
            FieldType.CSV -> {
                val items = raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                if (items.isNotEmpty()) {
                    output[field.key] = JsonArray(items.map { JsonPrimitive(it) })
                }
            }
            FieldType.TEXT -> {
                val lower = raw.lowercase()
                output[field.key] = if ((field.key == "slow" || field.key == "sample") &&
                    (lower == "true" || lower == "false")
                ) {
                    JsonPrimitive(lower == "true")
                } else {
                    JsonPrimitive(raw)
                }
            }
            FieldType.CHOICE -> output[field.key] = JsonPrimitive(raw)
            FieldType.BOOL -> Unit
        }
    }
    return output
}

private fun JsonElement?.displayText(): String = when (this) {
    null, is JsonNull -> ""
    is JsonArray -> mapNotNull { it.displayText().takeIf(String::isNotBlank) }.joinToString(", ")
    is JsonPrimitive -> if (this.isString) content else content
    else -> ""
}

private fun cliLabel(param: CliParam): String =
    param.opts.firstOrNull { it.startsWith("--") }?.removePrefix("--") ?: param.name

fun cliParamToField(param: CliParam): OptionField {
    val type = when {
        param.isFlag == true -> FieldType.BOOL
        param.multiple == true -> FieldType.CSV
        param.choices.isNotEmpty() -> FieldType.CHOICE
        param.type == "integer" -> FieldType.INT
        param.type == "float" -> FieldType.NUM
        else -> FieldType.TEXT
    }
    return OptionField(
        key = param.name,
        type = type,
        label = cliLabel(param),
        help = param.help,
        placeholder = if (param.multiple == true) "a, b, c…" else null,
        choices = param.choices,
        defaultValue = if (type == FieldType.BOOL) "" else param.default.displayText(),
        defaultBool = param.isFlag == true && param.default?.jsonPrimitive?.booleanOrNull == true,
    )
}

fun serviceFields(params: List<CliParam>?): List<OptionField> =
    (params ?: emptyList()).filter { it.kind == "option" }.map(::cliParamToField)

private fun boolField(key: String, label: String, help: String? = null, default: Boolean = false) =
    OptionField(key, FieldType.BOOL, label, help, defaultBool = default)

private fun intField(key: String, label: String, help: String? = null) =
    OptionField(key, FieldType.INT, label, help)

private fun numField(key: String, label: String, help: String? = null, placeholder: String? = null) =
    OptionField(key, FieldType.NUM, label, help, placeholder)

private fun textField(key: String, label: String, help: String? = null, placeholder: String? = null) =
    OptionField(key, FieldType.TEXT, label, help, placeholder)

private fun csvField(key: String, label: String, help: String? = null, placeholder: String? = null) =
    OptionField(key, FieldType.CSV, label, help, placeholder)

private data class FieldGroup(val name: String, val fields: List<OptionField>)

private val ADVANCED_GROUPS: List<FieldGroup> = listOf(
    FieldGroup(
        "Track scope",
        listOf(
            boolField("video_only", "Video only"),
            boolField("audio_only", "Audio only"),
            boolField("subs_only", "Subtitles only"),
            boolField("chapters_only", "Chapters only"),
            boolField("no_video", "No video"),
            boolField("no_audio", "No audio"),
            boolField("no_subs", "No subtitles"),
            boolField("no_chapters", "No chapters"),
        ),
    ),
    FieldGroup(
        "Quality selection",
        listOf(
            boolField("best_available", "Best available", "Continue with best available if the requested quality is unavailable"),
            boolField("worst", "Worst", "Lowest bitrate within the quality (needs quality)"),
            boolField("repack", "REPACK tag"),
            boolField("latest_episode", "Latest episode only"),
            intField("latest_episodes", "Latest N episodes", "Only the N newest episodes; overrides latest episode only"),
        ),
    ),
    FieldGroup(
        "Video",
        listOf(intField("vbitrate", "Video bitrate (kbps)")),
    ),
    FieldGroup(
        "Audio",
        listOf(
            csvField("acodec", "Audio codec", placeholder = "AAC, EC3, AC3…"),
            intField("abitrate", "Audio bitrate (kbps)"),
            numField("channels", "Channels", placeholder = "2.0, 5.1, 7.1"),
            boolField("no_atmos", "Exclude Atmos"),
            boolField("audio_description", "Audio description"),
            boolField("audio_description_only", "Audio description only", "Only audio-description tracks"),
            boolField("split_audio", "Split audio per codec"),
        ),
    ),
    FieldGroup(
        "Subtitles & languages",
        listOf(
            boolField("forced_subs", "Forced subtitles"),
            boolField("forced_subs_only", "Forced subtitles only", "Only forced subtitles"),
            boolField("exact_lang", "Exact language match", "A bare tag takes only the variant it means"),
            csvField("require_subs", "Require subtitle languages", placeholder = "en, es…"),
            textField("sub_format", "Subtitle format", placeholder = "SRT, VTT…"),
            csvField("lang", "Video + audio languages", placeholder = "orig, en…"),
            csvField("v_lang", "Video languages"),
            csvField("forced_s_lang", "Forced subtitle languages", "Implies forced subtitles; a - prefix excludes"),
            csvField("require_audio", "Require audio languages", "Fail the job if any are missing"),
            csvField("require_video", "Require video languages", "Fail the job if any are missing"),
        ),
    ),
    FieldGroup(
        "Output",
        listOf(
            textField("profile", "Profile"),
            textField("tag", "Group tag"),
            textField("output_dir", "Output directory", "Relative to the server's downloads directory"),
            boolField("no_folder", "No TV folder"),
            boolField("no_source", "No source tag"),
            boolField("no_mux", "No mux"),
            boolField("no_attachments", "No attachments", "Skip cover art and subtitle fonts"),
        ),
    ),
    FieldGroup(
        "Pipeline",
        listOf(
            intField("workers", "Workers per track"),
            intField("downloads", "Concurrent tracks"),
            boolField("adaptive_workers", "Adaptive workers", "Scale segment workers to CDN throughput"),
            intField("download_processes", "Download processes"),
            boolField("continue_downloads", "Resume downloads", "Keep finished segments and resume a failed download"),
            textField("slow", "Slow delay", placeholder = "true or 20-40"),
            boolField("skip_dl", "Keys only (skip download)"),
            boolField("export", "Export manifest JSON"),
            boolField("cdm_only", "CDM only for keys"),
            boolField("all_drm", "All DRM systems"),
            textField("sample", "Sample only", "Download a clip instead of the full title (seconds)", "true or 0-60"),
            boolField("include_sample", "Include sample"),
            textField("cdm", "CDM device", "Server CDM to license with"),
            boolField("enrich", "Enrich title/year"),
        ),
    ),
    FieldGroup(
        "Tagging IDs",
        listOf(
            intField("tmdb_id", "TMDB ID"),
            textField("imdb_id", "IMDB ID", placeholder = "tt1375666"),
            textField("anilist_id", "AniList ID", placeholder = "21 or mal:21"),
            boolField("daily", "Daily episodes", "Fill missing air dates from TVDB"),
        ),
    ),
    FieldGroup(
        "Proxy",
        listOf(
            textField("proxy", "Proxy", placeholder = "URI or country code"),
            boolField("no_proxy", "Disable proxy"),
            boolField("no_proxy_download", "Bypass proxy for segments"),
            textField("proxy_download", "Download proxy", "Segments only"),
        ),
    ),
    FieldGroup(
        "Cache",
        listOf(
            boolField("no_cache", "Bypass title cache"),
            boolField("reset_cache", "Reset title cache"),
        ),
    ),
)

val ADVANCED_FIELDS: List<OptionField> = ADVANCED_GROUPS.flatMap { group ->
    group.fields.map { it.copy(group = group.name) }
}

val ADVANCED_GROUPS_PUBLIC: List<Pair<String, List<OptionField>>> =
    ADVANCED_GROUPS.map { it.name to it.fields.map { field -> field.copy(group = it.name) } }

val ADVANCED_KEYS: Set<String> = ADVANCED_FIELDS.map { it.key }.toSet()

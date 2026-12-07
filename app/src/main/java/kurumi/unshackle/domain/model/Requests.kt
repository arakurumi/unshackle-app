package kurumi.unshackle.domain.model

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class TransportOptions(
    val profile: String? = null,
    val proxy: String? = null,
    val noProxy: Boolean = false,
    val remote: String? = null,
) {
    fun applyRelay(builder: JsonObjectBuilder) {
        if (!remote.isNullOrBlank()) {
            builder.put("remote", remote)
            builder.put("client_name", "unshackle-android")
        }
    }

    fun applyRouting(builder: JsonObjectBuilder) {
        if (!profile.isNullOrBlank()) builder.put("profile", profile)
        if (!proxy.isNullOrBlank()) builder.put("proxy", proxy)
        if (noProxy) builder.put("no_proxy", true)
    }
}

data class DownloadSelection(
    val wanted: List<String> = emptyList(),
    val quality: List<String> = emptyList(),
    val vcodec: List<String> = emptyList(),
    val range: List<String> = emptyList(),
    val audioLanguages: List<String> = emptyList(),
    val subtitleLanguages: List<String> = emptyList(),
) {
    val isEmpty: Boolean
        get() = wanted.isEmpty() && quality.isEmpty() && vcodec.isEmpty() && range.isEmpty() &&
            audioLanguages.isEmpty() && subtitleLanguages.isEmpty()
}

private fun JsonObjectBuilder.putStringArray(key: String, values: List<String>) {
    if (values.isNotEmpty()) put(key, JsonArray(values.map { JsonPrimitive(it) }))
}

fun buildSearchRequest(
    service: String,
    query: String,
    transport: TransportOptions,
): JsonObject = buildJsonObject {
    transport.applyRelay(this)
    put("service", service)
    put("query", query.trim())
    transport.applyRouting(this)
}

fun buildListTitlesRequest(
    service: String,
    titleId: String,
    transport: TransportOptions,
    serviceExtras: Map<String, kotlinx.serialization.json.JsonElement> = emptyMap(),
): JsonObject = buildJsonObject {
    transport.applyRelay(this)
    serviceExtras.forEach { (key, value) -> put(key, value) }
    transport.applyRouting(this)
    put("service", service)
    put("title_id", titleId)
}

fun buildListTracksRequest(
    service: String,
    titleId: String,
    wanted: String?,
    transport: TransportOptions,
    serviceExtras: Map<String, kotlinx.serialization.json.JsonElement> = emptyMap(),
): JsonObject = buildJsonObject {
    transport.applyRelay(this)
    serviceExtras.forEach { (key, value) -> put(key, value) }
    transport.applyRouting(this)
    put("service", service)
    put("title_id", titleId)
    if (!wanted.isNullOrBlank()) put("wanted", wanted)
}

fun buildDownloadRequest(
    service: String,
    titleId: String,
    selection: DownloadSelection,
    advancedFields: List<OptionField> = ADVANCED_FIELDS,
    advancedValues: OptionValues = OptionValues(),
    serviceOptionFields: List<OptionField> = emptyList(),
    serviceOptionValues: OptionValues = OptionValues(),
    transport: TransportOptions = TransportOptions(),
): JsonObject = buildJsonObject {
    transport.applyRelay(this)
    put("service", service)
    put("title_id", titleId)
    putStringArray("wanted", selection.wanted)
    if (selection.quality.isNotEmpty()) {
        put("quality", JsonArray(selection.quality.mapNotNull { it.toIntOrNull()?.let(::JsonPrimitive) }))
    }
    putStringArray("vcodec", selection.vcodec)
    putStringArray("range", selection.range)
    putStringArray("a_lang", selection.audioLanguages)
    putStringArray("s_lang", selection.subtitleLanguages)
    coerceOptions(advancedFields, advancedValues).forEach { (key, value) -> put(key, value) }
    coerceOptions(serviceOptionFields, serviceOptionValues).forEach { (key, value) -> put(key, value) }
}

fun buildTrackingPreset(
    selection: DownloadSelection,
    advancedFields: List<OptionField> = ADVANCED_FIELDS,
    advancedValues: OptionValues = OptionValues(),
    serviceOptionFields: List<OptionField> = emptyList(),
    serviceOptionValues: OptionValues = OptionValues(),
    extra: JsonObject = JsonObject(emptyMap()),
): JsonObject = JsonObject(
    buildJsonObject {
        extra.forEach { (key, value) -> put(key, value) }
        if (selection.quality.isNotEmpty()) {
            put(
                "quality",
                JsonArray(
                    selection.quality.mapNotNull { value ->
                        value.toIntOrNull()?.let { JsonPrimitive(it) }
                    },
                ),
            )
        }
        putStringArray("vcodec", selection.vcodec)
        putStringArray("range", selection.range)
        putStringArray("a_lang", selection.audioLanguages)
        putStringArray("s_lang", selection.subtitleLanguages)
        coerceOptions(advancedFields, advancedValues).forEach { (key, value) -> put(key, value) }
        coerceOptions(serviceOptionFields, serviceOptionValues).forEach { (key, value) -> put(key, value) }
    }.withoutEpisodePicks(),
)

private val EPISODE_PICK_KEYS = setOf("latest_episode", "latest_episodes")

fun JsonObject.withoutEpisodePicks(): JsonObject = JsonObject(
    filterKeys { it !in EPISODE_PICK_KEYS },
)

fun buildDownloadRequestFromPreset(
    preset: JsonObject,
    service: String,
    titleId: String,
    wanted: List<String>,
    remote: String? = null,
): JsonObject = buildJsonObject {
    preset.forEach { (key, value) ->
        if (key !in TRACK_TRANSPORT_KEYS && key != "wanted") put(key, value)
    }
    if (!remote.isNullOrBlank()) {
        put("remote", remote)
        put("client_name", "unshackle-android")
    }
    put("service", service)
    put("title_id", titleId)
    if (wanted.isNotEmpty()) put("wanted", JsonArray(wanted.map { JsonPrimitive(it) }))
}

private val TRACK_TRANSPORT_KEYS = setOf("service", "title_id", "remote", "client_name")

private val INERT_LIST_KEYS = setOf("tvdb_id", "tvdb_order", "tmdb_id", "anilist_id", "enrich")
private val TRACK_LEVEL_LIST_KEYS = setOf("wanted", "quality", "vcodec", "range", "a_lang", "s_lang")
private val LIST_AFFECTING_ADVANCED_KEYS = setOf("profile", "proxy", "no_proxy", "cdm_type")

fun buildListRequestFromPreset(
    preset: JsonObject,
    service: String,
    titleId: String,
    remote: String? = null,
): JsonObject = buildJsonObject {
    preset.forEach { (key, value) ->
        if (key in INERT_LIST_KEYS || key in TRACK_LEVEL_LIST_KEYS) return@forEach
        if (key in ADVANCED_KEYS && key !in LIST_AFFECTING_ADVANCED_KEYS) return@forEach
        if (key == "service" || key == "title_id" || key == "remote" || key == "client_name") return@forEach
        put(key, value)
    }
    if (!remote.isNullOrBlank()) {
        put("remote", remote)
        put("client_name", "unshackle-android")
    }
    put("service", service)
    put("title_id", titleId)
}

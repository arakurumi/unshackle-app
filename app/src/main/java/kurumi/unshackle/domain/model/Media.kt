package kurumi.unshackle.domain.model

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.math.roundToInt

private fun pad2(value: Int): String = value.toString().padStart(2, '0')

fun wantedCode(title: Title): String? {
    val season = title.season ?: return null
    val number = title.number ?: return null
    val part = title.part?.let { ".$it" }.orEmpty()
    return "S${pad2(season)}E${pad2(number)}$part"
}

fun isEpisodic(titles: List<Title>): Boolean =
    titles.any { it.season != null && it.number != null }

fun hasParts(titles: List<Title>): Boolean = titles.any { it.part != null }

fun canSelectTitle(title: Title): Boolean = title.availability?.access != "denied"

fun uniqueEpisodeTitles(titles: List<Title>): List<Title> {
    val episodes = linkedMapOf<String, Title>()
    titles.forEach { title ->
        val code = wantedCode(title) ?: return@forEach
        val existing = episodes[code]
        if (existing == null || !canSelectTitle(title)) episodes[code] = title
    }
    return episodes.values.toList()
}

fun selectableEpisodeCodes(titles: List<Title>): List<String> =
    uniqueEpisodeTitles(titles).filter(::canSelectTitle).mapNotNull(::wantedCode)

fun accessibleSelection(selected: Collection<String>, titles: List<Title>): List<String> {
    val allowed = selectableEpisodeCodes(titles).toSet()
    return selected.distinct().filter { it in allowed }
}

fun reconcileSelection(selected: Collection<String>, titles: List<Title>): Set<String> {
    val kept = accessibleSelection(selected, titles)
    return if (kept.isNotEmpty()) kept.toSet() else selected.toSet()
}

private val RANGE_RANK = mapOf("DV" to 0, "HDR10P" to 1, "HDR10" to 2, "HLG" to 3, "SDR" to 4)

data class TrackSummary(
    val heights: List<Int>,
    val ranges: List<String>,
    val videoCodecs: List<String>,
    val audioLanguages: List<String>,
    val audioCodecs: List<String>,
    val atmos: Boolean,
    val subtitleLanguages: List<String>,
    val originalAudioLanguages: List<String>,
    val videoCount: Int,
    val audioCount: Int,
    val subtitleCount: Int,
)

fun summarize(tracks: Tracks, more: List<Tracks> = emptyList()): TrackSummary {
    val all = listOf(tracks) + more
    val video = all.flatMap { it.video }
    val audio = all.flatMap { it.audio }
    val subtitles = all.flatMap { it.subtitles }
    return TrackSummary(
        heights = video.map { it.height }.distinct().sortedDescending(),
        ranges = video.map { it.range }.distinct()
            .sortedBy { RANGE_RANK[it] ?: 9 },
        videoCodecs = video.map { it.codecDisplay.ifBlank { it.codec } }.distinct(),
        audioLanguages = audio.mapNotNull { it.language }.filter { it.isNotBlank() }.distinct().sorted(),
        audioCodecs = audio.map { it.codecDisplay.ifBlank { it.codec } }.distinct(),
        atmos = audio.any { it.atmos },
        subtitleLanguages = subtitles.mapNotNull { it.language }.filter { it.isNotBlank() }.distinct().sorted(),
        originalAudioLanguages = audio.filter { it.isOriginal }
            .mapNotNull { it.language }.filter { it.isNotBlank() }.distinct(),
        videoCount = video.size,
        audioCount = audio.size,
        subtitleCount = subtitles.size,
    )
}

data class EpisodeProgress(
    val wanted: List<String>,
    val done: Set<String>,
    val current: String?,
)

private val PART_CODE = Regex("^(.+)\\.(\\d+)$")

private fun outputMatcher(code: String): (String) -> Boolean {
    val upper = code.uppercase()
    val match = PART_CODE.matchEntire(upper) ?: return { file -> file.contains(upper) }
    val base = match.groupValues[1]
    val part = match.groupValues[2]
    val regex = Regex(
        Regex.escape(base) + "[^0-9A-Z]*PART[^0-9A-Z]*" + Regex.escape(part) + "(?![0-9])",
    )
    return { file -> regex.containsMatchIn(file) }
}

fun episodeProgress(wanted: List<String>, outputFiles: List<String>): EpisodeProgress? {
    if (wanted.isEmpty()) return null
    val files = outputFiles.map { it.uppercase() }
    val done = wanted.filter { code -> files.any(outputMatcher(code)) }.toSet()
    return EpisodeProgress(
        wanted = wanted,
        done = done,
        current = wanted.firstOrNull { it !in done },
    )
}

enum class Tone { NEUTRAL, ACCENT, GREEN, AMBER, RED }

enum class JobKind { DOWNLOAD, SAMPLE, KEYS }

enum class JobStatusFilter(val value: String) {
    QUEUED("queued"),
    DOWNLOADING("downloading"),
    COMPLETED("completed"),
    FAILED("failed"),
    CANCELLED("cancelled"),
}

val ACTIVE_STATUSES = setOf("queued", "pending", "running", "downloading", "processing", "muxing")
val RETRYABLE_STATUSES = setOf("failed", "error", "cancelled", "canceled")
val TERMINAL_STATUSES = setOf("completed", "failed", "cancelled", "error")

fun isActiveStatus(status: String?): Boolean = status?.lowercase() in ACTIVE_STATUSES
fun isFinishedStatus(status: String?): Boolean = !isActiveStatus(status)
fun isRetryableStatus(status: String?): Boolean = status?.lowercase() in RETRYABLE_STATUSES
fun isQueuedStatus(status: String?): Boolean = status?.lowercase() == "queued"

fun statusTone(status: String?): Tone {
    val value = status?.lowercase()
    return when {
        value == "completed" || value == "done" || value == "success" -> Tone.GREEN
        value == "failed" || value == "error" -> Tone.RED
        value == "cancelled" || value == "canceled" -> Tone.NEUTRAL
        value in ACTIVE_STATUSES -> Tone.ACCENT
        else -> Tone.AMBER
    }
}

private fun JsonObject?.param(key: String): String? =
    (this?.get(key) as? JsonPrimitive)?.contentOrNull

fun parametersKind(parameters: JsonObject?): JobKind = when {
    parameters.param("skip_dl").equals("true", ignoreCase = true) -> JobKind.KEYS
    parameters.param("sample")?.equals("false", ignoreCase = true) == false -> JobKind.SAMPLE
    else -> JobKind.DOWNLOAD
}

fun jobKind(job: Job): JobKind = parametersKind(job.parameters)

data class JobProgress(val muxing: Boolean, val determinate: Boolean, val percent: Double)

data class JobView(
    val label: String,
    val tone: Tone,
    val active: Boolean,
    val finished: Boolean,
    val retryable: Boolean,
    val queued: Boolean,
    val keysOnly: Boolean,
    val done: Boolean,
    val message: String?,
    val error: String?,
    val episodes: EpisodeProgress?,
    val current: String?,
    val progress: JobProgress?,
)

fun jobView(job: Job): JobView {
    val active = isActiveStatus(job.status)
    val keysOnly = jobKind(job) == JobKind.KEYS
    val tone = statusTone(job.status)
    val episodes = episodeProgress(job.parameters?.get("wanted")?.let { element ->
        when {
            element is kotlinx.serialization.json.JsonArray ->
                element.mapNotNull { (it as? JsonPrimitive)?.content }
            element is JsonPrimitive && element.isString -> listOf(element.content)
            else -> emptyList()
        }
    } ?: emptyList(), job.outputFiles)
    val muxing = job.phase?.lowercase() == "muxing"
    return JobView(
        label = job.title ?: job.titleId ?: job.jobId,
        tone = tone,
        active = active,
        finished = !active,
        retryable = isRetryableStatus(job.status),
        queued = isQueuedStatus(job.status),
        keysOnly = keysOnly,
        done = tone == Tone.GREEN,
        message = job.phase ?: job.message,
        error = job.error ?: job.errorMessage,
        episodes = episodes,
        current = if (active) job.currentTitle ?: episodes?.current else null,
        progress = if (!active) null else JobProgress(
            muxing = muxing,
            determinate = !muxing && job.progress != null,
            percent = ((job.progress ?: 0.0).coerceIn(0.0, 100.0) * 10.0).roundToInt() / 10.0,
        ),
    )
}

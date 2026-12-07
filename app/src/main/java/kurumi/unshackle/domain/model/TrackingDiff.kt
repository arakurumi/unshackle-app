package kurumi.unshackle.domain.model

data class EpisodeDiff(
    val added: List<String>,
    val returning: List<String>,
    val gone: List<String>,
)

fun diffEpisodeCodes(current: Set<String>, existing: Map<String, Boolean>): EpisodeDiff {
    val added = current.filterNot { it in existing }.sorted()
    val returning = existing.filter { (code, gone) -> gone && code in current }
        .keys.sorted()
    val gone = existing.filter { (code, gone) -> !gone && code !in current }
        .keys.sorted()
    return EpisodeDiff(added = added, returning = returning, gone = gone)
}

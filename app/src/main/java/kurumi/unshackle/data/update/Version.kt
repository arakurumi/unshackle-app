package kurumi.unshackle.data.update

data class Version(val major: Int, val minor: Int, val patch: Int) : Comparable<Version> {
    override fun compareTo(other: Version): Int =
        compareValuesBy(this, other, Version::major, Version::minor, Version::patch)

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        fun parse(raw: String): Version? {
            val cleaned = raw.trim().removePrefix("v").substringBefore('-').substringBefore('+')
            val parts = cleaned.split('.')
            if (parts.size < 2) return null
            val numbers = parts.take(3).map { it.toIntOrNull() ?: return null }
            return Version(numbers[0], numbers[1], numbers.getOrElse(2) { 0 })
        }

        fun isNewer(latest: String, current: String): Boolean {
            val newer = parse(latest) ?: return false
            val installed = parse(current) ?: return false
            return newer > installed
        }
    }
}

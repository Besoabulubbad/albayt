package app.albayt.buildlogic.release

/**
 * A version of the app as people read it, `major.minor.patch` (ADR 0041). Its number, the one Android compares, is
 * `major × 1 000 000 + minor × 1 000 + patch`: it grows whenever the version does, and a later version is never a
 * smaller number.
 */
data class ReleaseVersion(val major: Int, val minor: Int, val patch: Int) {

    val name: String get() = "$major.$minor.$patch"

    val code: Int get() = major * MAJOR + minor * MINOR + patch

    companion object {
        /** What a build is when no version is given: a developer's build, older than every release. */
        val Development = ReleaseVersion(0, 0, 1)

        /**
         * Reads `1.2.3`. Anything else fails the build with what is wrong: a release must never go out under a
         * version the app cannot compare.
         */
        fun parse(text: String): ReleaseVersion {
            val match = requireNotNull(SHAPE.matchEntire(text.trim())) {
                "'$text' is not a version: write it as major.minor.patch, for example 0.1.0"
            }
            val (major, minor, patch) = match.destructured.toList().map(String::toInt)
            require(minor < MINOR && patch < MINOR) { "'$text': minor and patch stay under $MINOR" }
            require(major < MAX_MAJOR) { "'$text': major stays under $MAX_MAJOR" }
            return ReleaseVersion(major, minor, patch).also {
                require(it.code > 0) { "'$text' is not a version a build can carry: the first is 0.0.1" }
            }
        }

        private val SHAPE = Regex("""(\d{1,4})\.(\d{1,3})\.(\d{1,3})""")
        private const val MAJOR = 1_000_000
        private const val MINOR = 1_000

        /** Android's own limit on the number is 2 100 000 000. */
        private const val MAX_MAJOR = 2_100
    }
}

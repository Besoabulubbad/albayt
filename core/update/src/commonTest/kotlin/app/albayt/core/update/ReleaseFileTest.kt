package app.albayt.core.update

import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReleaseFileTest {

    private val release = AppRelease(
        version = AppVersion(1001, "0.1.1"),
        url = "https://example.org/albayt-0.1.1.apk",
        size = 8_412_345,
        sha256 = "a".repeat(64),
        notes = "صفحة القمر",
        lowestAllowed = 1000,
        minSdk = 26,
    )

    @Test
    fun a_written_file_reads_back_as_the_same_release() {
        assertEquals(release, ReleaseFile.parse(ReleaseFile.write(release)))
    }

    @Test
    fun the_lowest_android_may_be_left_out_and_a_field_not_known_is_passed_over() {
        val text = ReleaseFile.write(release)
        assertEquals(release.copy(minSdk = 0), ReleaseFile.parse(text.replace(",\"minSdk\":26", "")))
        assertEquals(release, ReleaseFile.parse(text.replace("{", "{\"later\":{\"a\":[1,2]},")))
    }

    @Test
    fun the_line_in_english_is_kept_and_the_arabic_is_read_where_there_is_none() {
        assertEquals("صفحة القمر", release.notes(english = true), "a version that came with no English")
        val both = release.copy(notesInEnglish = "The moon's page")
        assertEquals(both, ReleaseFile.parse(ReleaseFile.write(both)))
        assertEquals("The moon's page", both.notes(english = true))
        assertEquals("صفحة القمر", both.notes(english = false))
    }

    @Test
    fun the_checksum_is_read_in_lower_case() {
        val upper = ReleaseFile.write(release).replace("a".repeat(64), "A".repeat(64))
        assertEquals(release, ReleaseFile.parse(upper))
    }

    @Test
    fun a_file_that_is_not_whole_or_not_well_formed_is_no_file() {
        val text = ReleaseFile.write(release)
        val broken = listOf(
            "" to "empty",
            "not json" to "not json",
            "[]" to "not an object",
            text.replace("\"size\":8412345,", "") to "a field is missing",
            text.replace("https://", "http://") to "the app file is not fetched over HTTPS",
            text.replace("a".repeat(64), "a".repeat(63)) to "the checksum is short",
            text.replace("a".repeat(64), "g".repeat(64)) to "the checksum is not hex",
            text.replace("\"size\":8412345", "\"size\":0") to "the size is nothing",
            text.replace("\"size\":8412345", "\"size\":\"8412345\"") to "the size is text",
            text.replace("\"versionCode\":1001", "\"versionCode\":0") to "the version is nothing",
            text.replace("\"lowestAllowed\":1000", "\"lowestAllowed\":1002") to "the lowest allowed is above it",
            text.replace("\"versionName\":\"0.1.1\"", "\"versionName\":\"\"") to "the name is empty",
            text.replace("\"minSdk\":26", "\"minSdk\":-1") to "the lowest Android is below nothing",
            text.replace("\"minSdk\":26", "\"minSdk\":\"26\"") to "the lowest Android is text",
        )
        broken.forEach { (file, why) -> assertNull(ReleaseFile.parse(file), why) }
    }
}

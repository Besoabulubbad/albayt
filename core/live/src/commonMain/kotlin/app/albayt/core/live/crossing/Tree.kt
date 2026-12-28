package app.albayt.core.live.crossing

import app.albayt.core.live.Ayah
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Portion
import kotlin.math.floor

/**
 * How a live crosses between a phone and the service, in one writing of both sides (docs/specs/realtime.md, "A live,
 * on Firebase"): a map with text for its keys, holding text, numbers, yes and no, lists, other such maps, and
 * nothing. It is no format and names no library: each side hands it to its own JSON (`:firebase:rules` to
 * JavaScript's, `:core:accounts` to the app's), so what one side writes is what the other reads, by the same code.
 *
 * A person, a phone, a message and a subject cross by their ids, a moment as milliseconds, a phase and every other
 * word of the rules by its name there. Reading takes nothing for granted: what is not what it must be is null, and
 * nothing is guessed from the rest.
 */
typealias Tree = Map<String, Any?>

/** A field that is not what it must be. It stays in here: a reading that met one gives null. */
internal class NotThat(field: String) : IllegalArgumentException("not what it must be: $field")

/** [read], or null when a field of what is read is not what it must be. */
internal fun <T : Any> readOrNull(read: () -> T): T? = try {
    read()
} catch (@Suppress("SwallowedException") e: NotThat) {
    null
}

internal fun Tree.text(field: String): String = this[field] as? String ?: throw NotThat(field)

internal fun Tree.long(field: String): Long = longOf(this[field], field)

private fun longOf(value: Any?, field: String): Long {
    val number = (value as? Number)?.toDouble() ?: throw NotThat(field)
    if (number != floor(number)) throw NotThat(field)
    return number.toLong()
}

internal fun Tree.whole(field: String): Int = long(field).also {
    if (it !in Int.MIN_VALUE..Int.MAX_VALUE) throw NotThat(field)
}.toInt()

internal fun Tree.yes(field: String): Boolean = this[field] as? Boolean ?: throw NotThat(field)

/** A field that may hold nothing: null then, and what [read] makes of it otherwise. */
internal fun <T : Any> Tree.maybe(field: String, read: Tree.(String) -> T): T? =
    if (this[field] == null) null else read(field)

internal fun Tree.tree(field: String): Tree = treeOf(this[field], field)

internal fun Tree.trees(field: String): List<Tree> =
    (this[field] as? List<*> ?: throw NotThat(field)).map { treeOf(it, field) }

internal fun Tree.texts(field: String): List<String> =
    (this[field] as? List<*> ?: throw NotThat(field)).map { it as? String ?: throw NotThat(field) }

@Suppress("UNCHECKED_CAST") // its keys are looked at first
private fun treeOf(value: Any?, field: String): Tree {
    val map = value as? Map<*, *> ?: throw NotThat(field)
    if (map.keys.any { it !is String }) throw NotThat(field)
    return map as Tree
}

/** One of a closed list of words, by its name in the rules. */
internal inline fun <reified T : Enum<T>> Tree.oneOf(field: String): T {
    val word = text(field)
    return enumValues<T>().firstOrNull { it.name == word } ?: throw NotThat(field)
}

internal fun Tree.moment(field: String): Moment = Moment(long(field))

internal fun Tree.moments(field: String): List<Moment> =
    (this[field] as? List<*> ?: throw NotThat(field)).map { Moment(longOf(it, field)) }

internal fun Tree.person(field: String): PersonId = PersonId(id(field))

/** An id: some letters, never a page of them, and never a path of the database. */
internal fun Tree.id(field: String): String =
    text(field).takeIf { it.isNotEmpty() && it.length <= LONGEST_ID && '/' !in it } ?: throw NotThat(field)

/**
 * An ayah's address. Whether it exists is the Quran's data to say, which the rules do not hold; what is refused here
 * is an address no Mushaf could have.
 */
internal fun Tree.ayah(field: String): Ayah = tree(field).let { said ->
    Ayah(said.whole("surah"), said.whole("ayah")).takeIf { it.couldBe() } ?: throw NotThat(field)
}

/** An ayah's address as it arrived by itself, or null when it is none. */
fun ayahFrom(said: Tree): Ayah? = readOrNull { mapOf("ayah" to said).ayah("ayah") }

internal fun Ayah.couldBe(): Boolean = surah in 1..Portion.SURAHS && ayah in 1..LONGEST_SURAH

fun Ayah.asTree(): Tree = mapOf("surah" to surah, "ayah" to ayah)

private const val LONGEST_ID = 128

/** البقرة has more ayat than any other surah. */
private const val LONGEST_SURAH = 286

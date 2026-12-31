package app.albayt.app.shared

import kotlin.concurrent.Volatile

/**
 * Whether the update is looked for in the earlier place too, whatever the person's setting was: the setting lies in
 * the file this version cannot read ([NewerFilePage]). It is asked only when the place everyone asks has nothing
 * newer, so a person who never chose early versions is given one only where nothing else opens their file.
 */
internal class EarlierToo {
    @Volatile
    var asked: Boolean = false
}

package app.albayt.core.live.crossing

import app.albayt.core.live.Mention

/** A name in a message's words: whose it is, where it begins and how long it is, in the words' own places. */
internal fun Mention.asTree(): Tree = mapOf("person" to person.value, "start" to start, "length" to length)

/** The people a message names, or nobody where nothing is said of it (an app or a service from before mentions). */
internal fun Tree.mentions(): List<Mention> =
    maybe("mentions") { trees(it).map { said -> said.mention() } }.orEmpty()

private fun Tree.mention() = Mention(person("person"), whole("start"), whole("length"))

package app.albayt.tooling.konsist

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A write outlives its page (docs/specs/errors.md, "A write outlives its page"): a screen's ViewModel changes what
 * the person keeps only inside `ScreenViewModel.write { }`, never inside `launch { }`, which ends with the page and
 * would take a write that had not begun with it.
 *
 * What "changes what the person keeps" means is read from the code, not from a list:
 *
 * 1. **The statements that change the person's database** are the labelled statements of `core:database`'s `.sq`
 *    files that begin with INSERT, UPDATE, DELETE or REPLACE.
 * 2. **A function writes** when it is `suspend` and calls one of them, or calls a function that writes on something
 *    it was given (a constructor's parameter, by its type) or on itself. A function that keeps its own promise, by
 *    doing its work under `NonCancellable`, is not counted: once begun it is done, whoever stops waiting (a note's
 *    keeping). Nor is one that is not `suspend`: its work is done at the call or in a scope of its own.
 * 3. **In a ViewModel,** a function that is not `suspend` may reach a function that writes only inside `write { }`.
 *    A `suspend` helper of the ViewModel may: it is held to the same rule where it is called from.
 */
class KeptWritesTest {

    private val product = Konsist.scopeFromProject()
        .slice { file -> PRODUCT_ROOTS.any { file.projectPath.startsWith(it) } }
        .slice { file -> TEST_SOURCE_SETS.none { set -> "/src/$set/" in file.path } }

    private val classes: List<KoClassDeclaration> = product.classes()

    @Test
    fun `a view model changes what the person keeps only inside write`() {
        val writes = functionsThatWrite()
        // The rule has something to hold: the marks, the collections, the settings and the place read are in it.
        assertTrue(
            setOf("AyahActions.toggleSaved", "Shelf.rename", "AppSettings.setAppearance", "ReadMushaf.read")
                .all { it in writes },
            "the writes were not found, so the rule would hold nothing: ${writes.sorted()}",
        )
        val outside = classes.filter { klass -> klass.parents().any { it.name.startsWith("ScreenViewModel") } }
            .flatMap { model -> writesOutsideWrite(model, writes) }
        assertEquals(
            emptyList(),
            outside,
            "A ViewModel starts work that changes what the person keeps with write { }, not launch { }: a write " +
                "asked for outlives its page (docs/specs/errors.md, \"A write outlives its page\").",
        )
    }

    /** Every `Type.function` of the product that changes the person's database, by itself or through what it calls. */
    private fun functionsThatWrite(): Set<String> {
        val statements = changingStatements()
        check(statements.isNotEmpty()) { "no statement that changes the person's database was found" }
        val writes = mutableSetOf<String>()
        // Until nothing more is found: a function that writes makes writers of the functions that call it.
        while (classes.count { klass -> writes.addAll(writersOf(klass, statements, writes)) } > 0) Unit
        return writes
    }

    /**
     * The functions of [klass] that write, given the [writes] known so far, each under every type it is called on:
     * the class, and what the class is held as. Only a function that waits can be left waiting: one that is not
     * `suspend` does its work at the call, or hands it to a scope of its own, and neither ends with a page.
     */
    private fun writersOf(klass: KoClassDeclaration, statements: Set<String>, writes: Set<String>): List<String> {
        val given = givenTo(klass)
        val inData = "/core/data/src/" in klass.path
        val own = klass.functions().map { it.name }.filter { "${klass.name}.$it" in writes }
        val types = listOf(klass.name) + klass.parents().map { it.name }
        return klass.functions()
            .filter { it.hasSuspendModifier && "NonCancellable" !in it.text }
            .filter { function ->
                val body = function.text
                (inData && statements.any { calls(body, it) }) ||
                    reaches(body, given, writes) ||
                    own.any { it != function.name && calls(body, it) }
            }
            .flatMap { function -> types.map { "$it.${function.name}" } }
    }

    /** Whether [body] calls one of [writes] on something its class was [given]. */
    private fun reaches(body: String, given: Map<String, String>, writes: Set<String>): Boolean =
        given.any { (held, type) -> writes.any { it.startsWith("$type.") && callsOn(body, held, it) } }

    /** What [model] reaches of [writes] outside `write { }`, from a function that is not `suspend`. */
    private fun writesOutsideWrite(model: KoClassDeclaration, writes: Set<String>): List<String> {
        val given = givenTo(model)
        val bodies = model.functions().associate { it.name to withoutWriteBlocks(it.text) }
        val reaching = bodies.filterValues { reaches(it, given, writes) }.keys.toMutableSet()
        var grew = true
        while (grew) {
            grew = bodies.any { (name, body) ->
                name !in reaching && reaching.any { it != name && calls(body, it) } && reaching.add(name)
            }
        }
        val notSuspend = model.functions().filterNot { it.hasSuspendModifier }.map { it.name }.toSet()
        // What is written outside every function is the class's own start: its `init`.
        val start = model.functions().fold(model.text) { text, function -> text.replace(function.text, "") }
            .let(::withoutWriteBlocks)
        val atStart = reaches(start, given, writes) || reaching.any { calls(start, it) }
        return reaching.filter { it in notSuspend }.map { "${model.name}.$it" } +
            listOfNotNull("${model.name}'s init".takeIf { atStart })
    }

    /** What a class was given, by the name it holds it under: its constructor's parameters and its typed properties. */
    private fun givenTo(klass: KoClassDeclaration): Map<String, String> {
        val parameters = klass.primaryConstructor?.parameters.orEmpty().associate { it.name to it.type.name }
        val properties = klass.properties().mapNotNull { held -> held.type?.name?.let { held.name to it } }
        return (parameters + properties).mapValues { (_, type) -> type.substringBefore('<').removeSuffix("?") }
    }

    /** The labels of the `.sq` statements that change the person's database. */
    private fun changingStatements(): Set<String> {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }
        val label = Regex("""^(\w+):\s*$""")
        return File(root, "core/database/src").walkTopDown().filter { it.extension == "sq" }.flatMap { file ->
            val lines = file.readLines()
            lines.mapIndexedNotNull { at, line ->
                val name = label.find(line)?.groupValues?.get(1) ?: return@mapIndexedNotNull null
                val statement = lines.drop(at + 1).firstOrNull { it.isNotBlank() && !it.trimStart().startsWith("--") }
                name.takeIf {
                    CHANGING.any { verb ->
                        statement.orEmpty().trimStart().startsWith(
                            verb,
                            ignoreCase = true,
                        )
                    }
                }
            }
        }.toSet()
    }

    private fun calls(body: String, function: String): Boolean =
        Regex("""(?<![\w.])$function\s*\(|\.\s*$function\s*\(""").containsMatchIn(body.substringAfter(')'))

    private fun callsOn(body: String, held: String, write: String): Boolean =
        Regex("""\b$held\s*\??\.\s*${write.substringAfter('.')}\s*\(""").containsMatchIn(body)

    /**
     * [text] with every `write { … }` taken out of it, whole. Of `write(onFailed = { … }) { … }` the last block is
     * the work and goes; what is done when it failed stays, and is held to the rule.
     */
    private fun withoutWriteBlocks(text: String): String {
        val opens = WRITE.find(text) ?: return text
        val first = opens.range.first
        if (opens.groupValues[1].isNotEmpty()) {
            return withoutWriteBlocks(text.replaceRange(opens.range, "${opens.groupValues[1]}\nwrite {"))
        }
        var depth = 0
        var end = opens.range.last
        while (end < text.length) {
            if (text[end] == '{') depth++
            if (text[end] == '}' && --depth == 0) break
            end++
        }
        return withoutWriteBlocks(text.removeRange(opens.range.first, minOf(end + 1, text.length)))
    }

    private companion object {
        val PRODUCT_ROOTS = listOf("/app/", "/core/", "/feature/")
        val TEST_SOURCE_SETS = listOf("commonTest", "androidHostTest", "androidDeviceTest", "iosTest")

        /** `write {`, or `write(onFailed = …) {` with a function's name or a block, two deep at most. */
        val WRITE = run {
            val inner = """\{[^{}]*(?:\{[^{}]*\}[^{}]*)*\}"""
            val block = """\{[^{}]*(?:$inner[^{}]*)*\}"""
            Regex("""\bwrite\s*(\((?:\s|//.*\n)*onFailed = (?:::\w+|$block),?\s*\)\s*)?\{""")
        }
        val CHANGING = listOf("INSERT", "UPDATE", "DELETE", "REPLACE")
    }
}

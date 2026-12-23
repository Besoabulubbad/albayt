package app.albayt.tooling.konsist

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The build has exactly the modules the module list names (docs/architecture/modules.md), and each of them holds
 * code. An empty shell is removed, and a module is added by the change that brings its first code.
 */
class ModulesTest {

    private val root = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }

    /** `:core:quran` and the like, as settings.gradle.kts includes them. */
    private val included: List<String> = Regex("""^include\("(:[a-z:-]+)"\)""", RegexOption.MULTILINE)
        .findAll(File(root, "settings.gradle.kts").readText()).map { it.groupValues[1] }.toList()

    @Test
    fun `every module of the build is named in the module list`() {
        val named = Regex("`(:[a-z]+:[a-z-]+)`").findAll(File(root, MODULE_LIST).readText())
            .map { it.groupValues[1] }.toSet()
        val unnamed = included - named
        assertTrue(included.size > FEW, "settings.gradle.kts lists only ${included.size} modules")
        assertTrue(unnamed.isEmpty(), "Not named in $MODULE_LIST: $unnamed")
    }

    @Test
    fun `every module of the build holds code`() {
        val empty = included.filterNot { module ->
            File(root, module.directory() + "/src").walkTopDown().any { it.isFile && it.extension == "kt" }
        }
        assertTrue(empty.isEmpty(), "Empty modules are removed until their first code arrives: $empty")
    }

    @Test
    fun `no module folder is left out of the build`() {
        val folders = MODULE_ROOTS.flatMap { parent ->
            File(root, parent).listFiles().orEmpty()
                .filter { File(it, "build.gradle.kts").exists() }
                .map { ":$parent:${it.name}" }
        }
        val orphans = folders - included.toSet()
        assertTrue(orphans.isEmpty(), "A module folder that settings.gradle.kts does not include: $orphans")
    }

    private fun String.directory() = removePrefix(":").replace(':', '/')

    private companion object {
        const val MODULE_LIST = "docs/architecture/modules.md"
        const val FEW = 10
        val MODULE_ROOTS = listOf("app", "core", "feature", "tooling")
    }
}

package app.albayt.buildlogic.store

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * The store build updates only through the store (ADR 0010): it carries no code that fetches or installs the app,
 * and it does not ask to install packages. This looks at what the build really contains: every module on its
 * runtime classpath, and its manifest after all the modules' manifests are merged into it.
 */
@CacheableTask
abstract class StoreBuildCheckTask : DefaultTask() {

    /** The build's manifest, after merging. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    /** The build's runtime classpath, as resolved. */
    @get:Input
    abstract val classpath: Property<ResolvedComponentResult>

    /** The modules the store build must not contain, by path (`:core:update`). */
    @get:Input
    abstract val forbiddenModules: SetProperty<String>

    /** The permissions the store build must not ask for, by full name. */
    @get:Input
    abstract val forbiddenPermissions: SetProperty<String>

    /** What the store build's manifest must not hold anywhere, as written (an attribute, say). */
    @get:Input
    abstract val forbiddenWords: SetProperty<String>

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val modules = modules(classpath.get())
        val merged = manifest.get().asFile.readText()
        val problems = forbiddenModules.get().filter { it in modules }.map { "contains the module $it" } +
            forbiddenPermissions.get().filter { "\"$it\"" in merged }.map { "its manifest asks for $it" } +
            forbiddenWords.get().filter { it in merged }.map { "its manifest holds $it" }
        val summary = if (problems.isEmpty()) "ok: ${modules.size} modules looked at" else problems.joinToString("\n")
        report.get().asFile.writeText(summary + "\n")
        if (problems.isNotEmpty()) {
            throw GradleException(
                "The store build must not update itself (ADR 0010), nor hold the voice (ADR 0058) or a sign-in " +
                    "(ADR 0061):\n  " +
                    problems.joinToString("\n  "),
            )
        }
    }

    /** Every module of this build reached from [root], by path. */
    private fun modules(root: ResolvedComponentResult): Set<String> {
        val seen = mutableSetOf<ResolvedComponentResult>()
        val waiting = ArrayDeque(listOf(root))
        while (waiting.isNotEmpty()) {
            val component = waiting.removeFirst()
            if (!seen.add(component)) continue
            component.dependencies.filterIsInstance<ResolvedDependencyResult>().forEach { waiting += it.selected }
        }
        return seen.mapNotNull { (it.id as? ProjectComponentIdentifier)?.projectPath }.toSet()
    }
}

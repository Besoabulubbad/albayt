package app.albayt.tooling.konsist

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The module contract (docs/architecture/modules.md) and the forbidden-import rules from CLAUDE.md, asserted over
 * every Kotlin file of the product (ADR 0011). Written so that skeleton modules pass vacuously and the first
 * violating file fails.
 */
class ArchitectureTest {

    /** Product code only (paths from the repository root): the build logic and this tooling are not shipped. */
    private val scope = Konsist.scopeFromProject()
        .slice { file -> PRODUCT_ROOTS.any { file.projectPath.startsWith(it) } }

    private val featureFiles: List<KoFileDeclaration> = scope.files.filter { it.path.contains("/feature/") }

    @Test
    fun `every file's package matches its module`() {
        scope.files
            .filter { it.path.contains("/src/") }
            // Vendored upstream code keeps its own package so updates stay a clean copy (ADR 0017).
            .filterNot { it.path.contains(VENDORED_ASTRONOMY_ENGINE) }
            .assertTrue(additionalMessage = "Packages follow app.albayt.<layer>.<module> (ADR 0037).") { file ->
                val module = file.projectPath.removePrefix("/").substringBefore("/src/")
                val expected = "app.albayt." + module.split('/').joinToString(".") { it.replace("-", "") }
                val pkg = file.packagee?.name.orEmpty()
                file.projectPath.startsWith("/app/android/") || pkg == expected || pkg.startsWith("$expected.")
            }
    }

    /**
     * The app's own feature code. Feature tests may import data interfaces, and only to fake them under the real use
     * cases, so a ViewModel is tested through the same use cases it ships with.
     */
    private val featureMainFiles: List<KoFileDeclaration> = featureFiles.filter { "Main/" in it.path }

    @Test
    fun `feature modules never import infrastructure or engines directly`() {
        featureMainFiles.assertFalse(
            additionalMessage = "Features reach data, Firebase and the engines only through core:domain use cases.",
        ) { file ->
            file.imports.any { import -> INFRASTRUCTURE.any { import.name.startsWith(it) } }
        }
    }

    @Test
    fun `feature modules never import another feature`() {
        featureFiles.assertFalse(
            additionalMessage = "Features talk through navigation keys and shared use cases, never directly.",
        ) { file ->
            val own = "$FEATURE_PACKAGE.${ownFeature(file.path).replace("-", "")}."
            file.imports.any { it.name.startsWith("$FEATURE_PACKAGE.") && !it.name.startsWith(own) }
        }
    }

    /**
     * The stand-in for the service is for tests and a developer's build (docs/specs/realtime.md, "What is bound"):
     * "the app says only what is true of its build" (ADR 0048). No file that is shipped names it but the seam's own
     * module, which holds it. A developer's build binds it through that module's own function, called from the
     * debug build's source alone; a build that names the stand-in itself joins [STAND_IN_BINDERS] with its reason.
     */
    @Test
    fun `the stand-in for the service is named only by tests and by the seam's own module`() {
        scope.files
            .filterNot { TEST_SOURCE_SETS.any { set -> it.path.contains("/src/$set/") } }
            .filterNot { file -> STAND_IN_BINDERS.any { file.path.contains(it) } }
            .assertFalse(
                additionalMessage = "A screen is handed an area of the seam and never learns what is behind it.",
            ) { file -> file.imports.any { it.name.startsWith(STAND_IN) } }
    }

    @Test
    fun `material is imported only inside core designsystem`() {
        scope.files
            .filter { !it.path.contains("/core/designsystem/") }
            .assertFalse(
                additionalMessage = "Material 3 lives in core:designsystem; compose the design-system components.",
            ) { file ->
                file.imports.any { MATERIAL_PACKAGES.any { prefix -> it.name.startsWith(prefix) } }
            }
    }

    /**
     * docs/specs/screens/shell.md, "The keyboard": only what is written on ends above the keyboard, and it is the
     * field that says so. A field drawn anywhere else, or one that does not say it, would lie under the keyboard on
     * a page newly made with it, and nobody would be told.
     */
    @Test
    fun `a field is drawn only in core designsystem, and tells its page that it is written on`() {
        val shipped = scope.files.filter { file -> TEST_SOURCES.none { file.projectPath.contains(it) } }
        shipped.filterNot { it.path.contains("/core/designsystem/") }
            .assertFalse(
                additionalMessage = "Compose a field of core:designsystem: Search-, Name-, Note- or ChatField.",
            ) { file -> FIELD.containsMatchIn(file.text) }
        val fields = shipped.filter { it.path.contains("/core/designsystem/") && FIELD.containsMatchIn(it.text) }
        fields.assertTrue(
            additionalMessage = "A field calls IsWrittenOn(), or its page ends under the keyboard (KeyboardRoom.kt).",
        ) { file -> Regex("""\bIsWrittenOn\(\)""").containsMatchIn(file.text) }
        // The rule reads something: every field of the app is written in one, which keeps the cursor after words that
        // come from outside it.
        assertEquals(listOf("WrittenWords"), fields.map { it.name })
    }

    @Test
    fun `firebase is touched only by core firebase, core analytics and the app shells`() {
        scope.files
            .filterNot { file -> FIREBASE_OWNERS.any { file.path.contains(it) } }
            .assertFalse(additionalMessage = "Firebase stays behind its seams (ADR 0005, ADR 0008).") { file ->
                file.imports.any { import -> FIREBASE_PACKAGES.any { import.name.startsWith(it) } }
            }
    }

    /**
     * The service is behind the seam (docs/specs/realtime.md; ADR 0054, ADR 0057): the sign-in's libraries, and
     * the module that holds them, are named by that module and by the Android shell that binds it. A feature and
     * the app's own rules (`core:domain`) are handed the seam's interfaces and learn nothing of Firebase.
     */
    @Test
    fun `the sign-in's libraries are named only by the module behind the seam`() {
        scope.files
            .filterNot { it.path.contains("/core/accounts/src/android") }
            .assertFalse(additionalMessage = "Sign-in is behind the seam: ask core:realtime's Session.") { file ->
                file.imports.any { import -> SIGN_IN_LIBRARIES.any { import.name.startsWith(it) } }
            }
        scope.files
            .filterNot { it.path.contains("/core/accounts/") || it.path.contains("/app/android/") }
            .assertFalse(additionalMessage = "Only the Android shell binds the module behind the seam.") { file ->
                file.imports.any { it.name.startsWith(ACCOUNTS) }
            }
        scope.files
            .filter { it.path.contains("/feature/") || it.path.contains("/core/domain/") }
            .assertFalse(additionalMessage = "A feature and core:domain learn nothing of Firebase.") { file ->
                file.imports.any { import ->
                    (FIREBASE_PACKAGES + SIGN_IN_LIBRARIES + ACCOUNTS).any { import.name.startsWith(it) }
                }
            }
    }

    /**
     * The voice library lives in one module that no screen names (ADR 0058): LiveKit's library and WebRTC are
     * named by `:core:voice`'s Android side alone, and that module by itself and by the Android shell that binds
     * it. Everything else is handed the seam's `Voice`, which names no library. And the module that carries a
     * person's voice knows nothing of counting or of who is signed in: "the library is given no id of a person, and
     * the app counts nothing of what is heard".
     */
    @Test
    fun `the voice library is named only by the one module that holds it`() {
        scope.files
            .filterNot { it.path.contains("/core/voice/src/android") }
            .assertFalse(additionalMessage = "The voice is behind the seam: ask core:realtime's Voice.") { file ->
                file.imports.any { import -> VOICE_LIBRARIES.any { import.name.startsWith(it) } }
            }
        scope.files
            .filterNot { it.path.contains("/core/voice/") || it.path.contains("/app/android/") }
            .assertFalse(additionalMessage = "Only the Android shell binds the module that holds the voice.") { file ->
                file.imports.any { it.name.startsWith(VOICE) }
            }
        scope.files
            .filter { it.path.contains("/core/voice/") }
            .assertFalse(additionalMessage = "The voice knows nothing of counting or of who is signed in.") { file ->
                file.imports.any { import ->
                    (ANALYTICS_SDKS + COUNTING_MODULES + FIREBASE_PACKAGES + SIGN_IN_LIBRARIES + ACCOUNTS)
                        .any { import.name.startsWith(it) }
                }
            }
    }

    /**
     * "Usage counts are never tied to an account. The counting library is given no user id" (ADR 0054). The module
     * that knows who is signed in and the modules that count know nothing of each other, in their code and in what
     * their builds bring; and no line of the app sets a user id on anything.
     */
    @Test
    fun `who is signed in is never handed to the counting library`() {
        val product = scope.files.filterNot { TEST_SOURCE_SETS.any { set -> it.path.contains("/src/$set/") } }
        product.assertFalse(additionalMessage = "No user id is given to any library, ever.") { file ->
            listOf("setUserId", "setUserProperty(\"user", "user_id").any { it in file.code() }
        }
        product.filter { it.path.contains("/core/accounts/") }
            .assertFalse(additionalMessage = "The sign-in's module knows nothing of counting.") { file ->
                file.imports.any { import -> (ANALYTICS_SDKS + COUNTING_MODULES).any { import.name.startsWith(it) } }
            }
        product.filter { file -> COUNTING_OWNERS.any { file.path.contains(it) } }
            .assertFalse(additionalMessage = "The counting modules know nothing of who is signed in.") { file ->
                file.imports.any { import ->
                    (SIGN_IN_LIBRARIES + ACCOUNTS + "app.albayt.core.realtime.").any { import.name.startsWith(it) }
                }
            }
        val root = generateSequence(java.io.File("").absoluteFile) { it.parentFile }
            .first { java.io.File(it, "settings.gradle.kts").exists() }
        val signIn = java.io.File(root, "core/accounts/build.gradle.kts").readText()
        val counting = listOf("core/firebase", "core/analytics")
            .joinToString("\n") { java.io.File(root, "$it/build.gradle.kts").readText() }
        check(listOf("analytics", "crashlytics", ":core:firebase").none { it in signIn }) {
            "core:accounts brings a counting library or the counting module"
        }
        check(listOf("firebase.auth", "credentials", "googleid", ":core:accounts").none { it in counting }) {
            "a counting module brings the sign-in's libraries or its module"
        }
    }

    /**
     * The word of a published version (ADR 0049) goes to a subject, and the phone that is told of an account is
     * registered by its install's own id (ADR 0054, its amendment). The messaging library says a registration in
     * one of two ways, by the kind it made; the app's one messaging service listens to its subjects again at
     * either, and at each start, and hands the update's word on when the account's side says it is not its own.
     * That a subject's message then arrives is a phone's to show (docs/specs/realtime.md).
     */
    @Test
    fun `the update's word is listened for whichever way the phone is registered`() {
        val root = generateSequence(java.io.File("").absoluteFile) { it.parentFile }
            .first { java.io.File(it, "settings.gradle.kts").exists() }
        val manifest = java.io.File(root, "app/android/src/direct/AndroidManifest.xml").readText()
        val byInstall = Regex("""firebase_messaging_installation_id_enabled"\s+android:value="true"""")
        check(byInstall.containsMatchIn(manifest)) {
            "the handed-out app registers by its install's id, or no function can send a word to one phone"
        }
        check(Regex("""com\.google\.firebase\.MESSAGING_EVENT""").findAll(manifest).count() == 1) {
            "the app has one messaging service: a second would take the update's word from the first"
        }
        val service = java.io.File(root, "app/android/src/direct/kotlin/app/albayt/UpdatePush.kt").readText()
            .replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "")
        fun body(of: String): String = service.substringAfter("override fun $of(").substringBefore("override fun ")
        check("UpdatePush.listen()" in body("onNewToken") && "UpdatePush.listen()" in body("onRegistered")) {
            "the subjects are listened to again at a registration of either kind"
        }
        val atEachStart = service.substringAfter("fun follow(").substringBefore("fun listen(")
        check("messaging.subscribeToTopic(EVERYONE)" in service && "listen()" in atEachStart) {
            "the subject of every phone is asked for at each start"
        }
        val received = body("onMessageReceived")
        check("AccountPushes" in received && received.indexOf("AccountPushes") < received.indexOf("UpdateSchedule")) {
            "a word that is not the account's is handed to the update's check"
        }
    }

    /**
     * The sign-in's web client id is read by its name, since a settings file without one makes no such resource.
     * Nothing else names it, so the shrinker takes it out of a release unless it is told to keep it: without that a
     * release has no sign-in, and says nothing (found on the shrunk app, 26 December 2026; ADR 0057).
     */
    @Test
    fun `the resource the sign-in reads by name is kept from the shrinker`() {
        val root = generateSequence(java.io.File("").absoluteFile) { it.parentFile }
            .first { java.io.File(it, "settings.gradle.kts").exists() }
        val read = java.io.File(root, "core/accounts/src/androidMain/kotlin/app/albayt/core/accounts/AccountsModule.kt")
        val name = Regex("""WEB_CLIENT = "([a-z_]+)"""").find(read.readText())?.groupValues?.get(1)
        val kept = java.io.File(root, "app/android/src/direct/res/raw/sign_in_keep.xml").readText()
        check(name != null && "tools:keep=\"@string/$name\"" in kept) {
            "app/android/src/direct/res/raw/sign_in_keep.xml must keep @string/$name"
        }
    }

    /**
     * One library of the voice (LiveKit's maker's copy of Twilio's audioswitch) is published on JitPack alone
     * (ADR 0058). JitPack builds whatever a name asks of it, so the build asks it for that one group and for
     * nothing else, ever.
     */
    @Test
    fun `the build asks JitPack for one group and no other`() {
        val root = generateSequence(java.io.File("").absoluteFile) { it.parentFile }
            .first { java.io.File(it, "settings.gradle.kts").exists() }
        val builds = root.walkTopDown()
            .onEnter { it.name !in setOf("build", "node_modules", ".git", ".gradle", "iosApp") }
            .filter { it.isFile && it.name.endsWith(".gradle.kts") }
            .filter { "jitpack" in it.readText() }
            .toList()
        assertEquals(listOf("settings.gradle.kts"), builds.map { it.relativeTo(root).path }, "one place names JitPack")
        val settings = builds.single().readText()
        val asked = Regex(
            """maven\("https://jitpack\.io"\) \{\s*mavenContent \{([^}]*)\}\s*\}""",
        ).findAll(settings).toList()
        assertEquals(1, asked.size, "JitPack is named once, with what it may be asked for")
        assertEquals("""includeGroup("com.github.davidliu")""", asked.single().groupValues[1].trim())
        assertEquals(1, Regex("jitpack\\.io").findAll(settings).count())
    }

    @Test
    fun `analytics events are sent only through core analytics and its Firebase seam`() {
        scope.files
            .filter { file -> COUNTING_OWNERS.none { file.path.contains(it) } }
            .assertFalse(
                additionalMessage = "Only the wrapper and its Firebase seam touch the counting libraries (ADR 0048).",
            ) { file ->
                file.imports.any { import -> ANALYTICS_SDKS.any { import.name.startsWith(it) } }
            }
    }

    @Test
    fun `only the wrapper and the wiring hold the place events are sent to`() {
        scope.files
            .filterNot { file -> SINK_OWNERS.any { file.path.contains(it) } }
            .assertFalse(
                additionalMessage = "A screen sends through Analytics, whose events are typed; never through the sink.",
            ) { file -> file.imports.any { it.name == "app.albayt.core.analytics.AnalyticsSink" } }
    }

    @Test
    fun `navigation keys are declared only in core navigation`() {
        scope.files
            .filter { !it.path.contains("/core/navigation/") }
            .assertFalse(additionalMessage = "NavKeys belong in core:navigation only.") { file ->
                val declarations = file.classes() + file.interfaces() + file.objects()
                declarations.any { it.hasParentWithName("NavKey", indirectParents = true) }
            }
    }

    @Test
    fun `every navigation key is registered for saving and restoring`() {
        val navigation = scope.files.filter { it.path.contains("/core/navigation/src/commonMain/") }
        val keys = navigation.flatMap { it.classes() + it.objects() }
            .filter { it.hasParentWithName("AppNavKey") }
            .map { it.name }
        val registrations = navigation.joinToString("\n") { it.text }
        val missing = keys.filterNot { "subclass($it::class" in registrations }
        check(missing.isEmpty()) { "Navigation keys missing from appNavSerializersModule: $missing" }
    }

    @Test
    fun `koin component service locator is used only by the app shell`() {
        scope.files
            .filter { !it.path.contains("/app/shared/") }
            .assertFalse(
                additionalMessage = "Constructor injection only; KoinComponent is reserved for app:shared.",
            ) { file ->
                file.imports.any { it.name == "org.koin.core.component.KoinComponent" }
            }
    }

    @Test
    fun `platform locale apis are touched only by core localization`() {
        scope.files
            .filter { !it.path.contains("/core/localization/") }
            .filterNot { TEST_SOURCE_SETS.any { set -> it.path.contains("/src/$set/") } }
            .assertFalse(
                additionalMessage = "core:localization is the single source for Arabic formatting and direction.",
            ) { file ->
                file.imports.any { import -> PLATFORM_LOCALE_APIS.any { import.name.startsWith(it) } }
            }
    }

    @Test
    fun `feature view models extend ScreenViewModel`() {
        val viewModels = featureFiles.flatMap { it.classes() }.filter { it.name.endsWith("ViewModel") }
        if (viewModels.isEmpty()) return // skeleton modules
        viewModels.assertTrue(additionalMessage = "Every screen follows MVI through ScreenViewModel.") {
            it.hasParent(indirectParents = true) { parent -> parent.name.substringBefore("<") == "ScreenViewModel" }
        }
    }

    /**
     * The net under a screen's work (docs/specs/errors.md, version 1). A ViewModel starts its work with the base
     * class's `launch`, which keeps an exception that nothing caught from ending the app; `viewModelScope` used
     * anywhere else is work with no net under it.
     */
    @Test
    fun `a view model's scope is used only inside ScreenViewModel`() {
        scope.files
            .filterNot { TEST_SOURCE_SETS.any { set -> it.path.contains("/src/$set/") } }
            .filterNot { it.path.endsWith("/core/ui/src/commonMain/kotlin/app/albayt/core/ui/ScreenViewModel.kt") }
            .assertFalse(
                additionalMessage = "Start a screen's work with ScreenViewModel.launch, not viewModelScope.launch.",
            ) { file ->
                file.imports.any { it.name == "androidx.lifecycle.viewModelScope" } || "viewModelScope" in file.code()
            }
    }

    /**
     * `AppError.Unexpected`'s cause is logged by being made through `unexpected(cause)`, which hands it to the one
     * place. Made directly with a cause anywhere else, the cause would be seen by nobody again.
     */
    @Test
    fun `an unexpected failure with a cause is made only through the one place`() {
        val withCause = Regex("""AppError\.Unexpected\(\s*[^)\s]""")
        scope.files
            .filterNot { TEST_SOURCE_SETS.any { set -> it.path.contains("/src/$set/") } }
            .filterNot { it.path.contains("/core/common/") }
            .assertFalse(
                additionalMessage = "Make it with unexpected(cause) from core:common, so its cause is written down.",
            ) { file -> withCause.containsMatchIn(file.code()) }
    }

    /**
     * A report of an error that is not a crash (ADR 0048, as amended; tracking plan, rule 12). One function in the
     * app hands Crashlytics such an error, and what it takes is the wordless type and no other. And nothing in the
     * app gives Crashlytics a key, a log line or a user id, which could carry what a report must not.
     */
    @Test
    fun `one function hands crashlytics a caught error, and only a wordless one`() {
        val product = scope.files.filterNot { TEST_SOURCE_SETS.any { set -> it.path.contains("/src/$set/") } }
        val callers = product.filter { "recordException(" in it.code() }
        assertEquals(
            listOf("/core/firebase/src/androidMain/kotlin/app/albayt/core/firebase/FirebaseCounting.kt"),
            callers.map { it.projectPath },
        )
        val code = callers.single().code()
        assertEquals(1, Regex("""recordException\(""").findAll(code).count(), "one call, and no second way round it")
        val takesWordless = Regex("""fun record\(error: Wordless\)\s*=\s*crashes\.recordException\(error\)""")
        check(takesWordless.containsMatchIn(code)) {
            "The one caller takes an error whose words were taken out, and hands on exactly that."
        }
        val carriers = listOf("setCustomKey", "setCustomKeys", "setUserId", "crashes.log(", "Crashlytics.log(")
        product.assertFalse(
            additionalMessage = "No key, log line or user id is ever given to crash reporting.",
        ) { file -> carriers.any { it in file.code() } }
    }

    /**
     * A `problem` is said only through `Analytics.problem`, which holds it to once for each different report in a
     * run (tracking plan, "When a problem is counted"). So the event cannot be built anywhere else, and it is built
     * from the plan's closed lists only: no text of any kind can be put in it.
     */
    @Test
    fun `a problem is built only by the wrapper, from closed lists`() {
        val product = scope.files.filterNot { TEST_SOURCE_SETS.any { set -> it.path.contains("/src/$set/") } }
        product.filterNot { it.path.contains("/core/analytics/") }
            .assertFalse(additionalMessage = "Say a problem with Analytics.problem: it keeps the limit.") { file ->
                "AnalyticsEvent.Problem(" in file.code()
            }
        val events = product.single { it.path.endsWith("/core/analytics/AnalyticsEvent.kt") }.code()
        val built = Regex("""class Problem internal constructor\(([^)]*)\)""").find(events)
        val parameters = checkNotNull(built) { "AnalyticsEvent.Problem's constructor is no longer internal" }
            .groupValues[1].split(",").map { it.substringAfter(":").substringBefore("=").trim() }
        assertEquals(listOf("Cause", "ProblemPart", "ProblemStatus?"), parameters, "codes from closed lists, no text")
        val wrapper = product.single { it.path.endsWith("/core/analytics/Analytics.kt") }.code()
        Regex("""fun (problem|unexpected)\(([^)]*)\)""").findAll(wrapper).forEach { said ->
            check("String" !in said.groupValues[2]) { "${said.groupValues[1]} takes no text: ${said.value}" }
        }
    }

    @Test
    fun `a feature with a view model also exposes Route and Screen composables`() {
        featureFiles
            .groupBy { ownFeature(it.path) }
            .filterValues { files -> files.any { f -> f.classes().any { it.name.endsWith("ViewModel") } } }
            .forEach { (feature, files) ->
                val functionNames = files.flatMap { it.functions() }.map { it.name }
                check(functionNames.any { it.endsWith("Route") }) { "feature:$feature has no *Route composable" }
                check(functionNames.any { it.endsWith("Screen") }) { "feature:$feature has no *Screen composable" }
            }
    }

    /** Found only by the iPhone's own check until 28 December 2026: names with a comma had broken it for two days. */
    @Test
    fun `a test the iphone runs too has a name its compiler takes`() {
        scope.files
            .filter { file -> SHARED_TESTS.any { it in file.path } }
            .flatMap { it.functions() }
            .assertFalse(
                additionalMessage = "Kotlin/Native refuses each of $REFUSED_IN_A_NAME in a name.",
            ) { function -> function.name.any { it in REFUSED_IN_A_NAME } }
    }

    /**
     * What a page starts by itself waits its turn on a phone, and so it does under the newer Compose test rule. Under
     * the older one it ran at once, which hid two faults until 28 December 2026. The suite that draws the pictures is
     * still on it (docs/guides/working-rhythm.md, "Pictures in the repository").
     */
    @Test
    fun `a page is tested as a phone runs it`() {
        val older = scope.files
            .filter { file -> file.imports.any { it.name == OLDER_RULE } }
            .map { it.name }
        assertEquals(listOf("ScreenshotSuite"), older)
    }

    private fun ownFeature(path: String): String = path.substringAfter("/feature/").substringBefore("/")

    /** The file's text without its comments: a rule about code is not broken by a sentence that names it. */
    private fun KoFileDeclaration.code(): String =
        text.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "").replace(Regex("""//[^\n]*"""), "")

    private companion object {
        const val FEATURE_PACKAGE = "app.albayt.feature"
        const val OLDER_RULE = "androidx.compose.ui.test.junit4.createComposeRule"
        const val STAND_IN = "app.albayt.core.realtime.standin."
        val STAND_IN_BINDERS = listOf("/core/realtime/")
        val PRODUCT_ROOTS = listOf("/app/", "/core/", "/feature/")
        val TEST_SOURCE_SETS = listOf("commonTest", "androidHostTest", "androidDeviceTest", "iosTest")
        val INFRASTRUCTURE = listOf(
            "app.albayt.core.data.",
            "app.albayt.core.database.",
            "app.albayt.core.firebase.",
            "app.albayt.core.quran.",
            "app.albayt.core.astronomy.",
            "app.albayt.core.audio.",
            "app.albayt.core.clip.",
            "app.albayt.core.update.",
            // Of the service a feature sees the seam, never what stands behind it.
            STAND_IN,
            ACCOUNTS,
            VOICE,
        )

        /** A call of any of Compose's fields: `BasicTextField(`, `BasicSecureTextField(`, Material's. */
        val FIELD = Regex("""\b(Basic|BasicSecure|Outlined|Secure|OutlinedSecure)?TextField\(""")
        val SHARED_TESTS = listOf("/commonTest/", "/iosTest/")

        /** `NativeIdentifierChecker` in Kotlin's compiler. */
        const val REFUSED_IN_A_NAME = """.;,()[]{}/<>:\$&~*?#|§%@"""
        val TEST_SOURCES = listOf("/commonTest/", "/androidHostTest/", "/androidDeviceTest/", "/iosTest/", "/test/")
        val MATERIAL_PACKAGES = listOf("androidx.compose.material3", "androidx.compose.material.")
        const val ACCOUNTS = "app.albayt.core.accounts."
        const val VOICE = "app.albayt.core.voice."

        /** LiveKit's Android library and the WebRTC it brings (ADR 0058). */
        val VOICE_LIBRARIES = listOf("io.livekit", "livekit.")

        /** Firebase Authentication, Android's Credential Manager and Google's id library (ADR 0057). */
        val SIGN_IN_LIBRARIES = listOf(
            "com.google.firebase.auth",
            "androidx.credentials",
            "com.google.android.libraries.identity",
        )
        val COUNTING_MODULES = listOf("app.albayt.core.analytics.", "app.albayt.core.firebase.")
        val FIREBASE_OWNERS =
            listOf("/core/firebase/", "/core/analytics/", "/core/accounts/", "/app/shared/", "/app/android/")
        val SINK_OWNERS = listOf("/core/analytics/", "/core/firebase/", "/core/testing/", "/app/shared/")
        val COUNTING_OWNERS = listOf("/core/analytics/", "/core/firebase/")
        val FIREBASE_PACKAGES = listOf("dev.gitlive.firebase", "com.google.firebase")
        val ANALYTICS_SDKS = listOf(
            "dev.gitlive.firebase.analytics",
            "dev.gitlive.firebase.crashlytics",
            "com.google.firebase.analytics",
            "com.google.firebase.crashlytics",
        )
        val PLATFORM_LOCALE_APIS = listOf(
            "java.util.Locale",
            "java.text.",
            "platform.Foundation.NSLocale",
            "android.icu.",
        )
    }
}

/** Astronomy Engine, vendored as upstream wrote it (ADR 0017). */
private const val VENDORED_ASTRONOMY_ENGINE = "/io/github/cosinekitty/astronomy/"

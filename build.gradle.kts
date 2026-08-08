// JDK zip APIs for the checkPackaging gate (avoids Project references
// inside the task action, keeping the configuration cache serializable).
// Placed before the plugins block so ktlint parses the script correctly.
import java.util.zip.ZipFile

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
    id("org.jlleitschuh.gradle.ktlint") version "12.1.0"
    id("io.github.takahirom.roborazzi") version "1.48.0"
    id("com.diffplug.spotless") version "6.25.0"
    id("checkstyle")
}

// Apply Voboost code style configuration
// Note: Code style is enforced via ktlint and Spotless plugins configured below
// The voboost-codestyle repository provides shared .editorconfig (symlinked at project root)

// Resolve dependency conflicts for Checkstyle
configurations.checkstyle {
    resolutionStrategy {
        force("com.google.guava:guava:33.0.0-android")
        eachDependency {
            if (requested.group == "com.google.collections" &&
                requested.name == "google-collections"
            ) {
                useTarget("com.google.guava:guava:33.0.0-android")
                because("google-collections is replaced by guava")
            }
        }
    }
}

android {
    namespace = "ru.voboost.components"
    compileSdk = 34

    defaultConfig {
        minSdk = 28 // Android 9 for automotive compatibility
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // Exclude non-font files and visual-test goldens from assets. Font.java,
    // TTF files, and Font.screenshots are intentionally co-located.
    androidResources {
        ignoreAssetsPattern = "!*.java:!*.kt:!*.md:!*.screenshots:!.DS_Store"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    lint {
        // Target API is 28; the library runs on Android 9-11 vehicle systems.
        // AppCompat/accessibility backports are outside the fixed in-vehicle UI
        // contract. Test strings are test fixtures. Direct dependency pins are
        // intentional compatibility choices; version-catalog migration and
        // dependency upgrades are separate maintenance work. DrawAllocation is
        // enforced: onDraw paths cache typefaces/filters/geometry (Section,
        // Tabs) so no unexplained allocations remain; add a targeted
        // @SuppressLint("DrawAllocation") with a rationale if a new case appears.
        targetSdk = 28
        disable.addAll(
            setOf(
                "AndroidGradlePluginVersion",
                "AppCompatCustomView",
                "ClickableViewAccessibility",
                "GradleDependency",
                "ObsoleteLintCustomCheck",
                "SetTextI18n",
                "TestManifestGradleConfiguration",
                "UseTomlInstead",
            ),
        )
        warningsAsErrors = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            // Exclude all non-font files from src/main/java
            excludes += "**/*.java"
            excludes += "**/*.kt"
            excludes += "**/*.md"
            excludes += "**/*.screenshots/**/*.png"
            excludes += "**/*.jpg"
            excludes += "**/*.jpeg"
            excludes += "**/*.webp"
            excludes += "**/*.gif"
            excludes += "**/*.svg"
            excludes += "**/*.test/**"
            excludes += "**/*.tests/**"
            excludes += "**/*.screenshots/**"
            // TTFs are loaded ONLY via AssetManager (Font.java uses
            // Typeface.createFromAsset) and packaged as assets/ + res/font/.
            // Excluding them here removes the byte-identical duplicate copies
            // that `src/main/java` would otherwise inject into classes.jar as
            // Java resources. No code path uses getResourceAsStream for TTFs
            // (verified: only PNGs are classpath-loaded, by Tabs/Popup/Section/
            // Radio/Screen/Select). Gated by the `checkPackaging` task.
            excludes += "**/*.ttf"
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }

    sourceSets {
        getByName("main") {
            java {
                srcDir("src/main/java")
            }
            // BEM structure: fonts co-located with Font class are loaded as assets
            // ONLY include the font directory — not the entire source tree
            assets.srcDir("src/main/java/ru/voboost/components/font")
            // BEM-colocated primitive bitmaps as Java classpath resources
            // Fonts are already in assets; duplicates are excluded in packaging {}.
            resources.srcDir("src/main/java")
        }
        getByName("test") {
            java {
                srcDir("src/main/java") // BEM co-located tests
            }
        }
    }

    // IDE integration
    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
        compilerOptions {
            // Ensure IDE recognizes co-located test files
            freeCompilerArgs.add("-Xjvm-default=all")
        }
    }
}

// Release-only: drop the debug variant entirely. `./gradlew build` produces the
// single release variant; `-Pdebuggable=true` flips release's isDebuggable.
androidComponents {
    beforeVariants { variant ->
        variant.enable = variant.buildType != "debug"
    }
}

// Exclude test files from main compilation (BEM co-located structure)
// Test files are in src/main/java but should only compile in test source set
tasks.withType<JavaCompile>().configureEach {
    if (!name.contains("Test") && !name.contains("test")) {
        exclude("**/*.test/**")
        exclude("**/*Test*.java")
        exclude("**/*TestUnit.java")
        exclude("**/*TestVisual.java")
        exclude("**/Text.test/**")
        exclude("**/*.test-visual.java")
    }
    // For test compilation, don't exclude .test directories
    // They should be included for testing
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    if (!name.contains("Test") && !name.contains("test")) {
        exclude("**/Radio.test/**")
        exclude("**/Panel.test/**")
        exclude("**/Screen.test/**")
        exclude("**/Text.test/**")
        exclude("**/Buttons.test/**")
        exclude("**/*Test*.kt")
        exclude("**/*.test-unit.kt")
        exclude("**/*.test-visual.kt")
    }
    // Also exclude from test compilation for now
    if (name.contains("test")) {
        exclude("**/Text.test-visual.kt")
    }
}

dependencies {
    // Android Core — minimal runtime dependencies for Java Custom Views
    implementation("androidx.core:core:1.12.0") // core WITHOUT ktx
    implementation("androidx.annotation:annotation:1.7.1") // annotations only
    implementation(
        "androidx.lifecycle:lifecycle-common:2.7.0",
    ) // for DefaultLifecycleObserver in Popup

    // These are only needed by Kotlin Compose wrappers — consumers must provide
    compileOnly("androidx.appcompat:appcompat:1.6.1")
    testImplementation("androidx.appcompat:appcompat:1.6.1")
    compileOnly("com.google.android.material:material:1.11.0")
    compileOnly("androidx.activity:activity-ktx:1.8.2")
    compileOnly("androidx.fragment:fragment-ktx:1.6.2")
    compileOnly("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    compileOnly("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    compileOnly("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")

    // Jetpack Compose BOM
    compileOnly(platform("androidx.compose:compose-bom:2024.10.01"))
    compileOnly("androidx.compose.ui:ui")
    compileOnly("androidx.compose.ui:ui-graphics")
    compileOnly("androidx.compose.ui:ui-tooling")
    compileOnly("androidx.compose.ui:ui-tooling-preview")
    compileOnly("androidx.compose.ui:ui-test-manifest")
    compileOnly("androidx.compose.material3:material3")
    compileOnly("androidx.activity:activity-compose:1.8.2")

    // Testing dependencies (only for test source set)
    testImplementation(platform("androidx.compose:compose-bom:2024.10.01"))
    testImplementation("junit:junit:4.13.2") {
        exclude(group = "org.hamcrest", module = "hamcrest-core")
    }
    testImplementation("org.mockito:mockito-core:5.8.0")
    testImplementation("org.mockito:mockito-inline:5.2.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.48.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.48.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-junit-rule:1.48.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("io.mockk:mockk:1.13.8")
    testImplementation("org.robolectric:robolectric:4.14.1") {
        exclude(group = "org.bouncycastle", module = "bcprov-jdk15on")
    }
    testImplementation("com.google.truth:truth:1.1.5")

    // Android testing dependencies
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation("androidx.test:runner:1.5.2")
    androidTestImplementation("androidx.test:rules:1.5.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")

    // Debug dependencies
    compileOnly("androidx.compose.ui:ui-tooling")
    compileOnly("androidx.compose.ui:ui-test-manifest")
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    // MockK/Mockito append to the bootstrap classpath, which disables CDS.
    jvmArgs("-Xshare:off")
}

spotless {
    java {
        target(
            "src/main/java/**/*.java",
            "src/demo-*/java/**/*.java",
            "src/demo-shared/src/**/*.java",
        )
        trimTrailingWhitespace()
        endWithNewline()
    }
}

// Note: Code style tasks (formatKotlinCode, checkKotlinStyle, formatJavaCode, etc.)
// are now provided by ../voboost-codestyle/codestyle.gradle (commented out as file doesn't exist)

// Demo Applications Integration
// These tasks integrate demo applications into the development workflow
// while ensuring they are excluded from library distribution

tasks.register("demos") {
    group = "demo"
    description = "Build all demo applications"
    dependsOn(
        ":demo-java:assembleRelease",
        ":demo-kotlin:assembleRelease",
        ":demo-compose:assembleRelease",
        ":demo-pixel:assembleRelease",
        ":demo-java-cunba:assembleRelease",
        ":demo-kotlin-cunba:assembleRelease",
    )
}

tasks.register("demosInstall") {
    group = "demo"
    description = "Install all demo applications"
    dependsOn(
        ":demo-java:installRelease",
        ":demo-kotlin:installRelease",
        ":demo-compose:installRelease",
        ":demo-pixel:installRelease",
        ":demo-java-cunba:installRelease",
        ":demo-kotlin-cunba:installRelease",
    )
}

tasks.register("demosTest") {
    group = "demo"
    description = "Run tests for all demo applications"
    dependsOn(
        ":demo-java:testReleaseUnitTest",
        ":demo-kotlin:testReleaseUnitTest",
        ":demo-compose:testReleaseUnitTest",
        ":demo-pixel:testReleaseUnitTest",
        ":demo-java-cunba:testReleaseUnitTest",
        ":demo-kotlin-cunba:testReleaseUnitTest",
    )
}

tasks.register("demosClean") {
    group = "demo"
    description = "Clean all demo applications"
    dependsOn(
        ":demo-java:clean",
        ":demo-kotlin:clean",
        ":demo-compose:clean",
        ":demo-pixel:clean",
        ":demo-java-cunba:clean",
        ":demo-kotlin-cunba:clean",
    )
}

// Individual demo tasks for convenience
tasks.register("demoJavaBuild") {
    group = "demo"
    description = "Build Java demo application"
    dependsOn(":demo-java:assembleRelease")
}

tasks.register("demoKotlinBuild") {
    group = "demo"
    description = "Build Kotlin demo application"
    dependsOn(":demo-kotlin:assembleRelease")
}

tasks.register("demoComposeBuild") {
    group = "demo"
    description = "Build Compose demo application"
    dependsOn(":demo-compose:assembleRelease")
}

tasks.register("demoPixelBuild") {
    group = "demo"
    description = "Build Pixel demo application"
    dependsOn(":demo-pixel:assembleRelease")
}

tasks.register("demoJavaInstall") {
    group = "demo"
    description = "Install Java demo application to connected device"
    dependsOn(":demo-java:installRelease")
}

tasks.register("demoKotlinInstall") {
    group = "demo"
    description = "Install Kotlin demo application to connected device"
    dependsOn(":demo-kotlin:installRelease")
}

tasks.register("demoComposeInstall") {
    group = "demo"
    description = "Install Compose demo application to connected device"
    dependsOn(":demo-compose:installRelease")
}

tasks.register("demoPixelInstall") {
    group = "demo"
    description = "Install Pixel demo application to connected device"
    dependsOn(":demo-pixel:installRelease")
}

// Demo start tasks
tasks.register<Exec>("demoJavaStart") {
    group = "demo"
    description = "Start Java demo application on connected device"
    commandLine(
        "adb",
        "shell",
        "am",
        "start",
        "-n",
        "ru.voboost.components.demo.java/.MainActivity",
    )
    dependsOn(":demo-java:installRelease")
}

tasks.register<Exec>("demoKotlinStart") {
    group = "demo"
    description = "Start Kotlin demo application on connected device"
    commandLine(
        "adb",
        "shell",
        "am",
        "start",
        "-n",
        "ru.voboost.components.demo.kotlin/.MainActivity",
    )
    dependsOn(":demo-kotlin:installRelease")
}

tasks.register<Exec>("demoComposeStart") {
    group = "demo"
    description = "Start Compose demo application on connected device"
    commandLine(
        "adb",
        "shell",
        "am",
        "start",
        "-n",
        "ru.voboost.components.demo.compose/.MainActivity",
    )
    dependsOn(":demo-compose:installRelease")
}

tasks.register<Exec>("demoPixelStart") {
    group = "demo"
    description = "Start Pixel demo application on connected device"
    commandLine(
        "adb",
        "shell",
        "am",
        "start",
        "-n",
        "ru.voboost.components.demo.pixel/.MainActivity",
    )
    dependsOn(":demo-pixel:installRelease")
}

tasks.register("demoCunbaJavaBuild") {
    group = "demo"
    description = "Build CunBA Java demo application"
    dependsOn(":demo-java-cunba:assembleRelease")
}

tasks.register("demoCunbaJavaInstall") {
    group = "demo"
    description = "Install CunBA Java demo application to connected device"
    dependsOn(":demo-java-cunba:installRelease")
}

tasks.register<Exec>("demoCunbaJavaStart") {
    group = "demo"
    description = "Start CunBA Java demo application on connected device"
    commandLine(
        "adb",
        "shell",
        "am",
        "start",
        "-n",
        "ru.voboost.components.demo.java.cunba/.MainActivity",
    )
    dependsOn(":demo-java-cunba:installRelease")
}

// Demo validation tasks
tasks.register("demosValidate") {
    group = "demo"
    description = "Full demo validation (build + test + screenshots)"
    dependsOn("demos", "demosTest", "demosVerify")
}

tasks.register("demosRecord") {
    group = "demo"
    description = "Record demo screenshots"
    dependsOn(":demo-compose:recordRoborazziRelease")
}

tasks.register("demosVerify") {
    group = "demo"
    description = "Verify demo screenshots"
    dependsOn(":demo-compose:verifyRoborazziRelease")
}

// Ensure demos are excluded from library build and distribution
tasks.named("assemble") {
    mustRunAfter("demosClean")
}

// CI validation task that includes full demo validation
tasks.register("ci") {
    group = "verification"
    description = "Full validation including demos (for CI)"
    dependsOn("build", "demosValidate")
}

// AAR content gate: prevents the TTF-in-classes.jar regression.
// TTFs are loaded ONLY via AssetManager (Font.java uses
// Typeface.createFromAsset) and packaged as assets/ + res/font/. The
// `packaging.resources.excludes += "**/*.ttf"` rule drops the duplicate
// copies that src/main/java would otherwise inject into classes.jar as
// Java resources. This task verifies the released AAR's classes.jar
// contains no .ttf entries, and reports the AAR size + res/font assets.
// Deterministic: reads only build outputs, writes a temp file it deletes,
// no network. Configuration-cache compatible: only task properties and
// JDK zip APIs are used inside the action (no Project/script references).
tasks.register("checkPackaging") {
    group = "verification"
    description =
        "Verify the release AAR's classes.jar contains no .ttf entries" +
        " (packaging regression gate)."
    dependsOn("assembleRelease")

    val aarFile =
        layout.buildDirectory.file(
            "outputs/aar/voboost-components-release.aar",
        )
    inputs.files(aarFile).withPropertyName("releaseAar")

    // Output-less task: declare UP-TO-DATE based solely on inputs.
    outputs.upToDateWhen { true }

    doLast {
        // Read only declared task inputs (configuration-cache safe).
        val aar = inputs.files.singleFile
        logger.lifecycle("AAR: ${aar.name} (${aar.length()} bytes)")

        // Use JDK java.util.zip to avoid Project references (zipTree is a
        // Project method, not serializable for the configuration cache).
        // Expression-bodied local functions avoid non-local return issues.
        fun zipEntries(zip: File): List<String> =
            ZipFile(zip).use { zf ->
                zf.stream().map { it.name }.toList().sorted()
            }

        fun zipEntryBytes(
            zip: File,
            entryName: String,
        ): ByteArray? =
            ZipFile(zip).use { zf ->
                val entry = zf.getEntry(entryName)
                if (entry == null) null else zf.getInputStream(entry).use { it.readBytes() }
            }

        // classes.jar is a single named entry inside the AAR zip.
        val classesJarBytes = zipEntryBytes(aar, "classes.jar")
        val ttfEntries =
            if (classesJarBytes != null) {
                val tmp = File.createTempFile("check-aar-classes", ".jar")
                try {
                    tmp.writeBytes(classesJarBytes)
                    zipEntries(tmp).filter { it.lowercase().endsWith(".ttf") }.sorted()
                } finally {
                    tmp.delete()
                }
            } else {
                emptyList()
            }

        // Informational: res/font asset entries in the AAR (these are the
        // intended, resource-loaded copies; not a failure). Match the path
        // segment "res/font/" wherever it appears (zip entries use forward
        // slashes with no leading separator).
        val fontAssets =
            zipEntries(aar)
                .filter { it.contains("res/font/") }
                .sorted()

        if (ttfEntries.isNotEmpty()) {
            logger.error(
                "FAIL: classes.jar contains ${ttfEntries.size} .ttf entr(y|ies): $ttfEntries",
            )
            logger.error(
                "This is a packaging regression. The" +
                    " `packaging.resources.excludes += \"**/*.ttf\"`" +
                    " rule in android{} must keep TTFs out of classes.jar" +
                    " (they load via AssetManager).",
            )
            throw GradleException(
                "checkPackaging FAILED: classes.jar must not contain" +
                    " .ttf entries (found: $ttfEntries)",
            )
        }

        logger.lifecycle("classes.jar: 0 .ttf entries (OK)")
        if (fontAssets.isNotEmpty()) {
            logger.lifecycle("res/font assets: $fontAssets")
        } else {
            logger.lifecycle("res/font assets: (none)")
        }
        logger.lifecycle("checkPackaging: PASS")
    }
}

// Custom Gradle tasks for BEM Co-Located Test Structure
// Use proper dependsOn chains instead of recursive Gradle invocation

fun registerReleaseTestGate(
    name: String,
    description: String,
    includes: List<String> = emptyList(),
) = tasks.register<Test>(name) {
    group = "verification"
    this.description = description
    includes.forEach(::include)
    testLogging {
        events("passed", "skipped", "failed")
    }
}

val releaseTestGates =
    mapOf(
        "testUnit" to listOf("**/*TestUnit.class", "**/*ExtensionsTest.class"),
        "testVisual" to listOf("**/*TestVisual.class"),
        "testUnitJava" to listOf("**/*TestUnit.class"),
        "testVisualJava" to listOf("**/*TestVisual.class"),
        "testUnitKotlin" to listOf("**/*TestUnit.class", "**/*ExtensionsTest.class"),
        "testVisualKotlin" to listOf("**/*TestVisual.class"),
    )
val releaseTestGateTasks =
    releaseTestGates.mapValues { (name, includes) ->
        registerReleaseTestGate(name, "Run $name BEM tests; supports --tests filters.", includes)
    }
val testJavaGate =
    registerReleaseTestGate(
        "testJava",
        "Run Java BEM tests; supports --tests filters.",
    )
val testKotlinGate =
    registerReleaseTestGate(
        "testKotlin",
        "Run Kotlin BEM tests; supports --tests filters.",
    )

afterEvaluate {
    val agpReleaseTest = tasks.named<Test>("testReleaseUnitTest").get()
    val javaClasses =
        agpReleaseTest.testClassesDirs.filter {
            it.path.contains("javac/releaseUnitTest")
        }
    val kotlinClasses =
        agpReleaseTest.testClassesDirs.filter {
            it.path.contains("kotlin-classes/releaseUnitTest")
        }
    releaseTestGateTasks.forEach { (name, gate) ->
        gate.configure {
            testClassesDirs =
                when {
                    name.endsWith("Java") -> javaClasses
                    name.endsWith("Kotlin") -> kotlinClasses
                    else -> agpReleaseTest.testClassesDirs
                }
            classpath = agpReleaseTest.classpath
        }
    }
    testJavaGate.configure {
        testClassesDirs = javaClasses
        classpath = agpReleaseTest.classpath
    }
    testKotlinGate.configure {
        testClassesDirs = kotlinClasses
        classpath = agpReleaseTest.classpath
    }
}

tasks.register("format") {
    description = "Auto-fix style violations"
    group = "formatting"
    dependsOn("ktlintFormat", "spotlessApply")
}

tasks.register("validate") {
    description = "Run all checks (tests + style)"
    group = "verification"
    dependsOn("testJava", "testKotlin", "ktlintCheck", "spotlessCheck")
}

tasks.register("record") {
    description = "Record and save visual test screenshots"
    group = "verification"
    dependsOn("copyRoborazziScreenshots")
}

tasks.register<Copy>("copyRoborazziScreenshots") {
    description = "Copy Roborazzi screenshots to BEM structure"
    group = null // internal task

    from("build/intermediates/roborazzi")
    into("src/main/java/ru/voboost/components")
    include("*.png")
    duplicatesStrategy = DuplicatesStrategy.INCLUDE

    dependsOn("recordRoborazziRelease")
    doNotTrackState("Screenshots are managed externally")
}

// Configure Roborazzi for BEM Co-Located Test Structure
roborazzi {
    // Configure output directory for screenshots
    outputDir = file("src/main/java/ru/voboost/components")
}

// Configure existing Android test tasks to work with BEM Co-Located structure
tasks.withType<Test>().configureEach {
    // Set up test logging for non-custom tasks
    if (!name.startsWith("testUnit") && !name.startsWith("testVisual")) {
        testLogging {
            events("passed", "skipped", "failed", "standardOut", "standardError")
            showStandardStreams = true
            showExceptions = true
            showCauses = true
            showStackTraces = true
        }

        // Ensure tests can find co-located test files
        systemProperty("junit.jupiter.testinstance.lifecycle.default", "per_class")
    }
}

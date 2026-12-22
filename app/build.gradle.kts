// The one Gradle module: the whole app ([ADR-0006](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0006-structure-and-build.md), point 3).
// What each part does, with its .NET counterpart: https://github.com/thomaswening/skip-the-fluff/blob/main/docs/development.md#building-and-testing.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    // Writes the local store as JSON ([ADR-0006](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0006-structure-and-build.md), point 5).
    alias(libs.plugins.kotlin.serialization)
}

// The APK carries the app's name, skip-the-fluff-debug.apk, not Gradle's module name app-debug.apk.
base {
    archivesName = "skip-the-fluff"
}

// The number of the CI run that builds the test build (-PbuildNumber=123), or null on a computer
// (https://github.com/thomaswening/skip-the-fluff/blob/main/docs/development.md#version-of-a-test-build).
val ciBuildNumber = providers.gradleProperty("buildNumber").orNull?.toInt()

// Every debug build up to 22 December 2026 had this version code, so a CI build starts above it.
val computerBuildVersionCode = 1_000

android {
    namespace = "io.github.thomaswening.skipthefluff"
    compileSdk = 36

    defaultConfig {
        // The app's identity together with the signing key. It never changes ([ADR-0006](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0006-structure-and-build.md), point 7).
        applicationId = "io.github.thomaswening.skipthefluff"
        minSdk = 29 // Android 10 ([ADR-0004](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0004-minimum-android-10.md))
        targetSdk = 36
        // Written by release-please only ([ADR-0006](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0006-structure-and-build.md), point 6). Do not edit this line by hand.
        versionName = "0.1.0" // x-release-please-version
        versionCode = versionCodeOf(versionName!!)
        // Runs the instrumented tests in app/src/androidTest on a device or emulator
        // ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 5).
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // One debug key for every computer and every CI run, committed in app/debug.keystore. With the
        // SDK's own key, created anew on each machine, a CI build would not install over the previous
        // one and the phone would lose its sign-in each time. A debug key is not secret: the debug build
        // has its own application ID, so it can never update a release.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            // A debug build is signed with this computer's debug key, not the release key. Its own ID
            // lets it sit next to an installed release instead of blocking the release's update.
            applicationIdSuffix = ".debug"
            versionNameSuffix = if (ciBuildNumber == null) "-debug" else "-debug.$ciBuildNumber"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    installation {
        // A computer's debug build ranks below every CI build. Without -d ("allow downgrade"),
        // installDebug could not install it over one.
        installOptions += "-d"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    // Scripts before the website's own and the message listener ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), points 1 and 6).
    implementation(libs.androidx.webkit)
    // The local store ([ADR-0006](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0006-structure-and-build.md), point 5).
    implementation(libs.androidx.datastore)
    // Reads the fix files and the engine's messages, and writes the local store, as JSON.
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.konsist)

    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
}

// The fix engine and the fix files go into the APK's assets as they are, as engine/ and fixes/
// ([ADR-0006](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0006-structure-and-build.md), points 2 and 3). Only the shipped files are copied, not the type check's configuration.
// A malformed fix file fails the build before it is copied ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), point 5;
// https://github.com/thomaswening/skip-the-fluff/blob/main/docs/development.md#fix-file-check).
val checkFixFiles = tasks.register<CheckFixFiles>("checkFixFiles") {
    fixFiles.from(rootProject.fileTree("fixes") { include("*.json") })
    requirements.set(rootProject.file("docs/requirements.md"))
    report.set(layout.buildDirectory.file("fix-file-check/passed.txt"))
}
val collectWebAssets = tasks.register<CollectWebAssets>("collectWebAssets") {
    dependsOn(checkFixFiles)
    engineFiles.from(rootProject.fileTree("engine") { include("*.js") })
    fixFiles.from(rootProject.fileTree("fixes") { include("*.json") })
}

// Only the debug build counts by CI run. A release keeps the version code of versionCodeOf. Android refuses
// to install a debug build over one with a higher version code, so an older CI build cannot replace a newer one.
androidComponents {
    onVariants(selector().withBuildType("debug")) { variant ->
        variant.outputs.forEach { output -> output.versionCode.set(computerBuildVersionCode + (ciBuildNumber ?: 0)) }
    }
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(collectWebAssets, CollectWebAssets::outputDir)
    }
}

/** Fails the build with one line per problem when a file in fixes/ is malformed (fixFileProblems in buildSrc). */
abstract class CheckFixFiles : DefaultTask() {
    @get:InputFiles
    abstract val fixFiles: ConfigurableFileCollection

    @get:InputFile
    abstract val requirements: RegularFileProperty

    // Written when the check passes, so Gradle skips the check until a fix file or the requirements change.
    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val files = fixFiles.files.associate { it.name to it.readText() }
        val requirementIds = Regex("""<a id="req-(\d{3})"></a>""").findAll(requirements.get().asFile.readText())
            .map { "REQ-" + it.groupValues[1] }
            .toSet()
        val problems = fixFileProblems(files, requirementIds)
        if (problems.isNotEmpty()) {
            throw GradleException("Malformed fix files (see docs/development.md#fix-file-check):\n" + problems.joinToString("\n"))
        }
        report.get().asFile.writeText("${files.size} fix files checked\n")
    }
}

/** Copies the engine's script and the fix files into one folder that becomes part of the assets. */
abstract class CollectWebAssets : DefaultTask() {
    @get:InputFiles
    abstract val engineFiles: ConfigurableFileCollection

    @get:InputFiles
    abstract val fixFiles: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Inject
    abstract val fileSystem: FileSystemOperations

    @TaskAction
    fun collect() {
        fileSystem.sync {
            into(outputDir)
            from(engineFiles) { into("engine") }
            from(fixFiles) { into("fixes") }
        }
    }
}

/**
 * Android's versionCode for a SemVer versionName: major × 1,000,000 + minor × 1,000 + patch,
 * e.g. 0.2.1 → 2,001 ([ADR-0006](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0006-structure-and-build.md), point 6). It rises with every release, so every release installs
 * over the previous one ([REQ-043](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-043)).
 */
fun versionCodeOf(versionName: String): Int {
    val parts = versionName.split(".").map(String::toInt)
    require(parts.size == 3) { "versionName '$versionName' is not major.minor.patch" }
    val (major, minor, patch) = parts
    require(minor < 1_000 && patch < 1_000) { "minor and patch must stay below 1,000: $versionName" }
    return major * 1_000_000 + minor * 1_000 + patch
}

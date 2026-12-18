// The build logic that app/build.gradle.kts uses, compiled before the app's build runs. It shares the
// app's version catalog. See https://github.com/thomaswening/skip-the-fluff/blob/main/docs/development.md#fix-file-check.
dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

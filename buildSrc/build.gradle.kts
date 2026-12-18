// The build logic: the check of the fix files (https://github.com/thomaswening/skip-the-fluff/blob/main/docs/development.md#fix-file-check).
// Its tests run with ./gradlew -p buildSrc test.
plugins {
    `kotlin-dsl`
}

dependencies {
    testImplementation(libs.junit)
}

# Skip the Fluff: Development

How work on Skip the Fluff is done and checked. The app's structure and build follow [ADR-0006](adr/0006-structure-and-build.md). The section on signing releases is added with the release workflow's [ADR](glossary.md#adr).

## Branches and pull requests

Decided by Thomas, 8 November 2026 (first elicitation pass, question 2).

- `main` changes only through pull requests. Nothing is committed to it directly, documents included.
- Work happens on short-lived branches named `<type>/<short-description>`, e.g. `feat/hide-app-prompt` or `docs/requirements-v0.3`. The type is a [Conventional Commits](glossary.md#conventional-commits) type.
- One pull request per change: a requirements pass, one ADR, one [fix](glossary.md#fix). Thomas reviews and merges every pull request.
- The project is worked in client mode (Thomas, 18 December 2026). A pull request that delivers a slice opens with a demo report: the requirements it delivers with a screenshot or recording each, a build to try, what CI verified, what was not verified, what Claude decided alone, and what needs Thomas. Its code is not reviewed line by line.
- A pull request that implements or changes requirements names them as links, e.g. [REQ-005](requirements.md#req-005).
- Pull requests are [squash-merged](glossary.md#squash-merge). The repository allows no other merge method (set by Claude on Thomas's instruction, 8 November 2026). A merged branch is deleted automatically.

## Commits and changelog

- Every commit follows Conventional Commits: `type(scope): summary`, e.g. `feat(fixes): hide the "use the app" prompt` or `docs(requirements): v0.3, second elicitation pass`. The types are `feat`, `fix`, `perf`, `docs`, `test`, `refactor`, `build`, `ci` and `chore`. A breaking change adds `!` after the type or a `BREAKING CHANGE:` footer.
- Because pull requests are squash-merged, the **pull request's title** becomes the commit on `main`. The [PR-title check](#pr-title-check) makes sure it is a Conventional Commit.
- [release-please](glossary.md#release-please) reads the commits on `main`. It keeps a [release PR](glossary.md#release-pr) open with the next version and the new `CHANGELOG.md` entries.
- Versions follow [SemVer](glossary.md#semver), starting at 0.1.0. Before 1.0, `feat` raises the minor version (0.1.0 → 0.2.0) and `fix` the patch version (0.2.0 → 0.2.1). A breaking change also raises only the minor version.
- `feat`, `fix`, `perf` and `docs` appear in the changelog. `build`, `ci`, `test`, `refactor` and `chore` are hidden, since a learner reading the changelog does not need them.
- The version is written by release-please only. It lives in `app/build.gradle.kts`, on the line marked `x-release-please-version` ([ADR-0006](adr/0006-structure-and-build.md)). The [version code](glossary.md#version-code) is derived from it, see [The version](#the-version).

## Releases

- The release PR stays open and updates itself after every merge. Thomas merges it only when a release is intended. Merging it tags the commit `v0.x.y` and creates the GitHub release.
- Each release is a signed [APK](glossary.md#apk) on [GitHub Releases](https://github.com/thomaswening/skip-the-fluff/releases) ([REQ-028](requirements.md#req-028)). The workflow job that builds and attaches the APK, and how the [signing key](glossary.md#signing-key) is kept, come with their ADRs.

## Writing documentation

Decided by Thomas, 8 November 2026, following the rules of his other projects.

- **Two layers.** Project records (requirements, [ADRs](glossary.md#adr), architecture, roadmap, this file) live in `docs/`. User documentation, such as the installation guide of [REQ-032](requirements.md#req-032), will live in `docs/user/`, sorted into tutorials, how-to guides, reference and explanation ([Diátaxis](https://diataxis.fr/)). Each subfolder is created with its first document.
- **Terms.** A term of art is linked to the [glossary](glossary.md) on its first use in each document, e.g. `[fix](glossary.md#fix)`. A new term gets a glossary entry in the same pull request that first uses it. <!-- glossary-ignore: term -->
- **No mathematics notation.** The documents need no formulas. Numbers and units are written in plain text ("within 1 second").
- **Language.** British English ([REQ-029](requirements.md#req-029)), sentence-case headings, absolute dates ("8 November 2026"), short declarative sentences.
- **Links.** Requirements, open decisions, ADRs and other documents are referred to by links, never by bare IDs or paths.
- **Diagrams.** Architecture, data flow and workflows get a Mermaid diagram. Measured results, such as timings for [REQ-009](requirements.md#req-009), get a chart.

## Building and testing

Set up in phase 0 of the [roadmap](roadmap.md#phase-0-foundations), 9 November 2026, as [ADR-0006](adr/0006-structure-and-build.md) decided. The app is written in [Kotlin](glossary.md#kotlin) and built with [Gradle](glossary.md#gradle). The [fix engine](glossary.md#fix-engine) is plain JavaScript and needs no build.

### How the sources become an APK

Gradle itself knows nothing about Android. The Android Gradle Plugin, declared in `gradle/libs.versions.toml`, adds the Android steps, as the .NET SDK adds its targets to MSBuild. `./gradlew assembleDebug` then runs these steps:

```mermaid
flowchart LR
  kt["Kotlin code<br/>app/src/main/java/"] -->|"Kotlin compiler<br/>with the Compose plugin"| cls[".class files<br/>(JVM bytecode)"]
  cls -->|"D8"| dex["classes.dex<br/>(Android bytecode)"]
  res["resources and manifest<br/>app/src/main/res/,<br/>AndroidManifest.xml"] -->|"aapt2"| bin["compiled resources<br/>and the R class"]
  web["engine/*.js, fixes/*.json"] -->|"collectWebAssets,<br/>copied as they are"| assets["assets/"]
  dex --> pack["packaging<br/>and signing"]
  bin --> pack
  assets --> pack
  pack --> apk["skip-the-fluff-debug.apk"]
  cls -->|"testDebugUnitTest"| tests["unit tests,<br/>run on the computer"]
```

Each arrow is one tool. Every box is a set of files.

- **The Kotlin compiler** turns Kotlin into bytecode for the Java virtual machine (JVM), the counterpart of the .NET runtime. Roslyn turns C# into IL in the same way. The Compose plugin rewrites the functions that draw the screens.
- **D8** converts the JVM bytecode into Android's own bytecode, dex. Android does not run JVM bytecode. On the phone, Android's runtime compiles the dex to machine code, as the .NET runtime compiles IL.
- **aapt2** compiles the resources and the manifest. It generates the class `R`, through which the code names a resource, e.g. `R.string.app_name`. This is the counterpart of `Resources.Designer.cs` for a `.resx` file.
- **Packaging** zips everything into the [APK](glossary.md#apk) and signs it, for a debug build with the computer's debug key ([The debug build](#the-debug-build)).
- **The unit tests** run on the computer's JVM against the `.class` files. They need no phone and no dex.

### The parts and their .NET counterparts

What to read in a pull request: `app/build.gradle.kts`, `AndroidManifest.xml`, the Kotlin code and tests, `engine/fix-engine.js` and the workflows. Files marked *generated* below are written by a tool and never edited by hand. Like a NuGet lock file, they need no review.

| Here | What it is | .NET counterpart |
|---|---|---|
| `gradlew`, `gradlew.bat`, `gradle/wrapper/` | *generated* by `gradle wrapper`: the Gradle wrapper, which downloads and runs the one Gradle version the project pins in `gradle-wrapper.properties` | `global.json` plus the `dotnet` command |
| `settings.gradle.kts` | lists the modules and where libraries come from | the `.sln` file plus `nuget.config` |
| `build.gradle.kts` (root) | declares the plugins the modules may use | `Directory.Build.props` |
| `gradle/libs.versions.toml` | the version catalog: every library and plugin version, once | `Directory.Packages.props` |
| `app/` | the one [Gradle module](glossary.md#gradle-module): all Kotlin code, resources and tests | one project in the solution |
| `app/build.gradle.kts` | the module's build file: [application ID](glossary.md#application-id), Android versions, version, dependencies | the `.csproj` |
| `app/src/main/AndroidManifest.xml` | what Android must know before the app starts: the window, the permissions, backup switched off | `Package.appxmanifest` |
| `app/src/main/java/` | the Kotlin code, one package per building block of the [architecture](architecture.md#5-building-blocks) | the project's source folders, one namespace per folder |
| `app/src/main/res/` | resources: texts, the backup rules | `.resx` files |
| `app/src/test/` | unit tests, run on the computer, not on a phone, with JUnit 4 | a separate xUnit test project |
| `app/src/androidTest/` | [instrumented tests](glossary.md#instrumented-test), run inside the app on an emulator ([Instrumented test](#instrumented-test)) | a UI test project that drives the real WebView2 control |
| `buildSrc/` | build logic Gradle compiles before the app's build: the [fix-file check](#fix-file-check), with its own tests | an MSBuild task assembly in the same repository |
| `app/src/debug/` | code and manifest entries in the debug build only, e.g. the screen demo of [The debug build](#the-debug-build) and the [pictures of the marks](#pictures-of-the-marks) | code under `#if DEBUG` |
| `app/src/release/` | code in a release only: the function that says a release takes no pictures | code under `#if !DEBUG` |
| `app/src/testDebug/` | unit tests of the code in `app/src/debug/` | tests under `#if DEBUG` |
| `engine/fix-engine.js` | the fix engine, shipped as written | a script in `wwwroot` |
| `engine/package.json`, `engine/tsconfig.json` | the engine's type check, in CI only | a Roslyn analyser's configuration |
| `engine/package-lock.json` | *generated* by `npm install`: the exact versions of TypeScript and what it needs | `packages.lock.json` |
| `fixes/*.json` | one file per [fix](glossary.md#fix), shipped as written | content files |

```text
skip-the-fluff/
├── settings.gradle.kts, build.gradle.kts, gradlew   the Gradle build
├── gradle/libs.versions.toml                       versions
├── app/                                            the one module
│   ├── build.gradle.kts
│   └── src/
│       ├── main/java/io/github/thomaswening/skipthefluff/shell/          one package per block
│       └── test/java/io/github/thomaswening/skipthefluff/architecture/   architecture tests
├── engine/fix-engine.js                            copied into the APK as assets/engine/
└── fixes/*.json                                    copied into the APK as assets/fixes/
```

Gradle copies `engine/*.js` and `fixes/*.json` into the [APK](glossary.md#apk)'s assets with the task `collectWebAssets`, comparable to `CopyToOutputDirectory`. Nothing else in those folders goes into the app.

### What you need

- Microsoft OpenJDK 21, with `JAVA_HOME` pointing at it, e.g. `C:/Program Files/Microsoft/jdk-21.0.13.21-hotspot`. Gradle runs on it, as MSBuild runs on the .NET SDK.
- The Android SDK, e.g. in `%LOCALAPPDATA%/Android/Sdk`, with platform 36. Gradle finds it through `ANDROID_HOME` or through a file `local.properties` in the repository root with the line `sdk.dir=C:/Users/<you>/AppData/Local/Android/Sdk`. `local.properties` is not committed.
- Node 22, only for the engine's type check and the [engine tests](#engine-tests). The Gradle build does not need it.

The first build downloads Gradle and every library, about 1 GB, into `GRADLE_USER_HOME` (by default `~/.gradle`). This is Gradle's counterpart of the NuGet package cache.

### Building and running the tests

```bash
./gradlew assembleDebug testDebugUnitTest
```

`assembleDebug` builds the debug APK, `app/build/outputs/apk/debug/skip-the-fluff-debug.apk`. The file carries the app's name, set by `archivesName` in `app/build.gradle.kts`, not Gradle's default `app-debug.apk`. `testDebugUnitTest` runs the unit tests, comparable to `dotnet test`. The test report is in `app/build/reports/tests/testDebugUnitTest/index.html`. In PowerShell, write `.\gradlew.bat` instead of `./gradlew`.

The [architecture tests](glossary.md#architecture-test) are unit tests too, written with Konsist, the Kotlin counterpart of NetArchTest. Each rule of the [architecture](architecture.md#dependency-rules) gets one test class named after the rule, in the package `architecture`. `NetworkAccessTest` is the pattern: it reads the production code and fails if any file outside the package `update` imports `java.net` or an HTTP library. A rule that has no test is not enforced.

### The debug build

A debug build is signed with the debug key committed in `app/debug.keystore`, not with the [signing key](glossary.md#signing-key) of the releases. Its application ID is `io.github.thomaswening.skipthefluff.debug` and its version ends in `-debug`, or in `-debug.` and a number when CI built it ([Version of a test build](#version-of-a-test-build)). So it installs next to a release. With the release's own ID it would block the release's updates, because Android refuses an update signed with another key. It is a separate app with its own sign-in and settings.

Every computer and every CI run signs with the same committed debug key. Android installs an update only if it is signed with the same key as the installed app. With the key the Android SDK creates anew on each computer, each CI run would sign differently. Each debug build from a pull request would then need the previous one uninstalled first, and the phone would lose its sign-in each time. The debug key is not a secret: its password is `android`, as for every debug key. The debug build's own application ID keeps it from ever replacing a release. `.gitignore` ignores every other keystore (`*.p12`, `*.jks`, `*.keystore`), so the release key cannot be committed by mistake ([ADR-0005](adr/0005-signing-key.md)).

| Installed debug build | New debug build | Result |
|---|---|---|
| signed with the committed key | from a newer CI run | installs over it; sign-in and settings stay |
| signed with the committed key | from an older CI run, or from a computer over a CI build | see [Version of a test build](#version-of-a-test-build) |
| signed with an earlier key (before 10 November 2026) | signed with the committed key | refused as an update: uninstall the old one first, once |
| any | a release | installs next to it, because the IDs differ |

The debug build alone has `ScreenDemoActivity`, which shows the screen of [REQ-048](requirements.md#req-048) without an old [WebView](glossary.md#webview), for the screenshots of a demo report. Start it on a running emulator with `adb shell am start -n io.github.thomaswening.skipthefluff.debug/io.github.thomaswening.skipthefluff.screens.ScreenDemoActivity`. A release has none of it.

To install it on the phone, let [Obtainium](glossary.md#obtainium) offer each new build ([Test-build release](#test-build-release)). For the build of one particular pull request, open the pull request and tap the link `skip-the-fluff-debug.apk` in its "Test build" section ([Test-build link](#test-build-link)), or build it locally. The link needs you signed in to GitHub in the phone's browser. Then copy it to the phone and open it there, as for any [sideloaded](glossary.md#sideloading) app.

### The version

The version is the line `versionName = "0.1.0" // x-release-please-version` in `app/build.gradle.kts`. Only [release-please](glossary.md#release-please) changes it, in the [release PR](glossary.md#release-pr). Its generic updater, listed under `extra-files` in `release-please-config.json`, rewrites the version on every line marked `x-release-please-version`. It is the `<Version>` of a `.csproj`.

The [version code](glossary.md#version-code) of a release is computed from it in the same file, by `versionCodeOf`: major × 1,000,000 + minor × 1,000 + patch. A debug build counts differently ([Version of a test build](#version-of-a-test-build)).

| `versionName` | Version code | Result |
|---|---|---|
| `0.1.0` | 1,000 | accepted |
| `0.2.1` | 2,001 | accepted |
| `1.0.0` | 1,000,000 | accepted |
| `0.1000.0` | none | the build fails: minor and patch must stay below 1,000 |
| `0.2` | none | the build fails: the version is not major.minor.patch |

### Version of a test build

**Every debug build from CI has a higher version than the one before, and Android refuses to go back.** Only the debug build counts this way. A release keeps the version code of [the version](#the-version).

| Built by | Version shown | [Version code](glossary.md#version-code) |
|---|---|---|
| CI run 123 of the [build workflow](#build-workflow) | `0.1.0-debug.123` | 1,123 |
| a computer | `0.1.0-debug` | 1,000 |
| any debug build before 22 December 2026 | `0.1.0-debug` | 1,000 |

CI's numbers start above 1,000 so that they install over the builds from before 22 December 2026.

| On the phone now | Installing CI run 122 | Installing CI run 123 | Installing a computer's build |
|---|---|---|---|
| **CI run 123** | refused: `INSTALL_FAILED_VERSION_DOWNGRADE` | installs | installs only with `./gradlew installDebug` or `adb install -r -d`, which allow it |
| **a computer's build** | installs | installs | installs |

Sign-in and settings stay in every case that installs. CI passes its run number to Gradle as `-PbuildNumber=123`. A rerun keeps the run's number, so it is not a new version. To go back to an older CI build, uninstall the test build first. That deletes its sign-in, its settings and its [fix record](#fix-record).

## Tools and checks

Five GitHub workflows check pull requests and `main`. Each workflow file's header links its section here. Two scripts are run by hand: the [microphone check](#microphone-check) on an emulator, and the reader of the [fix record](#fix-record) on a phone or an emulator.

```mermaid
flowchart LR
  pr["pull request<br/>opened or edited"] --> title["pr-title.yml"]
  pr --> docs["docs-check.yml"]
  pr --> build["build.yml"]
  title --> red["red: the pull request<br/>cannot be merged"]
  docs --> red
  build --> red
  push["merge to main"] --> rp["release-please.yml"]
  push --> build
  rp --> rpr["release PR<br/>opened or updated"]
  cron["Mondays 06:00 UTC<br/>or by hand"] --> weekly["docs-weekly.yml"]
  weekly --> issue["on failure: issue<br/>'Weekly docs check failed'"]
```

### PR-title check

`.github/workflows/pr-title.yml` runs [amannn/action-semantic-pull-request](https://github.com/amannn/action-semantic-pull-request) whenever a pull request is opened, edited, reopened or receives new commits. A red check blocks the merge.

**Rule: the pull request's title is a Conventional Commit.** The title becomes the commit on `main` when the pull request is squash-merged. release-please builds the version and the changelog from it, so a title it cannot read is lost from the changelog. The check reads only the title, not the branch's commits. The type must be one of the action's defaults: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore` or `revert`. The scope is optional.

| Title | Result | Why |
|---|---|---|
| `docs(requirements): v0.3, second elicitation pass` | accepted | type, scope and subject |
| `ci: add release-please and the docs check` | accepted | the scope is optional |
| `feat(fixes)!: rename the settings keys` | accepted | `!` marks a breaking change |
| `Requirements v0.3` | reported | no type |
| `feature: hide the app prompt` | reported | `feature` is not a type; write `feat` |
| `docs(requirements):v0.3` | reported | a space must follow the colon |

**When it fails:** edit the pull request's title on GitHub. The check runs again by itself. Nothing needs to be pushed.

### release-please

`.github/workflows/release-please.yml` runs [googleapis/release-please-action](https://github.com/googleapis/release-please-action) on every push to `main`, that is after every merge. Its settings are in `release-please-config.json`. The last released version is in `.release-please-manifest.json`. It checks nothing. It opens or updates the release PR, so a failure blocks no pull request.

When the release PR is merged, the same workflow creates the tag and the GitHub release.

**When it fails:** the run's log names the cause. The usual one is the repository setting "Allow GitHub Actions to create and approve pull requests" (Settings → Actions → General) being off. It was switched on by Claude on Thomas's instruction, 8 November 2026. A commit on `main` whose message is not a Conventional Commit is skipped without failing. It is then missing from the changelog, which can be fixed by editing the release PR's text before merging it.

### Build workflow

`.github/workflows/build.yml` runs on every pull request and on every push to `main`. It has four jobs. Three run side by side. The fourth, `test-build-release`, waits for the job `app` ([Test-build release](#test-build-release)). A red job blocks the merge.

```mermaid
flowchart LR
  pr["pull request or<br/>push to main"] --> app["job app:<br/>gradlew assembleDebug compileReleaseKotlin testDebugUnitTest,<br/>gradlew -p buildSrc test"]
  pr --> types["job engine-types:<br/>npm ci, npm run typecheck"]
  pr --> engineTests["job engine-tests:<br/>npm ci, npm test"]
  engineTests -->|"on failure"| engineResults["artifact engine-test-results"]
  app --> apk["artifact skip-the-fluff-debug.apk"]
  app -->|"on failure"| reports["artifact test-reports"]
  app -->|"pull requests"| link["Test build section<br/>in the description"]
  apk --> release["job test-build-release:<br/>APK in pre-release test-build"]
```

The job `app` sets up Microsoft OpenJDK 21 and Gradle, which caches the libraries between runs. Its build runs the [fix-file check](#fix-file-check). A second step, "Test the fix-file check", runs that check's own tests. It keeps the debug APK for 90 days as the artifact `skip-the-fluff-debug.apk`: the APK file itself, not a zip. When it fails, it keeps the test reports as `test-reports`. On a pull request it also writes the [test-build link](#test-build-link) into the description.

A new push to a pull request cancels the run still going for its older commit. Runs on `main` are never cancelled.

**Rule: the debug APK builds.** Kotlin that does not compile, a missing resource or a broken build file fails the job.

| Change | Result | Why |
|---|---|---|
| a Kotlin file that compiles | accepted | |
| a call to a function that does not exist | reported | compile error |
| `libs.okhttp` in `app/build.gradle.kts` without an entry in `gradle/libs.versions.toml` | reported | the catalog has no such entry |
| `versionName = "0.2"` | reported | `versionCodeOf` needs major.minor.patch |

**Rule: the release's Kotlin compiles too.** `app/src/release/` is not part of the debug build, so without `compileReleaseKotlin` a mistake there would show only at a release.

| Change | Result | Why |
|---|---|---|
| a function that both `app/src/debug/` and `app/src/release/` define | accepted | each build finds its own |
| a function used in `app/src/main/` that only `app/src/debug/` defines | reported | a release has no such function |

**Rule: every unit test passes, the architecture tests included.**

| Change | Result | Why |
|---|---|---|
| a file in `update` that imports `java.net.URL` | accepted | the network rule allows it there |
| a file in `shell` that imports `java.net.URL` | reported | `NetworkAccessTest`: only `update` may talk to the network |
| `addWebMessageListener` in `shell/FixEngineRegistration.kt` | accepted | `PageAccessTest`: the one file that registers the [fix engine](glossary.md#fix-engine) and its listener |
| `addDocumentStartJavaScript` in any other file, even in a comment | reported | `PageAccessTest`: only the fix engine acts on the page |
| `PixelCopy` in a file in `app/src/debug/` | accepted | `ScreenPictureTest`: the debug build may take pictures of the screen |
| `PixelCopy` in any other file, even in a comment | reported | `ScreenPictureTest`: a release takes none ([REQ-036](requirements.md#req-036)) |
| a unit test whose assertion fails | reported | |

**When it fails:** the log of the step "Build the debug APK and run the tests" names the file and line of a compile error. A failed test is named above `> Task :app:testDebugUnitTest FAILED`. An architecture test also names the rule and the files that break it, e.g. `Assert 'only the update package imports java_net or an HTTP library' was violated`. Download `test-reports` for the full report. Fix the code, not the test. A test changes only when its rule changed, which needs the ADR or the [architecture](architecture.md#dependency-rules) changed first.

**Running it locally:** see [Building and running the tests](#building-and-running-the-tests).

### Test-build link

`tools/pr_build_status.py` keeps a section "Test build" at the top of each pull request's description, so the APK to try is one tap away. The job `app` of the [build workflow](#build-workflow) calls it three times: when it starts, when the APK is uploaded and when a step fails. It runs only for pull requests from this repository: a fork's run may not change the description. A failure of the script fails the job and so blocks the merge.

```mermaid
flowchart LR
  start["job app starts"] --> building["⏳ Building abc1234 …"]
  building --> build{"build and tests"}
  build -- "pass" --> ready["✅ skip-the-fluff-debug.apk<br/>from abc1234, built 19 December 2026, 10:42 UTC"]
  build -- "fail" --> failed["❌ The build of abc1234 failed"]
```

**Rule: the description has exactly one test-build section, for the newest commit.** The script replaces the text between `<!-- test-build:start -->` and `<!-- test-build:end -->` and leaves the rest of the description alone. A newer push cancels the older run, so an older run cannot overwrite a newer status.

| Description before | Status | Description after |
|---|---|---|
| no test-build section | building | the section added at the top, the text below unchanged |
| a section saying "Building" | ready | the section with the APK link, the text around it unchanged |
| a section with an APK link | failed | the section saying "failed" with a link to the run |
| empty | building | only the section |
| `finished` given as the status | | refused: the status must be `building`, `ready` or `failed` |

**When it fails:** the step "Mark the test build as …" or "Link the test build" shows `gh`'s error. `HTTP 403` means the workflow lacks `pull-requests: write`. `HTTP 404` means the pull request number is wrong. If the section looks wrong, delete it from the description by hand: the next run writes a new one. A failure of the step "Test the test-build status script" names the broken test.

**Running it locally:** the tests run with `python -m unittest discover -s tools -p "test_*.py"`. The script itself needs a pull request and a token. Run it only against a test pull request, e.g. `GITHUB_REPOSITORY=thomaswening/skip-the-fluff python tools/pr_build_status.py building --pr 99 --commit abc1234 --run-url https://example.com`.

### Test-build release

**The [pre-release](glossary.md#pre-release) `test-build` holds the APK of the newest build, and only that one** (job `test-build-release` of the [build workflow](#build-workflow)).

Thomas's phone finds new builds by itself this way: [Obtainium](glossary.md#obtainium) watches GitHub releases, but cannot see the files attached to a workflow run. Decided by Thomas, 22 December 2026, after a trial in his project abendkasse.

The job runs after the job `app` succeeds, on every pull request from this repository and on every push to `main`. It creates the pre-release if it does not exist, replaces the APK and then sets the title and the notes. The title is exactly the APK's [version](#version-of-a-test-build), such as `0.1.0-debug.123`: Obtainium compares it with the version installed on the phone. The notes name the pull request and the commit, and say that the test build takes [pictures of the marks](#pictures-of-the-marks). The job is separate because it may write to the repository, which the job that runs Gradle and its plugins may not.

```mermaid
flowchart LR
  build["job app<br/>pull request or main"] --> ok{"APK built and<br/>tests passed?"}
  ok -- "no" --> keep["pre-release unchanged"]
  ok -- "yes" --> replace["APK in pre-release<br/>test-build replaced"]
  replace --> check["Obtainium sees<br/>another version"]
  check --> tap["Thomas taps Update"]
```

| Build | Pre-release |
|---|---|
| a push to a pull request | its APK replaces the one before, whichever pull request that came from |
| a merge to `main` | the APK of `main` replaces the one before |
| a rerun of the newest run | replaced by an APK of the same version, so Obtainium offers no update |
| a rerun of an older run | replaced by an older version, which Android refuses to install |
| a unit test fails | unchanged |
| an [engine test](#engine-tests) fails, the job `app` passes | replaced: like the [test-build link](#test-build-link), it follows the job `app` only |
| a pull request from a fork | unchanged |

**The newest build wins.** Read the notes in Obtainium before an update when several pull requests are open. A build from a branch without the newest fields of the local store drops their contents when it saves, e.g. the [fix record](#fix-record).

**The real releases are not affected.** [release-please](#release-please) skips a tag that is not a version number, and `test-build` is none. GitHub never calls a pre-release the latest release.

**Setting up the phone, once:**

1. Install [Obtainium](https://github.com/ImranR98/Obtainium/releases).
2. Add the app with the address `https://github.com/thomaswening/skip-the-fluff`. Before adding it, set:
   - "Include prereleases" on;
   - "Filter release titles by regex" to `-debug`;
   - "Version source" to "Version from release title".
3. Leave "Fallback to older releases" on, as it is by default.
4. In Obtainium's settings, set the background checking interval to 15 minutes, the shortest it offers. Leave "Enable background silent installs" off, so that no build is installed without a tap.

The title filter matters from the first real release on. Obtainium takes the release published last, and `test-build` keeps the date of its creation. Without the filter it would offer the real release, which is a different app. With the filter it passes over a title such as `v0.1.0`, and "Fallback to older releases" lets it go on to the test build.

**When it fails:** the pull request's own "Test build" link still works.

| What you see | Cause and fix |
|---|---|
| `HTTP 403` | the job lacks `contents: write` |
| `Artifact not found` | the APK's name in the job `app` and `APK_NAME` in this job differ |
| the job shows as "Cancelled" | a newer build was waiting for the pre-release too and took its place: nothing to do |
| the pre-release has no APK | a run was cancelled between deleting the old APK and uploading the new one: the next build fills it, or rerun the job |
| the step "Read the APK's version" fails | Gradle's `output-metadata.json` next to the APK has changed its layout: correct the path in that step |
| Obtainium: "Could not find a suitable release" | "Include prereleases" or "Fallback to older releases" is off, or the title filter is misspelt |
| Obtainium offers a version without `-debug` | the title filter is empty |
| Obtainium offers no update although the pre-release has a newer version | "Version source" is not "Version from release title" |
| the pre-release itself looks wrong | delete it and its tag `test-build` on GitHub: the next build creates both again |

The tag stays on the commit it was created from. Only the notes say which commit the APK was built from.

**Running it locally:** it cannot run locally, since it changes the pre-release. To build the APK as CI does, run `./gradlew assembleDebug -PbuildNumber=123`.

### Fix-file check

The task `checkFixFiles` in `app/build.gradle.kts` checks every file in `fixes/` before `collectWebAssets` copies it into the [APK](glossary.md#apk), as [ADR-0002](adr/0002-fix-engine.md) (point 5) decided: a malformed [fix](glossary.md#fix) fails the build, not the phone. It runs in every build, locally and in the job `app` of the [build workflow](#build-workflow), and needs no Node ([ADR-0006](adr/0006-structure-and-build.md), point 2). The rules are in `buildSrc/src/main/kotlin/FixFileCheck.kt`, its tests in `buildSrc/src/test/kotlin/FixFileCheckTest.kt`.

What it cannot check: whether a selector is valid CSS, and whether a fix matches [the website](glossary.md#the-website). The [engine tests](#engine-tests) check the first in a browser. Only the [reference device](glossary.md#reference-device) checks the second ([REQ-034](requirements.md#req-034)).

**Rule: every fix file has the fields of [ADR-0002](adr/0002-fix-engine.md) (point 3), with values the engine can use.**

| File | Result | Why |
|---|---|---|
| `req-005-app-prompt.json` with `requirement`, `disputed`, `markers` and `action`, well-formed | accepted | |
| text that is not JSON, e.g. a missing closing brace | reported | `not valid JSON` |
| `"marker"` instead of `"markers"` | reported | `unknown fields: marker` and `missing fields: markers` |
| `"requirement": "REQ-099"` | reported | the requirement is not defined in `docs/requirements.md` |
| `req-006-app-prompt.json` with `"requirement": "REQ-005"` | reported | the file name must start with the requirement's number |
| `app-prompt.json` | reported | the file name must look like `req-005-app-prompt.json` |
| `"action": "press"` | accepted | the engine has built `hide`, `press` and `endAudio` |
| `"action": "swipe"` | reported | `action must be one of: hide, press, endAudio` |
| `"markers": []`, or a [marker](glossary.md#marker) with an empty `selector` or `text` | reported | a fix needs at least one marker, each with a selector |
| `"disputed": "false"` | reported | must be `true` or `false`, not text |

**Rule: only a fix for [REQ-010](requirements.md#req-010) ends a sound, and it says which sound and what to cover** ([ADR-0008](adr/0008-ending-audio.md), point 6).

| File | Result | Why |
|---|---|---|
| `"action": "endAudio"` for [REQ-010](requirements.md#req-010) with `audio` and `cover` | accepted | |
| the same with `"waitingIndicator": true` | accepted | the field may be left out |
| `"action": "endAudio"` for another requirement | reported | [REQ-012](requirements.md#req-012) allows it for a listening [lesson](glossary.md#lesson)'s intro and outro only |
| `endAudio` without `audio` or `cover`, or with an empty one | reported | the engine would not know which sound, or what to cover |
| `audio`, `cover` or `waitingIndicator` with `hide` or `press` | reported | `unknown fields` |
| `"visible": true` or `"visible": false` in a marker of any fix | accepted | the element must be visible, or on the page but invisible |
| `"visible": "no"` | reported | must be `true` or `false`, not text |

**Rule: where there is a fix, there are [exercise](glossary.md#exercise) markers.**

| `fixes/` holds | Result | Why |
|---|---|---|
| no files | accepted | |
| a fix and `exercise-markers.json` with at least one marker | accepted | |
| a fix without `exercise-markers.json` | reported | without exercise markers no fix may act ([REQ-012](requirements.md#req-012)) |
| `exercise-markers.json` holding `[]` | reported | the guard would see no exercise |
| `lesson-markers.json` with at least one marker | accepted | it is no fix, so it needs no [test page](glossary.md#test-page) and no requirement |
| `lesson-markers.json` holding `[]` | reported | no [lesson](glossary.md#lesson) would ever be seen ([REQ-013](requirements.md#req-013)) |

**When it fails:** the build stops at `> Task :app:checkFixFiles FAILED` with one line per problem, each naming the file, e.g. `req-005-app-prompt.json: action must be one of: hide, press, endAudio`. Correct the fix file. A rule changes only when [ADR-0002](adr/0002-fix-engine.md) changes first. When `./gradlew -p buildSrc test` fails, the check's own code is broken: its log names the failed test.

**Running it locally:** every `./gradlew assembleDebug` runs it. Its tests:

```bash
./gradlew -p buildSrc test
```

### Engine type check

The job `engine-types` of the [build workflow](#build-workflow) runs TypeScript's compiler over `engine/fix-engine.js` without producing anything (`tsc` with `checkJs` and `noEmit`, set in `engine/tsconfig.json`). It reads the types from the JSDoc comments, e.g. `@typedef` and `@type`. It works like a Roslyn analyser with warnings treated as errors. The TypeScript version is pinned in `engine/package.json` and `engine/package-lock.json`.

**Rule: the engine type-checks in strict mode.**

| Code | Result | Why |
|---|---|---|
| `action: "hide"` in a value of type `Fix` | accepted | `action` is `"hide"`, `"press"` or `"endAudio"` |
| `action: "hid"` | reported | `Type '"hid"' is not assignable to type '"hide" \| "press" \| "endAudio"'` |
| `document.querySelector("a").click()` | reported | `Object is possibly 'null'`: check the result first |
| `const link = document.querySelector("a"); if (link) link.click();` | accepted | the check rules out `null` |
| a function parameter without a JSDoc `@param` type | reported | strict mode forbids an implicit `any` |

**When it fails:** each finding is one line, `fix-engine.js(line,column): error TSnnnn: <what is wrong>`. Correct the code or its JSDoc type. Do not switch off `strict` or add `// @ts-ignore`.

**Running it locally** needs Node 22:

```bash
cd engine && npm ci && npm run typecheck
```

### Engine tests

The job `engine-tests` of the [build workflow](#build-workflow) runs the tests of the [fix engine](glossary.md#fix-engine) and its [exercise guard](glossary.md#exercise-guard), as [ADR-0007](adr/0007-testing-fixes.md) decided. The runner is Playwright Test, Microsoft's browser-automation library, here for Node instead of .NET. It drives Chromium headless, without a window. The job downloads Chromium, about 150 MB. Playwright's version is pinned in `engine/package.json` and `engine/package-lock.json`.

```mermaid
flowchart LR
  channel["init script 1:<br/>stand-in for the app,<br/>records messages"] --> engine["init script 2:<br/>fix-engine.js,<br/>wrapped as the app wraps it"]
  engine --> page["test page from<br/>engine/test/pages"]
  page --> assertions["test: element hidden or shown,<br/>messages sent"]
```

Each test loads a [test page](glossary.md#test-page) from `engine/test/pages/`. Before the page's content, `page.addInitScript` runs two scripts, in the order the app's [WebView](glossary.md#webview) will: a stand-in for the app's end of the message channel, then the engine with its configuration. `engine/test/engine-harness.js` does this, and every test uses it. The tests are in `engine/test/fix-engine.spec.js`. Each title names the requirement it checks, which the [docs check](#docs-check) verifies.

**Rule: no fix acts while an [exercise](glossary.md#exercise) is visible** ([REQ-012](requirements.md#req-012)).

| Page | Result | Why |
|---|---|---|
| a fix's [markers](glossary.md#marker) match, no exercise | the fix hides its element | |
| a fix's markers match, a visible exercise | nothing is hidden | the guard |
| the exercise inside an ancestor with `display: none`, with `visibility: hidden`, or of size zero | the fix acts | the exercise counts as hidden |
| an exercise appears after the fix acted | a new match stays shown | the guard |
| that exercise is removed again | the new match is hidden | the guard lets fixes act again |
| an element with the marker's selector but other text | stays shown | every marker must match, text included |
| the HTML arrives in two parts, a fix's markers in the first, the exercise in the second | nothing is hidden or clicked, before or after the second part | no fix acts while the page's HTML is still arriving, since an exercise further down may be missing |
| the same without an exercise, the second part adding no element | the fix acts once the HTML is complete | the end of the HTML starts a check of its own |
| a script adds a fix's control and an exercise to the loaded page together | nothing is clicked | the engine checks after the script's step, when both are there |

"Still arriving" means that the browser's `document.readyState` is `loading`. The helper `openFirstPartWithEngine` in the harness serves such a page from the computer itself and holds back its second part.

**What the guard cannot see:** IF a script on the loaded page adds a fix's screen first and an exercise in a later step, THEN the fix acts in between. At that moment the page shows a [non-exercise screen](glossary.md#non-exercise-screen) and no exercise, just as it does after a lesson, so the engine cannot tell the two apart. From the exercise's arrival on, no fix acts.

**Rule: a broken fix leaves [the website](glossary.md#the-website) unchanged and stops no other fix** ([REQ-025](requirements.md#req-025), [REQ-042](requirements.md#req-042)).

| Fix | Result | Why |
|---|---|---|
| one marker matches nothing | nothing is hidden | all markers must match |
| a marker with an invalid selector | nothing of it is hidden; "fix failed" is sent once, with `SyntaxError` and no page content | the fix is switched off for the page |
| a failing fix beside a working one | the working one still acts | each fix runs in its own error handler |

**Rule: a `press` fix clicks its one control once, and only when it is sure which control that is** ([REQ-012](requirements.md#req-012), [ADR-0007](adr/0007-testing-fixes.md), point 1). A click recorder, installed before the engine, counts the clicks each element receives.

| Page | Result | Why |
|---|---|---|
| the fix's markers match one control | the control is clicked once, however often the page changes afterwards; "fix took effect" is sent once | the website keeps a closed sheet on the page, so a second click must not follow |
| the first marker matches two controls | nothing is clicked, nothing sent | the control is not identified with confidence |
| a visible exercise | nothing is clicked | the guard |
| the control hidden by a `hide` fix | it is still clicked once | a hidden screen's close control must still reach the website |
| two fixes name the same control, each for its own screen | each fix clicks it once, when its own screen shows | the website moves through the screens after a lesson with one continue button |
| a new control comes while the screen the fix clicked for is still on the page | the new control is not clicked | at the end of a [story](glossary.md#lesson) a passed screen stays on the page, and the new control belongs to a later screen |
| the fix's screen comes anew with a new control | the new control is clicked once | the same screen comes after a later [lesson](glossary.md#lesson) |

The screen is what the fix's [markers](glossary.md#marker) after the first one match. `engine/test/story-end.spec.js` checks the end of a story with all real fixes: both of the story's buttons, no press while the story runs, and none for an unknown screen.

**Rule: an `endAudio` fix ends only the sound of its own screen, and shows the screen again whenever something does not fit** ([REQ-010](requirements.md#req-010), [REQ-012](requirements.md#req-012), [ADR-0008](adr/0008-ending-audio.md)). `engine/test/req-010-listening-lesson.spec.js` plays a made-up listening lesson with silent sounds. One player, which is not on the page, plays them all, and the page moves on when a sound ends, as on the website.

| Situation | Result | Why |
|---|---|---|
| the intro or the outro, the page changing 300 ms before to 100 ms after the sound starts | less than 0.2 seconds are heard, counted from when both are there; "fix took effect" is sent | the website does not start both at the same moment |
| a clip, at the same delays | heard in full, nothing sent | |
| a clip with an empty or a full progress bar, or with an invisible control bar | heard in full | one of the two signs is enough to protect it |
| a clip whose control bar appears 20 ms late | heard in full | the signs must hold for 50 ms |
| a clip that starts while the page still shows the intro | heard in full | the 50 ms count from the sound's start at the earliest |
| an exercise's sound that plays on into the outro | heard in full | another address |
| a sound started during an exercise, or resumed in its middle | heard in full | the guard; not a start |
| the first clip after an ended intro, in the same player | heard in full, not muted, volume and speed unchanged | |
| the drawing | covered from before the intro's sound until the first exercise is over; shown in the first clip and on an unknown screen | |
| an intro without a sound, or whose sound cannot jump to its end | shown after 1 second, the sound left alone | |
| after the outro | the waiting indicator shows, lets taps through, and goes with the next screen or after 10 seconds | |
| an invalid selector in `cover`, or a player that refuses the jump | the sound plays, the screen shows, "fix failed" is sent | [REQ-025](requirements.md#req-025) |
| both fixes switched off | the browser's own `play` is in place | [REQ-018](requirements.md#req-018) |

**Rule: the engine tells the app when a lesson starts and ends** ([REQ-013](requirements.md#req-013), [REQ-037](requirements.md#req-037)). A lesson is shown while any marker of `fixes/lesson-markers.json` matches a visible element. The tests are in `engine/test/lesson-state.spec.js`.

| Page | Messages | Why |
|---|---|---|
| a visible lesson marker from the start | "lesson started", once | |
| no lesson marker | none | |
| a lesson marker inside an ancestor with `display: none` | none | a hidden marker is no lesson |
| the lesson marker removed | "lesson started", then "lesson ended" | |
| a new exercise while the lesson marker stays | "lesson started", once | the state did not change |
| a lesson marker added after the page loaded | "lesson started" | |
| a lesson marker in the first part of the HTML, the rest still arriving | "lesson started", at once | the message touches nothing on the page, and a later change corrects it |
| `lesson-markers.html` with the real `fixes/lesson-markers.json` | "lesson started" | keeps the test page and the markers in step |
| `lesson-markers-story.html` with the real `fixes/lesson-markers.json` | "lesson started" | a story counts as a lesson |


**Rule: every [fix](glossary.md#fix) has a [test page](glossary.md#test-page) and passes the four generated cases** ([ADR-0007](adr/0007-testing-fixes.md), point 3). `engine/test/fixes.spec.js` reads every file in `fixes/` and runs, on `engine/test/pages/<fix>.html`, with the real exercise markers from `fixes/exercise-markers.json`. In the cases where an `endAudio` fix must do nothing, a sound of its address plays on and nothing is covered:

| Case | Expected | Why |
|---|---|---|
| no page `engine/test/pages/<fix>.html` | reported | a fix without a test page cannot merge |
| a `hide` fix switched on | every element its first [marker](glossary.md#marker) matches is hidden; "fix took effect" is sent | the fix acts |
| a `press` fix switched on | the one element its first marker matches is clicked once, nothing else is; "fix took effect" is sent | the fix acts |
| an `endAudio` fix switched on, and a sound of its address started | the sound jumps to its end, the elements in `cover` are transparent; "fix took effect" is sent | the fix acts |
| the same page with the exercise of `engine/test/pages/exercise-markers.html` added | nothing hidden, nothing clicked, nothing sent | [REQ-012](requirements.md#req-012) |
| the page without what one marker matches, for each marker in turn | nothing hidden, nothing clicked, nothing sent | all markers must match ([REQ-025](requirements.md#req-025)) |
| the fix switched off | nothing hidden, nothing clicked, nothing sent | [REQ-018](requirements.md#req-018) |
| `exercise-markers.html` | every exercise marker matches in it | keeps the exercise page and the markers in step |

A fix with a special situation adds hand-written tests in a file of its own, e.g. `engine/test/req-005-app-prompt.spec.js`. `press` and its test come with the first fix that needs one ([roadmap](roadmap.md#phase-2-fix-engine-and-first-fix)).

Each test page starts with a comment saying which screen it stands for, when it was observed and how: in the WebView's DevTools on the [reference device](glossary.md#reference-device) (`chrome://inspect`). It holds only the elements, attributes and marker texts the fix reads, plus decoys. Never Duolingo's styles, scripts or other text ([ADR-0007](adr/0007-testing-fixes.md), point 2).

**When it fails:** the log of the step "Run the engine tests" names each failed test with its title, e.g. `REQ-012: no fix acts while an exercise is visible`, and the assertion that failed, e.g. `expect(locator).toBeVisible() failed`. Download `engine-test-results` for the details. Fix the engine, not the test. A test changes only when its rule changed, which needs [ADR-0002](adr/0002-fix-engine.md) or [ADR-0007](adr/0007-testing-fixes.md) changed first.

**Running it locally** needs Node 22. The second command downloads Chromium once:

```bash
cd engine && npm ci
```

```bash
cd engine && npx playwright install chromium
```

```bash
cd engine && npm test
```

### Docs check

`tools/check_docs.py` checks the documents for drift: broken links and anchors, requirement IDs that do not exist, ADRs out of step with their index, Mermaid diagrams that do not render, the requirements' version line, and terms that are not linked to the glossary. It is a copy of the checker in Thomas's claude-config repository (the `project-docs` skill), whose documentation describes every rule with its cases. `head -1 tools/check_docs.py` shows which version this copy is.

It runs in two workflows:

- `.github/workflows/docs-check.yml`, on every pull request, with `--base` set to the pull request's base branch. Every `error:` line blocks the merge. The glossary rules look only at the files the pull request changes.
- `.github/workflows/docs-weekly.yml`, on Mondays at 06:00 UTC on `main` and by hand (Actions → docs-weekly → Run workflow), with `--main`. It also checks every external link with [lychee](https://github.com/lycheeverse/lychee). On failure it opens the issue "Weekly docs check failed", or comments on the one still open. Whoever works on the project next fixes the findings in a pull request and closes the issue.

**When it fails:** each finding is one line, `error: <file>:<line>: <what is wrong>`. The usual fixes:

| Message | Fix |
|---|---|
| `link to missing file`, `link to missing anchor` | point the link at the file or heading as it is now; never change a glossary anchor to fix a link |
| `mentions REQ-nnn, which is not defined` | correct the ID, or define the requirement |
| `changed but its Version line did not`, `revision history has no new or changed row` | raise `Version:` in `requirements.md` and add a row to its revision history |
| `first use of 'X' is not linked to the glossary` | link that first use, e.g. `[APK](glossary.md#apk)` |
| `'X' looks like a term but is not in the glossary` | add a glossary entry, or a line with a reason to `docs/glossary-ignore.txt` for general vocabulary |
| `Mermaid diagram does not parse` | quote every node label, e.g. `a["f(x)"]`, and render the diagram again |

A glossary word used in its everyday sense is exempted where it occurs: `<!-- glossary-ignore: word -->` in that paragraph or list item.

**External links** (weekly only) follow one rule: every external link in `README.md` and `docs/` answers with a success status. A link whose site refuses automated clients is exempted by a line in `.lycheeignore` with the reason and the date it was checked in a browser. It is then checked by hand only.

| lychee reports | Fix |
|---|---|
| `[404]`, or a host that does not resolve | the page is gone: link its new address or an archived copy, e.g. on the Wayback Machine |
| `[403]` or `[429]` for a page that loads in a browser | the site blocks automated clients: add its address to `.lycheeignore` with the reason and the date |
| `[403]` or `[429]` for a page that does not load in a browser either | the page is gone: treat it as a 404 |
| the step fails before any link is checked, e.g. `curl` exit 22 while installing lychee | a download hiccup, not a finding: run the workflow again by hand and close the issue if it passes |

**Running it locally** needs Python 3. Node's `npx` is needed for the Mermaid check. Without it, the check is skipped locally with a note.

```bash
python tools/check_docs.py . --base origin/main --source "*.kts" "app/*.kts" "gradle/*.toml" "app/src/main/**/*.kt" "app/src/main/**/*.xml" "app/src/debug/**/*.kt" "app/src/debug/**/*.xml" "buildSrc/*.kts" "buildSrc/src/main/**/*.kt" "engine/*.js" "tools/*.mjs" --tests "app/src/test/**/*.kt" "app/src/androidTest/**/*.kt" "buildSrc/src/test/**/*.kt" "engine/test/*.js" --markdown "fixes/*.md" --repo-url https://github.com/thomaswening/skip-the-fluff
```

The globs are the same as in `docs-check.yml`. `--source` and `--tests` name the code whose links into `docs/` and whose requirement and ADR IDs are checked. A test that names a requirement ID that does not exist fails the check, e.g. `names REQ-099, which is not defined`. An ID in a code comment without a link to its definition is a warning.

### Microphone check

`tools/ask_microphone.mjs` asks for the microphone from inside the app's [WebView](glossary.md#webview), exactly as a speaking [exercise](glossary.md#exercise) does, and prints the answer [the website](glossary.md#the-website) receives. It checks [REQ-038](requirements.md#req-038) and [REQ-049](requirements.md#req-049) on an Android emulator without finding a speaking exercise first. It is run by hand. No workflow runs it, so it blocks nothing.

**When to run it:** before merging a pull request that changes the wiring between the website and Android's permission. The decisions themselves (grant, ask the learner, refuse, show the bar) are unit tests in `PermissionBridgeTest.kt`, which the [build workflow](#build-workflow) runs on every pull request. What the unit tests cannot reach is whether the WebView asks, Android's dialog appears and its answer reaches the page. The check is due when a pull request changes one of these:

- the permission code in `MainActivity.kt`: `DeviceRequestClient`, `microphoneDialog`, `answerWebsite` or the bar;
- `RECORD_AUDIO` or `MODIFY_AUDIO_SETTINGS` in `AndroidManifest.xml`;
- the WebView's settings in `createWebView`;
- `compileSdk` or `targetSdk` in `app/build.gradle.kts`, because a new Android version may change how permissions are asked.

Other pull requests, such as a [fix](glossary.md#fix), navigation or documents, do not need it.

The script talks to the WebView through its DevTools socket, the same connection Chrome's `chrome://inspect` uses (comparable to attaching Visual Studio's debugger to a running process). A debug build allows the connection. A release does not. `adb forward` makes the socket reachable on the computer's port 9222. The script sends one `Runtime.evaluate` with `awaitPromise`, which runs `navigator.mediaDevices.getUserMedia({ audio: true })` in the page and waits for its answer.

```mermaid
flowchart LR
  script["ask_microphone.mjs"] -->|"127.0.0.1:9222"| forward["adb forward"]
  forward --> socket["WebView DevTools socket<br/>webview_devtools_remote_&lt;pid&gt;"]
  socket --> page["page: getUserMedia"]
  page --> bridge["permission bridge"]
  bridge --> dialog["Android's dialog<br/>(or none after two refusals)"]
  dialog -->|"answer"| page
  page -->|"granted or NotAllowedError"| script
```

**Rule: the website receives the learner's answer. After two refusals the bar of [REQ-049](requirements.md#req-049) appears.** The script prints `granted` and exits with 0, or prints the error's name and exits with 1. It exits with 2 when it cannot ask at all: nothing listens on the port, the WebView shows no page, or no answer came within 120 seconds.

| Permission before the run | What you do | Prints | On screen |
|---|---|---|---|
| reset (see below) | tap "While using the app" | `granted` | Android's dialog, then nothing |
| reset | tap "Don’t allow" | `NotAllowedError` | Android's dialog, then nothing |
| refused once | tap "Don’t allow" | `NotAllowedError` | Android's dialog, then the bar of [REQ-049](requirements.md#req-049) |
| refused twice | nothing | `NotAllowedError` | no dialog; the bar, unless it was shown since the app started |
| allowed | nothing | `granted` | nothing |

After the second refusal Android will not show its dialog again, so the bar appears at once. From then on Android refuses by itself.

**Running it** needs the debug build installed on a running emulator, `adb` from the Android SDK's `platform-tools`, and Node 22. In Git Bash:

```bash
export MSYS_NO_PATHCONV=1
PKG=io.github.thomaswening.skipthefluff.debug
adb install -r -d app/build/outputs/apk/debug/skip-the-fluff-debug.apk
adb shell am start -n $PKG/io.github.thomaswening.skipthefluff.shell.MainActivity
adb forward tcp:9222 localabstract:webview_devtools_remote_$(adb shell pidof $PKG | tr -d '\r')
node tools/ask_microphone.mjs
```

`export MSYS_NO_PATHCONV=1` comes first. Without it, Git Bash rewrites every argument that starts with `/` into a Windows path before `adb` sees it, so `/sdcard/window.xml` arrives on the emulator as `C:/Program Files/Git/sdcard/window.xml`. PowerShell does not rewrite paths. The socket's name ends in the app's process ID, so the `adb forward` line is repeated after every start of the app. `tr -d '\r'` removes the line ending that `adb shell` adds on Windows.

**Resetting the permission** to "never asked" before a run, so that Android shows its dialog again and forgets earlier refusals:

```bash
adb shell pm revoke $PKG android.permission.RECORD_AUDIO
adb shell pm clear-permission-flags $PKG android.permission.RECORD_AUDIO user-set user-fixed
adb shell am force-stop $PKG
```

`revoke` takes the permission away. `clear-permission-flags` forgets the refusals: `user-set` marks one refusal, `user-fixed` two. Revoking a permission ends the app, so it is started and forwarded again afterwards.

**Tapping "Don’t allow" from the command line**, while the script waits for an answer in another shell: dump the screen's views, find the button's bounds and tap their middle. The button's text has a typographic apostrophe, `’`, not `'`.

```bash
adb shell uiautomator dump /sdcard/window.xml
adb shell cat /sdcard/window.xml | grep -o 'text="Don’t allow"[^>]*bounds="[^"]*"'
```

The output ends in e.g. `bounds="[133,1412][947,1559]"`, the button's left, top, right and bottom edges. Tap the middle:

```bash
adb shell input tap 540 1485
```

**When it fails:** `cannot run: nothing answers on http://127.0.0.1:9222/json/list` means the app is not running or the forward points at an old process ID. Start the app and repeat the `adb forward` line. `no answer within 120 s` means Android's dialog stayed open. A `NotAllowedError` where `granted` was expected means the permission was not reset or not allowed: run the reset above.

### Fix record

`tools/read_fix_record.py` prints the record that the app keeps on the phone: what each [fix](glossary.md#fix) did ([REQ-042](requirements.md#req-042)) and the learner's marks ([REQ-036](requirements.md#req-036)). It is used to count the occasions of a check ([how a check is recorded](manual-verification.md#how-a-check-is-recorded)). It is run by hand. No workflow runs it, so it blocks nothing.

```mermaid
flowchart LR
  engine["fix engine"] -->|"four messages"| record["fix record"]
  button["flag button"] -->|"mark"| record
  subgraph phone["phone, the app's private storage"]
    record --> file[("files/datastore/store.json")]
  end
  file -->|"adb, run-as:<br/>debug build only"| script["read_fix_record.py"]
```

**Running it** needs Python 3.11 or later, `adb` from the Android SDK's `platform-tools` and the debug build on a connected phone with USB debugging switched on:

```bash
python tools/read_fix_record.py --since 2026-12-22
```

`--since` leaves out earlier days. `--serial` picks the device when several are connected, by the serial number `adb devices` lists. The output has one line per event and mark, in time order (an invented example):

```text
2026-12-22 14:16:10  lesson started
2026-12-22 14:20:31  lesson ended
2026-12-22 14:20:44  fix took effect  req-050-daily-quests
2026-12-22 14:20:44  fix took effect  req-050-daily-quests-continue
2026-12-22 14:20:52  MARK             dailyQuests
```

| Line | Meaning |
|---|---|
| `lesson started`, `lesson ended` | The lesson's close control came on screen or left it. A lesson the learner quit ends too. A page loaded anew during a lesson gives no `lesson ended`. |
| `fix took effect` | The fix hid or pressed something it had not acted on before. |
| `FIX FAILED` | The fix threw an error and is off until the page is loaded again. The kind of error follows, e.g. `TypeError`. |
| `MARK` | The learner tapped the flag button, or "Mark a problem" in the menu. Behind it stands what they said was wrong, or `(no answer)`, and then the fixes that had failed at any time before. The answers are listed in `store/MarkAnswer.kt`. An answer can be added or changed later in the list of marks. A mark the learner deleted is not shown. |

**Without the script,** the file itself can be read with `adb exec-out run-as io.github.thomaswening.skipthefluff.debug cat files/datastore/store.json`. Android's `run-as` runs a command as the app, which is the only way into the app's private storage. It works for a debug build only, so nobody can read a release's record this way.

**What the file holds:** times, names of fixes, names of error types, lesson counts, the answers chosen from the fixed list and the settings the learner changed. It never holds page content or account data. The [pictures](#pictures-of-the-marks) of a debug build are separate files. It keeps the newest 2,000 events and the newest 100 marks (`store/FixRecord.kt`). Uninstalling the app deletes it. An update keeps it.

**When it fails:** `no devices/emulators found` means that no phone is connected or USB debugging is off. `more than one device/emulator` asks for `--serial`. `unauthorized` means the phone waits for its own question about USB debugging to be answered. `run-as: unknown package` means the debug build is not installed. `No such file or directory` means nothing has been recorded since the app was installed: the first lesson or mark creates the file. `adb not found` asks for `ANDROID_HOME` to be set to the SDK's folder. A failure of the build workflow's step "Test the test-build status script" can also name a test of this script.

#### Pictures of the marks

The debug build takes a picture of what the app shows at each mark, before the pop-up opens ([REQ-036](requirements.md#req-036)). It keeps them in its private storage, in `files/mark-pictures/`, one `.jpg` file per mark. A release takes none. With `--pictures`, the script also copies them from the phone:

```bash
python tools/read_fix_record.py --since 2026-12-22 --pictures
```

The pictures go to `mark-pictures/` in the repository's root, which git ignores. `--pictures <folder>` picks another folder. Each mark's line then ends with the name of its picture, or with `(no picture)` if there is none:

```text
2026-12-22 14:20:52  MARK             dailyQuests; 2026-12-22T14-20-52+01-00.jpg
2026-12-22 14:31:07  MARK             stuck; (no picture)
pictures copied to C:\Users\you\skip-the-fluff\mark-pictures: 1
```

- **Which mark a picture belongs to.** Its name is the mark's time, with `-` for each `:`, which Windows does not allow in file names. Two marks never share a time: a second mark within the same second is recorded one second later.
- **What a picture shows.** The app's own window only, with the flag button: no status bar, no notification, no pop-up.
- **When it is deleted.** "Delete mark" in the pop-up deletes the picture with the mark. After a deletion in the list of marks, the picture goes once the learner has left the list, because "Undo" could still bring the mark back. When the oldest of 100 marks is dropped, its picture goes too. Uninstalling the app deletes them all. Copies on the computer stay until someone deletes them.
- **When there is none.** The mark was taken with a build before this one, or the picture could not be taken or saved. The phone's log then says why, under the tag `SkipTheFluff`.

**The pictures never enter the repository, a pull request or CI.** They can show the learner's profile and friends' names, and the repository is public. Delete the copies once they have been looked at. The script refuses a folder that git would commit:

| Folder | Result | Why |
|---|---|---|
| none named | accepted | `.gitignore` lists `/mark-pictures/` |
| a folder outside any repository | accepted | git does not see it |
| `docs/pictures` | refused: `no pictures copied: git does not ignore …` | the next commit could include it |

### Instrumented test

`app/src/androidTest/.../shell/FixEngineWiringTest.kt` checks the wiring between the app and the [fix engine](glossary.md#fix-engine) in the real [WebView](glossary.md#webview), as [ADR-0007](adr/0007-testing-fixes.md) (point 5) decided. It is an [instrumented test](glossary.md#instrumented-test): Gradle installs the app and a test APK on an emulator and runs the test inside the app, as a UI test drives the real WebView2 control. It is run by hand. No workflow runs it, so it blocks nothing by itself.

```mermaid
flowchart LR
  test["FixEngineWiringTest"] -->|"registerFixEngine,<br/>the app's own code"| webView["real WebView<br/>on the emulator"]
  test -->|"serves the test page<br/>from inside the test"| webView
  webView --> engine["fix-engine.js<br/>from the APK's assets"]
  engine -->|"fixTookEffect,<br/>through the message listener"| test
```

The test registers the engine shipped in the APK with one made-up [fix](glossary.md#fix), exactly as the app does. It answers the page's address with a small page of its own from inside the test, so it touches no network. The unit tests check the rest on every pull request: the origins, how a message becomes an event or is dropped, and the feature check of [REQ-048](requirements.md#req-048).

**When to run it:** before merging a pull request that changes the wiring. The test is due when a pull request changes one of these:

- `shell/FixEngineRegistration.kt`, or the call to it in `MainActivity.kt`;
- `bridge/FixEngineScript.kt` or `bridge/EngineMessage.kt`, e.g. a new message type;
- how `fix-engine.js` finds its channel or sends a message;
- `androidx-webkit` in `gradle/libs.versions.toml`;
- `compileSdk`, `targetSdk` or `minSdk` in `app/build.gradle.kts`.

A new fix, a change to the engine's guard or actions, navigation or documents do not need it. The [engine tests](#engine-tests) cover those.

**Rule: the engine runs on the website's origins and its messages reach the app.**

| Page | Expected | Why |
|---|---|---|
| a page at `https://www.duolingo.com/…` whose element the test fix hides | "fix took effect" for the test fix arrives within 20 seconds | the engine and the listener are registered for `https://*.duolingo.com` |
| the same page at `https://example.com/…` | no message within 5 seconds | the engine runs on the website's origins only |
| a page at `https://www.duolingo.com/…` with a visible lesson marker | "lesson started" arrives within 20 seconds | the lesson state reaches the app |
| the first page, reloaded after the script was exchanged for one with another test fix | "fix took effect" for the other test fix only | a change of the settings takes effect ([REQ-018](requirements.md#req-018)) |
| none: the shipped script with only the streak screen switched on | it holds the two streak fixes and no other | switched-off fixes are left out ([REQ-018](requirements.md#req-018)) |

**When it fails:** Gradle names the failed test above `> Task :app:connectedDebugAndroidTest FAILED`. The report is in `app/build/reports/androidTests/connected/debug/index.html`. A missing message on the website's page means the engine did not run, or its message was dropped: check the origins in `bridge/FixEngineScript.kt` and `parseEngineMessage` against what `fix-engine.js` sends. A message on the other site means the origins are too wide. `No connected devices!` means the emulator is not running.

**Running it** needs the Android SDK's emulator with the virtual device `stf-test` and `adb` from `platform-tools`. Start the emulator first and wait until it shows its home screen:

```bash
"$ANDROID_HOME/emulator/emulator" -avd stf-test
```

Then, in a second shell:

```bash
ANDROID_SERIAL=emulator-5554 ./gradlew connectedDebugAndroidTest
```

`ANDROID_SERIAL` picks the emulator. Without it, Gradle runs the test on every connected device, a phone plugged in for DevTools included, and installs the test APK there. `adb devices` lists the serial numbers. In PowerShell, set `$env:ANDROID_SERIAL = "emulator-5554"` first and run `.\gradlew.bat connectedDebugAndroidTest`.

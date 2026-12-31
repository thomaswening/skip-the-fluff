# Skip the Fluff: Glossary

This glossary explains the terms a reader of Skip the Fluff's documents may not know. Each entry is tagged by where the term comes from:

- *domain*: Android and Duolingo, found in their documentation;
- *engineering*: software engineering, found in programming references;
- *project*: coined by Skip the Fluff, or used by Skip the Fluff in a sense of its own.

A document links a term on its first use, e.g. `[fix](glossary.md#fix)`. Anchors never change: a renamed term keeps its old anchor. Where [requirements.md](requirements.md) defines a term bindingly, the entry here is a one-line gloss and the requirements' wording governs.

Fixed labels after an entry relate it to others: **Kind of** names the broader term, **See also** related terms, **Not to be confused with** a look-alike with another meaning, **Defined in** the document whose wording governs.

<a id="adr"></a>**ADR** (architecture decision record) *(engineering)*: a short document that records one design decision, the options considered and why one was chosen. Example: [ADR-0001](adr/0001-android-webview.md), which chose a [WebView](#webview) over a [Custom Tab](#custom-tab).

<a id="apk"></a>**APK** (Android package) *(domain)*: the file in which an Android app is distributed and installed, comparable to an `.msi` installer on Windows. Example: `skip-the-fluff-0.1.0.apk`, downloaded from GitHub Releases.

- See also: [sideloading](#sideloading), [signing key](#signing-key)

<a id="application-id"></a>**application ID** *(domain)*: the permanent name that identifies an Android app on the phone, comparable to a NuGet package ID. Android installs an [APK](#apk) as an update only when its application ID and its [signing key](#signing-key) match the installed app. Example: `io.github.thomaswening.skipthefluff` ([ADR-0006](adr/0006-structure-and-build.md)).

<a id="architecture-test"></a>**architecture test** *(engineering)*: a unit test that checks how the code is structured rather than what it does, e.g. which package may import which. Comparable to a NetArchTest test in .NET. Example: a test that fails if any package but `update` imports `java.net` ([ADR-0006](adr/0006-structure-and-build.md)).

<a id="autofill"></a>**autofill** *(domain)*: Android's service through which a password manager fills in sign-in forms in any app, including a web page shown in a [WebView](#webview). The app never sees the password. Example: Bitwarden offering a saved Duolingo password in the website's sign-in form ([REQ-039](requirements.md#req-039)).

<a id="conventional-commits"></a>**Conventional Commits** *(engineering)*: a convention for commit messages, `type(scope): summary`, that a program can read to choose the next version and write the changelog. Example: `feat(fixes): hide the "use the app" prompt`.

- See also: [release-please](#release-please), [SemVer](#semver)

<a id="custom-tab"></a>**Custom Tab** *(domain)*: a browser tab that an Android app opens with the phone's own browser, styled like part of the app. Unlike a [WebView](#webview), the app cannot change the page in it. Example: Google sign-in works in a Custom Tab but not in a WebView ([OPEN-B](requirements.md#open-b)).

- Not to be confused with: [WebView](#webview)

<a id="datastore"></a>**DataStore** *(domain)*: the Jetpack library in which an Android app keeps small amounts of data, such as settings, in its private storage. Each write replaces the file atomically. Example: Skip the Fluff's settings, fix status and marks, kept as one JSON document ([ADR-0006](adr/0006-structure-and-build.md)).

- See also: [Jetpack Compose](#jetpack-compose)

<a id="disputed-fix"></a>**disputed fix** *(project)*: a [fix](#fix) that removes a screen other learners may reasonably want to keep. It ships switched off. Example: none so far.

- Kind of: [fix](#fix)
- Defined in: [requirements.md, Requirement conventions](requirements.md#requirement-conventions)

<a id="exercise"></a>**exercise** *(project)*: a screen of a lesson on which the learner answers something. Skip the Fluff never acts on one. Example: the screen on which the learner matches audio snippets to their translations.

- Not to be confused with: [non-exercise screen](#non-exercise-screen)
- Defined in: [requirements.md, Requirement conventions](requirements.md#requirement-conventions)

<a id="exercise-guard"></a>**exercise guard** *(project)*: the one check the [fix engine](#fix-engine) makes before any [fix](#fix) acts: whether a visible [exercise](#exercise) is on screen. If one is, no fix acts. Example: a popup over an exercise stays visible, even though a fix's [markers](#marker) match it ([ADR-0002](adr/0002-fix-engine.md)).

- See also: [fix engine](#fix-engine)

<a id="fix"></a>**fix** *(project)*: one change Skip the Fluff applies to [the website](#the-website) on the learner's device, implementing one requirement, which can be switched off on its own. Example: hiding the "use the app" prompt ([REQ-005](requirements.md#req-005)).

- See also: [disputed fix](#disputed-fix)
- Defined in: [requirements.md, Requirement conventions](requirements.md#requirement-conventions)

<a id="fix-engine"></a>**fix engine** *(project)*: the one script Skip the Fluff injects into [the website](#the-website) before the website's own scripts. It watches the page, checks the [exercise guard](#exercise-guard), and applies the switched-on [fixes](#fix), which are data files it reads. Example: the engine hides the "use the app" prompt when the markers of [REQ-005](requirements.md#req-005)'s fix match ([ADR-0002](adr/0002-fix-engine.md)).

<a id="foreground-service"></a>**foreground service** *(domain)*: work an Android app declares as ongoing and visible to the user, with a notification for as long as it runs. Android then ends the app only as a last resort. Example: a music player playing in the background; [ADR-0003](adr/0003-lesson-survives-switch.md) decided Skip the Fluff needs none.

<a id="geckoview"></a>**GeckoView** *(domain)*: Mozilla's browser engine, the one in Firefox for Android, packaged for other apps to embed. Unlike a [WebView](#webview), the app ships the engine inside its own [APK](#apk). Example: the alternative [ADR-0001](adr/0001-android-webview.md) set aside.

- See also: [WebView](#webview)

<a id="gradle"></a>**Gradle** *(domain)*: the build tool of Android apps, which plays the part of MSBuild and NuGet restore together. Each build file, `build.gradle.kts`, is a short Kotlin script, comparable to a `.csproj`. Example: `gradlew assembleDebug` builds a debug [APK](#apk).

<a id="gradle-module"></a>**Gradle module** *(domain)*: a folder with its own Gradle build file, compiled as a unit, comparable to a project in a .NET solution. A module may use another only if its build file declares the dependency. Example: `app/`, Skip the Fluff's only module ([ADR-0006](adr/0006-structure-and-build.md)).

- Kind of: [Gradle](#gradle)
- Not to be confused with: a Kotlin package, which is a namespace and sets no boundary

<a id="important-words-preview"></a>**"important words" preview** *(project)*: the intro of a listening lesson, the animated screen with spoken audio before its first exercise ([REQ-010](requirements.md#req-010)). Duolingo's app lets the learner skip it; the website does not. It is not the exercise in which the learner matches audio snippets to the written words, which stays.

- Kind of: [non-exercise screen](#non-exercise-screen)
- Defined in: [REQ-010](requirements.md#req-010)

<a id="instrumented-test"></a>**instrumented test** *(domain)*: an Android test that runs inside the app on a phone or emulator, with the real Android components, instead of in the JVM on the computer. Comparable to a UI test that drives a real WebView2 control rather than a unit test. Example: the test that checks the [fix engine](#fix-engine) runs in a real [WebView](#webview) on the emulator `stf-test` ([ADR-0007](adr/0007-testing-fixes.md)).

- Not to be confused with: a unit test, which runs in the JVM on the computer on every pull request

<a id="jetpack-compose"></a>**Jetpack Compose** *(domain)*: Android's toolkit for drawing an app's screens in Kotlin code. Each screen is a function of the current state and is redrawn by itself when the state, theme or font size changes. Comparable to Blazor components rather than to WPF's XAML. Example: Skip the Fluff's settings screen ([ADR-0006](adr/0006-structure-and-build.md)).

<a id="kotlin"></a>**Kotlin** *(domain)*: Google's first-choice programming language for Android apps, as C# is for .NET. Example: the code of the [spikes](#spike) and of the app ([ADR-0006](adr/0006-structure-and-build.md)).

<a id="learning-path"></a>**learning path** *(domain)*: the website's home screen, a winding column of round nodes, one per lesson, that unlock one after another. Some nodes are chests or practice sessions instead of lessons. Example: the chest node that must be opened before the next lesson starts ([REQ-053](requirements.md#req-053)).

<a id="lesson"></a>**lesson** *(project)*: a session of [exercises](#exercise) the learner starts from the [learning path](#learning-path), from the first exercise to the last. For Skip the Fluff a story counts as a lesson: a short dialogue read and heard line by line, with questions in between. The screens after the last exercise, such as the lesson summary, are not part of it. Example: a practice session of fifteen exercises; a story about two friends planning a weekend.

- Defined in: [requirements.md, REQ-013](requirements.md#req-013)
- Decided: Thomas, 21 December 2026, that a story counts as a lesson.

<a id="marker"></a>**marker** *(project)*: one thing a [fix](#fix) requires to be on the page before it acts: an element selector, optionally with text the element must contain, or with whether it must be visible. A fix acts only when all its markers match. Example: `[data-test='app-promo']` with the text "Get the app" (made up) ([ADR-0002](adr/0002-fix-engine.md)).

<a id="non-exercise-screen"></a>**non-exercise screen** *(project)*: any screen in or around a lesson that is not an [exercise](#exercise): intros, vocabulary previews, celebrations, animations, prompts and promotions. Example: the unit-completion animation ([REQ-009](requirements.md#req-009)).

- Not to be confused with: [exercise](#exercise)
- Defined in: [requirements.md, Requirement conventions](requirements.md#requirement-conventions)

<a id="obtainium"></a>**Obtainium** *(engineering)*: a free Android app that lists other apps, watches their release pages and installs an update on a tap. Example: it offers the new test build of Skip the Fluff soon after CI has built it ([development.md](development.md#test-build-release)).

- See also: [pre-release](#pre-release)
- Defined in: [Obtainium's repository](https://github.com/ImranR98/Obtainium)

<a id="pre-release"></a>**pre-release** *(engineering)*: a GitHub release marked as not ready for use, which GitHub never shows as the latest release. Example: the pre-release `test-build` holds the newest test build ([development.md](development.md#test-build-release)).

- Not to be confused with: [release PR](#release-pr)

<a id="reference-device"></a>**reference device** *(project)*: the phone every measured requirement is checked on: Thomas's Samsung Galaxy S25 FE, in portrait orientation, with Chrome's current [WebView](#webview). Example: [REQ-009](requirements.md#req-009)'s 1-second threshold is measured on it.

- Defined in: [requirements.md, Requirement conventions](requirements.md#requirement-conventions)

<a id="release-please"></a>**release-please** *(engineering)*: a tool by Google, run as a GitHub workflow, that reads [Conventional Commits](#conventional-commits) on `main` and keeps a [release PR](#release-pr) with the next version and changelog. Example: after `feat(fixes): hide the leaderboard popup` is merged, the release PR proposes 0.2.0.

- See also: [SemVer](#semver)

<a id="release-pr"></a>**release PR** *(engineering)*: the pull request [release-please](#release-please) keeps open and updates after every merge. Merging it publishes a release. Example: `chore(main): release 0.1.0`, which adds the 0.1.0 section to `CHANGELOG.md`.

<a id="renderer-process"></a>**renderer process** *(domain)*: the separate process in which a [WebView](#webview) runs a web page and its JavaScript. Android can end it to free memory without ending the app, and the page's state is then lost. Example: a lesson lost after minutes of Instagram in the background ([spike of 8 November 2026](spikes/2026-11-08-lesson-survival.md)).

<a id="safe-browsing"></a>**Safe Browsing** *(domain)*: Google's service that warns before a dangerous page opens. Android's [WebView](#webview) uses it by default and checks the addresses a page visits against Google's list of such pages. Example: a phishing link inside a web page is blocked with a warning screen ([REQ-020](requirements.md#req-020)).

<a id="semver"></a>**SemVer** (Semantic Versioning) *(engineering)*: version numbers `major.minor.patch`, raised by what a release changes. Before 1.0 the major number stays 0. Example: 0.2.0 → 0.2.1 for a bug fix, 0.2.1 → 0.3.0 for a new feature.

<a id="sideloading"></a>**sideloading** *(domain)*: installing an Android app from an [APK](#apk) file instead of from the Google Play Store. Android warns before it allows it. Example: downloading Skip the Fluff's APK in the phone's browser and opening it ([REQ-032](requirements.md#req-032)).

<a id="signing-key"></a>**signing key** *(domain)*: the private key with which an [APK](#apk) is signed. Android installs an update only if it is signed with the same key as the installed app, so a lost key means learners must uninstall and lose their data. Example: every release of Skip the Fluff is signed with one key ([REQ-043](requirements.md#req-043)).

<a id="single-page-app"></a>**single-page app** *(engineering)*: a website that loads one page and then changes its content with JavaScript instead of loading new pages. Example: duolingo.com, where going from the learning path to a lesson loads no new page ([REQ-018](requirements.md#req-018)).

<a id="spike"></a>**spike** *(engineering)*: a short, throwaway experiment that answers one design question by measurement, recorded in `docs/spikes/`. Example: a test app on the [reference device](#reference-device) checking that sign-in and the microphone work in a [WebView](#webview) ([ADR-0001](adr/0001-android-webview.md)).

<a id="squash-merge"></a>**squash merge** *(engineering)*: merging a pull request as one new commit on `main` that holds all its changes, with the pull request's title as the commit message. The branch's own commits are not kept on `main`. Example: a branch with five commits becomes `docs(requirements): v0.3, second elicitation pass (#3)`.

<a id="test-page"></a>**test page** *(project)*: a small HTML page written by hand that stands for one screen of [the website](#the-website) in the [fix engine](#fix-engine)'s tests. It holds only the elements, attributes and texts the [markers](#marker) and the [exercise guard](#exercise-guard) read, plus decoys, and nothing copied from Duolingo. Example: `engine/test/pages/req-005-app-prompt.html`, the "use the app" prompt as observed in DevTools on the [reference device](#reference-device) ([ADR-0007](adr/0007-testing-fixes.md)).

- Defined in: [ADR-0007](adr/0007-testing-fixes.md)

<a id="the-website"></a>**the website** *(project)*: Duolingo's web application at duolingo.com and its subdomains, as served to a mobile browser. Skip the Fluff displays it; it does not own, copy or modify it. Example: the lesson page that Skip the Fluff shows full screen.

- Defined in: [requirements.md, Requirement conventions](requirements.md#requirement-conventions)

<a id="trusted-web-activity"></a>**Trusted Web Activity** *(domain)*: a way for an Android app to show a website full screen in the phone's own Chrome. It works without an address bar only if the website publishes a file naming the app, so it suits only a site's own owner. Example: the alternative [ADR-0001](adr/0001-android-webview.md) rejected, since duolingo.com would not name Skip the Fluff.

- See also: [Custom Tab](#custom-tab)

<a id="user-agent"></a>**user agent** *(engineering)*: the text a browser sends with every request to say which browser it is. Android's [WebView](#webview) adds the marker `wv` to it. Example: Google refuses its sign-in when the user agent has the `wv` marker ([ADR-0001](adr/0001-android-webview.md)).

<a id="version-code"></a>**version code** *(domain)*: the whole number by which Android decides whether an [APK](#apk) is newer than the installed app. It must rise with every release. Skip the Fluff derives a release's from the [SemVer](#semver) version and a debug build's from the number of the CI run. Example: 0.2.1 → 2,001 ([ADR-0006](adr/0006-structure-and-build.md)).

<a id="webview"></a>**WebView** *(domain)*: an Android component that shows web pages inside an app, comparable to WebView2 in a WPF window. The app can run its own CSS and JavaScript in the page. Example: Skip the Fluff shows [the website](#the-website) in a WebView and hides its prompts with injected CSS.

- Not to be confused with: [Custom Tab](#custom-tab)

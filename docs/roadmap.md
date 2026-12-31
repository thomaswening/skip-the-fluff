# Skip the Fluff: Implementation Roadmap
Draft | 31 December 2026 | Based on requirements v0.22

This document says in which order Skip the Fluff is built. **What** it must do is in [requirements.md](requirements.md), **how** it is built in the [architecture overview](architecture.md), and **why** in the [architecture decision records](adr/README.md) ([ADRs](glossary.md#adr)).

## Principles

- **Risky foundations first.** The parts that could make the whole project fail are proven before anything depends on them: that the [lesson](glossary.md#lesson) survives an app switch ([REQ-014](requirements.md#req-014)), and that the [fix engine](glossary.md#fix-engine) can tell an [exercise](glossary.md#exercise) from a [non-exercise screen](glossary.md#non-exercise-screen) on the real website ([REQ-012](requirements.md#req-012)). The menu, settings and reports come after them.
- **Every phase ends with something runnable**: a debug [APK](glossary.md#apk) that Thomas installs on the [reference device](glossary.md#reference-device) and uses for his morning session.
- **Open decisions are resolved just before the phase that needs them**, not all up front. The "Needs" line of each phase lists which ones. A phase is not complete until they are recorded in [section 10 of the requirements](requirements.md#open-decisions) or in an ADR.
- **Guardrails are verified automatically on every change.** From phase 0, each phase adds tests for its requirements, tagged with their IDs, and CI must pass before merging ([development.md](development.md)). What cannot be automated, such as [REQ-009](requirements.md#req-009)'s timing on the reference device, goes into the [manual-verification record](manual-verification.md) and is checked before each release.
- **What never happens, in any phase**: answering or skipping exercises, changing rewards, unlocking paid features, touching consent or legal notices ([REQ-003](requirements.md#req-003), [REQ-031](requirements.md#req-031)). Every [fix](glossary.md#fix) is reviewed against these.

```mermaid
flowchart LR
  p0["Phase 0<br/>foundations"] --> p1["Phase 1<br/>the shell"]
  p1 --> p2["Phase 2<br/>fix engine and first fix"]
  p2 --> p3["Phase 3<br/>the remaining fixes"]
  p2 --> p4["Phase 4<br/>menu, settings, reports"]
  p3 --> p5["Phase 5<br/>first release"]
  p4 --> p5
  p5 --> m2["Milestone 2, after 1.0<br/>phases 6 to 9"]
```

Phases 3 and 4 depend only on phase 2, so their work can interleave.

## Where the project stands

Updated after each completed slice. As of 31 December 2026:

| Phase | State | Finished |
|---|---|---|
| [0: Foundations](#phase-0-foundations) | done | 9 November 2026 |
| [1: The shell](#phase-1-the-shell) | done | 11 November 2026 |
| [2: Fix engine and first fix](#phase-2-fix-engine-and-first-fix) | done; [REQ-005](requirements.md#req-005) accepted 5 of 5 | 19 December 2026 |
| [3: The remaining fixes](#phase-3-the-remaining-fixes) | in progress: see [the fixes](#the-fixes) below | |
| [4: Menu, settings and reports](#phase-4-menu-settings-and-reports) | in progress: the fix record, the one-tap mark, the menu, the settings, the list of marks and the report | |
| [5: First release](#phase-5-first-release) | not started | |

Next: acceptance of the streak, daily-quest, chest and monthly-badge fixes, then the fix for the listening-lesson intro and outro ([REQ-010](requirements.md#req-010)). Its [spike](spikes/2026-12-31-listening-lesson.md) is done. The chest on the [learning path](glossary.md#learning-path) comes last.

### The fixes

Every screen that phase 3 removes, with the state of its [fix](glossary.md#fix). A fix is accepted on 5 occasions on the [reference device](glossary.md#reference-device) ([REQ-034](requirements.md#req-034)); the counts are in the [manual-verification record](manual-verification.md). The fix files are in [fixes/](../fixes/README.md).

| Screen | Requirement | Fix files | State |
|---|---|---|---|
| "Use the app" prompt, which also kept the [learning path](glossary.md#learning-path) from scrolling | [REQ-005](requirements.md#req-005) | [req-005-app-prompt.json](../fixes/req-005-app-prompt.json), [req-005-app-prompt-close.json](../fixes/req-005-app-prompt-close.json) | accepted 5 of 5 |
| Streak screen after the day's first lesson | [REQ-007](requirements.md#req-007) | [req-007-streak-screen.json](../fixes/req-007-streak-screen.json), [req-007-streak-screen-continue.json](../fixes/req-007-streak-screen-continue.json) | repaired for the end of a story on 26 December 2026, awaiting acceptance (3 of 5) |
| Daily-quest update after a lesson | [REQ-050](requirements.md#req-050) | [req-050-daily-quests.json](../fixes/req-050-daily-quests.json), [req-050-daily-quests-continue.json](../fixes/req-050-daily-quests-continue.json) | accepted 5 of 5 |
| Leaderboard welcome after a lesson | [REQ-006](requirements.md#req-006) | [req-006-leaderboard-welcome.json](../fixes/req-006-leaderboard-welcome.json), [req-006-leaderboard-welcome-continue.json](../fixes/req-006-leaderboard-welcome-continue.json) | accepted 5 of 5 |
| Listening-lesson intro (the ["important words" preview](glossary.md#important-words-preview)) and outro | [REQ-010](requirements.md#req-010) | none yet | to build; the [spike](spikes/2026-12-31-listening-lesson.md) showed how |
| Legendary challenge offer after a lesson | [REQ-052](requirements.md#req-052) | [req-052-legendary-offer.json](../fixes/req-052-legendary-offer.json), [req-052-legendary-offer-decline.json](../fixes/req-052-legendary-offer-decline.json) | accepted 5 of 5 |
| Chest reward after a lesson | [REQ-051](requirements.md#req-051) | [req-051-chest-reward.json](../fixes/req-051-chest-reward.json), [req-051-chest-reward-continue.json](../fixes/req-051-chest-reward-continue.json), [req-051-xp-boost-chest.json](../fixes/req-051-xp-boost-chest.json), [req-051-xp-boost-chest-continue.json](../fixes/req-051-xp-boost-chest-continue.json) | accepted 5 of 5 |
| The monthly badge's progress after a lesson | [REQ-057](requirements.md#req-057) | [req-057-badge-progress.json](../fixes/req-057-badge-progress.json), [req-057-badge-progress-continue.json](../fixes/req-057-badge-progress-continue.json) | built, awaiting acceptance (1 of 5) |
| A friend's achievement on the learning path | [REQ-054](requirements.md#req-054) | [req-054-friend-notification.json](../fixes/req-054-friend-notification.json), [req-054-friend-notification-dismiss.json](../fixes/req-054-friend-notification-dismiss.json) | repaired on 31 December 2026 so that the page scrolls, awaiting acceptance (0 of 5) |
| The course score's progress after a lesson | [REQ-055](requirements.md#req-055) | [req-055-score-progress.json](../fixes/req-055-score-progress.json), [req-055-score-progress-continue.json](../fixes/req-055-score-progress-continue.json) | accepted 5 of 5 |
| The completed unit after a lesson | [REQ-056](requirements.md#req-056) | [req-056-unit-complete.json](../fixes/req-056-unit-complete.json), [req-056-unit-complete-continue.json](../fixes/req-056-unit-complete-continue.json) | accepted 5 of 5 |
| Chest on the learning path | [REQ-053](requirements.md#req-053) | none yet | to build, last |
| Super and Max upsells | [REQ-008](requirements.md#req-008) | none | withdrawn: never seen |
| Unit-completion animation | [REQ-009](requirements.md#req-009) | none | withdrawn: never seen |

The order of the rows is the order in which the fixes are built.

```mermaid
flowchart LR
  p0["Phase 0<br/>done"] --> p1["Phase 1<br/>done"]
  p1 --> p2["Phase 2<br/>done"]
  p2 --> p3["Phase 3<br/>in progress"]
  p2 --> p4["Phase 4<br/>in progress"]
  p3 --> p5["Phase 5<br/>not started"]
  p4 --> p5
  classDef done fill:#2e7d32,color:#fff
  classDef doing fill:#f9a825,color:#000
  class p0,p1,p2 done
  class p3,p4 doing
```

## Milestone 1 — First release

### Phase 0: Foundations

[ADR-0006](adr/0006-structure-and-build.md) decided the language, the modules and how the [dependency rules](architecture.md#dependency-rules) are enforced. An empty app is set up with its [application ID](glossary.md#application-id), `minSdk` 29 and the version in the build file, written by [release-please](glossary.md#release-please). CI builds a debug APK and runs the tests on every pull request. `tools/check_docs.py` is given the source and test globs, so that a test tagged with a requirement ID that does not exist fails the check. The section on building and testing in [development.md](development.md) is written, with the .NET comparisons Thomas needs.

- Requirements: [REQ-022](requirements.md#req-022), [REQ-029](requirements.md#req-029)
- Resolves: the structure and build ADR ([ADR-0006](adr/0006-structure-and-build.md))
- Needs: nothing

### Phase 1: The shell

The app shows [the website](glossary.md#the-website) full screen in Android's [WebView](glossary.md#webview), as the [spikes](glossary.md#spike) did, but built to last. It leaves room for the system bars, keeps its window across configuration changes, keeps the [renderer process](glossary.md#renderer-process)'s priority and recovers when it is lost ([ADR-0003](adr/0003-lesson-survives-switch.md)). Links to other hosts and third-party sign-in open in the default browser. The microphone, audio, sign-in, [autofill](glossary.md#autofill) and the back gesture work. A learner who refused the microphone is told where to switch it on. A missing network shows the app's own screen. Thomas checks whether the website can be used in landscape, which decides how orientation behaves. At the end of this phase the app is Chrome without its browser interface, with no fixes yet. [REQ-014](requirements.md#req-014)'s full measurement is repeated here, including a rotation and a dark-mode switch during the lesson.

- Requirements: [REQ-004](requirements.md#req-004), [REQ-013](requirements.md#req-013) (outside lessons), [REQ-014](requirements.md#req-014), [REQ-015](requirements.md#req-015), [REQ-016](requirements.md#req-016), [REQ-021](requirements.md#req-021), [REQ-037](requirements.md#req-037) (outside lessons), [REQ-038](requirements.md#req-038), [REQ-039](requirements.md#req-039), [REQ-049](requirements.md#req-049), [REQ-044](requirements.md#req-044), [REQ-045](requirements.md#req-045)
- Resolves: nothing
- Needs: [OPEN-H](requirements.md#open-h), for orientation only; resolved at the start of the phase, 9 November 2026: the website can be used in landscape

### Phase 2: Fix engine and first fix

[ADR-0007](adr/0007-testing-fixes.md) decided how the engine, the [exercise guard](glossary.md#exercise-guard) and each fix are tested without copying Duolingo's pages into the repository. Then the engine is built as [ADR-0002](adr/0002-fix-engine.md) describes, with the check of fix files at build time, the message bridge and the feature check of [REQ-048](requirements.md#req-048). The first fix is the "use the app" prompt of [REQ-005](requirements.md#req-005), because it appears after every session and is easy to observe. With it, the reference device confirms what [ADR-0002](adr/0002-fix-engine.md) left to the first fix: that `data-test` attributes identify exercises, that the guard tells visible from hidden exercises, and how the engine tells that a lesson started and ended. The lesson state then hides the system bars during lessons and makes the back gesture ask before ending a lesson.

The engine gets only the `hide` action in this phase, because the first fix needs nothing else. `press` and its engine test come in the pull request of the first fix whose screen cannot be hidden without leaving the lesson stuck ([REQ-012](requirements.md#req-012)). Thomas decided this on 12 November 2026: code that no fix uses would go untested on the reference device, and `press` is the riskier action. `press` came on 20 December 2026, with the second fix of [REQ-005](requirements.md#req-005): the hidden prompt left the learning path unable to scroll.

This is the riskiest phase. IF the guard cannot identify exercises with confidence, THEN no fix may act ([REQ-012](requirements.md#req-012)), and the project needs a new ADR before going further.

- Requirements: [REQ-005](requirements.md#req-005), [REQ-012](requirements.md#req-012), [REQ-013](requirements.md#req-013) (during lessons), [REQ-023](requirements.md#req-023), [REQ-024](requirements.md#req-024), [REQ-025](requirements.md#req-025), [REQ-034](requirements.md#req-034), [REQ-037](requirements.md#req-037) (during lessons), [REQ-048](requirements.md#req-048)
- Resolves: the testing ADR ([ADR-0007](adr/0007-testing-fixes.md)); the follow-ups of [ADR-0002](adr/0002-fix-engine.md)
- Needs: nothing beyond phase 1

### Phase 3: The remaining fixes

One pull request per fix: leaderboard and league popups, streak and reminder nags, Super and Max upsells (leaving the out-of-hearts screen alone), the unit-completion animation within 1 second, and the listening-lesson intro with its ["important words" preview](glossary.md#important-words-preview). Each fix is accepted on 5 occasions on the reference device ([REQ-034](requirements.md#req-034)). Screens Thomas reports with a screenshot in the meantime become requirements and fixes in the same way, the puzzle animation first. Each says whether it is a [disputed fix](glossary.md#disputed-fix).

On 19 December 2026 Thomas reported that most of the screens above do not appear on the website: the leaderboard and league popups, the Super and Max upsells, the unit-completion animation and the listening-lesson intro are marked as not seen. Their fixes wait until he sees them. He reported four new screens instead ([REQ-050](requirements.md#req-050) to [REQ-053](requirements.md#req-053)) and the streak screen of [REQ-007](requirements.md#req-007). Their fixes come easiest first, the streak screen first. On 20 December 2026 he saw the intro and the outro of a listening lesson. [REQ-010](requirements.md#req-010) now covers both and is no longer marked as not seen. The chest on the [learning path](glossary.md#learning-path) comes last.

On 21 December 2026 Thomas settled the scope of the first release. [REQ-008](requirements.md#req-008) (Super and Max upsells) and [REQ-009](requirements.md#req-009) (unit-completion animation) are withdrawn: their screens were never seen, so their fixes could never be accepted. A screen seen later becomes a new requirement through [OPEN-A](requirements.md#open-a). [REQ-010](requirements.md#req-010) stays in the first release, but its fix is built only after a short [spike](glossary.md#spike) has shown whether the intro can be skipped and the audio silenced within [REQ-012](requirements.md#req-012) ([OPEN-L](requirements.md#open-l)). The puzzle animation is dropped: it shows only in Duolingo's app, not on the website. The "important words" preview is the listening-lesson intro, not a screen of its own. [The fixes](#the-fixes) shows where each screen stands.

A fix is built only after Thomas has seen its screen in the debug app and taken a screenshot, as [OPEN-A](requirements.md#open-a) already asks for new screens. Its [markers](glossary.md#marker) and its [test page](glossary.md#test-page) come from that screen in DevTools on the reference device ([ADR-0007](adr/0007-testing-fixes.md), point 2). Thomas decided this on 12 November 2026: by then he had seen only the "use the app" prompt in the debug app, none of the screens above.

- Requirements: [REQ-006](requirements.md#req-006), [REQ-007](requirements.md#req-007), [REQ-010](requirements.md#req-010), [REQ-011](requirements.md#req-011), [REQ-050](requirements.md#req-050), [REQ-051](requirements.md#req-051), [REQ-052](requirements.md#req-052), [REQ-053](requirements.md#req-053); [REQ-008](requirements.md#req-008) and [REQ-009](requirements.md#req-009) withdrawn
- Resolves: [OPEN-L](requirements.md#open-l), with a spike (done 31 December 2026); how the engine ends a sound ([ADR-0008](adr/0008-ending-audio.md))
- Needs: [OPEN-A](requirements.md#open-a), one screen at a time; collected continuously

### Phase 4: Menu, settings and reports

The app's own parts around the website: the menu button, with its smaller lesson mode that marks a problem; the settings screen with a switch per screen and the reload after a change; the about screen; the fix status, counted in lessons, and failures recorded by the engine; the report as a pre-filled GitHub issue, with the note on screenshots; the opt-in update check, its first-start dialog and the "Check for updates now" button. At the end of this phase every network request the app makes is checked against [REQ-020](requirements.md#req-020).

The first slice was brought forward on 22 December 2026, so that accepting the fixes of phase 3 no longer depends on Android's log: the record of what the fixes did, and a button that marks a problem with one tap. Until the menu existed, the button marked outside lessons too ([REQ-035](requirements.md#req-035)). A second slice of the same day lets a debug build take a picture at each mark ([REQ-036](requirements.md#req-036)).

On 25 December 2026 Thomas went through five real cases and cut the rest of the phase into four slices, one pull request each:

| Slice | What it brings | State |
|---|---|---|
| Menu and settings | the menu with "Mark a problem" and "Settings", a switch per screen with its explanation, the switch for everything, the switch for the flag during lessons ([REQ-018](requirements.md#req-018), [REQ-035](requirements.md#req-035)) | built |
| Status and waiting marks | the status of each screen's [fixes](glossary.md#fix) and the "possibly broken" flag on the settings screen; the button shows that unanswered marks or failures are waiting; a list of the marks, in which the learner adds or changes an answer and deletes one or all; each mark says what was skipped just before it ([REQ-036](requirements.md#req-036), [REQ-042](requirements.md#req-042)) | built |
| Report | the report screen with one sentence on what the learner saw and the marks to tick, opened as a pre-filled issue on GitHub; a reported mark is deleted a week later ([REQ-033](requirements.md#req-033), [REQ-036](requirements.md#req-036)). Thomas decided against reports by email for now, because each one brings personal data ([OPEN-J](requirements.md#open-j)) | built |
| About and update check | the about screen, the update check and its first-start dialog ([REQ-019](requirements.md#req-019), [REQ-040](requirements.md#req-040)) | next |

- Requirements: [REQ-018](requirements.md#req-018), [REQ-019](requirements.md#req-019), [REQ-020](requirements.md#req-020), [REQ-033](requirements.md#req-033), [REQ-035](requirements.md#req-035), [REQ-036](requirements.md#req-036), [REQ-040](requirements.md#req-040), [REQ-042](requirements.md#req-042)
- Resolves: nothing
- Needs: nothing

### Phase 5: First release

The ADR on the release workflow decides the signing job in the `release` environment ([ADR-0005](adr/0005-signing-key.md)), the minimum-version file attached to each release ([ADR-0004](adr/0004-minimum-android-10.md)) and how the release page is written. Thomas generates the [signing key](glossary.md#signing-key) and its backups and stores the secrets. The README gets the installation, system requirements, update and report sections and the key's fingerprint. The installation guide is written with screenshots from the reference device. A volunteer who has never [sideloaded](glossary.md#sideloading) an app tests it. Before release, two release-signed builds from this phase are installed one over the other to check that sign-in and settings survive. Every manual check is done on the reference device and recorded.

- Requirements: [REQ-002](requirements.md#req-002), [REQ-026](requirements.md#req-026), [REQ-027](requirements.md#req-027), [REQ-028](requirements.md#req-028), [REQ-030](requirements.md#req-030), [REQ-032](requirements.md#req-032), [REQ-043](requirements.md#req-043), [REQ-047](requirements.md#req-047)
- Resolves: the release workflow ADR (to be written)
- Needs: a volunteer for [REQ-032](requirements.md#req-032)'s test, found before this phase starts; every fix of phase 3 accepted 5 of 5 ([the fixes](#the-fixes))

### First release

Thomas merges the [release PR](glossary.md#release-pr) and approves the signing job. The release has every SHALL and SHOULD of [sections 1 to 9 of the requirements](requirements.md#1-purpose-and-users) that is not a COULD. The withdrawn [REQ-008](requirements.md#req-008) and [REQ-009](requirements.md#req-009) are not part of it. [REQ-010](requirements.md#req-010) is: the spike of [OPEN-L](requirements.md#open-l) showed that it can be met. It ships with these interim behaviours:

- Google, Facebook and Apple sign-in open in the default browser ([REQ-015](requirements.md#req-015)), so learners sign in with email and password.
- Updates are installed by downloading the APK in the browser, as in the installation guide.
- Problems are reported on GitHub only, which needs an account there.

Not yet implemented: Google sign-in ([REQ-017](requirements.md#req-017)), installing updates from the app ([REQ-041](requirements.md#req-041)), emailed reports becoming issues automatically ([REQ-046](requirements.md#req-046)) and distribution through F-Droid ([REQ-028](requirements.md#req-028)).

The version number of the first release is [release-please](glossary.md#release-please)'s, from the commits merged by then. When to call a release 1.0 is Thomas's decision and is not tied to a phase.

## Milestone 2 — After 1.0

Each of these is a COULD and starts with its open decision. The phases are numbered for reference only: their order is decided when Milestone 1 is done.

### Phase 6: Google sign-in

- Requirements: [REQ-017](requirements.md#req-017)
- Needs: [OPEN-B](requirements.md#open-b)

### Phase 7: F-Droid

- Requirements: [REQ-028](requirements.md#req-028)
- Needs: [OPEN-G](requirements.md#open-g)

### Phase 8: Installing updates from the app

- Requirements: [REQ-041](requirements.md#req-041)
- Needs: [OPEN-I](requirements.md#open-i)

### Phase 9: Emailed reports become issues

- Requirements: [REQ-046](requirements.md#req-046)
- Needs: [OPEN-J](requirements.md#open-j), then [OPEN-K](requirements.md#open-k)

## Open decisions by phase

| Decision | Needed before |
|---|---|
| The app's structure and build ([ADR-0006](adr/0006-structure-and-build.md), decided 9 November 2026) | Phase 0 |
| [OPEN-H](requirements.md#open-h) (resolved 9 November 2026: landscape works) | Phase 1 (orientation) |
| Testing fixes and the engine ([ADR-0007](adr/0007-testing-fixes.md), decided 11 November 2026) | Phase 2 |
| [OPEN-A](requirements.md#open-a) | Phase 3, each new fix; collected continuously |
| [OPEN-L](requirements.md#open-l) (resolved 31 December 2026: end the audio early) | Phase 3, before the fix of [REQ-010](requirements.md#req-010) |
| The release workflow (ADR to be written) | Phase 5 |
| [OPEN-B](requirements.md#open-b) | Phase 6 |
| [OPEN-G](requirements.md#open-g) | Phase 7 |
| [OPEN-I](requirements.md#open-i) | Phase 8 |
| [OPEN-J](requirements.md#open-j) | Phase 9 |
| [OPEN-K](requirements.md#open-k) | Phase 9 |

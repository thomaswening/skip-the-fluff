# Skip the Fluff: Verifiable Product Requirements
Version: 0.26 | 31 December 2026

**Status:**

- Twenty-sixth version, during phases 3 and 4 of the [roadmap](roadmap.md) (31 December 2026).
  Version 0.3 was accepted by Thomas as good enough to design against on 8 November 2026.
  Design decisions are recorded as [ADRs](glossary.md#adr) in [docs/adr](adr/README.md), and the design as a whole in the [architecture overview](architecture.md).
  This pass settles how a problem is reported from the app ([REQ-033](#req-033)): on GitHub only, for now ([OPEN-J](#open-j)).
  The pass before settled how the intro and outro of a listening [lesson](glossary.md#lesson) are skipped ([REQ-010](#req-010), [REQ-012](#req-012)).
  Another settled the list of marks ([REQ-036](#req-036)) and what the settings say about each screen's [fixes](glossary.md#fix) ([REQ-042](#req-042)).
  Another settled the menu and the settings: one switch per screen and one for everything ([REQ-018](#req-018)), a flag that can be hidden during a [lesson](glossary.md#lesson) ([REQ-035](#req-035)) and no menu button without a connection ([REQ-044](#req-044)).
  Another had the Legendary challenge offer both hidden and declined through its own control ([REQ-052](#req-052)).
  An earlier one let a [debug build](#debug-build) take a picture of the screen at each mark ([REQ-036](#req-036)); a release takes none.
  Another let the learner mark a problem outside a [lesson](glossary.md#lesson) too, until the menu is built ([REQ-035](#req-035), [REQ-036](#req-036)).
  Another dropped Skip the Fluff's own question before the back gesture ends a [lesson](glossary.md#lesson): [the website](glossary.md#the-website) asks itself ([REQ-037](#req-037)).
  Another one added [REQ-054](#req-054), a friend's achievement shown on the [learning path](glossary.md#learning-path), [REQ-055](#req-055), the course score's progress after a lesson, and [REQ-056](#req-056), the completed unit after a lesson.
  Earlier, a pass settled the scope of the first release: [REQ-008](#req-008) and [REQ-009](#req-009) are withdrawn, and [REQ-010](#req-010) waited for a [spike](glossary.md#spike) ([OPEN-L](#open-l)).
- The first release is a sideloaded Android app that shows the Duolingo website with the distractions in [section 2](#2-distraction-removal) removed.
  It has a menu button for settings, about and problem reports, an opt-in update check, and handles the back gesture, the microphone, [autofill](glossary.md#autofill) and a missing network.
- Still open: [OPEN-A](#open-a), [OPEN-B](#open-b), [OPEN-G](#open-g), [OPEN-I](#open-i), [OPEN-J](#open-j) and [OPEN-K](#open-k).
  Open decisions are collected in [section 10](#open-decisions); how the document got here is in the [revision history](#revision-history).

## Requirement conventions

**SHALL** = mandatory for the stated release; **SHOULD** = preferred, with an acceptable documented exception; **COULD** = optional or future capability.
Each requirement has a stable ID and is never renumbered.
Requirements use no **MAY**: a permission is a **SHALL** with a **WHEN** condition, plus a **SHALL NOT** for every other case.
Conditions are expressed as **WHEN … THEN …**, **IF … THEN …**, **BEFORE …**, **WHILE …** or **AFTER …**.
**WHEN** introduces every condition or event that triggers behaviour; **IF** introduces only a fault the product must survive, such as no network or a missing file.
An implementation technique is not a product requirement unless explicitly stated.
Items marked **OPEN** require a decision before they can be treated as acceptance criteria.
**OUT OF SCOPE** marks a capability explicitly not required for the first release.

Each requirement starts with what it requires.
A list below it gives, where they apply, its acceptance test, an example, its rationale, the evidence behind it and who decided it when.

**The website** = Duolingo's web application at duolingo.com and its subdomains (such as support.duolingo.com), as served to a mobile browser.
Skip the Fluff displays it; it does not own, copy or modify it.

**Fix** (used by [section 2](#2-distraction-removal), [REQ-018](#req-018) and [section 8](#8-maintainability)): one change Skip the Fluff applies to the website on the user's device, such as hiding an element or pressing a skip control, that implements one requirement.
Each fix can be switched off on its own.

**Disputed fix** (used by [REQ-001](#req-001) and [REQ-018](#req-018)): a fix that removes a screen which other learners may reasonably find useful, even though Thomas does not.
Whether a fix is disputed is stated in its requirement when the requirement is written.
Claude proposes it and Thomas decides, by this rule of thumb:

| The screen… | Then | Example |
|---|---|---|
| asks the learner to make a choice | it gets no fix; it stays shown | the out-of-hearts screen, which offers to refill hearts with gems, to practise or to quit |
| shows information about the learner's own learning that is not easily found elsewhere | its fix is disputed and ships switched off | perhaps a lesson summary that lists the learner's mistakes |
| only celebrates, promotes or nags | its fix is not disputed and ships switched on | the "use the app" prompt ([REQ-005](#req-005)), the streak screen ([REQ-007](#req-007)) |

WHEN learners ask in reports ([REQ-033](#req-033)) to keep a screen that a fix removes, THEN Thomas SHALL decide again, by this rule of thumb, whether that fix is disputed, and the next release SHALL apply his decision.

- **Rationale:** a choice belongs to the learner ([REQ-012](#req-012)); information about one's own learning is what other learners are most likely to miss.
- **Decided:** rule of thumb proposed by Claude and accepted by Thomas in his review of the roadmap, 9 November 2026.

**Exercise** = a screen of a lesson on which the learner answers something.
**Non-exercise screen** = any other screen in or around a lesson: intros, vocabulary previews, celebrations, animations, prompts and promotions.
The distinction is what [REQ-012](#req-012) relies on.

**Reference device** (used by [REQ-013](#req-013), [REQ-014](#req-014), [REQ-022](#req-022) and [REQ-034](#req-034)): Thomas's Samsung Galaxy S25 FE, in portrait orientation, with Chrome's current [WebView](glossary.md#webview).

## 1. Purpose and users

<a id="req-001"></a>**REQ-001 — Purpose (SHALL).**
Skip the Fluff SHALL let a learner do Duolingo lessons on an Android phone through the website, with the screens that do not serve learning removed, so that a session takes little more time than its exercises do.
It serves (a) Thomas, doing a short session before work, and (b) other Duolingo learners who install it from GitHub.
Thomas's use decides which fixes exist.
WHEN a fix serves Thomas but other learners may want to keep the screen it removes, THEN it is a [disputed fix](#requirement-conventions) and ships switched off ([REQ-018](#req-018)).

- **Rationale:** the official Android app shows many motivational and gamification screens around each lesson; they break the flow and cost time, and Duolingo has not acted on repeated feedback asking for a setting to skip them.
- **Decided:** Thomas, 8 November 2026.

<a id="req-002"></a>**REQ-002 — Installing without developer tools (SHALL).**
A learner SHALL be able to install and use Skip the Fluff on an unrooted Android phone by downloading one [APK](glossary.md#apk), without a computer, ADB, root or developer options.

<a id="req-003"></a>**REQ-003 — Out of scope (OUT OF SCOPE).**
The following are out of scope for every release, not only the first:

* completing, answering or skipping exercises;
* earning or changing XP, gems, streaks or other rewards;
* unlocking paid (Super or Max) features;
* modifying, decompiling or patching Duolingo's Android app;
* distribution through the Google Play Store ([REQ-028](#req-028));
* iOS.

- **Rationale:** each would turn a display tool into one that cheats, circumvents payment or breaks Duolingo's terms of service, and so puts users' accounts and the project at risk.

<a id="req-004"></a>**REQ-004 — The website, not the app (SHALL).**
Skip the Fluff SHALL work by displaying the website and SHALL NOT read, modify or depend on Duolingo's Android app.

- **Rationale:** Duolingo's terms forbid reverse engineering its apps, and a modified app can be detected by signature checks and the Play Integrity API; the website needs neither.

## 2. Distraction removal

None of the fixes in this section is a [disputed fix](#requirement-conventions) unless its requirement says so.
[REQ-034](#req-034) says how each of them is accepted.

<a id="req-034"></a>**REQ-034 — Accepting a fix (SHALL).**
A fix of this section SHALL count as working when, on the reference device, the screen it removes is not shown on 5 consecutive occasions on which the website would have shown it, and the learner can carry on each time as if they had closed it themselves.
A requirement with its own Measurement line is accepted by that line instead.
The acceptance holds for the website as it was when the fix was last verified.
AFTER Duolingo changes the website so that a fix no longer matches, [REQ-025](#req-025) governs until the fix is repaired.

- **Rationale:** without an acceptance line, "SHALL NOT display it" could be read as a promise about every future version of the website, which no release can keep.
  The count of 5 matches [REQ-014](#req-014).
- **Decided:** Thomas, 8 November 2026.

<a id="req-005"></a>**REQ-005 — "Use the app" prompts (SHALL).**
WHEN the website shows a prompt to install or switch to Duolingo's app, THEN Skip the Fluff SHALL NOT display it.

- **Rationale:** in a mobile browser the prompt appears after every session and every time the user returns to the browser (observed by Thomas, 8 November 2026).

<a id="req-006"></a>**REQ-006 — Leaderboard and league popups (SHALL).**
WHEN the website shows a leaderboard or league popup, THEN Skip the Fluff SHALL NOT display it.
Its fix is not disputed: the leaderboard tab shows the same standings at any time.

- **Evidence:** seen so far: the screen that welcomes the learner to the week's leaderboard, after a lesson and at the end of a story, there with the standings below it (Thomas, 21 December 2026).
  It shows each time the learner gets into a leaderboard, which can be several times a week or even a day (Thomas, 21 December 2026), so its 5 occasions ([REQ-034](#req-034)) do not take 5 weeks.
- **Decided:** Thomas, 21 December 2026.

<a id="req-007"></a>**REQ-007 — Streak and reminder nags (SHALL).**
WHEN the website shows a screen or popup whose purpose is to encourage keeping a streak or to set up reminders, THEN Skip the Fluff SHALL NOT display it.
Its fix is not disputed: the screen only celebrates.
The streak also shows at the top of the [learning path](glossary.md#learning-path).

- **Evidence:** seen so far: the screen with the day count and the week's bar that follows the first lesson of a day (Thomas, 19 December 2026).

<a id="req-008"></a>**REQ-008 — Super and Max upsells (SHALL).**
**Withdrawn** (Thomas, 21 December 2026): no release has to meet this requirement.
It asked that promotions for Super or Max not be shown.

- **Rationale:** Thomas never saw such a screen on the website, so no fix could be built or accepted ([REQ-034](#req-034)).
  [REQ-003](#req-003) still excludes unlocking paid features, and the rule of thumb for a [disputed fix](#requirement-conventions) keeps the out-of-hearts screen shown.
  A promotion seen later becomes a new requirement through [OPEN-A](#open-a).
- **Note:** the full text is in git, in version 0.14 of this document.

<a id="req-009"></a>**REQ-009 — Unit-completion animation (SHALL).**
**Withdrawn** (Thomas, 21 December 2026): no release has to meet this requirement.
It asked that the learner can continue within 1 second of the unit-completion animation appearing.
The screen that celebrates a completed unit was seen later the same day and is covered by [REQ-056](#req-056).

- **Rationale:** Thomas never saw the animation on the website, so it could not be measured ([REQ-034](#req-034)).
  An animation seen later becomes a new requirement through [OPEN-A](#open-a).
- **Note:** the full text is in git, in version 0.14 of this document.

<a id="req-010"></a>**REQ-010 — Listening-lesson intro and outro (SHALL).**
WHEN a listening lesson starts, THEN the first screen the learner sees SHALL be its first exercise.
Its intro, the ["important words" preview](glossary.md#important-words-preview), SHALL NOT be shown, neither before the first exercise nor behind it; Duolingo's app lets the learner skip it, unlike the website.
WHEN the learner has answered the last exercise of a listening lesson, THEN Skip the Fluff SHALL NOT display the outro, the animation that closes the lesson.
The learner SHALL reach the screen the website shows after the outro.
Skip the Fluff SHALL end the audio of the intro and of the outro within 0.2 seconds of its start.
WHILE the website saves the lesson after the outro, Skip the Fluff SHALL show a waiting indicator in place of the outro.
IF the next screen has not come 10 seconds after the outro was skipped, THEN Skip the Fluff SHALL remove the indicator and show the website's own screen.
The audio clips between the exercises SHALL be shown and heard in full.
Skip the Fluff SHALL NOT mute any audio.
The learner SHALL be able to tap at any time without disturbing any of this.
The fix is not disputed: the outro and the start of the intro are the same in every lesson of a course.
The end of the intro introduces the lesson's topic; it is skipped too.

- **Evidence:** intro and outro seen by Thomas on 20 December 2026, the outro added at his request the same day.
  The "important words" preview is that intro, not a screen of its own (Thomas, 21 December 2026).
- **Decided:** clarified by Thomas, 8 November 2026.
- **Note:** the exercise in which the learner matches audio snippets to the written words is not the preview.
  It is an exercise and stays: [REQ-012](#req-012) forbids touching it.
- **Rationale:** the website moves on by itself when the audio ends, so ending the audio early skips the screen ([spike](spikes/2026-12-31-listening-lesson.md)).
  A mute carried over to the next clip in a trial.
  Saving takes the website 3 to 4 seconds, for which a still, silent outro looks broken.
- **Decided:** ending the audio, skipping the whole intro, the waiting indicator and tapping at any time by Thomas, 31 December 2026 ([OPEN-L](#open-l)).
  The limits of 0.2 and 10 seconds were proposed by Claude and confirmed by Thomas the same day.

<a id="req-011"></a>**REQ-011 — Further distractions (SHOULD).**
Further non-exercise screens that Thomas identifies from screenshots taken during use SHOULD be removed.
Each one becomes its own requirement in this section before it is implemented, stating whether it is a [disputed fix](#requirement-conventions).

- **Open:** which screens ([OPEN-A](#open-a)).

<a id="req-050"></a>**REQ-050 — Daily-quest update after a lesson (SHALL).**
WHEN, after a lesson, the website shows a screen with the progress of the day's quests, THEN Skip the Fluff SHALL NOT display it.
Its fix is not disputed: the same progress shows on the website's quests page at any time.

- **Evidence:** seen by Thomas after the lesson summary, 19 December 2026.

<a id="req-051"></a>**REQ-051 — Chest reward after a lesson (SHALL).**
WHEN, after a lesson, the website shows a chest with a reward, such as a potion that doubles XP for a while, THEN Skip the Fluff SHALL NOT display it.
The learner SHALL receive the reward as if they had closed the screen themselves.
WHEN hiding the screen would lose the reward, THEN Skip the Fluff SHALL press the screen's own continue control instead of hiding it.
Its fix is not disputed: the screen only celebrates.
The reward is kept.

- **Evidence:** seen by Thomas after some lessons.
- **Decided:** the reward kept, decided by Thomas, 19 December 2026.

<a id="req-052"></a>**REQ-052 — Legendary challenge offer after a lesson (SHALL).**
WHEN, after a lesson, the website offers an extra-hard challenge that raises the lesson to Legendary, THEN Skip the Fluff SHALL NOT display the offer.
WHEN hiding the offer would leave the learner stuck, THEN Skip the Fluff SHALL press the offer's own control that declines it.
It SHALL NOT start the challenge.
Its fix is not disputed, although the offer asks for a choice: the challenge stays available on the [learning path](glossary.md#learning-path), so declining it loses nothing.

- **Evidence:** seen by Thomas, 19 December 2026.
- **Decided:** Thomas, 19 December 2026; hiding the offer as well as pressing its control, 24 December 2026.

<a id="req-053"></a>**REQ-053 — Chest on the learning path (SHALL).**
WHEN the [learning path](glossary.md#learning-path) shows a chest that the website marks as ready to open, and that must be opened before the next lesson can start, THEN Skip the Fluff SHALL open it as the learner's tap would.
The learner SHALL receive its reward.
It SHALL press nothing but the chest.
Skip the Fluff SHALL NOT display the chest's opening animation.
WHEN hiding the animation would stop the chest from opening or lose its reward, THEN Skip the Fluff SHALL display the animation.
Its fix is not disputed.

- **Rationale:** the chest asks for a tap that decides nothing.
  Its animation is slow and makes the page lag on the reference device (observed by Thomas, 19 December 2026).
- **Decided:** Thomas, 19 December 2026.
- **Note:** it is the first fix that presses a control ([roadmap](roadmap.md#phase-3-the-remaining-fixes)), so it is built last.

<a id="req-054"></a>**REQ-054 — A friend's achievement (SHALL).**
WHEN the website shows a notification about a friend's achievement, such as a streak, with a button to congratulate the friend, THEN Skip the Fluff SHALL NOT display it.
WHEN hiding the notification would leave the learner stuck, THEN Skip the Fluff SHALL press the notification's own control that dismisses it.
It SHALL NOT press the control that congratulates the friend.
Its fix is not disputed, although the notification asks for a choice: dismissing it loses nothing of the learner's own learning.

- **Evidence:** seen by Thomas on the [learning path](glossary.md#learning-path), at the start of the app or after a lesson: a friend's 14-day streak, with "Send congrats" and "Dismiss" (21 December 2026).
- **Decided:** Thomas, 21 December 2026.

<a id="req-055"></a>**REQ-055 — The course score's progress after a lesson (SHALL).**
WHEN, after a lesson, the website shows a screen with the progress towards the course's next score, THEN Skip the Fluff SHALL NOT display it.
WHEN hiding the screen would leave the learner stuck, THEN Skip the Fluff SHALL press the screen's own continue control.
Its fix is not disputed: the course score shows at the top of the [learning path](glossary.md#learning-path) at any time.

- **Evidence:** seen by Thomas after a lesson, between the lesson summary and the Legendary offer: "You're a step closer to increasing your Dutch Score!" with a bar from 25 to 26 (21 December 2026).
- **Decided:** Thomas, 21 December 2026.

<a id="req-056"></a>**REQ-056 — The completed unit after a lesson (SHALL).**
WHEN, after the lesson that completes a unit, the website shows a screen that celebrates the completed unit, THEN Skip the Fluff SHALL NOT display it.
WHEN hiding the screen would leave the learner stuck, THEN Skip the Fluff SHALL press the lesson's own continue control.
Its fix is not disputed: the screen only celebrates.

- **Evidence:** seen by Thomas after the last lesson of a unit, between the course score's progress and the leaderboard welcome: "You completed Unit 16!" with a picture and a continue button (21 December 2026).
- **Decided:** Thomas, 21 December 2026.
- **Note:** [REQ-009](#req-009), withdrawn the same morning, asked only that the learner can continue within 1 second of a unit-completion animation.
  The screen seen later is still and is removed instead.

<a id="req-057"></a>**REQ-057 — Monthly badge progress after a lesson (SHALL).**
WHEN, after a lesson, the website shows a screen with the progress towards the month's badge, THEN Skip the Fluff SHALL NOT display it.
WHEN hiding the screen would leave the learner stuck, THEN Skip the Fluff SHALL press the screen's own continue control.
Its fix is not disputed: the same progress shows on the website's quests page at any time.

- **Evidence:** seen by Thomas after a lesson, after the chest reward: a bar at 40 of 70 and "Keep it up to earn the December badge!" (22 December 2026).
  Seen again at 50 of 70, after the chest reward and before the completed unit ([REQ-056](#req-056)) (25 December 2026).
- **Decided:** Thomas, 22 December 2026.

<a id="req-012"></a>**REQ-012 — Acting only on non-exercise screens (SHALL).**
To remove a non-exercise screen, Skip the Fluff SHALL hide it wherever hiding alone lets the learner continue.
WHEN hiding would leave the lesson or the website stuck, for example a page that no longer scrolls, THEN Skip the Fluff SHALL press the website's own skip, continue or close control on that screen, whether or not the screen is hidden.
It SHALL NOT press a control in any other case, except those [REQ-051](#req-051) and [REQ-053](#req-053) name, in which a press keeps a reward the learner would otherwise lose or not get.
It SHALL NOT press a control that changes a setting, buys anything or subscribes to anything.
WHEN a screen named by [REQ-010](#req-010) plays audio, THEN Skip the Fluff SHALL end that audio early, so that the website moves on by itself.
It SHALL NOT end, mute or change any other audio.
It SHALL NOT interact with an exercise in any way.
IF a screen cannot be identified with confidence as a non-exercise screen, THEN Skip the Fluff SHALL leave it displayed and SHALL NOT act on it.
Actions the learner takes, such as the back gesture of [REQ-037](#req-037), are the learner's own and not covered by this requirement.

- **Rationale:** pressing a control on the wrong screen could answer or skip an exercise, which [REQ-003](#req-003) excludes; showing a distraction is the cheaper failure.
  Hiding comes first because Duolingo's terms forbid accessing the service by automated means: hiding changes only what the phone shows, while pressing a control acts on the service for the learner.
  Ending the audio of a listening lesson's intro or outro is like a press: the website moves on, and after the outro it saves the lesson a few seconds sooner.
  Those screens offer no control to press, and hidden they would keep playing.
- **Decided:** Thomas in the intake conversation and confirmed in the first elicitation pass, 8 November 2026; hiding first decided by Thomas in the second pass, 8 November 2026; ending audio decided by Thomas, 31 December 2026 ([OPEN-L](#open-l)).

## 3. Display and lesson flow

<a id="req-013"></a>**REQ-013 — Using the whole screen (SHALL).**
Skip the Fluff SHALL show the website without any browser interface (address bar, tabs, toolbars).
WHILE a lesson is shown, Android's status and navigation bars SHALL be hidden; outside a lesson they SHALL be shown.
WHILE a lesson is shown on the reference device, all of an exercise, including its check or continue button, SHALL be visible without scrolling.
This behaviour SHALL NOT have a switch in settings ([REQ-018](#req-018)).

- **Rationale:** in Chrome on the reference device, lesson content does not fit vertically (observed by Thomas, 8 November 2026); outside lessons the clock and normal navigation are more useful than the extra height.
- **Decided:** system bars and the missing switch decided by Thomas, 8 November 2026 ([OPEN-C](#open-c)).
  A story counts as a [lesson](glossary.md#lesson), here and in [REQ-037](#req-037): Thomas, 21 December 2026.

<a id="req-045"></a>**REQ-045 — Screen orientation (SHALL).**
Skip the Fluff SHALL allow the orientations the website allows in Chrome on the reference device.
WHEN the website can be used in landscape there, THEN Skip the Fluff SHALL follow Android's auto-rotate setting; otherwise it SHALL stay in portrait.
The promise of [REQ-013](#req-013) that an exercise fits without scrolling holds in portrait only.

- **Decided:** Thomas, 8 November 2026.
- **Note:** the website can be used in landscape, so Skip the Fluff follows auto-rotate ([OPEN-H](#open-h), resolved 9 November 2026).

<a id="req-014"></a>**REQ-014 — The lesson survives an app switch (SHALL).**
WHEN the learner leaves Skip the Fluff during a lesson and returns within 5 minutes, THEN the lesson SHALL continue at the exercise the learner left.
This behaviour SHALL NOT have a switch in settings ([REQ-018](#req-018)).

- **Measurement:** on the reference device, start a lesson, answer two exercises, switch to another app for 4 minutes, return; repeated 5 times, the lesson continues every time.
- **Rationale:** in Chrome, switching to ChatGPT to ask why an answer was wrong cancels the lesson (observed by Thomas, 8 November 2026).
- **Decided:** the 5-minute window and the missing switch were confirmed by Thomas, 8 November 2026 ([OPEN-C](#open-c)).
- **Note:** Android may end a background app under memory pressure; this requirement covers ordinary short switches.

<a id="req-015"></a>**REQ-015 — Pages outside the website (SHALL).**
WHEN the learner navigates to a page on a host that is not part of the website, THEN that page SHALL open in the phone's default browser, not inside Skip the Fluff.
Images, audio, scripts and other resources the website loads from other hosts are not affected.
WHEN the website starts a sign-in with Google, Facebook or Apple, THEN that sign-in SHALL also open in the default browser, until [OPEN-B](#open-b) is decided.
It does not sign the learner in to Skip the Fluff.

- **Rationale:** a third-party page inside the app would be outside the scope of the fixes and could break [REQ-020](#req-020) and [REQ-021](#req-021); Google rejects sign-in inside a WebView anyway.
- **Decided:** scope and level decided by Thomas, 8 November 2026.

<a id="req-037"></a>**REQ-037 — The back gesture (SHALL).**
WHEN the learner uses Android's back gesture or back button, THEN Skip the Fluff SHALL go back one page in the website's history.
WHILE a lesson is shown, the back gesture SHALL also go back one page in the website's history.
It SHALL NOT close the app then, even where the website's history has no earlier page.
Skip the Fluff SHALL NOT ask itself before the back gesture ends a lesson: the website asks, wherever the learner would lose something.
On the learning path, the page the website shows after sign-in, the back gesture SHALL close the app.

- **Evidence:** the website asks before it ends a story or a listening lesson, and a normal lesson once the learner has finished an exercise in it.
  Before that, a normal lesson ends without a question, and nothing is lost.
  With Skip the Fluff's own question as well, the learner had to confirm twice (Thomas, 21 December 2026).
- **Decided:** Thomas, 8 November 2026.
  A story counts as a [lesson](glossary.md#lesson), as in [REQ-013](#req-013): Thomas, 21 December 2026.
  Skip the Fluff's own question dropped in favour of the website's: Thomas, 21 December 2026.

<a id="req-038"></a>**REQ-038 — Microphone and audio (SHALL).**
WHEN the website asks for the microphone, THEN Skip the Fluff SHALL ask for Android's microphone permission if it has not been granted yet, and SHALL pass the learner's answer to the website.
Audio SHALL play as it does in Chrome, without an extra tap.
WHEN the learner refuses the microphone, THEN the website's own option to skip speaking exercises for now remains available; Skip the Fluff SHALL NOT use it on the learner's behalf ([REQ-012](#req-012)).

- **Acceptance:** on the reference device, a speaking exercise records the learner's voice and a listening exercise plays its audio by itself, as in Chrome.
- **Rationale:** a WebView grants neither the microphone nor audio without a tap by default, so speaking exercises could not be answered and listening exercises would wait for a tap.
- **Decided:** Thomas, 8 November 2026.

<a id="req-049"></a>**REQ-049 — Switching the microphone on later (SHALL).**
WHEN the website asks for the microphone and Android refuses it without its dialog or will not show its dialog again, because the learner has refused the microphone twice, THEN Skip the Fluff SHALL tell the learner that the microphone is off and where to switch it on.
The message SHALL offer a button that opens the app's page in Android's settings.
It SHALL show at most once per start of the app, in a bar at the bottom of the screen that the learner can close and that disappears by itself after a few seconds.
The refusal SHALL still reach the website as in [REQ-038](#req-038).
Skip the Fluff SHALL NOT use the website's skip option on the learner's behalf ([REQ-012](#req-012)).

- **Acceptance:** on the reference device, after the learner has refused the microphone twice, the next speaking exercise shows the message.
  Its button opens the app's page in Android's settings, where the microphone can be allowed.
  A second speaking exercise in the same start of the app shows no message.
- **Rationale:** after two refusals Android refuses the microphone by itself and shows no dialog, so only its app settings can switch it on again, which a learner who changes their mind would not find alone.
  Once per start, so that the message does not repeat in every speaking exercise.
  A bar rather than a dialog, so that the lesson goes on; Thomas accepted that it covers the website's lowest buttons until it disappears or is closed.
- **Decided:** Thomas, 10 November 2026.

<a id="req-044"></a>**REQ-044 — No connection (SHALL).**
IF the website cannot be reached, because the phone is offline or duolingo.com does not answer, THEN Skip the Fluff SHALL show its own screen saying so, with a button that tries again, instead of Android's raw error page.
It SHALL NOT retry by itself in a loop.
The menu button ([REQ-035](#req-035)) SHALL NOT show on that screen.

- **Rationale for no menu button:** there is nothing to mark, and a switch takes effect only once the website loads.
- **Decided:** level SHALL decided by Thomas, 8 November 2026, because the screen is small to build.
  No menu button: Thomas, 25 December 2026.
  No report from that screen either: Thomas, 31 December 2026. A report needs a connection, too.

## 4. Account and sign-in

<a id="req-016"></a>**REQ-016 — Email and password sign-in (SHALL).**
The learner SHALL be able to sign in with an email address and password, and SHALL stay signed in across restarts of the app and the phone until they sign out or the website ends the session.

- **Rationale:** Google blocks its sign-in inside embedded browsers, so email and password is the sign-in that works in the first release.
- **Decided:** Thomas, 8 November 2026.

<a id="req-039"></a>**REQ-039 — Password managers (SHOULD).**
Android's autofill, which password managers such as Google Password Manager and Bitwarden use, SHOULD be able to fill in the website's sign-in form.
The password manager fills the form directly; Skip the Fluff still SHALL NOT read or store the password ([REQ-021](#req-021)).

- **Acceptance:** on the reference device, Google Password Manager offers a saved Duolingo password in the sign-in form and fills it in.
- **Rationale:** typing a long password on a phone is where many learners give up.
- **Decided:** Thomas, 8 November 2026.

<a id="req-017"></a>**REQ-017 — Google sign-in (COULD).**
A later release COULD let the learner sign in with Google.

- **Decided:** Thomas wants this after the first release (8 November 2026).
- **Open:** how ([OPEN-B](#open-b)).

## 5. Settings and information

<a id="req-035"></a>**REQ-035 — The menu button (SHALL).**
Skip the Fluff SHALL show a small button over the website that opens its menu: settings ([REQ-018](#req-018)), about ([REQ-019](#req-019)) and reporting a problem ([REQ-033](#req-033)).
On the reference device it SHALL cover no control of the website.
WHILE a lesson is shown, the button SHALL be smaller and semi-transparent, placed where the website shows no control, and a tap on it SHALL mark the moment ([REQ-036](#req-036)) instead of opening the menu.
The menu SHALL have an entry that marks a problem.
The settings screen SHALL have a switch that hides the button during a lesson, on by default.
Outside a lesson the button SHALL NOT be hidden, except on the no-connection screen ([REQ-044](#req-044)).

- **Rationale:** the website fills the whole screen without browser interface ([REQ-013](#req-013)), so without the button the learner could not reach anything of Skip the Fluff's own.
- **Rationale for hiding it in a lesson only:** a learner whom nothing bothers does not need the flag.
  Outside a lesson the button is the only way back to the switch.
- **Decided:** Thomas, 8 November 2026.
  Marking outside a lesson: Thomas, 22 December 2026.
  Hiding the button during a lesson: Thomas, 25 December 2026.

<a id="req-036"></a>**REQ-036 — Marking a problem during a lesson (SHOULD).**
WHILE a lesson is shown, one tap on the menu button ([REQ-035](#req-035)) SHOULD mark that something is wrong at this moment, without leaving the lesson.
Outside a lesson the learner SHOULD be able to mark a problem too, as [REQ-035](#req-035) says.
The mark SHALL be saved at the tap.
WHEN it is saved, THEN a pop-up SHALL say so and ask what was wrong, with the answers of a fixed list: each screen that a fix removes, something stuck, a new distraction, something else.
The learner SHALL be able to close the pop-up without an answer ("Answer later"), which keeps the mark, and to delete a mark taken by accident ("Delete mark").
AFTER the pop-up is closed, a brief confirmation SHALL show whether the mark was kept or deleted.
AFTER the lesson, the menu button SHALL show that marks without an answer are waiting, without a popup or any other interruption.
WHILE there are marks, the menu SHALL have an entry that opens a list of them.
Each line of the list SHALL show the mark's time, the screens skipped in the two minutes before it, and its answer.
In the list the learner SHALL be able to add or change an answer, to delete one mark and to delete all of them.
WHEN marks are deleted from the list, THEN it SHALL offer to undo that until the learner leaves the list.
Deleting a mark SHALL delete its answer too.
The record of the fixes ([REQ-042](#req-042)) SHALL stay.
The learner reports the marks from the menu ([REQ-033](#req-033)).
WHEN the learner has submitted a report, THEN each mark in it SHALL note when, and the list SHALL show it.
A reported mark SHALL no longer count as waiting, even without an answer.
It SHALL be deleted by itself a week after the report, with its picture.
A mark SHALL hold only its time, the status of the fixes at that time ([REQ-042](#req-042)), the answer and the time of its report, never page content, typed text or a screenshot.

<a id="debug-build"></a>In a debug build, which is made for the project's own testing, a picture belongs to each mark as well:

- WHEN the learner taps the button, THEN the app SHALL take a picture of what it shows at that moment, without the pop-up.
- The picture SHALL be named after the time of its mark, and no two marks SHALL have the same time.
- It SHALL stay in the app's private storage until the maintainer reads it over USB, and SHALL NOT leave the phone in any other way.
- WHEN a mark is dropped, or deleted for good, THEN its picture SHALL be deleted too.
- IF the picture cannot be taken or saved, THEN the mark SHALL be kept without one.

A release SHALL NOT take a picture and SHALL NOT contain the code to take one.
The debug build can be downloaded by anyone, so its download page SHALL say that it takes these pictures.

- **Rationale:** a report is most useful when the problem is seen, but filling it in then would break the lesson.
  Most screens the fixes remove come after a lesson or on the [learning path](glossary.md#learning-path), so a mark taken only during a lesson would miss them.
  The learner does not remember later which screen a mark was about, so the pop-up asks at once.
- **Decided:** asked for by Thomas, 8 November 2026.
  Marking outside a lesson, the pop-up and removing a mark: Thomas, 22 December 2026.
  Pictures in a debug build only: Thomas, 22 December 2026.
  The list of marks, and that a mark with an answer no longer waits: Thomas, 30 December 2026, after a click dummy.
  That a mark notes its report and is deleted by itself: Thomas, 31 December 2026, after a click dummy.
- **Rationale for the week:** the learner can still look up what they reported while the issue is new, and the list does not fill up with marks that are dealt with.
- **Rationale for marks with an answer:** they need nothing more from the learner until they are reported.
  If they counted as waiting, the learner would have to delete them only to clear the dot.
- **Rationale for the pictures:** Thomas took screenshots by hand and matched them to the marks by the clock in the status bar.
  A picture can show the learner's profile and friends' names, so a release takes none.

<a id="req-018"></a>**REQ-018 — Switching fixes on and off (SHALL).**
Skip the Fluff SHALL have a settings screen on which the learner can switch the skipping of each screen of [section 2](#2-distraction-removal) on or off individually.
One switch SHALL cover every [fix](glossary.md#fix) of its screen.
Below each switch the settings screen SHALL say what the screen is and, where the learner could fear a loss, what they keep or where they still find it.
A switch above the others SHALL turn off all fixes at once.
WHILE it is off, the switches of the screens SHALL show as off and take no tap, and the menu ([REQ-035](#req-035)) SHALL say that all fixes are off.
WHEN it is turned on again, THEN each of them SHALL return to the position the learner chose.
Every fix SHALL be on by default, except a [disputed fix](#requirement-conventions), which SHALL be off by default ([REQ-001](#req-001)).
WHEN the learner leaves the settings screen after a change of what is skipped, THEN Skip the Fluff SHALL reload the website so that the change takes effect.
Settings cannot be opened during a lesson ([REQ-035](#req-035)), so the reload never ends one.
Full screen ([REQ-013](#req-013)) and keeping the lesson across an app switch ([REQ-014](#req-014)) SHALL NOT have switches.

- **Rationale for one switch per screen:** a screen can have several fixes, one that hides it and one that presses its button.
  Switching off only one of them could leave a lesson stuck.
- **Rationale for the switch for everything:** when something looks odd, it shows whether the cause is the website or Skip the Fluff.
  A fix once left the [learning path](glossary.md#learning-path) unable to scroll ([REQ-012](#req-012)).
- **Rationale for showing the switches as off:** they kept their positions at first.
  A grey switch that looked on then read as a fix that was still running.
- **Rationale for the reload:** the website is a [single-page app](glossary.md#single-page-app) that rarely loads a new page, so a change that waited for the next page load might never take effect.
- **Rationale for the missing switches:** those two are why the app exists, not optional fixes, and each switch adds a state to test.
- **Decided:** Thomas, 8 November 2026.
  One switch per screen, the switch for everything and the explanations: Thomas, 25 December 2026, after a click dummy.
  Switches that show as off while everything is off: Thomas, 26 December 2026, after trying the build.

<a id="req-019"></a>**REQ-019 — About and disclaimer (SHALL).**
Skip the Fluff SHALL have an about screen stating that it is unofficial, not affiliated with or endorsed by Duolingo, and used at the user's own risk, with its version, licence and a link to its repository.

<a id="req-033"></a>**REQ-033 — Reporting a problem from the app (SHOULD).**
WHEN the learner meets a distraction that is back or a screen that was wrongly hidden, THEN they SHOULD be able to start a report from inside Skip the Fluff in at most two taps: the menu button ([REQ-035](#req-035)), then "Report a problem".
WHEN the learner does so, THEN Skip the Fluff SHALL open its own report screen, for which the following holds.

- It SHALL say first that the report is public, that it opens on GitHub in the browser and that it needs a GitHub account.
- The learner SHALL be able to write one sentence on what they saw.
  The screen SHALL ask them to leave out names.
- It SHALL list the marks ([REQ-036](#req-036)), each with a tick that puts it in the report.
  Marks that were in no report yet SHALL be ticked, the others not.
- WHEN not all ticked marks fit into the report, THEN the oldest SHALL be left out, and the screen SHALL say how many.
- The learner SHALL be able to read the full text before it leaves the app.
- WHEN there is neither a sentence nor a ticked mark, THEN the screen SHALL ask for one of the two instead of opening the report.

WHEN the learner continues, THEN the report SHALL open as a pre-filled new issue in the repository, in the phone's default browser.
The learner reviews it there and submits it themselves.
WHEN the learner comes back from the browser, THEN Skip the Fluff SHALL ask whether they submitted the report.
Only if they say so SHALL the marks count as reported and the report be emptied.
Otherwise the sentence and the ticks SHALL stay as they were, until the learner submits the report or closes the app.
They SHALL also stay WHEN Android ends the app while the browser is open.

The report SHALL hold only the sentence, the ticked marks (time, answer and the screens skipped just before), the versions of the app, Android and the WebView, and the status of each screen ([REQ-042](#req-042)).
For a screen that failed, it SHALL name the [fix](glossary.md#fix) and the kind of error.
It SHALL NOT include the learner's account name, email address or page content.
The sentence SHALL NOT enter the record on the phone.
The issue SHALL say that it is public, that no screenshot is needed, and that names and profile pictures, also those of friends, are to be covered before one is added.
Skip the Fluff SHALL NOT take or attach a screenshot itself ([REQ-058](#req-058) could change that later).
The pictures that a debug build takes at a mark ([REQ-036](#req-036)) are the one exception, and a report SHALL NOT attach those either.

```mermaid
flowchart TD
  screen["Report screen: a sentence, ticked marks"] --> enough{"A sentence or<br/>a ticked mark?"}
  enough -- "no" --> ask["The screen asks for one of the two"]
  ask --> screen
  enough -- "yes" --> github["Pre-filled issue in the browser"]
  github --> back{"Back in the app:<br/>submitted?"}
  back -- "not yet" --> screen
  back -- "yes" --> noted["The marks count as reported,<br/>the report is empty again"]
```

- **Rationale for the question on return:** the browser does not tell the app whether the issue was submitted.
  Without the question, an abandoned report would be lost and its marks would count as reported (found by Thomas in the click dummy, 31 December 2026).
- **Rationale for GitHub only:** an emailed report brings personal data, the sender's address at the least, to the maintainer.
  What he would owe the sender by law is not settled ([OPEN-J](#open-j)).
  The price is that a learner without a GitHub account cannot report from the app.
- **Rationale for the note on screenshots:** GitHub issues are public and cannot be made private, so a careless screenshot publishes personal data of the learner and of others (raised by Thomas, 8 November 2026).
- **Note:** GitHub answers an address that is too long with an error.
  The limit met first is that of its sign-in page, which receives the address encoded a second time: 6,680 characters worked, 7,329 did not (tried 31 December 2026).
- **Rationale for the report itself:** a report is most useful right when the problem is seen; opening the browser keeps [REQ-020](#req-020), because Skip the Fluff itself sends nothing.
- **Decided:** asked for by Thomas, 8 November 2026.
  The exception for debug builds: Thomas, 22 December 2026.
  GitHub only, the question on return, marks or a sentence alone being enough, and the wording on screenshots: Thomas, 31 December 2026, after a click dummy.

<a id="req-046"></a>**REQ-046 — Emailed reports become issues automatically (COULD).**
A later release COULD turn emailed reports ([REQ-033](#req-033)) into issues in the repository without the maintainer copying them by hand.
Only the pre-filled part of a report (versions, fixes, fix status, marks) SHALL be published automatically.
The sender's address, their own text and attachments SHALL NOT be, because nobody has checked them for personal data.
Skip the Fluff itself SHALL still send nothing ([REQ-020](#req-020)).

- **Decided:** asked for by Thomas in his review, 8 November 2026.
- **Note:** GitHub has no address that accepts reports from anyone: creating an issue needs a token, and a token inside the APK could be extracted by anyone who downloads it.
- **Open:** whether reports are accepted by email at all ([OPEN-J](#open-j)), and how they would become issues ([OPEN-K](#open-k)).

## 6. Privacy and safety

<a id="req-020"></a>**REQ-020 — No data collection (SHALL).**
Skip the Fluff SHALL NOT make any network request other than these:

- those the website itself makes;
- those Android's WebView makes on its own for the learner's safety, such as [Safe Browsing](glossary.md#safe-browsing);
- the update check of [REQ-040](#req-040), once the learner has switched it on or when the learner starts it by hand.

It SHALL NOT contain analytics, tracking, advertising or crash reporting.

- **Decided:** Safe Browsing kept switched on by Thomas, 8 November 2026.

<a id="req-058"></a>**REQ-058 — A picture with a mark in a release (COULD).**
A later release COULD take a picture of the screen at each mark ([REQ-036](#req-036)), once the learner has switched it on.
WHEN it does, THEN the picture SHALL stay on the phone until the learner attaches it to a report themselves.

- **Rationale:** a mark's answer alone can say too little: the monthly badge ([REQ-057](#req-057)) was marked as "Something else", and only a recording showed what it was.
- **Note:** not planned for the first release.
  Whoever receives a picture that shows a name or a profile answers for keeping that personal data safe, even when the learner sent it by choice.
  This is not legal advice; it is to be checked against sources before this is built.
- **Decided:** left out for now by Thomas, 25 December 2026.

<a id="req-040"></a>**REQ-040 — Opt-in update check (SHALL).**
Skip the Fluff SHALL have a setting "Check for new releases", off until the learner switches it on.
On the first start, a one-time dialog SHALL ask whether to switch it on, with neither answer preselected.
The dialog SHALL say that GitHub then receives the phone's IP address once a day and that Skip the Fluff itself receives nothing.
WHILE the setting is on, Skip the Fluff SHALL ask GitHub at most once a day for the latest release.
WHEN a newer release exists, THEN the menu button ([REQ-035](#req-035)) SHALL show it, with a link to the release.
The about screen ([REQ-019](#req-019)) SHALL have a button "Check for updates now" that makes the same check at once, whether or not the setting is on, and says that it asks GitHub.
It SHALL answer that the app is up to date, that a newer release is available (with a link), or that GitHub could not be reached, without retrying by itself.
Each release SHALL state its minimum Android version in a machine-readable file attached to it.
WHEN a check finds a newer release that the phone's Android version cannot install, THEN Skip the Fluff SHALL say, in place of the link, that this phone gets no more updates and name the last version for it.

- **Rationale:** fixes reach learners only through new releases ([REQ-024](#req-024)).
  Duolingo changes the website often, so a learner who never hears of a release keeps a broken fix.
  Under the GDPR an IP address is personal data, so the check rests on the learner's consent, which they must give actively.
  This is not legal advice.
- **Rationale for the manual check:** a learner who keeps the setting off can still look for a release without comparing version numbers on GitHub.
- **Rationale for the notice:** a learner whose phone is left behind ([REQ-022](#req-022)) should know that their fixes will no longer be repaired.
- **Decided:** Thomas, 8 November 2026.
  The manual check and the notice were both asked for by Thomas while deciding [ADR-0004](adr/0004-minimum-android-10.md), 8 November 2026.

<a id="req-021"></a>**REQ-021 — No access to credentials (SHALL).**
Sign-in SHALL happen in the website's own form.
Skip the Fluff SHALL NOT read, store or transmit the learner's password.

<a id="req-031"></a>**REQ-031 — Consent and legal notices are left alone (SHALL).**
Skip the Fluff SHALL NOT hide, accept, decline or otherwise answer the website's cookie consent banner, privacy notices, terms of service or any other legal notice.
No fix of [section 2](#2-distraction-removal) SHALL target them, even where they interrupt a lesson.

- **Rationale:** under the EU's General Data Protection Regulation (GDPR) and Germany's Telecommunications Digital Services Data Protection Act (TDDDG, § 25), consent to cookies must be given by the user themselves.
  A tool that answered the banner for them would make that consent invalid, and the project would be responsible.
- **Decided:** raised by Thomas's question on European and German data law, 8 November 2026.

## 7. Execution environment

<a id="req-022"></a>**REQ-022 — Supported devices (SHALL).**
Skip the Fluff SHALL run on Android phones with Android 10 (API level 29) or later, and SHALL be accepted on the reference device.
WHEN Google stops updating Chrome and its WebView for an Android version, THEN the next release SHALL raise the minimum to match and its release notes SHALL say so.

- **Rationale:** on older versions the [WebView](glossary.md#webview) no longer receives security fixes, yet it shows the page on which the learner types their password.
- **Decided:** Thomas, 8 November 2026 ([ADR-0004](adr/0004-minimum-android-10.md), resolving [OPEN-D](#open-d)).

<a id="req-048"></a>**REQ-048 — Unsupported WebView (SHALL).**
IF at start the phone's [WebView](glossary.md#webview) lacks what the [fixes](glossary.md#fix) need, THEN Skip the Fluff SHALL show its own screen instead of the website.
The screen SHALL say what is missing and SHALL have a button that opens the WebView's page in the Play Store.
It SHALL say that the phone is not supported when no update is offered, and how to uninstall the app.
It SHALL NOT offer to continue without fixes.

- **Rationale:** Android checks only the Android version when it installs an app; the WebView is a separate app that updates on its own and can change after installation, so only the app itself can check it.
  Without fixes the app has no purpose.
- **Decided:** Thomas, 8 November 2026, while deciding [ADR-0002](adr/0002-fix-engine.md).

<a id="req-029"></a>**REQ-029 — Language (SHALL).**
The app's interface, the README and all documentation SHALL be in English.

- **Decided:** Thomas, 8 November 2026.

## 8. Maintainability

<a id="req-023"></a>**REQ-023 — Fixes kept apart from the app (SHALL).**
Each fix SHALL be defined separately from the rest of the app and SHALL name the requirement it implements.

- **Acceptance:** when the website changes, repairing a fix changes only that fix's definition.
- **Rationale:** Duolingo can change the website at any time, so fixes are the part that will need repair most often.

<a id="req-024"></a>**REQ-024 — Fixes ship with the app (SHALL).**
Fixes SHALL be delivered only inside the installed app, and an updated fix only through a new release.
Skip the Fluff SHALL NOT download fixes, rules or code at run time.
An APK installed through [REQ-041](#req-041) is a new release, not code downloaded at run time: the learner confirms it and Android checks its signature.

- **Rationale:** code downloaded at run time could be altered in transit or at its source without review.
- **Decided:** Thomas, 8 November 2026.

<a id="req-025"></a>**REQ-025 — A broken fix fails safe (SHALL).**
IF a fix no longer matches the website, THEN Skip the Fluff SHALL show the website unchanged for that fix, SHALL NOT crash, and SHALL NOT block the lesson.

<a id="req-042"></a>**REQ-042 — Fix status (SHOULD).**
Skip the Fluff SHOULD record, on the phone only, how many lessons the learner has completed since each screen was last skipped, and SHOULD show this at the screen's switch ([REQ-018](#req-018)), e.g. "Last skipped 12 lessons ago".
A lesson during which the screen's switch was off SHALL NOT count.
WHILE a screen's switch is off, the settings screen SHALL show no status for it.
WHEN a screen that has to be closed was hidden but not closed within 5 seconds, THEN the settings screen and the report ([REQ-033](#req-033)) SHOULD flag it as possibly broken, until it is skipped completely again.
WHEN a fix fails with an error, THEN Skip the Fluff SHOULD record the fix, the time and the kind of error.
The settings screen and the report SHOULD flag the fix's screen as failed, with the time, until the screen is skipped again.
AFTER the lesson, the menu button ([REQ-035](#req-035)) SHOULD show that a failure is waiting, without a popup or any other interruption, and the menu SHOULD name the screen.
WHEN the learner taps that entry, THEN the settings screen SHOULD open at that screen and highlight it, and the menu button SHALL no longer show the failure.
The record SHALL NOT include page content or account data.
It SHALL leave the phone only inside a report the learner sends themselves ([REQ-033](#req-033)).
The maintainer can also read the record of a debug build over USB, together with the pictures of its marks ([REQ-036](#req-036)).

- **Rationale:** the record tells the learner whether a screen is still skipped, and the maintainer which fix to repair first.
  Lessons are counted instead of days because days without use say nothing about a fix (raised by Thomas in his review, 8 November 2026).
- **Decided:** Thomas, 8 November 2026.
  Failure handling added by Thomas in his review of [ADR-0002](adr/0002-fix-engine.md), 8 November 2026.
  One status per screen, "hidden but not closed" as the sign of a broken fix, and the way from the menu to a failure: Thomas, 30 December 2026, after a click dummy.
- **Rationale for "hidden but not closed":** until version 0.23, a fix counted as possibly broken after a number of lessons without effect.
  The record of the [reference device](glossary.md#reference-device) from 22 to 26 December 2026 showed that no such number fits.
  Even the "use the app" prompt ([REQ-005](#req-005)) stayed away for 6 to 12 lessons in a row while its fix worked.
  In the same record, every screen that closed did so within a second.
  Four times a screen was hidden but not closed, and Thomas marked a problem within 11 seconds each time.
- **Known limit:** a fix that no longer recognises its screen ([REQ-025](#req-025)) is not flagged.
  The learner sees the screen again and can mark it ([REQ-036](#req-036)).

## 9. Licence, naming and distribution

<a id="req-026"></a>**REQ-026 — Licence (SHALL).**
Skip the Fluff SHALL be released under the GNU General Public License v3.0 only.

- **Rationale:** changes others make stay open; the existing unofficial Duolingo desktop wrapper, "DL: language lessons" by hmlendea on Flathub ([hmlendea/dl-desktop](https://github.com/hmlendea/dl-desktop)), uses the same licence and appears to be tolerated by Duolingo.
- **Decided:** Thomas, 8 November 2026.

<a id="req-027"></a>**REQ-027 — Name and branding (SHALL).**
The product SHALL be named Skip the Fluff.
Its name, icon and assets SHALL NOT use Duolingo's name, logo, mascot (including the name "Duo"), owl imagery or brand colours.
Duolingo SHALL be mentioned only to describe what the app works with ("an unofficial, distraction-free wrapper for duolingo.com").
The repository is [thomaswening/skip-the-fluff](https://github.com/thomaswening/skip-the-fluff), public from its creation.

- **Rationale:** trademark is where a complaint from Duolingo is most likely.
- **Decided:** name chosen by Thomas, 8 November 2026; name clearance and visibility in [OPEN-E](#open-e).

<a id="req-028"></a>**REQ-028 — Distribution (SHALL).**
The first release SHALL be distributed as a signed APK on the repository's GitHub Releases.
Distribution through F-Droid COULD follow ([OPEN-G](#open-g)).
Distribution through the Google Play Store is OUT OF SCOPE: Play does not allow apps whose main purpose is to show a website without its owner's permission.

- **Decided:** Thomas, 8 November 2026.

<a id="req-043"></a>**REQ-043 — Updates keep sign-in and settings (SHALL).**
Every release SHALL be signed with the same [signing key](glossary.md#signing-key) and SHALL install over the previous release without uninstalling it.
Sign-in ([REQ-016](#req-016)) and settings ([REQ-018](#req-018), [REQ-040](#req-040)) SHALL survive the update.
How the key is kept safe is for an [ADR](glossary.md#adr).

- **Acceptance:** install release N, sign in, change a setting, install release N+1 over it; the learner is still signed in and the setting is unchanged.
- **Rationale:** Android refuses an update signed with another key, so the learner would have to uninstall first and would lose sign-in and settings.
- **Decided:** Thomas, 8 November 2026.

<a id="req-041"></a>**REQ-041 — Installing updates from the app (COULD).**
A later release COULD, WHEN the update check ([REQ-040](#req-040)) finds a newer release and the learner confirms, download its APK and hand it to Android to install.
Android installs it only if it is signed with the same key ([REQ-043](#req-043)).

- **Decided:** asked for by Thomas, 8 November 2026.
- **Open:** whether the permission this needs is acceptable ([OPEN-I](#open-i)).

<a id="req-030"></a>**REQ-030 — README (SHALL).**
The repository SHALL have a README that states:

- what Skip the Fluff does and does not do ([REQ-003](#req-003));
- how to install it;
- how to learn of new releases ([REQ-040](#req-040));
- the disclaimer of [REQ-019](#req-019);
- how to report a fix that has stopped working ([REQ-033](#req-033));
- once reports by email are accepted ([OPEN-J](#open-j)), what happens to the personal data in an emailed report: who reads it, that it is deleted once handled, and that only content without personal data is copied into public issues.

<a id="req-047"></a>**REQ-047 — System requirements stated before installing (SHALL).**
The README ([REQ-030](#req-030)), the installation guide ([REQ-032](#req-032)) and every release page SHALL state the minimum Android version ([REQ-022](#req-022)), that the phone's [WebView](glossary.md#webview) must still receive updates ([REQ-048](#req-048)), and the WebView version the release was tested with on the reference device, and SHALL say how to check and update the phone's WebView.
There is no fixed minimum WebView version ([ADR-0004](adr/0004-minimum-android-10.md)).

- **Acceptance:** a learner can tell from the release page alone, before downloading the [APK](glossary.md#apk), whether their phone is supported.
- **Rationale:** a learner whose phone cannot run the fixes should find out before installing, not after.
- **Decided:** Thomas, 8 November 2026, while deciding [ADR-0002](adr/0002-fix-engine.md).

<a id="req-032"></a>**REQ-032 — Installation guide for non-technical users (SHALL).**
The first release SHALL come with a step-by-step installation guide, linked from the README, for learners who have never installed an app outside the Play Store.
It SHALL cover downloading the APK on the phone, allowing the browser to install apps, the warnings Android and Google Play Protect show, installing an update, and uninstalling, with a screenshot of each screen on the reference device.

- **Acceptance:** a person who has never [sideloaded](glossary.md#sideloading) an app installs Skip the Fluff on their own phone using only the guide, without help.
  The test needs such a volunteer, found before the first release.
- **Rationale:** [REQ-002](#req-002) makes installation possible without a computer, but the security warnings on the way are what stop non-technical users.
- **Decided:** asked for by Thomas, 8 November 2026.

<a id="open-decisions"></a>
## 10. Deferred capabilities and unresolved decisions

An open decision is resolved immediately before the work that depends on it, not in advance: several are better settled with evidence from a [spike](glossary.md#spike) than by argument, and one settled early on a guess is worse than one settled late on a measurement.
The roadmap names, per phase, which decisions that phase needs, and a phase is not complete until they are recorded here.
Each decision below therefore carries a **Needed by** note saying what it blocks.
A decision stays in this section once settled, marked **Resolved**, so that the reasoning survives the decision.

<a id="open-a"></a>**OPEN-A — Which further distractions to remove.** [REQ-011](#req-011).
Which further non-exercise screens should Skip the Fluff remove?

- **Candidates:** Thomas will send screenshots of screens to remove as they come up in lessons.
  Each becomes a requirement in [section 2](#2-distraction-removal).
- **Dropped:** the puzzle animation and its screen, reported by Thomas on 8 November 2026: it shows only in Duolingo's app, not on the website (Thomas, 21 December 2026).
- **Reported with screenshots on 19 December 2026:** the streak screen, which [REQ-007](#req-007) covers as written; the daily-quest update ([REQ-050](#req-050)); the chest reward after a lesson ([REQ-051](#req-051)); the Legendary challenge offer ([REQ-052](#req-052)); the chest on the learning path ([REQ-053](#req-053)).
- **Seen by Thomas on 21 December 2026:** the leaderboard welcome after a lesson, which [REQ-006](#req-006) covers as written; a friend's achievement on the learning path ([REQ-054](#req-054)); the course score's progress after a lesson ([REQ-055](#req-055)); the completed unit after a lesson ([REQ-056](#req-056)).
- **Seen by Thomas on 22 December 2026:** the chest reward after a lesson, which [REQ-051](#req-051) covers as written; the monthly badge's progress after a lesson ([REQ-057](#req-057)).
- **Decided:** the screens after the last exercise of a lesson (lesson summary, streak extended, daily-quest progress, chests, XP-boost and friend-quest offers) get no general rule: each is collected here like any other screen.
  Decided by Thomas, 8 November 2026.
- **Needed by:** [Phase 3](roadmap.md#phase-3-the-remaining-fixes), one screen at a time; collected continuously.

<a id="open-b"></a>**OPEN-B — How to support Google sign-in.** [REQ-017](#req-017), [REQ-021](#req-021).
How should Skip the Fluff support Google sign-in?

- **Note:** Google rejects sign-in from embedded browsers.
- **Candidates:** sign in through a [Custom Tab](glossary.md#custom-tab) and hand the session over to the app (works, but the hand-over is fragile and must not violate [REQ-021](#req-021)).
- **Candidates:** ask Google users to add a password to their Duolingo account (no code, but a manual step for users).
- **Until then:** until it is decided, a Google sign-in opens in the default browser ([REQ-015](#req-015)).
- **Needed by:** [Phase 6](roadmap.md#phase-6-google-sign-in), after 1.0.

<a id="open-c"></a>**OPEN-C — Full-screen details and further switches.** [REQ-013](#req-013), [REQ-014](#req-014), [REQ-018](#req-018).
Are Android's status and navigation bars hidden during lessons or always, and can [REQ-013](#req-013) and [REQ-014](#req-014) be switched off?

- **Resolved** (8 November 2026): the bars are hidden only while a lesson is shown, so that the clock and normal navigation stay available elsewhere.
  Neither full screen nor keeping the lesson gets a switch: they are why the app exists, and each switch adds a state to test.
  Accepted by Thomas as proposed, 8 November 2026.

<a id="open-d"></a>**OPEN-D — Minimum Android version.** [REQ-022](#req-022).
Which Android version is the minimum?

- **Resolved** ([ADR-0004](adr/0004-minimum-android-10.md)): Android 10 (API level 29).
  Decided by Thomas, 8 November 2026.
- **Rationale:** Chrome and its WebView stopped receiving updates for Android 8 and 9 with Chrome 138 in mid-2025, so on those versions the WebView would show the sign-in page without security fixes.
  Android 8.0 would have been the lowest version that supports everything the app needs.
  The minimum follows Chrome's support from now on, and a learner whose phone is left behind is told through the update check ([REQ-040](#req-040)).

<a id="open-e"></a>**OPEN-E — Name clearance.** [REQ-027](#req-027).
Is the name Skip the Fluff free to use?

- **Evidence:** a web check by Claude on 8 November 2026 found no app, F-Droid entry or GitHub project named Skip the Fluff, but a YouTube summary channel and a consulting agency use the phrase, and the EUIPO and DPMA registers were not searched.
- **Resolved** (8 November 2026): a search by Claude in [TMview](https://www.tmdn.org/tmview/) on 8 November 2026, which covers the EUIPO, DPMA, USPTO, UKIPO and most national offices, found no trade mark containing "skip the fluff", "skipthefluff" or "skip fluff" (a control search for "duolingo" returned 101 marks, so the search worked).
  The closest mark is the single word "Fluff", filed in France on 16 September 2026 for classes 9, 41 and 42 (INPI 5298706); it does not cover the phrase.
  This is not legal advice.
  On this evidence Thomas decided, 8 November 2026, to keep the name and create the repository public.

<a id="open-f"></a>**OPEN-F — How fast "without waiting" is.** [REQ-009](#req-009), [REQ-010](#req-010).
What is a measurable threshold for the time from a non-exercise screen appearing to the learner being able to continue?

- **Resolved** (8 November 2026): within 1 second, measured on the reference device from the first frame of the screen to the next screen being shown or a continue control being usable.
  [REQ-009](#req-009), which used it, is withdrawn (21 December 2026).
  [REQ-010](#req-010) needs no threshold: its intro screens are not shown at all.
  Accepted by Thomas as proposed, 8 November 2026.
- **Rationale:** one second feels immediate yet leaves time to identify the screen with confidence before acting on it ([REQ-012](#req-012)).

<a id="open-g"></a>**OPEN-G — Distribution through F-Droid.** [REQ-028](#req-028).
Should Skip the Fluff be distributed through F-Droid?

- **Candidates:** F-Droid builds apps from source and reviews them, which reaches users who avoid unknown APKs, but it requires reproducible builds and an F-Droid metadata entry.
- **Decided:** Thomas decided, 8 November 2026, that F-Droid stays a COULD until then.
- **Needed by:** [Phase 7](roadmap.md#phase-7-f-droid), after 1.0.

<a id="open-h"></a>**OPEN-H — Does the website work in landscape?** [REQ-045](#req-045).
Can duolingo.com be used in landscape in Chrome on the reference device, or does it ask the learner to rotate back?

- **Note:** Thomas checks it by turning the phone during a lesson in Chrome.
  Raised in the second elicitation pass, 8 November 2026.
- **Resolved** (9 November 2026): the website can be used in landscape.
  So Skip the Fluff follows Android's auto-rotate setting ([REQ-045](#req-045)).
  Decided by Thomas, 9 November 2026.
- **Evidence:** Thomas turned the phone during a lesson; the lesson went on and the layout adapted to the wide screen.
  He checked it in Firefox, not Chrome.
  The layout comes from the website's own CSS, which every current browser applies alike, so the result was taken as it is.
  The first build of phase 1 shows the same in the app's own [WebView](glossary.md#webview).

<a id="open-i"></a>**OPEN-I — Permission for installing updates from the app.** [REQ-041](#req-041).
Should a display tool ask for Android's "install unknown apps" permission, or should it only open the release page so that the browser installs the APK as in [REQ-032](#req-032)?

- **Note:** an app that installs APKs needs Android's "install unknown apps" permission, which the learner grants in system settings and which Android warns about.
  Raised in the second elicitation pass, 8 November 2026.
- **Needed by:** [Phase 8](roadmap.md#phase-8-installing-updates-from-the-app), which implements [REQ-041](#req-041).

<a id="open-j"></a>**OPEN-J — Reports by email.** [REQ-033](#req-033), [REQ-046](#req-046).
Should Skip the Fluff accept reports by email at all, and what would Thomas then owe a sender by law?

- **Why it is open:** most learners have no GitHub account.
  An email, however, brings at least the sender's address to Thomas, and perhaps a screenshot with names.
- **To investigate:** whether Thomas is a controller under the [GDPR](https://gdpr-info.eu/) for such emails ([article 4](https://gdpr-info.eu/art-4-gdpr/)) or the exemption for personal activity applies ([recital 18](https://gdpr-info.eu/recitals/no-18/)), what he must tell a sender ([article 13](https://gdpr-info.eu/art-13-gdpr/)), and when he must delete an email.
- **If the answer is yes:** the address should be a mailbox created for the project, not Thomas's personal one, so that reports stay apart from his own mail and can be handed over (raised in his review of v0.3, 8 November 2026).
- **Decided so far:** reports go to GitHub only. Thomas, 31 December 2026.
- **Needed by:** no phase before [phase 9](roadmap.md#phase-9-emailed-reports-become-issues), which depends on it.

<a id="open-k"></a>**OPEN-K — How emailed reports become issues.** [REQ-046](#req-046).
How should emailed reports become issues?

- **Candidates:** a scheduled GitHub Actions workflow that reads the report mailbox, with its credentials kept as a repository secret, and opens an issue per report (no server).
- **Candidates:** a small serverless function that holds the token and receives mail through a forwarding service (faster, but a service outside GitHub to run and keep safe).
- **Note:** either must drop the sender's address, free text and attachments before publishing.
  Raised in Thomas's review of v0.3, 8 November 2026.
- **Needed by:** [Phase 9](roadmap.md#phase-9-emailed-reports-become-issues), which implements [REQ-046](#req-046).

<a id="open-l"></a>**OPEN-L — Can the listening-lesson intro and outro be removed?** [REQ-010](#req-010), [REQ-012](#req-012).
Can Skip the Fluff skip the intro of a listening lesson, remove its outro and silence the audio of both, within what [REQ-012](#req-012) allows?

- **Note:** the website offers no control that skips the intro; the app does ([REQ-010](#req-010)).
- **Resolved** (31 December 2026): yes, by moving the audio to its end as soon as it starts.
  The website then moves on by itself.
  [REQ-012](#req-012) allows this third kind of action for these two screens only.
  Decided by Thomas, 31 December 2026.
- **Evidence:** the [spike](spikes/2026-12-31-listening-lesson.md) on the reference device: nothing of the intro and 0.02 seconds of the outro were heard, and every clip played in full.
- **Rejected:** hiding the screens and pressing a continue control, because there is no such control and the audio plays on.
- **Rejected:** silencing the audio, because the learner still waits and a mute carried over to the next clip.

<a id="revision-history"></a>
## 11. Revision history

Each decision is recorded, with who took it and when, in the requirement or open decision it changed; this table only says which pass changed what.

| Version | Date | Pass | Changes |
|---|---|---|---|
| 0.1 | 8 Nov 2026 | Intake | First draft from the intake conversation, in the project-inception format. Replaces an informal draft written before the format was found. Records Thomas's decisions on [REQ-012](#req-012), [REQ-016](#req-016), [REQ-018](#req-018), [REQ-024](#req-024), [REQ-026](#req-026) to [REQ-029](#req-029); opens [OPEN-A](#open-a) to [OPEN-F](#open-f). |
| 0.2 | 8 Nov 2026 | 1 | Adds the term [disputed fix](#requirement-conventions) and ships such fixes switched off ([REQ-001](#req-001), [REQ-011](#req-011), [REQ-018](#req-018)). Resolves [OPEN-C](#open-c) (system bars hidden only in lessons, no switches for [REQ-013](#req-013) and [REQ-014](#req-014)), [OPEN-E](#open-e) (TMview search clear; repository public) and [OPEN-F](#open-f) (1 second in [REQ-009](#req-009)). Confirms [REQ-012](#req-012) and the 5-minute window of [REQ-014](#req-014). Opens [OPEN-G](#open-g) for F-Droid ([REQ-028](#req-028)). Names the prior art, "DL: language lessons", in [REQ-026](#req-026); there is no separate prior-art document. Commits follow [Conventional Commits](glossary.md#conventional-commits) with [release-please](glossary.md#release-please) and [SemVer](glossary.md#semver) from 0.x, as in CrateEdit; this is recorded in [development.md](development.md). After Thomas's review: defines the "important words" preview in [REQ-010](#req-010); adds [REQ-031](#req-031) (consent and legal notices left alone), [REQ-032](#req-032) (installation guide) and [REQ-033](#req-033) (reporting from the app, with a warning about personal data in screenshots); records the puzzle animation in [OPEN-A](#open-a). |
| 0.3 | 8 Nov 2026 | 2 | Adds [REQ-034](#req-034) (a fix counts as working after 5 occasions on the reference device) and [REQ-035](#req-035) to [REQ-045](#req-045): menu button, marking a problem during a lesson, back gesture, microphone and audio, password managers, opt-in update check, installing updates from the app (COULD), fix status, updates keeping sign-in and settings, no-connection screen, screen orientation. [REQ-012](#req-012) now hides first and presses a control only where hiding leaves the lesson stuck. [REQ-008](#req-008) leaves the out-of-hearts screen alone. [REQ-015](#req-015) is a SHALL and covers subdomains and third-party sign-in; [the website](#requirement-conventions) now includes duolingo.com's subdomains. [REQ-018](#req-018) reloads the website on leaving settings. [REQ-020](#req-020) allows Safe Browsing and the opt-in update check. [REQ-033](#req-033) reworded so that its SHALLs apply once the report is offered; it now carries the fix status and the marks. [REQ-024](#req-024), [REQ-030](#req-030) and [REQ-032](#req-032) adjusted to match. Records in [OPEN-A](#open-a) that lesson-end screens are collected case by case. Opens [OPEN-H](#open-h) (landscape) and [OPEN-I](#open-i) (install permission). Links the glossary's first uses. After Thomas's review: [REQ-033](#req-033) sends reports by email by default, with the GitHub issue as an option; adds [REQ-046](#req-046) (emailed reports become issues automatically, COULD) and [OPEN-J](#open-j) and [OPEN-K](#open-k); [REQ-042](#req-042) counts lessons instead of days; [REQ-030](#req-030) adds the README's note on emailed reports. |
| 0.3 | 8 Nov 2026 | Acceptance | Accepted by Thomas as good enough to design against, without a third elicitation pass. No requirement changed. Design starts with [ADR-0001](adr/0001-android-webview.md). |
| 0.4 | 8 Nov 2026 | 3, made during design | Adds [REQ-047](#req-047) (system requirements stated before installing) and [REQ-048](#req-048) (a screen for an unsupported WebView instead of the website without fixes), decided by Thomas while deciding [ADR-0002](adr/0002-fix-engine.md). After Thomas's review of [ADR-0002](adr/0002-fix-engine.md): [REQ-042](#req-042) records a fix that fails with an error, flags it as failed and shows it on the menu button after the lesson. |
| 0.5 | 8 Nov 2026 | 4, made during design | Resolves [OPEN-D](#open-d) with [ADR-0004](adr/0004-minimum-android-10.md): [REQ-022](#req-022) sets Android 10 as the minimum and follows Chrome's support. [REQ-040](#req-040) adds a button to check for updates by hand and a notice when the phone gets no more releases; [REQ-020](#req-020) allows the manual check. [REQ-047](#req-047) states the tested WebView version instead of a fixed minimum. |
| 0.6 | 8 Nov 2026 | Roadmap | No requirement changed. The **Needed by** note of each open decision names the [roadmap](roadmap.md) phase that needs it: [OPEN-A](#open-a), [OPEN-B](#open-b), [OPEN-G](#open-g), [OPEN-H](#open-h), [OPEN-I](#open-i), [OPEN-J](#open-j) and [OPEN-K](#open-k). The **Resolved** labels of [OPEN-C](#open-c), [OPEN-E](#open-e) and [OPEN-F](#open-f) are written as the docs check reads them. |
| 0.7 | 9 Nov 2026 | Roadmap review | Adds to the convention [disputed fix](#requirement-conventions) a rule of thumb for deciding it, with a later change allowed when learners ask to keep a screen. Raised by Thomas's question in his review of the roadmap. |
| 0.8 | 9 Nov 2026 | Phase 1 | Resolves [OPEN-H](#open-h): the website can be used in landscape, so [REQ-045](#req-045) follows auto-rotate. |
| 0.9 | 10 Nov 2026 | Phase 1 | Adds [REQ-049](#req-049): after the learner has refused the microphone twice, a bar says where to switch it on, once per start of the app. Decided by Thomas in his review of the permission bridge for [REQ-038](#req-038). |
| 0.10 | 19 Dec 2026 | Phase 3 | Adds [REQ-050](#req-050) (daily-quest update), [REQ-051](#req-051) (chest reward after a lesson, the reward kept), [REQ-052](#req-052) (Legendary challenge offer) and [REQ-053](#req-053) (chest on the learning path, opened by a press), none of them disputed, from Thomas's screenshots of 19 December 2026. [REQ-007](#req-007) records the streak screen it covers. [REQ-006](#req-006) and [REQ-008](#req-008) to [REQ-010](#req-010) are marked as not seen on the website. [REQ-012](#req-012) states its press as a SHALL with a WHEN condition instead of a MAY, and names the two new cases for a press. [REQ-018](#req-018) and [REQ-031](#req-031) refer to section 2 instead of a range of requirements, so that they cover the new fixes. |
| 0.11 | 20 Dec 2026 | Phase 3 | [REQ-010](#req-010) covers the outro of a listening lesson too. Its intro is skippable in Duolingo's app, not on the website, as Thomas corrected. Neither intro nor outro plays its audio. Intro and outro were seen by Thomas, so the requirement is no longer marked as not seen. Its fix is not disputed. |
| 0.12 | 20 Dec 2026 | Phase 3 | [REQ-012](#req-012) presses a skip, continue or close control when hiding would leave the lesson or the website stuck, hidden or not. Hiding the prompt of [REQ-005](#req-005) left the learning path unable to scroll, so its fix also presses the prompt's own close button. Decided by Thomas, 20 December 2026. |
| 0.13 | 21 Dec 2026 | Phase 3 | [REQ-006](#req-006) records the leaderboard welcome after a lesson, which Thomas saw on 21 December 2026, so it is no longer marked as not seen. Its fix is not disputed. Decided by Thomas, 21 December 2026. |
| 0.14 | 21 Dec 2026 | Editorial | No requirement or open decision changed. Each is now written as its statement followed by a labelled list (acceptance, measurement, rationale, evidence, who decided, notes), one sentence per line, as the project-inception format asks; long enumerations in [REQ-003](#req-003), [REQ-020](#req-020) and [REQ-030](#req-030) are lists. Each open decision states its question as a question. The conventions say how a requirement is laid out. Asked for by Thomas, who found the one-line entries illegible and their diffs a wall of text, 21 December 2026. |
| 0.15 | 21 Dec 2026 | Scope of the first release | Withdraws [REQ-008](#req-008) and [REQ-009](#req-009): their screens were never seen, so they cannot be accepted. Each is cut to a stub that keeps its ID, says what it asked and why it was withdrawn; the [disputed-fix](#requirement-conventions) table, the reference device and [OPEN-F](#open-f) no longer depend on their text. [OPEN-A](#open-a) drops the puzzle animation, which shows only in Duolingo's app; the table names the streak screen as its example instead. [REQ-010](#req-010) records that the "important words" preview is the listening-lesson intro, not a screen of its own; the exercise that matches audio snippets to written words stays. [REQ-034](#req-034) no longer names [REQ-009](#req-009) as its example. [REQ-006](#req-006) records that the leaderboard welcome shows often. [REQ-010](#req-010) stays and opens [OPEN-L](#open-l): a spike shows whether the intro and outro can be removed. The conventions forbid MAY and keep IF for faults; the disputed-fix rule decides instead of MAY, and [REQ-033](#req-033), [REQ-038](#req-038), [REQ-045](#req-045), [REQ-048](#req-048) and [REQ-049](#req-049) use WHEN for conditions that are no faults. The settled open decisions [OPEN-C](#open-c), [OPEN-D](#open-d), [OPEN-E](#open-e), [OPEN-F](#open-f) and [OPEN-H](#open-h) drop their Needed by notes. Decided by Thomas, 21 December 2026. |
| 0.16 | 21 Dec 2026 | Phase 3 | Adds [REQ-054](#req-054): a notification about a friend's achievement, such as a streak, is not shown; its own dismiss control is pressed only where hiding leaves the learner stuck, never the one that congratulates. Not disputed. Adds [REQ-055](#req-055): the screen with the progress towards the course's next score after a lesson is not shown; its own continue control is pressed where hiding leaves the learner stuck. Not disputed: the score shows on the learning path. Adds [REQ-056](#req-056): the screen that celebrates a completed unit is not shown; the lesson's continue control is pressed. Not disputed; [REQ-009](#req-009) points to it. [REQ-006](#req-006)'s evidence adds the welcome at the end of a story. [REQ-013](#req-013) and [REQ-037](#req-037) count a story as a lesson, defined in the glossary. All three seen and decided by Thomas, 21 December 2026; recorded in [OPEN-A](#open-a). |
| 0.17 | 21 Dec 2026 | Phase 3 | Changes [REQ-037](#req-037): during a lesson the back gesture goes back in the website's history, which asks before it ends a lesson where the learner would lose something. Skip the Fluff no longer asks itself, so the learner no longer confirms twice. It never closes the app during a lesson. Decided by Thomas, 21 December 2026. |
| 0.18 | 22 Dec 2026 | Phase 4 | Changes [REQ-035](#req-035) and [REQ-036](#req-036): until the menu is built, a tap on the menu button marks a problem outside a lesson too; the menu then gets an entry for it. Without this, no screen after a lesson could be marked. A mark is followed by a pop-up that asks what was wrong, with a fixed list of answers, and that can remove the mark. Decided by Thomas, 22 December 2026. |
| 0.19 | 22 Dec 2026 | Phase 4 | Changes [REQ-036](#req-036), [REQ-033](#req-033) and [REQ-042](#req-042): a debug build takes a picture of the screen at each mark, keeps it in the app's private storage and deletes it with its mark. The maintainer reads it over USB. A release takes none and does not contain the code, so nothing changes for learners. [REQ-020](#req-020) stays as it is: no picture is sent over a network. Decided by Thomas, 22 December 2026. |
| 0.20 | 24 Dec 2026 | Phase 3 | Changes [REQ-052](#req-052): where hiding the Legendary offer would leave the learner stuck, its own decline control is pressed; the requirement no longer says that this happens instead of hiding. The offer is hidden too, as [REQ-012](#req-012) allows, because pressing alone could show it for a moment. Decided by Thomas, 24 December 2026. |
| 0.21 | 25 Dec 2026 | Phase 3 | Adds [REQ-057](#req-057): the screen with the progress towards the month's badge after a lesson is not shown; its own continue control is pressed where hiding leaves the learner stuck. Not disputed: the progress shows on the quests page. Seen and decided by Thomas, 22 December 2026; recorded in [OPEN-A](#open-a), with the chest reward of [REQ-051](#req-051) seen the same day. |
| 0.22 | 26 Dec 2026 | Phase 4 | Changes [REQ-018](#req-018): one switch per screen instead of one per fix, a switch for everything that shows the others as off and brings the learner's choices back, and an explanation below each switch. Changes [REQ-035](#req-035): the menu has an entry that marks a problem, and the button can be hidden during a lesson. Changes [REQ-044](#req-044): no menu button on the no-connection screen. Changes [REQ-042](#req-042): lessons during which a fix was switched off do not count. [REQ-036](#req-036) names the pop-up's button "Just mark it". Adds [REQ-058](#req-058) (COULD): a picture with a mark in a release, left out for now. Decided by Thomas, 25 December 2026, from five real cases and a click dummy; how the switches look while everything is off, 26 December 2026. |
| 0.23 | 31 Dec 2026 | Phase 4 | Changes [REQ-036](#req-036): the menu opens a list of the marks, in which the learner adds or changes an answer and deletes one mark or all, with an undo; only a mark without an answer counts as waiting; "Just mark it" becomes "Answer later". Changes [REQ-042](#req-042): the status belongs to a screen instead of a fix; a screen is possibly broken when it was hidden but not closed within 5 seconds, no longer after a number of lessons without effect; the menu names a failed screen and leads to it. Decided by Thomas, 30 December 2026, after a click dummy. |
| 0.24 | 31 Dec 2026 | Phase 3 | Resolves [OPEN-L](#open-l) with a [spike](spikes/2026-12-31-listening-lesson.md). Changes [REQ-012](#req-012): Skip the Fluff may end the audio of a listening lesson's intro and outro early, a third kind of action beside hiding and pressing. Changes [REQ-010](#req-010): the whole intro is skipped, its introduction to the topic included; a waiting indicator replaces the outro while the website saves the lesson; clips play in full, nothing is muted and the learner may tap at any time. It no longer says that the intro's audio is the same in every lesson. Decided by Thomas, 31 December 2026. |
| 0.25 | 31 Dec 2026 | Phase 3 | [REQ-010](#req-010) records that Thomas confirmed the limits of 0.2 and 10 seconds, 31 December 2026. No requirement changes. |
| 0.26 | 31 Dec 2026 | Phase 4 | Rewrites [REQ-033](#req-033): the app has its own report screen with a sentence and the marks to tick; the report opens on GitHub only; on return the app asks whether it was submitted. Email is dropped until [OPEN-J](#open-j) is settled, which now asks whether to accept it at all; [REQ-046](#req-046) depends on it. Changes [REQ-036](#req-036): a mark notes its report, no longer waits and is deleted a week later. [REQ-044](#req-044): no report from the no-connection screen. [REQ-030](#req-030): the README explains emailed reports only once they are accepted. Decided by Thomas, 31 December 2026, after a click dummy. |

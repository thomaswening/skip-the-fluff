# ADR-0008: A third action ends the sound of a listening lesson's intro and outro, and the engine covers what is left on the screen

- **Status:** Accepted
- **Date:** 2026-12-31
- **Decided by:** Thomas, by merging this record. What the learner gets was decided by Thomas on 31 December 2026 ([REQ-010](../requirements.md#req-010), [REQ-012](../requirements.md#req-012)); how it is built is Claude's proposal.

## Context

[ADR-0002](0002-fix-engine.md) gave the [fix engine](../glossary.md#fix-engine) two actions, `hide` and `press`. Neither removes the intro and the outro of a listening [lesson](../glossary.md#lesson): there is no control to press, and hidden they would keep playing. A [spike](../glossary.md#spike) showed ([report](../spikes/2026-12-31-listening-lesson.md)) that [the website](../glossary.md#the-website) moves on by itself when the sound ends. [REQ-012](../requirements.md#req-012) therefore allows a third action, for these two screens only. [ADR-0002](0002-fix-engine.md) asks that a new action is added to the engine and reviewed once.

What the engine has to deal with, as observed on the [reference device](../glossary.md#reference-device) on 31 December 2026:

| Observed | What follows |
|---|---|
| The sound comes from an audio player that is not on the page. | Watching the page does not find it. |
| The clips between the [exercises](../glossary.md#exercise) use the same kind of player, the same title picture and the same place for the drawing. | A clip must be told apart with certainty. |
| In all three recorded lessons, the addresses of the intro, the clips and the outro contained `mixed_audio`. The sounds of the exercises, such as spoken words, had other addresses. | The address rules out an exercise's sound, but not a clip. |
| A sound starts some milliseconds before or after the page changes. | One look at the moment the sound starts is not enough. |
| The intro's drawing plays on behind the first exercise. The outro's picture stays while the website saves the lesson. | Ending the sound is not enough. The screen needs covering, and the first clip needs its drawing back. |

The engine's `hide` cannot do the covering. It stays until the page reloads, and it takes the element out of the layout.

## Decision

**The engine gets a third action, `endAudio`. It moves a sound that has just started to 0.05 seconds before its end, but only while the page shows the intro or the outro without doubt. The same action makes the screen's drawing transparent for as long as it is in the way and, after the outro, draws a waiting indicator into the page.**

```mermaid
flowchart TD
  start["the website starts a sound"] --> address{"address fits, and the sound<br/>starts at its beginning?"}
  address -- no --> alone["the sound is left alone"]
  address -- yes --> sure{"within 1 second: no exercise visible,<br/>and all signs of the intro or of the outro<br/>there for 50 ms without a break?"}
  sure -- no --> alone
  sure -- yes --> seekable{"can the sound<br/>jump to its end?"}
  seekable -- no --> alone
  seekable -- yes --> jump["jump to 0.05 s before the end"]
  jump --> next["the website moves on by itself"]
```

1. **When a sound is ended.** All of these must hold. IF one does not, THEN the sound plays as it does today.

   | Condition | Intro | Outro |
   |---|---|---|
   | No exercise is visible (the [exercise guard](../glossary.md#exercise-guard)) | yes | yes |
   | The lesson's close control and the title picture are visible | yes | yes |
   | First sign: the control bar with rewind and pause is on the page but invisible. In a clip it is visible. | yes | yes |
   | Second sign: the lesson's progress bar | empty | full |
   | The sound's address contains `mixed_audio` | yes | yes |
   | All of the above held for 50 milliseconds without a break | yes | yes |

   The engine looks for at most 1 second after a sound has started. After that it leaves the sound alone for good. A clip fails the first sign for as long as its control bar shows, and the outro's second sign until the last exercise is answered.

2. **How the engine gets hold of the sound.** It wraps `play`, the browser's own function that every player on the page uses to start. The website's call always goes through unchanged, even if the engine's own code fails. The engine only notes which player started. IF no `endAudio` [fix](../glossary.md#fix) is switched on, THEN the function is not wrapped at all.

3. **What the engine may do to a sound.** It may move it to its end, once per start. It never mutes, pauses, stops or slows a sound or changes its volume. IF the sound has not loaded far enough to jump, THEN it is left alone.

4. **Covering the screen.** The fix names the drawing and the title picture. The engine makes them transparent, which keeps their place, so the website's drawing carries on undisturbed. Taps go where they went before. The lesson's close control and progress bar stay visible.
   - **From** the moment all signs on the page fit, usually shortly before the sound starts.
   - **Through** the first exercise, because the intro's drawing plays on behind it.
   - **Until** no exercise is visible and the signs no longer fit. So the first clip gets its drawing back as it appears.
   - **Given up** when the sound has not been ended within 1 second. The intro or outro then shows and plays as it does today.

   This rests on the signs that are there, not on recognising the clip. IF the engine does not know a screen, THEN it shows it.

5. **The waiting indicator is drawn by the engine, in the page.** It is a small turning ring in the middle of the screen, on the page's own background. It lets every tap through. It appears when the outro's sound has been ended. It goes when the signs of the outro no longer fit, because the next screen has come. IF that has not happened after 10 seconds, THEN the indicator goes and the website's own screen shows again.

6. **What a fix file says.** The intro and the outro get one file each, under one switch in the settings ([REQ-018](../requirements.md#req-018)). Three things are new in the format:
   - A [marker](../glossary.md#marker) may ask for `"visible": true` or `"visible": false`. Without it, the element only has to be on the page, as before.
   - The action `endAudio` needs `audio`, a part of the sound's address, and `cover`, the elements to make transparent.
   - `"waitingIndicator": true` asks for the indicator.

   The build rejects these fields with any other action. It also rejects `endAudio` in a fix for any requirement but [REQ-010](../requirements.md#req-010), so the exception in [REQ-012](../requirements.md#req-012) cannot spread unnoticed.

7. **What the app is told.** The four messages of [ADR-0002](0002-fix-engine.md) stay. "Fix took effect" is sent when a sound has been ended, not when the screen is covered.

[ADR-0002](0002-fix-engine.md) stays in force. This record adds to its point 4.

## Alternatives considered

**Getting hold of the sound**

- **Listening for the page's `play` events:** the simplest way without touching a browser function. Such events reach the page only from players that are on it. These are not.
- **Wrapping the creation of players:** it would have to cover every way to create one, and still needs to know when a sound starts, because the website uses a player again for later sounds.
- **Ending the sound from the app:** the app sees neither the players nor the page. [Native code runs nothing in the page](../architecture.md#dependency-rules).

**Ending it**

- **Muting, or playing at a higher speed:** the learner still waits. A mute carried over to the next clip in a trial.
- **Telling the website that the sound has ended, without a jump:** the sound itself would play on, over the first exercise.
- **Ending the outro before its sound starts:** the full progress bar would allow it. It saves a few hundredths of a second and has not been tried.

**Covering the screen**

- **`hide` with a second list of markers for showing again:** it would depend on recognising the first clip. IF Duolingo changed the clip, THEN its drawing would stay hidden, which [REQ-010](../requirements.md#req-010) forbids.
- **Taking the drawing out of the layout, as `hide` does:** the drawing would have no size and might not recover for the clip. The visible title picture is also a sign, which hiding it would remove.
- **Separate files for the sound and the cover:** the cover must be given up when the sound could not be ended. Two separate fixes do not know of each other.

**The waiting indicator**

- **Drawn by the app, over the page:** it would look more like the app's own screens. It needs new messages for coming and going. A lost message would leave it on the screen, and it could lag behind the page. Drawn in the page, it disappears with the page.

## Consequences

- Easier: a repair after a change of the website is still an edit of a data file, unless the website plays its sounds in a new way.
- Easier: every path on which something does not fit ends in the intro or outro as Duolingo shows it.
- Harder: the engine now replaces one of the browser's functions while the fix is on. All sounds of the website pass through it. The engine tests must show that exercise sounds and clips play in full and unmuted, with the sound starting before and after the page changes.
- Harder: the engine now works with time limits (50 milliseconds, 1 second, 10 seconds). Until now it only reacted to changes of the page.
- Harder: on a slow connection the intro shows after 1 second without sound. It is covered again once its sound has been ended.
- Harder: IF a first clip came with an empty progress bar, for example after a wrong answer, THEN only the control bar would tell it from the intro. The control bar was visible 3 to 14 milliseconds after each clip's sound had started, well within the 50 milliseconds. A wrong first answer has not been observed.
- Follow-up (the fix's pull request): the engine, the two fix files, their [test pages](../glossary.md#test-page) and tests ([ADR-0007](0007-testing-fixes.md)), the [fix-file check](../development.md#fix-file-check) and the switch in the settings.
- Follow-up (reference device): whether the drawing stays covered behind the first exercise and comes back for the first clip. The spike suspected that this works but did not try it.

# Spike: the intro and outro of a listening lesson can be skipped by jumping their sound to its end

Date: 31 December 2026 | For: [OPEN-L](../requirements.md#open-l), [REQ-010](../requirements.md#req-010), [REQ-012](../requirements.md#req-012)

## Question

On the [reference device](../glossary.md#reference-device), in a listening [lesson](../glossary.md#lesson) on [the website](../glossary.md#the-website):

1. Can the intro (the ["important words" preview](../glossary.md#important-words-preview)) and the outro be recognised in any language, and told apart from an [exercise](../glossary.md#exercise) and from the clips between exercises?
2. Does the website offer a control that skips them?
3. What makes the website move on?
4. How does their sound play, and can it be told apart from sound the learner needs?
5. Can Skip the Fluff skip both without touching an exercise?

## Method

This [spike](../glossary.md#spike) ran on the Samsung Galaxy S25 FE with the debug build `0.1.0-debug.175`. Claude read the page through the [WebView](../glossary.md#webview)'s DevTools from the computer. Thomas did the lessons by hand, in the Portuguese course. He did not tap during an intro or outro, so that a tap could not be mistaken for the cause of a change. No [fix](../glossary.md#fix) for this screen exists yet.

| Run | Lesson | What was done |
|---|---|---|
| 1 | lesson A, complete | Recorded only. Nothing on the page was changed. |
| 2 | lesson B, left during the second clip | Trial: about 4 seconds into the intro, its sound was **muted** and moved to 0.05 seconds before its end. |
| 3 | lesson B again, complete | Trial: the same jump in the intro and in the outro, **without muting**. |
| 4 | lesson C, complete | Trial: the same jump, made by a script inside the page as soon as each sound starts, again without muting. The script wraps the website's own function for playing sounds. |

The recording noted the page's structure, the sounds with their times, and the shape of the lesson's data without its texts. Thomas agreed to the trials beforehand. Each jump first checked that no exercise and no clip was on the screen. The scripts and recordings are not in the repository, because recordings of Duolingo's pages stay out of it ([ADR-0007](../adr/0007-testing-fixes.md)).

## Result

| Question | Answer | Observed |
|---|---|---|
| 1. Recognised in any language | yes, in three lessons | See [Telling the screens apart](#telling-the-screens-apart). |
| 2. A control that skips | none found | See [No control to press](#no-control-to-press). |
| 3. What moves the website on | the end of the sound | In run 1, with nothing changed, the first exercise came 0.07 seconds after the intro's sound ended. Each clip gave way to its exercise in the same way. After the outro's sound, the website saved the lesson and then showed the lesson summary. |
| 4. How the sound plays | an audio player that is not on the page | Nothing on the page can be hidden to stop it. The website reuses its players for later sounds. |
| 5. Skipping both | yes, with one flaw | See [The jump](#the-jump). The intro's drawing keeps playing behind the first exercise. |

A listening lesson runs like this. The two marked boxes are what [REQ-010](../requirements.md#req-010) wants gone:

```mermaid
flowchart LR
  intro["<b>Intro</b><br/>20 to 24 s"] -- "sound ends" --> exercise["Exercise"]
  exercise -- "answered" --> more{"Last<br/>exercise?"}
  more -- "no" --> clip["Clip<br/>12 to 38 s"]
  clip -- "sound ends" --> exercise
  more -- "yes" --> outro["<b>Outro</b><br/>10 to 11 s"]
  outro -- "sound ends" --> save["Website saves<br/>3 to 4 s"]
  save --> summary["Lesson summary"]
```

### Telling the screens apart

| On the page | Intro | Clip | Exercise | Outro |
|---|---|---|---|---|
| The lesson's close control (`quit-button`), so the lesson's [marker](../glossary.md#marker) matches | yes | yes | yes | yes |
| A `data-test` with `challenge`, so the [exercise guard](../glossary.md#exercise-guard) stops every fix | no | no | yes | no |
| Title picture, an image from `/duoRadio/titleCards/` | yes | yes | not noted | yes |
| Control bar with rewind and pause, images from `/duoRadio/controls/` | there, but invisible | visible | not noted | there, but invisible |

So the intro and the outro are the screens with a visible title picture and an invisible control bar. None of this depends on a language. In the four runs, the title picture was visible 0.04 to 0.33 seconds before the intro's sound started.

The clips are what the next questions are about. Mistaking a clip for the outro would take away something the learner needs. Thomas suggested recognising the last exercise, so that the next sound must be the outro. The lesson's progress bar (`role="progressbar"`) can do that. In run 4, its value was noted each time a sound started:

| Sound | Intro | Clip 1 | Clip 2 | Clip 3 | Clip 4 | Clip 5 | Outro |
|---|---|---|---|---|---|---|---|
| Progress, of 1 | 0 | 0.29 | 0.50 | 0.66 | 0.79 | 0.90 | **1** |

A full bar together with an invisible control bar gives two independent signs of the outro. No tag was found on the last exercise itself. In the recorded shape of the data, it looks like the fourth one in all three lessons.

### No control to press

During the intro and the outro, the close control is the only visible button. It ends the lesson. The control bar's three buttons are on the page but invisible: rewind, pause and a third one that was disabled throughout. None was pressed in this spike. A tap, Enter and Space did nothing on 20 December 2026 ([observations](../../fixes/README.md#what-the-reference-device-showed)).

### The jump

| | No jump (run 1) | Jump from the computer (run 3) | Jump inside the page (run 4) |
|---|---|---|---|
| Intro's sound that played | all 23.8 s | 3.4 of 22.5 s | none of 20.1 s |
| From the jump to the first exercise | no jump | 0.25 s | 0.25 s |
| Outro's sound that played | all 10.9 s | 2.9 of 10.9 s | 0.02 of 10.5 s |
| From the end of the outro's sound to the lesson summary | 3.2 s | 4.0 s | 3.6 s |
| Clips played to their end | 5 of 5 | 5 of 5 | 5 of 5 |
| Lesson saved by the website | yes, 30 XP | yes, 30 XP | yes, 30 XP |

In run 3, the first seconds played only because the computer had to search for the sound. Thomas found that too long, so run 4 tried the jump at the start.

**The intro's drawing outlives its sound.** In run 4, the drawing kept playing behind the first exercise. It was still there about 11 seconds after the exercise appeared. Thomas could do the exercise, but found it odd (31 December 2026). The sound and the drawing run separately, so the jump ends only the sound.

**The outro's picture stays while the website saves.** That takes 3 to 4 seconds with or without the jump.

**Muting did harm.** In run 2, the mute stayed on the player after the intro. The website used that player again, and Thomas could not hear the next clip. The player was still muted after the lesson, until he restarted the app. Runs 3 and 4 muted nothing. Every clip played to its end and Thomas reported no silent one. After the jump, only 0.05 seconds of sound are left, so muting is not needed either.

### What the learner loses

[REQ-010](../requirements.md#req-010) says that the intro's sound is the same in every lesson. That holds for its start only. Its end is a short spoken introduction to the lesson's topic (Thomas, 31 December 2026). In all three lessons, the data places the host's speech from 11 to 12 seconds to the end. Thomas decided the same day that the whole intro is to be skipped all the same.

Thomas believes the outro is the same in every lesson of a course. The three lessons used different sound files of 10.5 to 10.9 seconds, with the host's speech at different times. Whether the words differ was not checked.

## Suspected, not shown

- The intro's drawing could be hidden from the intro until the first clip starts. The clips are drawn in the same place, so it would have to come back in time. The [fix engine](../glossary.md#fix-engine) cannot show something again today.
- The outro's picture could be hidden while the website saves the lesson. A waiting indicator of Skip the Fluff's own could show in its place for those 3 to 4 seconds. The app draws nothing over a lesson screen for a fix today, so this is new.
- With the progress bar as a sign, the jump in the outro could come before its sound starts.

## Not tested

- The jump made by the fix engine itself. The script of run 4 was put into the page from the computer.
- Other courses. All three lessons were in the Portuguese course.
- A learner who taps, rewinds or pauses, or leaves the app, during the intro or outro.
- The invisible control bar's buttons.
- A slow connection, on which a sound cannot jump to its end yet.

## Conclusion

The intro and the outro can be skipped, but not with the two actions the fix engine has. This is what the spike means for the candidates of [OPEN-L](../requirements.md#open-l):

| Candidate | Verdict |
|---|---|
| Hide, and press a continue control | does not work: there is no such control, and a hidden intro would keep playing for 20 to 24 seconds |
| A new action that silences the sound | not recommended: the learner still waits, and the mute can carry over to a clip or an exercise |
| **A new action that jumps the sound to its end** (found in this spike) | recommended: the website moves on by itself. The intro's drawing needs hiding as well |
| Move [REQ-010](../requirements.md#req-010) to a later release or withdraw it | not needed |

[REQ-012](../requirements.md#req-012) allows only hiding and pressing today. Like a press, the jump makes the website move on and, in the outro, save the lesson sooner. Thomas decided on 31 December 2026 to allow this third action for the intro and the outro. The requirements change in a pull request of their own. A fix built this way should meet these conditions:

1. It jumps only in the intro and the outro, never in a clip or an exercise. IF it cannot tell which screen is shown, THEN it does nothing.
2. It jumps as the sound starts, so that the learner hears next to nothing (Thomas, 31 December 2026).
3. The intro's drawing does not show behind the first exercise. The first clip shows its drawing as usual.
4. It never mutes a sound.
5. The outro's picture is not shown. While the website saves the lesson, the learner sees a waiting indicator, because a silent, still picture looks broken (Thomas, 31 December 2026). It goes as soon as the next screen comes. IF none comes, THEN the website's own screen shows again, so that the learner is never stuck behind it.
6. IF the jump fails, THEN the intro or outro plays as it does today.
7. The learner may tap at any time. A fix that forbids tapping is not acceptable (Thomas, 31 December 2026).

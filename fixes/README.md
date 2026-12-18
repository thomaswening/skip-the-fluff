# Fixes

One JSON file per [fix](../docs/glossary.md#fix), plus `exercise-markers.json`, as [ADR-0002](../docs/adr/0002-fix-engine.md) describes. Only the `.json` files of this folder go into the app. The build rejects a malformed file ([fix-file check](../docs/development.md#fix-file-check)). Each fix has a [test page](../docs/glossary.md#test-page) in `engine/test/pages/` with the same name ([engine tests](../docs/development.md#engine-tests)).

| File | What it does |
|---|---|
| `exercise-markers.json` | identifies an [exercise](../docs/glossary.md#exercise); while one is visible, no fix acts ([REQ-012](../docs/requirements.md#req-012)) |
| `lesson-markers.json` | identifies a lesson; while one of its [markers](../docs/glossary.md#marker) matches a visible element, the app hides the system bars and the back gesture asks before ending the lesson ([REQ-013](../docs/requirements.md#req-013), [REQ-037](../docs/requirements.md#req-037)) |
| `req-005-app-prompt.json` | hides the "use the app" prompt and the website's dark layer behind it ([REQ-005](../docs/requirements.md#req-005)) |

## What the reference device showed

Observed in the WebView's DevTools (`chrome://inspect`) on the [reference device](../docs/glossary.md#reference-device), 18 December 2026, for the first fix. This settles the follow-ups of [ADR-0002](../docs/adr/0002-fix-engine.md) about exercises.

- **Exercises carry `data-test` attributes.** An exercise is one element whose `data-test` holds the word `challenge` and the exercise's type, e.g. `challenge challenge-select` or `challenge challenge-translate`. Its parts carry `challenge-header`, `challenge-choice` and the like. `[data-test~='challenge']` matches the exercise itself and nothing else.
- **Earlier exercises are not kept hidden.** The website removes an exercise from the page when the next one comes, so the page holds one exercise at a time. The guard needs no extra case for hidden exercises.
- **The "use the app" prompt is a bottom sheet** in the page's overlay container, without a `data-test` attribute. Its first button links to an address that names `mobile_web_to_app`. The fix recognises the prompt by that link alone, which is the same in every language of the website. Thomas chose this over the prompt's English text on 18 December 2026. Behind it, the website's dark layer (`data-test="drawer-backdrop"`) catches every tap until the prompt closes. Hiding only the sheet left the page dark until the first tap. So the fix hides both. Thomas chose this on 18 December 2026, accepting that the dark layer stays hidden until the page reloads: a later popup, such as the question before quitting a lesson, then shows without a dark background.
- **When the prompt appears:** at every start or restart of the app, and sometimes after a lesson (Thomas, 18 December 2026). IF Duolingo renames the link's label, THEN the fix stops acting and the prompt shows again ([REQ-025](../docs/requirements.md#req-025)).

- **A lesson carries its close control** (✕), `data-test="quit-button"`, in every exercise. The learning path and the results screen at a lesson's end have none, so `lesson-markers.json` names it. Observed in two lessons on 18 December 2026. Once, the app saw the lesson end for 4 seconds in the middle of a lesson, for a reason not found.

# Branding

The app's logo: an unimpressed ostrich, head and bare neck side on, with a heavy-lidded stare. The ostrich is known for its fluffy feathers, and this one has none: the app without the fluff. It is no owl and uses none of Duolingo's colours, as [REQ-027](../docs/requirements.md#req-027) requires. Thomas chose it on 19 December 2026, after the first choice, a puffin, turned out too close to another app's icon (see `clearance.md`).

| File | What it is |
| --- | --- |
| `mark.svg` | The logo in colour, on Android's 108 × 108 adaptive-icon canvas, without its background (chalk, `#ECE7DD`) |
| `mark-simple.svg` | A simplified drawing for 32 px and below: thicker neck, bigger head, no eye white. Not used by the app yet |
| `mark-mono.svg` | The one-colour version, for Android's themed icons |
| `clearance.md` | The trademark searches for the logo, with their results |

The launcher icon in `app/src/main/res/` is drawn from these files by hand: `drawable/ic_launcher_foreground.xml` from `mark.svg`, `drawable/ic_launcher_monochrome.xml` from `mark-mono.svg`, and the background colour in `values/ic_launcher_background.xml`. A change to the logo starts here and is copied there.

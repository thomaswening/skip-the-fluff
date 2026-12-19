# Branding

The app's logo: a puffin's head with half-closed eyes. A puffin is a sleek seabird that dives straight for the fish. It is no owl and uses none of Duolingo's colours, as [REQ-027](../docs/requirements.md#req-027) requires. Thomas chose it on 19 December 2026.

| File | What it is |
| --- | --- |
| `mark.svg` | The logo in colour, on Android's 108 × 108 adaptive-icon canvas |
| `mark-mono.svg` | The one-colour version, for Android's themed icons |
| `clearance.md` | The trademark searches for the logo, with their results |

The launcher icon in `app/src/main/res/` is drawn from these files by hand: `drawable/ic_launcher_foreground.xml` from `mark.svg`, `drawable/ic_launcher_monochrome.xml` from `mark-mono.svg`, and the background colour in `values/ic_launcher_background.xml`. A change to the logo starts here and is copied there.

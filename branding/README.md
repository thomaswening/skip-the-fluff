# Branding

The app's logo: an unimpressed ostrich, head and bare neck side on, with a heavy-lidded stare. The ostrich is known for its fluffy feathers, and this one has none: the app without the fluff. It is no owl and uses none of Duolingo's colours, as [REQ-027](../docs/requirements.md#req-027) requires. Thomas chose it on 19 December 2026, after the first choice, a puffin, turned out too close to another app's icon (see `clearance.md`).

| File | What it is |
| --- | --- |
| `mark.svg` | The logo in colour, on Android's 108 × 108 adaptive-icon canvas, without its background (chalk, `#ECE7DD`) |
| `mark-simple.svg` | A simplified drawing for 32 px and below: thicker neck, bigger head, no eye white. Not used by the app yet |
| `mark-mono.svg` | The one-colour version, for Android's themed icons |
| `banner-light.svg`, `banner-dark.svg` | The banner at the top of the repository's README: the ostrich, the name and the tagline, on chalk for GitHub's light theme and on dark brown for its dark theme. GitHub shows the one that matches the reader's theme. Made by `tools/make_banner.py` |
| `social-preview.svg`, `social-preview.png` | The image GitHub shows when the repository is linked, 1280 × 640. Made by `tools/make_banner.py` |
| `clearance.md` | The trademark searches for the logo, with their results |

The launcher icon in `app/src/main/res/` is drawn from these files by hand: `drawable/ic_launcher_foreground.xml` from `mark.svg`, `drawable/ic_launcher_monochrome.xml` from `mark-mono.svg`, and the background colour in `values/ic_launcher_background.xml`. A change to the logo starts here and is copied there.

## Banner and social preview

`tools/make_banner.py` makes `banner-light.svg`, `banner-dark.svg`, `social-preview.svg` and `social-preview.png` from `mark.svg`. It turns the name and the tagline into outlines, so the images need no font where they are shown. Never edit these files by hand: change the logo or the script and run it again.

**When to run it:** after a change to `mark.svg`, the name or the tagline. No workflow runs it; a stale banner only looks out of date.

**What it needs:** Python with `fontTools`, two fonts under the SIL Open Font License, and Chrome for the PNG.

- Montserrat Bold, for the name
- Lato Regular, for the tagline

```powershell
python tools/make_banner.py --name-font <path to Montserrat-Bold.ttf> --tagline-font <path to Lato-Regular.ttf> --chrome "C:/Program Files/Google/Chrome/Application/chrome.exe"
```

**When it fails:** a missing font file stops it with `FileNotFoundError`. Give the font's full path. On Windows, fonts installed for one user sit in `%LOCALAPPDATA%\Microsoft\Windows\Fonts`, not in `C:\Windows\Fonts`. Without `--chrome`, it writes the SVGs and leaves the PNG as it was.

**After a change to the social preview:** GitHub has no API for it. Upload `social-preview.png` by hand: the repository's Settings, General, Social preview.

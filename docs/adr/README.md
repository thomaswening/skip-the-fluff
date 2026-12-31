# Architecture Decision Records

Each file records one significant decision: its context, the decision, the alternatives considered and the consequences. Records are numbered and never rewritten. If a decision changes, a new record supersedes the old one. The old one's status is updated to point to it.

Status values: **Proposed** (direction chosen, not yet validated), **Accepted**, **Superseded by ADR-NNNN**. Each record is proposed in its own pull request and accepted by merging it, so the default branch holds only accepted records.

A record that settles an open decision of [requirements.md](../requirements.md) names it in its title and links it. The decision's entry in the requirements points back here. Evidence that was measured rather than argued lives in `docs/spikes/` and is linked from the record.

New records copy [template.md](template.md).

| Record | Decision | Status |
|---|---|---|
| [ADR-0001](0001-android-webview.md) | [The website](../glossary.md#the-website) is shown in Android's own [WebView](../glossary.md#webview) | Accepted |
| [ADR-0002](0002-fix-engine.md) | [Fixes](../glossary.md#fix) are data, applied by one engine that runs before the website's own scripts | Accepted |
| [ADR-0003](0003-lesson-survives-switch.md) | The [lesson](../glossary.md#lesson) survives an app switch because the app keeps its [WebView](../glossary.md#webview) and [renderer process](../glossary.md#renderer-process) alive | Accepted |
| [ADR-0004](0004-minimum-android-10.md) | The minimum is Android 10 and follows Chrome's support | Accepted |
| [ADR-0005](0005-signing-key.md) | GitHub Actions signs releases with a key held in a protected environment and backed up twice off GitHub | Accepted |
| [ADR-0006](0006-structure-and-build.md) | The app is one [Kotlin](../glossary.md#kotlin) module built with [Gradle](../glossary.md#gradle), with a JavaScript [fix engine](../glossary.md#fix-engine) type-checked in CI | Accepted |
| [ADR-0007](0007-testing-fixes.md) | The engine and every [fix](../glossary.md#fix) are tested in headless Chromium on hand-written [test pages](../glossary.md#test-page), never on copies of Duolingo's | Accepted |
| [ADR-0008](0008-ending-audio.md) | A third action ends the sound of a listening lesson's intro and outro, and the engine covers what is left on the screen | Accepted |

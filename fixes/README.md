# Fixes

One JSON file per [fix](../docs/glossary.md#fix), plus `exercise-markers.json`, as [ADR-0002](../docs/adr/0002-fix-engine.md) describes. `lesson-markers.json` tells the engine that a lesson is on screen: while any of its [markers](../docs/glossary.md#marker) matches a visible element, the app hides the system bars and the back gesture asks before ending the lesson ([REQ-013](../docs/requirements.md#req-013), [REQ-037](../docs/requirements.md#req-037)). The first fix arrives in phase 2 of the [roadmap](../docs/roadmap.md). Only the `.json` files of this folder go into the app.

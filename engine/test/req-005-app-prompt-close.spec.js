// Hand-written tests of the fix that closes the "use the app" prompt, on top of its generated cases in fixes.spec.js
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { openWithEngine, settle, clickCounts } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-005-app-prompt-close.html";

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const hideFix = namedFix("req-005-app-prompt");
const closeFix = namedFix("req-005-app-prompt-close");
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

test("REQ-005: with both fixes, the prompt is hidden and its close button pressed once, so the page scrolls again", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, closeFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator("[data-test='made-up-prompt-title']")).toBeHidden();
  expect(await clickCounts(page, "[data-test='made-up-close-button']")).toEqual([1]);
});

test("REQ-005: the close fix leaves the decoy sheet's button and the learning path alone", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [closeFix], { exerciseMarkers });
  await settle(page);

  // Assert
  expect(await clickCounts(page, "[data-test='made-up-decoy-button']")).toEqual([0]);
  await expect(page.locator("[data-test='made-up-path']")).toBeVisible();
});

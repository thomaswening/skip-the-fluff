// Hand-written tests of the two fixes for the course score's progress, on top of their generated cases in
// fixes.spec.js ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { openWithEngine, settle, clickCounts } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-055-score-progress.html";
const SCORE_CONTINUE = "#overlays > div:first-child button";
const PICKER_BUTTON = "[data-test='made-up-course-picker'] button";

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const hideFix = namedFix("req-055-score-progress");
const continueFix = namedFix("req-055-score-progress-continue");
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

test("REQ-055: with both fixes, the score's progress is hidden and its own continue button pressed once", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator("[role='progressbar']")).toBeHidden();
  expect(await clickCounts(page, SCORE_CONTINUE)).toEqual([1]);
});

test("REQ-055: a layer with a flag but no progress bar is neither hidden nor pressed", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator("[data-test='made-up-course-picker']")).toBeVisible();
  expect(await clickCounts(page, PICKER_BUTTON)).toEqual([0]);
});

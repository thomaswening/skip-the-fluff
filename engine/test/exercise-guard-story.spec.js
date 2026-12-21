// Hand-written test of the exercise guard with a story's multiple-choice question
// ([REQ-012](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-012)).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { PAGES_DIRECTORY, openWithEngine, settle, clickCounts } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const SCORE_PAGE = "req-055-score-progress.html";

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

test("REQ-012: no fix acts while a story's multiple-choice question is on screen", async ({ page }, testInfo) => {
  // Arrange
  const html = fs
    .readFileSync(path.join(PAGES_DIRECTORY, SCORE_PAGE), "utf8")
    .replace('<div data-test="made-up-lesson-area"></div>', '<div data-test="stories-choice"><button>Made-up option</button></div>');
  const pagePath = testInfo.outputPath(`story-question-${SCORE_PAGE}`);
  fs.writeFileSync(pagePath, html);

  // Act
  await openWithEngine(page, pagePath, [namedFix("req-055-score-progress"), namedFix("req-055-score-progress-continue")], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator("[role='progressbar']")).toBeVisible();
  expect(await clickCounts(page, "#overlays > div:first-child button")).toEqual([0]);
});

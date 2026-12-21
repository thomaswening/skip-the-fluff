// Hand-written tests of the two fixes for the completed unit, on top of their generated cases in fixes.spec.js
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { PAGES_DIRECTORY, openWithEngine, settle, clickCounts, removeElements } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-056-unit-complete.html";
const CONTINUE_BUTTON = "[data-test='player-next']";

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const hideFix = namedFix("req-056-unit-complete");
const continueFix = namedFix("req-056-unit-complete-continue");
const scoreHideFix = namedFix("req-055-score-progress");
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

/**
 * The test page with the course score's progress layer in the overlay container, written to the test's output folder.
 * @param {import("@playwright/test").TestInfo} testInfo
 */
function pageWithScoreLayer(testInfo) {
  const html = fs
    .readFileSync(path.join(PAGES_DIRECTORY, PAGE), "utf8")
    .replace('<div id="overlays"></div>', '<div id="overlays"><div data-test="made-up-score-layer"><svg data-test="flag-made-up"></svg><div role="progressbar"></div><button>Made-up continue</button></div></div>');
  const pagePath = testInfo.outputPath(`score-layer-${PAGE}`);
  fs.writeFileSync(pagePath, html);
  return pagePath;
}

test("REQ-056: with both fixes, the completed unit is hidden and the continue button pressed once", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator("[data-test='unit-test-results-slide']")).toBeHidden();
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-056: the continue button is pressed only once the course score's progress has left the page", async ({ page }, testInfo) => {
  // Arrange
  await openWithEngine(page, pageWithScoreLayer(testInfo), [continueFix, scoreHideFix], { exerciseMarkers });
  await settle(page);
  const clicksWhileScoreShown = await clickCounts(page, CONTINUE_BUTTON);

  // Act
  await removeElements(page, "made-up-score-layer");
  await settle(page);

  // Assert
  expect(clicksWhileScoreShown).toEqual([0]);
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

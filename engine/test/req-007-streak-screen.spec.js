// Hand-written tests of the two fixes for the streak screen, on top of their generated cases in fixes.spec.js
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { PAGES_DIRECTORY, openWithEngine, settle, clickCounts, removeElements } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-007-streak-screen.html";
const CONTINUE_PAGE = "req-007-streak-screen-continue.html";
const CONTINUE_BUTTON = "[data-test='player-next']";

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const hideFix = namedFix("req-007-streak-screen");
const continueFix = namedFix("req-007-streak-screen-continue");
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

/**
 * The continue fix's test page with another slide in front of the streak slide, written to the test's output folder.
 * @param {string} dataTest the other slide's data-test attribute
 * @param {import("@playwright/test").TestInfo} testInfo
 */
function pageWithSlideBefore(dataTest, testInfo) {
  const html = fs
    .readFileSync(path.join(PAGES_DIRECTORY, CONTINUE_PAGE), "utf8")
    .replace("<div data-test=\"streak-slide\">", `<div data-test="${dataTest}">Made-up slide</div>\n    <div data-test="streak-slide">`);
  const pagePath = testInfo.outputPath(`${dataTest}-${CONTINUE_PAGE}`);
  fs.writeFileSync(pagePath, html);
  return pagePath;
}

test("REQ-007: with both fixes, the streak screen is hidden and its continue button pressed once", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator("[data-test='streak-slide']")).toBeHidden();
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-007: the hiding fix leaves the continue button and the learning path's streak counter alone", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(CONTINUE_BUTTON)).toBeVisible();
  await expect(page.locator("[data-test='made-up-streak-on-path']")).toBeVisible();
});

test("REQ-007: the continue button is pressed only once the lesson summary has left the page", async ({ page }, testInfo) => {
  // Arrange
  await openWithEngine(page, pageWithSlideBefore("session-complete-slide", testInfo), [continueFix], { exerciseMarkers });
  await settle(page);
  const clicksWhileSummaryShown = await clickCounts(page, CONTINUE_BUTTON);

  // Act
  await removeElements(page, "session-complete-slide");
  await settle(page);

  // Assert
  expect(clicksWhileSummaryShown).toEqual([0]);
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-007: the continue button is not pressed while the daily-quest update is coming in", async ({ page }, testInfo) => {
  // Act
  await openWithEngine(page, pageWithSlideBefore("daily-quest-progress-slide", testInfo), [continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([0]);
});

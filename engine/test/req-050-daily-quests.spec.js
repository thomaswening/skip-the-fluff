// Hand-written tests of the two fixes for the daily-quest update, on top of their generated cases in fixes.spec.js
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { PAGES_DIRECTORY, openWithEngine, settle, clickCounts, removeElements } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-050-daily-quests.html";
const CONTINUE_PAGE = "req-050-daily-quests-continue.html";
const CONTINUE_BUTTON = "[data-test='player-next']";

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const hideFix = namedFix("req-050-daily-quests");
const continueFix = namedFix("req-050-daily-quests-continue");
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

/**
 * The continue fix's test page with another slide in front of the daily-quest slide, written to the test's output folder.
 * @param {string} dataTest the other slide's data-test attribute
 * @param {import("@playwright/test").TestInfo} testInfo
 */
function pageWithSlideBefore(dataTest, testInfo) {
  const html = fs
    .readFileSync(path.join(PAGES_DIRECTORY, CONTINUE_PAGE), "utf8")
    .replace("<div data-test=\"daily-quest-progress-slide\">", `<div data-test="${dataTest}">Made-up slide</div>\n    <div data-test="daily-quest-progress-slide">`);
  const pagePath = testInfo.outputPath(`${dataTest}-${CONTINUE_PAGE}`);
  fs.writeFileSync(pagePath, html);
  return pagePath;
}

test("REQ-050: with both fixes, the daily-quest update is hidden and its continue button pressed once", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator("[data-test='daily-quest-progress-slide']")).toBeHidden();
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-050: the hiding fix leaves the continue button and the quests tab alone", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(CONTINUE_BUTTON)).toBeVisible();
  await expect(page.locator("[data-test='made-up-quests-tab']")).toBeVisible();
});

test("REQ-050: the continue button is pressed only once the lesson summary has left the page", async ({ page }, testInfo) => {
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

test("REQ-050: the continue button is pressed only once the hidden streak screen has left the page", async ({ page }, testInfo) => {
  // Arrange
  await openWithEngine(page, pageWithSlideBefore("streak-slide", testInfo), [continueFix], { exerciseMarkers });
  await settle(page);
  const clicksWhileStreakShown = await clickCounts(page, CONTINUE_BUTTON);

  // Act
  await removeElements(page, "streak-slide");
  await settle(page);

  // Assert
  expect(clicksWhileStreakShown).toEqual([0]);
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-050: after the streak screen's fixes, the same continue button is pressed again for the daily-quest update", async ({ page }) => {
  // Arrange
  const streakFixes = [namedFix("req-007-streak-screen"), namedFix("req-007-streak-screen-continue")];
  await openWithEngine(page, "req-007-streak-screen-continue.html", [...streakFixes, hideFix, continueFix], { exerciseMarkers });
  await settle(page);
  const clicksOnStreakScreen = await clickCounts(page, CONTINUE_BUTTON);

  // Act
  await page.evaluate(() => {
    const slides = document.querySelector("[data-test='made-up-slides']");
    const questSlide = document.createElement("div");
    questSlide.setAttribute("data-test", "daily-quest-progress-slide");
    questSlide.textContent = "Made-up quest slide";
    slides?.replaceChildren(questSlide);
  });
  await settle(page);

  // Assert
  expect(clicksOnStreakScreen).toEqual([1]);
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([2]);
  await expect(page.locator("[data-test='daily-quest-progress-slide']")).toBeHidden();
});

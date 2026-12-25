// Hand-written tests of the two fixes for the monthly badge's progress, on top of their generated cases in fixes.spec.js
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { PAGES_DIRECTORY, openWithEngine, settle, clickCounts, removeElements } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-057-badge-progress.html";
const CONTINUE_PAGE = "req-057-badge-progress-continue.html";
const STORY_PAGE = "req-057-badge-progress-story.html";
const BADGE_PROGRESS = "[data-test='made-up-badge-progress']";
const BADGE_PROGRESS_START = '<div data-test="made-up-badge-progress">';
const CONTINUE_BUTTON = "[data-test='player-next']";
const SCORE_PROGRESS = '<div data-test="made-up-score-layer"><div role="progressbar"></div></div>';

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const hideFix = namedFix("req-057-badge-progress");
const continueFix = namedFix("req-057-badge-progress-continue");
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

/**
 * The continue fix's test page with one text replaced, written to the test's output folder.
 * @param {string} original
 * @param {string} replacement
 * @param {import("@playwright/test").TestInfo} testInfo
 */
function changedPage(original, replacement, testInfo) {
  const html = fs.readFileSync(path.join(PAGES_DIRECTORY, CONTINUE_PAGE), "utf8").replace(original, replacement);
  const pagePath = testInfo.outputPath(CONTINUE_PAGE);
  fs.writeFileSync(pagePath, html);
  return pagePath;
}

test("REQ-057: with both fixes, the badge's progress is hidden and its continue button pressed once", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(BADGE_PROGRESS)).toBeHidden();
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-057: another month's badge is recognised too", async ({ page }, testInfo) => {
  // Arrange
  const otherMonth = changedPage("2026_12_badge-made-up", "2027_1_badge-made-up", testInfo);

  // Act
  await openWithEngine(page, otherMonth, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(BADGE_PROGRESS)).toBeHidden();
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-057: a progress bar beside another image is left alone", async ({ page }, testInfo) => {
  // Arrange
  const otherScreen = changedPage("2026_12_badge-made-up", "made-up-other-image", testInfo);

  // Act
  await openWithEngine(page, otherScreen, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(BADGE_PROGRESS)).toBeVisible();
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([0]);
});

test("REQ-057: the same progress on the quests page, without a continue button, stays visible", async ({ page }, testInfo) => {
  // Arrange
  const questsPage = changedPage('<button data-test="player-next">', '<button data-test="made-up-other-button">', testInfo);

  // Act
  await openWithEngine(page, questsPage, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(BADGE_PROGRESS)).toBeVisible();
});

const SLIDES_TO_WAIT_FOR = [
  { screen: "lesson summary", slideHtml: '<div data-test="session-complete-slide">Made-up slide</div>', name: "session-complete-slide" },
  { screen: "quest chest", slideHtml: '<div data-test="daily-quest-reward-slide">Made-up slide</div>', name: "daily-quest-reward-slide" },
  { screen: "completed unit", slideHtml: '<div data-test="unit-test-results-slide">Made-up slide</div>', name: "unit-test-results-slide" },
];

for (const { screen, slideHtml, name } of SLIDES_TO_WAIT_FOR) {
  test(`REQ-057: the continue button is pressed only once the ${screen} has left the page`, async ({ page }, testInfo) => {
    // Arrange
    const slideBefore = changedPage(BADGE_PROGRESS_START, `${slideHtml}\n  ${BADGE_PROGRESS_START}`, testInfo);
    await openWithEngine(page, slideBefore, [continueFix], { exerciseMarkers });
    await settle(page);
    const clicksWhileSlideShown = await clickCounts(page, CONTINUE_BUTTON);

    // Act
    await removeElements(page, name);
    await settle(page);

    // Assert
    expect(clicksWhileSlideShown).toEqual([0]);
    expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
  });
}

test("REQ-057: the continue button is pressed only once the course score's progress has left the page", async ({ page }, testInfo) => {
  // Arrange
  const scoreAbove = changedPage('<div id="overlays">', `<div id="overlays">${SCORE_PROGRESS}`, testInfo);
  await openWithEngine(page, scoreAbove, [continueFix], { exerciseMarkers });
  await settle(page);
  const clicksWhileScoreShown = await clickCounts(page, CONTINUE_BUTTON);

  // Act
  await removeElements(page, "made-up-score-layer");
  await settle(page);

  // Assert
  expect(clicksWhileScoreShown).toEqual([0]);
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-057: at the end of a story, the badge's progress is hidden and the story's continue button pressed once", async ({ page }) => {
  // Act
  await openWithEngine(page, STORY_PAGE, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(BADGE_PROGRESS)).toBeHidden();
  expect(await clickCounts(page, "[data-test='stories-player-done']")).toEqual([1]);
});

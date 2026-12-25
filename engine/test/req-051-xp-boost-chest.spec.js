// Hand-written tests of the two fixes for the chest with an XP boost, on top of their generated cases in fixes.spec.js
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { PAGES_DIRECTORY, openWithEngine, settle, clickCounts, removeElements } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-051-xp-boost-chest.html";
const CONTINUE_PAGE = "req-051-xp-boost-chest-continue.html";
const STORY_PAGE = "req-051-xp-boost-chest-story.html";
const BOOST_CHEST = "[data-test='made-up-boost-chest']";
const BOOST_IMAGE = "68c1fd0f467456a4c607ecc0ac040533";
const CONTINUE_BUTTON = "[data-test='player-next']";
const LEADERBOARD_WELCOME = '<div data-test="made-up-welcome"><img src="made-up/images/leagues/made-up-league.svg" alt=""><h2>Made-up heading</h2></div>';
const SCORE_PROGRESS = '<div data-test="made-up-score-layer"><div role="progressbar"></div></div>';

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const hideFix = namedFix("req-051-xp-boost-chest");
const continueFix = namedFix("req-051-xp-boost-chest-continue");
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

/**
 * @param {string} slideHtml
 * @param {import("@playwright/test").TestInfo} testInfo
 */
function pageWithSlideBefore(slideHtml, testInfo) {
  const chestStart = '<div data-test="made-up-boost-chest">';
  return changedPage(chestStart, `${slideHtml}\n  ${chestStart}`, testInfo);
}

test("REQ-051: with both fixes, the boost chest is hidden and its continue button pressed once", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(BOOST_CHEST)).toBeHidden();
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-051: a screen of the same shape with another image is left alone", async ({ page }, testInfo) => {
  // Arrange
  const otherScreen = changedPage(`icons/${BOOST_IMAGE}.svg`, "icons/made-up-other-image.svg", testInfo);

  // Act
  await openWithEngine(page, otherScreen, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(BOOST_CHEST)).toBeVisible();
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([0]);
});

test("REQ-051: the boost chest's continue button is pressed only once the lesson summary has left the page", async ({ page }, testInfo) => {
  // Arrange
  const summaryBefore = pageWithSlideBefore('<div data-test="session-complete-slide">Made-up slide</div>', testInfo);
  await openWithEngine(page, summaryBefore, [continueFix], { exerciseMarkers });
  await settle(page);
  const clicksWhileSummaryShown = await clickCounts(page, CONTINUE_BUTTON);

  // Act
  await removeElements(page, "session-complete-slide");
  await settle(page);

  // Assert
  expect(clicksWhileSummaryShown).toEqual([0]);
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-051: the boost chest's continue button is pressed only once the course score's progress has left the page", async ({ page }, testInfo) => {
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

const FIXES_THAT_WAIT_FOR_THE_BOOST_CHEST = [
  { requirement: "REQ-006", name: "req-006-leaderboard-welcome-continue", slideHtml: LEADERBOARD_WELCOME },
  { requirement: "REQ-007", name: "req-007-streak-screen-continue", slideHtml: '<div data-test="streak-slide">Made-up slide</div>' },
  { requirement: "REQ-051", name: "req-051-chest-reward-continue", slideHtml: '<div data-test="daily-quest-reward-slide">Made-up slide</div>' },
  { requirement: "REQ-056", name: "req-056-unit-complete-continue", slideHtml: '<div data-test="unit-test-results-slide">Made-up slide</div>' },
];

for (const { requirement, name, slideHtml } of FIXES_THAT_WAIT_FOR_THE_BOOST_CHEST) {
  test(`${requirement}: ${name} waits while the boost chest is on the page`, async ({ page }, testInfo) => {
    // Arrange
    await openWithEngine(page, pageWithSlideBefore(slideHtml, testInfo), [namedFix(name)], { exerciseMarkers });
    await settle(page);
    const clicksWhileChestShown = await clickCounts(page, CONTINUE_BUTTON);

    // Act
    await removeElements(page, "made-up-boost-chest");
    await settle(page);

    // Assert
    expect(clicksWhileChestShown).toEqual([0]);
    expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
  });
}

test("REQ-051: at the end of a story, the boost chest is hidden and the story's continue button pressed once", async ({ page }) => {
  // Act
  await openWithEngine(page, STORY_PAGE, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(BOOST_CHEST)).toBeHidden();
  expect(await clickCounts(page, "[data-test='stories-player-done']")).toEqual([1]);
});

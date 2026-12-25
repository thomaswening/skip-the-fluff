// Hand-written tests of the two fixes for the chest with a reward, on top of their generated cases in fixes.spec.js
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { PAGES_DIRECTORY, openWithEngine, settle, clickCounts, removeElements } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-051-chest-reward.html";
const CONTINUE_PAGE = "req-051-chest-reward-continue.html";
const STORY_PAGE = "req-051-chest-reward-story.html";
const CHEST = "[data-test='daily-quest-reward-slide']";
const CONTINUE_BUTTON = "[data-test='player-next']";
const STORY_CONTINUE_BUTTON = "[data-test='stories-player-done']";
const LEADERBOARD_WELCOME = '<div data-test="made-up-welcome"><img src="made-up/images/leagues/made-up-league.svg" alt=""><h2>Made-up heading</h2></div>';

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const hideFix = namedFix("req-051-chest-reward");
const continueFix = namedFix("req-051-chest-reward-continue");
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

/**
 * The continue fix's test page with another slide in front of the chest, written to the test's output folder.
 * @param {string} slideHtml
 * @param {import("@playwright/test").TestInfo} testInfo
 */
function pageWithSlideBefore(slideHtml, testInfo) {
  const chestStart = '<div data-test="daily-quest-reward-slide">';
  const html = fs.readFileSync(path.join(PAGES_DIRECTORY, CONTINUE_PAGE), "utf8").replace(chestStart, `${slideHtml}\n    ${chestStart}`);
  const pagePath = testInfo.outputPath(CONTINUE_PAGE);
  fs.writeFileSync(pagePath, html);
  return pagePath;
}

test("REQ-051: with both fixes, the chest is hidden and its continue button pressed once", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(CHEST)).toBeHidden();
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-051: the hiding fix leaves the continue button and the learning path's chest alone", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(CONTINUE_BUTTON)).toBeVisible();
  await expect(page.locator("[data-test='made-up-chest-on-path']")).toBeVisible();
});

test("REQ-051: the continue button is pressed only once the daily-quest update has left the page", async ({ page }, testInfo) => {
  // Arrange
  const updateBefore = pageWithSlideBefore('<div data-test="daily-quest-progress-slide">Made-up slide</div>', testInfo);
  await openWithEngine(page, updateBefore, [continueFix], { exerciseMarkers });
  await settle(page);
  const clicksWhileUpdateShown = await clickCounts(page, CONTINUE_BUTTON);

  // Act
  await removeElements(page, "daily-quest-progress-slide");
  await settle(page);

  // Assert
  expect(clicksWhileUpdateShown).toEqual([0]);
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

const FIXES_THAT_WAIT_FOR_THE_CHEST = [
  { requirement: "REQ-006", name: "req-006-leaderboard-welcome-continue", slideHtml: LEADERBOARD_WELCOME },
  { requirement: "REQ-007", name: "req-007-streak-screen-continue", slideHtml: '<div data-test="streak-slide">Made-up slide</div>' },
  { requirement: "REQ-056", name: "req-056-unit-complete-continue", slideHtml: '<div data-test="unit-test-results-slide">Made-up slide</div>' },
];

for (const { requirement, name, slideHtml } of FIXES_THAT_WAIT_FOR_THE_CHEST) {
  test(`${requirement}: ${name} waits while the chest is on the page`, async ({ page }, testInfo) => {
    // Arrange
    await openWithEngine(page, pageWithSlideBefore(slideHtml, testInfo), [namedFix(name)], { exerciseMarkers });
    await settle(page);
    const clicksWhileChestShown = await clickCounts(page, CONTINUE_BUTTON);

    // Act
    await removeElements(page, "daily-quest-reward-slide");
    await settle(page);

    // Assert
    expect(clicksWhileChestShown).toEqual([0]);
    expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
  });
}

test("REQ-051: at the end of a story, the chest is hidden and the story's continue button pressed once", async ({ page }) => {
  // Act
  await openWithEngine(page, STORY_PAGE, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(CHEST)).toBeHidden();
  await expect(page.locator("[data-test='stories-element']")).toBeVisible();
  expect(await clickCounts(page, STORY_CONTINUE_BUTTON)).toEqual([1]);
});

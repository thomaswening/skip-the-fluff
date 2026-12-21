// Hand-written tests of the two fixes for the leaderboard welcome, on top of their generated cases in fixes.spec.js
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { PAGES_DIRECTORY, HIDDEN_ATTRIBUTE, openWithEngine, settle, clickCounts, removeElements } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-006-leaderboard-welcome.html";
const CONTINUE_PAGE = "req-006-leaderboard-welcome-continue.html";
const CONTINUE_BUTTON = "[data-test='player-next']";
const WELCOME = "[data-test='made-up-leaderboard-welcome'] > div, [data-test='made-up-leaderboard-welcome'] > h2";

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const hideFix = namedFix("req-006-leaderboard-welcome");
const continueFix = namedFix("req-006-leaderboard-welcome-continue");
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

/**
 * A test page changed by `change`, written to the test's output folder.
 * @param {string} pageName
 * @param {(html: string) => string} change
 * @param {import("@playwright/test").TestInfo} testInfo
 */
function changedPage(pageName, change, testInfo) {
  const html = change(fs.readFileSync(path.join(PAGES_DIRECTORY, pageName), "utf8"));
  const pagePath = testInfo.outputPath(`changed-${pageName}`);
  fs.writeFileSync(pagePath, html);
  return pagePath;
}

/**
 * The continue fix's test page with another slide in front of the leaderboard welcome.
 * @param {string} dataTest the other slide's data-test attribute
 * @param {import("@playwright/test").TestInfo} testInfo
 */
function pageWithSlideBefore(dataTest, testInfo) {
  return changedPage(
    CONTINUE_PAGE,
    (html) => html.replace("<div data-test=\"made-up-leaderboard-welcome\">", `<div data-test="${dataTest}">Made-up slide</div>\n    <div data-test="made-up-leaderboard-welcome">`),
    testInfo,
  );
}

test("REQ-006: with both fixes, the leaderboard welcome is hidden and its continue button pressed once", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(WELCOME).first()).toBeHidden();
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-006: the hiding fix leaves the continue button and a league image without a heading alone", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(CONTINUE_BUTTON)).toBeVisible();
  await expect(page.locator("[data-test='made-up-league-badge']")).toBeVisible();
});

test("REQ-006: without the lesson's continue button, as on the leaderboard tab, nothing is hidden or pressed", async ({ page }, testInfo) => {
  // Arrange
  const leaderboardTab = changedPage(PAGE, (html) => html.replace(/<button data-test="player-next">[^<]*<\/button>/, ""), testInfo);

  // Act
  await openWithEngine(page, leaderboardTab, [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  expect(await page.locator(`[${HIDDEN_ATTRIBUTE}]`).count()).toBe(0);
});

test("REQ-006: the continue button is pressed only once the daily-quest update has left the page", async ({ page }, testInfo) => {
  // Arrange
  await openWithEngine(page, pageWithSlideBefore("daily-quest-progress-slide", testInfo), [continueFix], { exerciseMarkers });
  await settle(page);
  const clicksWhileQuestsShown = await clickCounts(page, CONTINUE_BUTTON);

  // Act
  await removeElements(page, "daily-quest-progress-slide");
  await settle(page);

  // Assert
  expect(clicksWhileQuestsShown).toEqual([0]);
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-050: the daily-quest update's continue fix waits while the leaderboard welcome is on the page", async ({ page }, testInfo) => {
  // Arrange
  const questFix = namedFix("req-050-daily-quests-continue");
  await openWithEngine(page, pageWithSlideBefore("daily-quest-progress-slide", testInfo), [questFix], { exerciseMarkers });
  await settle(page);
  const clicksWhileWelcomeShown = await clickCounts(page, CONTINUE_BUTTON);

  // Act
  await removeElements(page, "made-up-leaderboard-welcome");
  await settle(page);

  // Assert
  expect(clicksWhileWelcomeShown).toEqual([0]);
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-007: the streak screen's continue fix waits while the leaderboard welcome is on the page", async ({ page }, testInfo) => {
  // Arrange
  const streakFix = namedFix("req-007-streak-screen-continue");
  await openWithEngine(page, pageWithSlideBefore("streak-slide", testInfo), [streakFix], { exerciseMarkers });
  await settle(page);
  const clicksWhileWelcomeShown = await clickCounts(page, CONTINUE_BUTTON);

  // Act
  await removeElements(page, "made-up-leaderboard-welcome");
  await settle(page);

  // Assert
  expect(clicksWhileWelcomeShown).toEqual([0]);
  expect(await clickCounts(page, CONTINUE_BUTTON)).toEqual([1]);
});

test("REQ-006: at the end of a story, the welcome with its standings is hidden and the story's continue button pressed once", async ({ page }) => {
  // Act
  await openWithEngine(page, "req-006-leaderboard-welcome-story.html", [hideFix, continueFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator("[data-test='made-up-leaderboard-welcome'] ol")).toBeHidden();
  await expect(page.locator("[data-test='stories-element']")).toBeVisible();
  expect(await clickCounts(page, "[data-test='stories-player-done']")).toEqual([1]);
});

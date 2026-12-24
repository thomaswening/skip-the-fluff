// Hand-written tests of the two fixes for the Legendary challenge offer, on top of their generated cases in
// fixes.spec.js ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { PAGES_DIRECTORY, openWithEngine, settle, clickCounts, clickedElementCount, hiddenByEngineCount, removeElements } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-052-legendary-offer.html";
const PATH_POPUP_PAGE = "req-052-legendary-path-popup.html";
const START_LINK = "[data-test='legendary-start-button']";
const DECLINE_BUTTON = "#root button:not([data-test])";
const ROOT_START = '<div id="root">';
const OVERLAYS_START = '<div id="overlays">';

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const fixes = [namedFix("req-052-legendary-offer-decline"), namedFix("req-052-legendary-offer")];
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

/**
 * The test page with more HTML right after one of its containers' start tags, written to the test's output folder.
 * @param {import("@playwright/test").TestInfo} testInfo
 * @param {string} containerStart
 * @param {string} addition
 */
function pageWithAddition(testInfo, containerStart, addition) {
  const html = fs.readFileSync(path.join(PAGES_DIRECTORY, PAGE), "utf8");
  if (!html.includes(containerStart)) {
    throw new Error(`${PAGE} must contain ${containerStart}`);
  }
  const pagePath = testInfo.outputPath(`changed-${PAGE}`);
  fs.writeFileSync(pagePath, html.replace(containerStart, containerStart + addition));
  return pagePath;
}

test("REQ-052: with both fixes, the offer is hidden and declined once", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, fixes, { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator(START_LINK)).toBeHidden();
  expect(await clickCounts(page, DECLINE_BUTTON)).toEqual([1]);
});

test("REQ-052: the link that starts the challenge is never clicked", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, fixes, { exerciseMarkers });
  await settle(page);

  // Assert
  expect(await clickCounts(page, START_LINK)).toEqual([0]);
});

test("REQ-012: nothing is pressed when the offer's screen has a second button", async ({ page }, testInfo) => {
  // Arrange
  const pagePath = pageWithAddition(testInfo, ROOT_START, "<button>Made-up other button</button>");

  // Act
  await openWithEngine(page, pagePath, fixes, { exerciseMarkers });
  await settle(page);

  // Assert
  expect(await clickedElementCount(page)).toBe(0);
});

test("REQ-012: a popup on the learning path with the same link is neither hidden nor pressed", async ({ page }) => {
  // Act
  await openWithEngine(page, PATH_POPUP_PAGE, fixes, { exerciseMarkers });
  await settle(page);

  // Assert
  expect(await hiddenByEngineCount(page)).toBe(0);
  expect(await clickedElementCount(page)).toBe(0);
});

test("REQ-052: the offer is neither hidden nor declined while the lesson's continue button is on the page", async ({ page }, testInfo) => {
  // Arrange
  const pagePath = pageWithAddition(testInfo, ROOT_START, '<button data-test="player-next">Made-up continue</button>');

  // Act
  await openWithEngine(page, pagePath, fixes, { exerciseMarkers });
  await settle(page);

  // Assert
  expect(await hiddenByEngineCount(page)).toBe(0);
  expect(await clickedElementCount(page)).toBe(0);
});

test("REQ-052: the offer is declined only once the slide before it has left the page", async ({ page }, testInfo) => {
  // Arrange
  const pagePath = pageWithAddition(testInfo, ROOT_START, '<div data-test="daily-quest-progress-slide">Made-up slide</div>');
  await openWithEngine(page, pagePath, fixes, { exerciseMarkers });
  await settle(page);
  const clicksWhileSlideShown = await clickCounts(page, DECLINE_BUTTON);

  // Act
  await removeElements(page, "daily-quest-progress-slide");
  await settle(page);

  // Assert
  expect(clicksWhileSlideShown).toEqual([0]);
  expect(await clickCounts(page, DECLINE_BUTTON)).toEqual([1]);
});

test("REQ-052: the offer is declined only once the course score's progress has left the page", async ({ page }, testInfo) => {
  // Arrange
  const scoreLayer = '<div data-test="made-up-score-layer"><div role="progressbar"></div></div>';
  await openWithEngine(page, pageWithAddition(testInfo, OVERLAYS_START, scoreLayer), fixes, { exerciseMarkers });
  await settle(page);
  const clicksWhileScoreShown = await clickCounts(page, DECLINE_BUTTON);

  // Act
  await removeElements(page, "made-up-score-layer");
  await settle(page);

  // Assert
  expect(clicksWhileScoreShown).toEqual([0]);
  expect(await clickCounts(page, DECLINE_BUTTON)).toEqual([1]);
});

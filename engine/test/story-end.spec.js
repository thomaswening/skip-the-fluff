// Hand-written tests of every fix that presses a story's button at its end. A story has two buttons: one while more
// follows and one on the last screen
// ([REQ-012](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-012)).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { PAGES_DIRECTORY, openWithEngine, settle, clickCounts, clickedElementCount, hiddenByEngineCount } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const MARKER_FILES = ["exercise-markers.json", "lesson-markers.json"];
const MORE_FOLLOWS = "stories-player-continue";
const LAST_SCREEN = "stories-player-done";
const STORY_BUTTON = "[data-test^='stories-player-']";
const ROOT_START = '<div id="root">';
const QUESTS_STORY_PAGE = "req-050-daily-quests-story.html";

const SCREENS = [
  { requirement: "REQ-006", name: "req-006-leaderboard-welcome", element: "[data-test='made-up-leaderboard-welcome']" },
  { requirement: "REQ-007", name: "req-007-streak-screen", element: "[data-test='streak-slide']" },
  { requirement: "REQ-050", name: "req-050-daily-quests", element: "[data-test='daily-quest-progress-slide']" },
  { requirement: "REQ-051", name: "req-051-chest-reward", element: "[data-test='daily-quest-reward-slide']" },
  { requirement: "REQ-051", name: "req-051-xp-boost-chest", element: "[data-test='made-up-boost-chest']" },
  { requirement: "REQ-056", name: "req-056-unit-complete", element: "[data-test='unit-test-results-slide']" },
  { requirement: "REQ-057", name: "req-057-badge-progress", element: "[data-test='made-up-badge-progress']" },
];

const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));
const allFixes = fs
  .readdirSync(FIXES_DIRECTORY)
  .filter((fileName) => fileName.endsWith(".json") && !MARKER_FILES.includes(fileName))
  .map((fileName) => ({ ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, fileName), "utf8")), name: path.basename(fileName, ".json") }));

/**
 * A test page with the story's button named `button`, changed further by `change`, written to the test's output folder.
 * @param {string} pageName
 * @param {string} button
 * @param {import("@playwright/test").TestInfo} testInfo
 * @param {(html: string) => string} change
 */
function storyPage(pageName, button, testInfo, change = (html) => html) {
  const html = fs.readFileSync(path.join(PAGES_DIRECTORY, pageName), "utf8").replace(/<button data-test="[^"]*"/, `<button data-test="${button}"`);
  const pagePath = testInfo.outputPath(pageName);
  fs.writeFileSync(pagePath, change(html));
  return pagePath;
}

/**
 * Moves the story on as the website does: a new screen below the earlier ones, which stay, and a new button.
 * @param {import("@playwright/test").Page} page
 * @param {string} dataTest the new screen's data-test attribute
 * @param {string} button the new button's data-test attribute
 */
function showNextScreen(page, dataTest, button) {
  return page.evaluate(
    ([screenName, buttonName]) => {
      const screen = document.createElement("div");
      screen.setAttribute("data-test", screenName);
      screen.textContent = "Made-up next screen";
      document.querySelector("[data-test='made-up-story']")?.append(screen);
      const newButton = document.createElement("button");
      newButton.setAttribute("data-test", buttonName);
      newButton.textContent = "Made-up continue";
      document.querySelector("[data-test^='stories-player-']")?.replaceWith(newButton);
    },
    [dataTest, button],
  );
}

for (const { requirement, name, element } of SCREENS) {
  const ownFixes = allFixes.filter((fix) => fix.name === name || fix.name === `${name}-continue`);

  for (const button of [MORE_FOLLOWS, LAST_SCREEN]) {
    test(`${requirement}: at the end of a story, ${name} is hidden and ${button} pressed once`, async ({ page }, testInfo) => {
      // Act
      await openWithEngine(page, storyPage(`${name}-story.html`, button, testInfo), ownFixes, { exerciseMarkers });
      await settle(page);

      // Assert
      await expect(page.locator(element).locator("h2, [data-test='made-up-streak-count']").first()).toBeHidden();
      expect(await clickCounts(page, STORY_BUTTON)).toEqual([1]);
    });
  }

  test(`REQ-012: ${name} presses nothing while the story still runs`, async ({ page }, testInfo) => {
    // Arrange
    const runningStory = storyPage(`${name}-story.html`, MORE_FOLLOWS, testInfo, (html) =>
      html.replace(ROOT_START, `${ROOT_START}<button data-test="close-button-stories">Made-up close</button>`),
    );

    // Act
    await openWithEngine(page, runningStory, allFixes, { exerciseMarkers });
    await settle(page);

    // Assert
    expect(await clickedElementCount(page)).toBe(0);
  });

  test(`${requirement}: ${name} waits until the story's button can be pressed`, async ({ page }, testInfo) => {
    // Arrange
    const disabledButton = storyPage(`${name}-story.html`, MORE_FOLLOWS, testInfo, (html) => html.replace("<button ", "<button disabled "));
    await openWithEngine(page, disabledButton, ownFixes, { exerciseMarkers });
    await settle(page);

    // Act
    await page.evaluate((selector) => document.querySelector(selector)?.removeAttribute("disabled"), STORY_BUTTON);
    await settle(page);

    // Assert
    expect(await clickCounts(page, STORY_BUTTON)).toEqual([1]);
  });
}

test("REQ-012: no fix touches a story's lines and their button, even without the story's close control", async ({ page }, testInfo) => {
  // Arrange
  const linesOnly = storyPage(QUESTS_STORY_PAGE, MORE_FOLLOWS, testInfo, (html) => html.replace(/data-test="[a-z-]*-slide">/g, 'data-test="stories-element">'));

  // Act
  await openWithEngine(page, linesOnly, allFixes, { exerciseMarkers });
  await settle(page);

  // Assert
  expect(await clickedElementCount(page)).toBe(0);
  expect(await hiddenByEngineCount(page)).toBe(0);
});

for (const button of [MORE_FOLLOWS, LAST_SCREEN]) {
  test(`REQ-012: at the end of a story, ${button} is not pressed for the lesson summary`, async ({ page }, testInfo) => {
    // Arrange
    const summaryOnly = storyPage(QUESTS_STORY_PAGE, button, testInfo, (html) => html.replace("daily-quest-progress-slide\">", "made-up-other\">"));

    // Act
    await openWithEngine(page, summaryOnly, allFixes, { exerciseMarkers });
    await settle(page);

    // Assert
    expect(await clickedElementCount(page)).toBe(0);
  });

  test(`REQ-012: at the end of a story, ${button} is not pressed for an unknown screen below the passed quests`, async ({ page }, testInfo) => {
    // Arrange
    await openWithEngine(page, storyPage(QUESTS_STORY_PAGE, MORE_FOLLOWS, testInfo), allFixes, { exerciseMarkers });
    await settle(page);

    // Act
    await showNextScreen(page, "made-up-unknown-screen", button);
    await settle(page);

    // Assert
    expect(await clickCounts(page, STORY_BUTTON)).toEqual([0]);
  });
}

test("REQ-051: at the end of a story, the chest below the passed quests gets one press, not two", async ({ page }, testInfo) => {
  // Arrange
  await openWithEngine(page, storyPage(QUESTS_STORY_PAGE, MORE_FOLLOWS, testInfo), allFixes, { exerciseMarkers });
  await settle(page);
  const clicksForQuests = await clickCounts(page, STORY_BUTTON);

  // Act
  await showNextScreen(page, "daily-quest-reward-slide", LAST_SCREEN);
  await settle(page);

  // Assert
  expect(clicksForQuests).toEqual([1]);
  expect(await clickCounts(page, STORY_BUTTON)).toEqual([1]);
});

test("REQ-052: the Legendary offer is left alone while the story's button is on the page", async ({ page }, testInfo) => {
  // Arrange
  const html = fs.readFileSync(path.join(PAGES_DIRECTORY, "req-052-legendary-offer.html"), "utf8");
  const pagePath = testInfo.outputPath("story-button-legendary-offer.html");
  fs.writeFileSync(pagePath, html.replace(ROOT_START, `${ROOT_START}<div data-test="${MORE_FOLLOWS}">Made-up continue</div>`));

  // Act
  await openWithEngine(page, pagePath, allFixes, { exerciseMarkers });
  await settle(page);

  // Assert
  expect(await hiddenByEngineCount(page)).toBe(0);
  expect(await clickedElementCount(page)).toBe(0);
});

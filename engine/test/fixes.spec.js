// The four generated cases for every fix in fixes/, each on the fix's hand-written test page
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
// What they check: https://github.com/thomaswening/skip-the-fluff/blob/main/docs/development.md#engine-tests
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { pathToFileURL } = require("node:url");
const { test, expect } = require("@playwright/test");
const {
  PAGES_DIRECTORY,
  HIDDEN_ATTRIBUTE,
  openWithEngine,
  sentMessages,
  settle,
  clickCounts,
  clickedElementCount,
  startAudio,
  audioPosition,
  opacities,
} = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const EXERCISE_MARKERS_FILE = "exercise-markers.json";
const MARKER_FILES = [EXERCISE_MARKERS_FILE, "lesson-markers.json"];
const EXERCISE_PAGE = path.join(PAGES_DIRECTORY, "exercise-markers.html");

const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, EXERCISE_MARKERS_FILE), "utf8"));
const fixNames = fs
  .readdirSync(FIXES_DIRECTORY)
  .filter((fileName) => fileName.endsWith(".json") && !MARKER_FILES.includes(fileName))
  .map((fileName) => path.basename(fileName, ".json"));

/** The length of the sound an `endAudio` fix is tried on. */
const AUDIO_SECONDS = 10;

/** Longer than the engine takes to end a sound it is sure about, in milliseconds. */
const LONGER_THAN_A_DECISION_MS = 300;

/**
 * A fix as the app passes it to the engine: the file's content with its name.
 * @param {string} name
 */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

/**
 * The fix's test page with the exercise of exercise-markers.html added at the end, written to the test's output folder.
 * @param {string} pagePath
 * @param {import("@playwright/test").TestInfo} testInfo
 */
function pageWithExercise(pagePath, testInfo) {
  const exercise = fs.readFileSync(EXERCISE_PAGE, "utf8").replace(/<!doctype html>/i, "");
  const combinedPath = testInfo.outputPath(path.basename(pagePath));
  fs.writeFileSync(combinedPath, fs.readFileSync(pagePath, "utf8") + exercise);
  return combinedPath;
}

/**
 * How many elements the marker matches, and how many of those are still shown.
 * @param {import("@playwright/test").Page} page
 * @param {{ selector: string, text?: string }} marker
 */
function markerMatches(page, marker) {
  return page.evaluate(({ selector, text }) => {
    const matches = [...document.querySelectorAll(selector)].filter(
      (element) => text === undefined || (element.textContent ?? "").replace(/\s+/g, " ").trim().includes(text),
    );
    return { count: matches.length, shown: matches.filter((element) => getComputedStyle(element).display !== "none").length };
  }, marker);
}

/**
 * Asserts that the engine changed nothing on the page and sent nothing.
 * @param {import("@playwright/test").Page} page
 */
async function expectNothingHappened(page) {
  await settle(page);
  expect(await page.locator(`[${HIDDEN_ATTRIBUTE}]`).count()).toBe(0);
  expect(await clickedElementCount(page)).toBe(0);
  expect(await sentMessages(page)).toEqual([]);
}

/**
 * Asserts that the fix changed nothing on the page, a sound of its own address included.
 * @param {import("@playwright/test").Page} page
 * @param {ReturnType<typeof namedFix>} fix
 */
async function expectFixLeftPageAlone(page, fix) {
  if (fix.action === "endAudio") {
    await expectAudioLeftAlone(page, fix);
  }
  await expectNothingHappened(page);
}

/**
 * Starts a sound of the fix's address on a page the fix must leave alone, and asserts that it plays on from its start
 * and that the fix covers nothing.
 * @param {import("@playwright/test").Page} page
 * @param {ReturnType<typeof namedFix>} fix
 */
async function expectAudioLeftAlone(page, fix) {
  await startAudio(page, fix.audio, AUDIO_SECONDS);
  await page.waitForTimeout(LONGER_THAN_A_DECISION_MS);
  expect(await audioPosition(page)).toBeLessThan(AUDIO_SECONDS / 2);
  expect(new Set(await opacities(page, fix.cover))).not.toContain("0");
}

test("REQ-012: the exercise test page shows every exercise marker", async ({ page }) => {
  // Act
  await page.goto(pathToFileURL(EXERCISE_PAGE).href);

  // Assert
  for (const marker of exerciseMarkers) {
    expect((await markerMatches(page, marker)).count).toBeGreaterThan(0);
  }
});

for (const name of fixNames) {
  const fix = namedFix(name);
  const pagePath = path.join(PAGES_DIRECTORY, `${name}.html`);

  test.describe(`${fix.requirement}: fix ${name}`, () => {
    test(`${fix.requirement}: has a test page`, () => {
      // Assert
      expect(fs.existsSync(pagePath), `engine/test/pages/${name}.html is missing`).toBe(true);
    });

    if (fix.action === "press") {
      test(`${fix.requirement}: presses its control once when switched on`, async ({ page }) => {
        // Act
        await openWithEngine(page, pagePath, [fix], { exerciseMarkers });
        await settle(page);

        // Assert
        expect(await clickCounts(page, fix.markers[0].selector)).toEqual([1]);
        expect(await clickedElementCount(page)).toBe(1);
        expect(await sentMessages(page)).toEqual([{ type: "fixTookEffect", fix: name }]);
      });
    } else if (fix.action === "endAudio") {
      test(`${fix.requirement}: ends its sound and covers its elements when switched on`, async ({ page }) => {
        // Arrange
        await openWithEngine(page, pagePath, [fix], { exerciseMarkers });

        // Act
        await startAudio(page, fix.audio, AUDIO_SECONDS);

        // Assert
        await expect.poll(() => audioPosition(page)).toBeGreaterThan(AUDIO_SECONDS - 1);
        expect(new Set(await opacities(page, fix.cover))).toEqual(new Set(["0"]));
        expect(await sentMessages(page)).toEqual([{ type: "fixTookEffect", fix: name }]);
      });
    } else {
      test(`${fix.requirement}: hides its element when switched on`, async ({ page }) => {
        // Act
        await openWithEngine(page, pagePath, [fix], { exerciseMarkers });
        await settle(page);

        // Assert
        const hidden = await markerMatches(page, fix.markers[0]);
        expect(hidden.count).toBeGreaterThan(0);
        expect(hidden.shown).toBe(0);
        expect(await sentMessages(page)).toEqual([{ type: "fixTookEffect", fix: name }]);
      });
    }

    test(`REQ-012: ${name} does nothing while an exercise is visible`, async ({ page }, testInfo) => {
      // Act
      await openWithEngine(page, pageWithExercise(pagePath, testInfo), [fix], { exerciseMarkers });

      // Assert
      await expectFixLeftPageAlone(page, fix);
    });

    fix.markers.forEach((marker, index) => {
      test(`REQ-025: ${name} does nothing without marker ${index + 1}`, async ({ page }) => {
        // Act
        await openWithEngine(page, pagePath, [fix], { exerciseMarkers, removedMarker: marker });

        // Assert
        await expectFixLeftPageAlone(page, fix);
      });
    });

    test(`REQ-018: ${name} does nothing when switched off`, async ({ page }) => {
      // Act
      await openWithEngine(page, pagePath, [], { exerciseMarkers });

      // Assert
      await expectFixLeftPageAlone(page, fix);
    });
  });
}

// Hand-written tests of the two fixes for a listening lesson's intro and outro, on top of their generated cases in
// fixes.spec.js ([ADR-0008](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0008-ending-audio.md)).
// They play a made-up lesson whose page moves on when a sound ends, as the website does.
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { openWithEngine, sentMessages, silentSound, opacities } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-010-listening-lesson.html";
const LESSON_ADDRESS = "mixed_audio";
const EXERCISE_ADDRESS = "made-up-voice";
const WAITING_INDICATOR = "[data-skip-the-fluff-waiting]";
const DRAWING = ["canvas", "#title"];
const COVERED = ["0", "0"];
const SHOWN = ["1", "1"];

const INTRO = { progress: 0 };
const FIRST_EXERCISE = { progress: 0, hasExercise: true };
const CLIP = { progress: 0.3, hasControls: true };
const LAST_EXERCISE = { progress: 1, hasExercise: true };
const OUTRO = { progress: 1 };

/** The most the learner may hear of an ended sound (REQ-010). */
const HEARD_LIMIT_SECONDS = 0.2;

/** The shortest sound the tests treat as heard in full: its length less what a player leaves out when it reports. */
const FULL_LENGTH_TOLERANCE_SECONDS = 0.05;

/** The engine covers a screen without an ended sound for 1 second, and one with it for 10 (ADR-0008, points 4 and 5). */
const COVER_LIMIT_MS = 1_000;
const NEXT_SCREEN_LIMIT_MS = 10_000;

/** Longer than the 50 ms for which the signs of a screen must hold (ADR-0008, point 1). */
const LONGER_THAN_STEADY_MS = 200;

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const introFix = namedFix("req-010-listening-intro-end");
const outroFix = namedFix("req-010-listening-outro-end");
const bothFixes = [introFix, outroFix];
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

const INTRO_ENDED = { type: "fixTookEffect", fix: introFix.name };
const OUTRO_ENDED = { type: "fixTookEffect", fix: outroFix.name };

/** @param {import("@playwright/test").Page} page @param {object[]} [fixes] */
function openLesson(page, fixes = bothFixes) {
  return openWithEngine(page, PAGE, fixes, { exerciseMarkers });
}

/** @param {import("@playwright/test").Page} page @param {object} screen */
function showScreen(page, screen) {
  return page.evaluate((shownScreen) => globalThis.madeUpLesson.showScreen(shownScreen), screen);
}

/** @param {import("@playwright/test").Page} page @param {number} seconds @param {string} [addressPart] */
function loadSound(page, seconds, addressPart = LESSON_ADDRESS) {
  const address = `data:audio/wav;base64,${silentSound(seconds).toString("base64")}#${addressPart}`;
  return page.evaluate((soundAddress) => globalThis.madeUpLesson.loadSound(soundAddress), address);
}

/** @param {import("@playwright/test").Page} page @param {object} [next] the screen that comes when the sound ends */
function startSound(page, next) {
  return page.evaluate((nextScreen) => globalThis.madeUpLesson.startSound(nextScreen), next);
}

/**
 * Starts the sound and changes the page a moment apart, as the website does.
 * @param {import("@playwright/test").Page} page
 * @param {{ screen: object, pageDelayMs: number, next?: object }} change a negative delay changes the page first
 */
function startSoundAroundPageChange(page, change) {
  return page.evaluate(async ({ screen, pageDelayMs, next }) => {
    const { startSound: start, showScreen: show } = globalThis.madeUpLesson;
    const steps = [() => start(next), () => show(screen)];
    const [first, second] = pageDelayMs < 0 ? steps.reverse() : steps;
    first();
    await new Promise((resolve) => setTimeout(resolve, Math.abs(pageDelayMs)));
    second();
  }, change);
}

/** @param {import("@playwright/test").Page} page */
function waitForSoundEnd(page) {
  return page.waitForFunction(() => globalThis.madeUpLesson.player.ended);
}

/** @param {import("@playwright/test").Page} page */
function heardSeconds(page) {
  return page.evaluate(() => globalThis.madeUpLesson.heardSeconds());
}

/** @param {import("@playwright/test").Page} page */
function soundSettings(page) {
  return page.evaluate(() => {
    const { muted, volume, playbackRate } = globalThis.madeUpLesson.player;
    return { muted, volume, playbackRate };
  });
}

/** Plays the loaded sound to its end and asserts that all of it was heard. */
async function expectHeardInFull(page, seconds) {
  await waitForSoundEnd(page);
  expect(await heardSeconds(page)).toBeGreaterThan(seconds - FULL_LENGTH_TOLERANCE_SECONDS);
}

/** Opens the lesson at its outro and ends the outro's sound. */
async function openAtEndedOutro(page) {
  await openLesson(page);
  await showScreen(page, OUTRO);
  await loadSound(page, 5);
  await startSound(page);
  await waitForSoundEnd(page);
}

const PAGE_DELAYS_MS = [-300, -40, 12, 100];

for (const pageDelayMs of PAGE_DELAYS_MS) {
  test(`REQ-010: the intro's sound is ended when the page changes ${pageDelayMs} ms after it starts`, async ({ page }) => {
    // Arrange
    await openLesson(page);
    await loadSound(page, 5);

    // Act
    await startSoundAroundPageChange(page, { screen: INTRO, pageDelayMs, next: FIRST_EXERCISE });

    // Assert
    await waitForSoundEnd(page);
    expect(await heardSeconds(page)).toBeLessThan(HEARD_LIMIT_SECONDS + Math.max(0, pageDelayMs) / 1000);
    expect(await sentMessages(page)).toEqual([INTRO_ENDED]);
  });

  test(`REQ-010: the outro's sound is ended when the page changes ${pageDelayMs} ms after it starts`, async ({ page }) => {
    // Arrange
    await openLesson(page);
    await showScreen(page, LAST_EXERCISE);
    await loadSound(page, 5);

    // Act
    await startSoundAroundPageChange(page, { screen: OUTRO, pageDelayMs });

    // Assert
    await waitForSoundEnd(page);
    expect(await heardSeconds(page)).toBeLessThan(HEARD_LIMIT_SECONDS + Math.max(0, pageDelayMs) / 1000);
    expect(await sentMessages(page)).toEqual([OUTRO_ENDED]);
  });

  test(`REQ-010: a clip is heard in full when the page changes ${pageDelayMs} ms after it starts`, async ({ page }) => {
    // Arrange
    await openLesson(page);
    await showScreen(page, FIRST_EXERCISE);
    await loadSound(page, 2);

    // Act
    await startSoundAroundPageChange(page, { screen: CLIP, pageDelayMs });

    // Assert
    await expectHeardInFull(page, 2);
    expect(await sentMessages(page)).toEqual([]);
  });
}

const LOOKALIKE_CLIPS = [
  { likeness: "an empty progress bar", screen: { progress: 0, hasControls: true } },
  { likeness: "a full progress bar", screen: { progress: 1, hasControls: true } },
  { likeness: "an invisible control bar", screen: { progress: 0.3, hasControls: false } },
];
for (const { likeness, screen } of LOOKALIKE_CLIPS) {
  test(`REQ-010: a clip with ${likeness} is heard in full`, async ({ page }) => {
    // Arrange
    await openLesson(page);
    await showScreen(page, FIRST_EXERCISE);
    await loadSound(page, 2);

    // Act
    await startSoundAroundPageChange(page, { screen, pageDelayMs: 12 });

    // Assert
    await expectHeardInFull(page, 2);
  });
}

test("REQ-010: a clip whose control bar appears 20 ms late is heard in full", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await loadSound(page, 2);
  await showScreen(page, FIRST_EXERCISE);

  // Act
  await startSoundAroundPageChange(page, { screen: { progress: 0 }, pageDelayMs: 0 });
  await page.evaluate((clip) => new Promise((resolve) => setTimeout(() => resolve(globalThis.madeUpLesson.showScreen(clip)), 20)), CLIP);

  // Assert
  await expectHeardInFull(page, 2);
});

test("REQ-010: a clip that starts while the page still shows the intro is heard in full", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await showScreen(page, INTRO);
  await loadSound(page, 2);
  await page.waitForTimeout(LONGER_THAN_STEADY_MS);

  // Act
  await startSoundAroundPageChange(page, { screen: CLIP, pageDelayMs: 20 });

  // Assert
  await expectHeardInFull(page, 2);
});

test("REQ-012: an exercise's sound that plays on into the outro is left alone", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await showScreen(page, LAST_EXERCISE);
  await loadSound(page, 2, EXERCISE_ADDRESS);

  // Act
  await startSoundAroundPageChange(page, { screen: OUTRO, pageDelayMs: 100 });

  // Assert
  await expectHeardInFull(page, 2);
});

test("REQ-012: a sound that plays during an exercise is left alone, whatever its address", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await showScreen(page, LAST_EXERCISE);
  await loadSound(page, 2);

  // Act
  await startSound(page);

  // Assert
  await expectHeardInFull(page, 2);
});

test("REQ-012: a sound resumed in its middle is left alone", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await showScreen(page, INTRO);
  await loadSound(page, 3);
  await page.evaluate(() => (globalThis.madeUpLesson.player.currentTime = 1));

  // Act
  await startSound(page);

  // Assert
  await expectHeardInFull(page, 2);
});

test("REQ-010: after an ended intro, the same player plays the first clip in full and unmuted", async ({ page }) => {
  // Arrange
  await openLesson(page);
  const settingsBefore = await soundSettings(page);
  await showScreen(page, INTRO);
  await loadSound(page, 5);
  await startSound(page, FIRST_EXERCISE);
  await waitForSoundEnd(page);
  await loadSound(page, 2);

  // Act
  await startSoundAroundPageChange(page, { screen: CLIP, pageDelayMs: 12 });

  // Assert
  await expectHeardInFull(page, 2);
  expect(await soundSettings(page)).toEqual(settingsBefore);
});

test("REQ-010: the intro's drawing is covered before its sound starts", async ({ page }) => {
  // Arrange
  await openLesson(page);

  // Act
  await showScreen(page, INTRO);

  // Assert
  expect(await opacities(page, DRAWING)).toEqual(COVERED);
});

test("REQ-010: the intro's drawing stays covered behind the first exercise", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await showScreen(page, INTRO);
  await loadSound(page, 5);

  // Act
  await startSound(page, FIRST_EXERCISE);
  await waitForSoundEnd(page);
  await page.waitForTimeout(COVER_LIMIT_MS + 200);

  // Assert
  await expect(page.locator("[data-test='challenge-choice']")).toBeVisible();
  expect(await opacities(page, DRAWING)).toEqual(COVERED);
});

test("REQ-010: the first clip shows its drawing", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await showScreen(page, INTRO);
  await loadSound(page, 5);
  await startSound(page, FIRST_EXERCISE);
  await waitForSoundEnd(page);

  // Act
  await showScreen(page, CLIP);

  // Assert
  expect(await opacities(page, DRAWING)).toEqual(SHOWN);
});

test("REQ-010: an unknown screen after the first exercise shows its drawing", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await showScreen(page, INTRO);
  await loadSound(page, 5);
  await startSound(page, FIRST_EXERCISE);
  await waitForSoundEnd(page);

  // Act
  await showScreen(page, { progress: 0.3 });

  // Assert
  expect(await opacities(page, DRAWING)).toEqual(SHOWN);
});

test("REQ-025: an intro without a sound shows again after 1 second", async ({ page }) => {
  // Arrange
  await openLesson(page);

  // Act
  await showScreen(page, INTRO);

  // Assert
  await expect.poll(() => opacities(page, DRAWING)).toEqual(SHOWN);
});

test("REQ-010: an intro whose sound comes late is still ended and covered", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await showScreen(page, INTRO);
  await loadSound(page, 5);
  await expect.poll(() => opacities(page, DRAWING)).toEqual(SHOWN);

  // Act
  await startSound(page);

  // Assert
  await waitForSoundEnd(page);
  expect(await opacities(page, DRAWING)).toEqual(COVERED);
});

test("REQ-025: a sound that cannot jump to its end plays in full, and its screen shows", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await loadSound(page, 2);
  await page.evaluate(() => Object.defineProperty(globalThis.madeUpLesson.player, "seekable", { value: { length: 1, end: () => 0.4 } }));

  // Act
  await startSoundAroundPageChange(page, { screen: INTRO, pageDelayMs: 0 });

  // Assert
  await expectHeardInFull(page, 2);
  expect(await opacities(page, DRAWING)).toEqual(SHOWN);
  expect(await sentMessages(page)).toEqual([]);
});

test("REQ-025: a fix that fails leaves the sound playing and the screen shown", async ({ page }) => {
  // Arrange
  await openLesson(page, [{ ...introFix, cover: ["[not a selector"] }]);
  await loadSound(page, 2);

  // Act
  await startSoundAroundPageChange(page, { screen: INTRO, pageDelayMs: 0 });

  // Assert
  await expectHeardInFull(page, 2);
  expect(await opacities(page, DRAWING)).toEqual(SHOWN);
  expect(await sentMessages(page)).toEqual([{ type: "fixFailed", fix: introFix.name, errorKind: "SyntaxError" }]);
});

test("REQ-025: a player that refuses the jump plays on, and its covered screen shows again", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await loadSound(page, 2);
  await page.evaluate(() =>
    Object.defineProperty(globalThis.madeUpLesson.player, "currentTime", {
      get: () => 0,
      set: () => {
        throw new TypeError("made up");
      },
    }),
  );
  await showScreen(page, INTRO);
  const opacitiesBefore = await opacities(page, DRAWING);

  // Act
  await startSound(page);

  // Assert
  await expectHeardInFull(page, 2);
  expect(opacitiesBefore).toEqual(COVERED);
  expect(await opacities(page, DRAWING)).toEqual(SHOWN);
  expect(await sentMessages(page)).toEqual([{ type: "fixFailed", fix: introFix.name, errorKind: "TypeError" }]);
});

test("REQ-010: after the outro, a waiting indicator shows instead of the drawing", async ({ page }) => {
  // Act
  await openAtEndedOutro(page);

  // Assert
  await expect(page.locator(WAITING_INDICATOR)).toHaveCount(1);
  expect(await opacities(page, DRAWING)).toEqual(COVERED);
});

test("REQ-010: no waiting indicator shows after the intro", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await showScreen(page, INTRO);
  await loadSound(page, 5);

  // Act
  await startSound(page);

  // Assert
  await waitForSoundEnd(page);
  await expect(page.locator(WAITING_INDICATOR)).toHaveCount(0);
});

test("REQ-010: the waiting indicator goes when the lesson summary comes", async ({ page }) => {
  // Arrange
  await openAtEndedOutro(page);

  // Act
  await page.evaluate(() => globalThis.madeUpLesson.showSummary());

  // Assert
  await expect(page.locator(WAITING_INDICATOR)).toHaveCount(0);
});

test("REQ-010: without a next screen, the indicator goes after 10 seconds and the outro shows", async ({ page }) => {
  // Arrange
  await page.clock.install();
  await openAtEndedOutro(page);
  await page.clock.runFor(NEXT_SCREEN_LIMIT_MS - 1_500);
  const indicatorCountBefore = await page.locator(WAITING_INDICATOR).count();

  // Act
  await page.clock.runFor(1_600);

  // Assert
  expect(indicatorCountBefore).toBe(1);
  await expect(page.locator(WAITING_INDICATOR)).toHaveCount(0);
  expect(await opacities(page, DRAWING)).toEqual(SHOWN);
});

test("REQ-010: a tap on the waiting indicator reaches the website", async ({ page }) => {
  // Arrange
  await openAtEndedOutro(page);
  const { width, height } = page.viewportSize() ?? { width: 0, height: 0 };

  // Act
  const tapped = await page.evaluate(
    ([x, y]) => document.elementFromPoint(x, y)?.hasAttribute("data-skip-the-fluff-waiting"),
    [width / 2, height / 2],
  );

  // Assert
  expect(tapped).toBe(false);
});

test("REQ-010: a tap on the close control reaches it while the intro is covered", async ({ page }) => {
  // Arrange
  await openLesson(page);
  await showScreen(page, INTRO);

  // Act
  // Read at once: a click of Playwright's would wait until the engine uncovers the silent intro after 1 second.
  const { tappedElement, drawingOpacity } = await page.evaluate(() => {
    const { left, top } = document.querySelector("[data-test='quit-button']").getBoundingClientRect();
    return {
      tappedElement: document.elementFromPoint(left + 5, top + 5)?.getAttribute("data-test"),
      drawingOpacity: getComputedStyle(document.querySelector("canvas")).opacity,
    };
  });

  // Assert
  expect(drawingOpacity).toBe("0");
  expect(tappedElement).toBe("quit-button");
});

test("REQ-018: with both fixes switched off, the browser's own play is in place", async ({ page }) => {
  // Act
  await openLesson(page, []);

  // Assert
  expect(await page.evaluate(() => HTMLMediaElement.prototype.play.toString())).toContain("[native code]");
});

// Tests of the fix engine and its exercise guard, on hand-written test pages
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 1).
"use strict";

const { test, expect } = require("@playwright/test");
const {
  hideFix,
  pressFix,
  clickCounts,
  clickedElementCount,
  openWithEngine,
  openFirstPartWithEngine,
  sentMessages,
  settle,
  addElement,
  addElementsTogether,
  removeElements,
  elementWith,
  hiddenByEngineCount,
} = require("./engine-harness");

const PROMPT = "made-up-prompt";
const PROMPT_TEXT = "Made-up prompt";
const EXERCISE = "challenge-made-up";
const EXERCISE_START = `<div data-test="${EXERCISE}">`;
const promptFix = hideFix("made-up-prompt", [{ selector: `[data-test='${PROMPT}']`, text: PROMPT_TEXT }]);
const CLOSE_CONTROL = "[data-test='made-up-close']";
const closeFix = pressFix("made-up-close", [{ selector: CLOSE_CONTROL }, { selector: "[data-test='made-up-sheet']" }]);

test("REQ-012: a fix whose markers all match hides its element", async ({ page }) => {
  // Act
  await openWithEngine(page, "engine-prompt.html", [promptFix]);

  // Assert
  await expect(elementWith(page, PROMPT, PROMPT_TEXT)).toBeHidden();
});

test("REQ-012: an element that matches the selector but not the text stays visible", async ({ page }) => {
  // Act
  await openWithEngine(page, "engine-prompt.html", [promptFix]);
  await settle(page);

  // Assert
  await expect(elementWith(page, PROMPT, "A decoy with other text")).toBeVisible();
});

test("REQ-042: a fix that hides an element tells the app it took effect", async ({ page }) => {
  // Act
  await openWithEngine(page, "engine-prompt.html", [promptFix]);
  await settle(page);

  // Assert
  expect(await sentMessages(page)).toEqual([{ type: "fixTookEffect", fix: "made-up-prompt" }]);
});

test("REQ-025: a fix with a marker that matches nothing does nothing", async ({ page }) => {
  // Arrange
  const fixWithMissingMarker = hideFix("missing-marker", [
    { selector: `[data-test='${PROMPT}']`, text: PROMPT_TEXT },
    { selector: "[data-test='not-on-the-page']" },
  ]);

  // Act
  await openWithEngine(page, "engine-prompt.html", [fixWithMissingMarker]);
  await settle(page);

  // Assert
  expect(await hiddenByEngineCount(page)).toBe(0);
});

test("REQ-012: no fix acts while an exercise is visible", async ({ page }) => {
  // Act
  await openWithEngine(page, "engine-prompt-with-exercise.html", [promptFix]);
  await settle(page);

  // Assert
  await expect(elementWith(page, PROMPT, PROMPT_TEXT)).toBeVisible();
});

const hiddenExercisePages = [
  { hiddenBy: "display: none on an ancestor", pageName: "engine-exercise-in-hidden-ancestor.html" },
  { hiddenBy: "visibility: hidden", pageName: "engine-exercise-visibility-hidden.html" },
  { hiddenBy: "a size of zero", pageName: "engine-exercise-zero-size.html" },
];
for (const { hiddenBy, pageName } of hiddenExercisePages) {
  test(`REQ-012: an exercise hidden by ${hiddenBy} counts as hidden, so the fix acts`, async ({ page }) => {
    // Act
    await openWithEngine(page, pageName, [promptFix]);

    // Assert
    await expect(elementWith(page, PROMPT, PROMPT_TEXT)).toBeHidden();
  });
}

test("REQ-012: once an exercise appears, no fix acts", async ({ page }) => {
  // Arrange
  await openWithEngine(page, "engine-prompt.html", [promptFix]);
  await expect(elementWith(page, PROMPT, PROMPT_TEXT)).toBeHidden();
  await addElement(page, EXERCISE, "Made-up exercise");

  // Act
  await addElement(page, PROMPT, "Made-up prompt, shown again");
  await settle(page);

  // Assert
  await expect(elementWith(page, PROMPT, "shown again")).toBeVisible();
});

test("REQ-012: when the exercise is removed, the fix acts again", async ({ page }) => {
  // Arrange
  await openWithEngine(page, "engine-prompt.html", [promptFix]);
  await addElement(page, EXERCISE, "Made-up exercise");
  await addElement(page, PROMPT, "Made-up prompt, shown again");

  // Act
  await removeElements(page, EXERCISE);

  // Assert
  await expect(elementWith(page, PROMPT, "shown again")).toBeHidden();
});

test("REQ-025: a fix that throws leaves its elements shown", async ({ page }) => {
  // Arrange
  const throwingFix = hideFix("throwing", [{ selector: `[data-test='${PROMPT}']` }, { selector: "[data-test=" }]);

  // Act
  await openWithEngine(page, "engine-two-prompts.html", [throwingFix]);
  await settle(page);

  // Assert
  await expect(elementWith(page, PROMPT, PROMPT_TEXT)).toBeVisible();
});

test("REQ-025: a fix that throws does not stop the other fixes", async ({ page }) => {
  // Arrange
  const throwingFix = hideFix("throwing", [{ selector: "[data-test=" }]);
  const otherFix = hideFix("other", [{ selector: "[data-test='other-made-up-prompt']" }]);

  // Act
  await openWithEngine(page, "engine-two-prompts.html", [throwingFix, otherFix]);

  // Assert
  await expect(elementWith(page, "other-made-up-prompt", "Other made-up prompt")).toBeHidden();
});

test("REQ-042: a fix that throws is reported once, with the kind of error and no page content", async ({ page }) => {
  // Arrange
  const throwingFix = hideFix("throwing", [{ selector: "[data-test=" }]);

  // Act
  await openWithEngine(page, "engine-two-prompts.html", [throwingFix]);
  await addElement(page, PROMPT, "A change after the failure");
  await settle(page);

  // Assert
  expect(await sentMessages(page)).toEqual([{ type: "fixFailed", fix: "throwing", errorKind: "SyntaxError" }]);
});

test("REQ-012: a press fix clicks its one control once, however often the page changes", async ({ page }) => {
  // Arrange
  await openWithEngine(page, "engine-press.html", [closeFix]);
  await settle(page);

  // Act
  await addElement(page, "made-up-change", "A change after the click");
  await addElement(page, "made-up-change", "Another change");
  await settle(page);

  // Assert
  expect(await clickCounts(page, CLOSE_CONTROL)).toEqual([1]);
  expect(await clickedElementCount(page)).toBe(1);
});

test("REQ-012: a press fix clicks no new control while the screen it clicked for is still on the page", async ({ page }) => {
  // Arrange
  await openWithEngine(page, "engine-press.html", [closeFix]);
  await settle(page);

  // Act
  await removeElements(page, "made-up-close");
  await addElement(page, "made-up-close", "Made-up close of a later screen");
  await settle(page);

  // Assert
  expect(await clickCounts(page, CLOSE_CONTROL)).toEqual([0]);
});

test("REQ-012: a press fix clicks again once its screen comes anew with a new control", async ({ page }) => {
  // Arrange
  await openWithEngine(page, "engine-press.html", [closeFix]);
  await settle(page);

  // Act
  await removeElements(page, "made-up-sheet");
  await addElementsTogether(page, [
    { dataTest: "made-up-sheet", text: "Made-up sheet" },
    { dataTest: "made-up-close", text: "Made-up close" },
  ]);
  await settle(page);

  // Assert
  expect(await clickCounts(page, CLOSE_CONTROL)).toEqual([1]);
});

test("REQ-012: two press fixes that name the same control each click it once, in turn", async ({ page }) => {
  // Arrange
  const firstSlideFix = pressFix("made-up-first", [{ selector: "body:has([data-test='made-up-first-slide']) [data-test='made-up-continue']" }]);
  const secondSlideFix = pressFix("made-up-second", [{ selector: "body:has([data-test='made-up-second-slide']) [data-test='made-up-continue']" }]);
  await openWithEngine(page, "engine-press-shared-control.html", [firstSlideFix, secondSlideFix]);
  await settle(page);
  const clicksOnFirstSlide = await clickCounts(page, "[data-test='made-up-continue']");

  // Act
  await removeElements(page, "made-up-first-slide");
  await addElement(page, "made-up-second-slide", "Made-up second slide");
  await settle(page);

  // Assert
  expect(clicksOnFirstSlide).toEqual([1]);
  expect(await clickCounts(page, "[data-test='made-up-continue']")).toEqual([2]);
});

test("REQ-042: a press fix tells the app it took effect, once", async ({ page }) => {
  // Arrange
  await openWithEngine(page, "engine-press.html", [closeFix]);
  await settle(page);

  // Act
  await addElement(page, "made-up-change", "A change after the click");
  await settle(page);

  // Assert
  expect(await sentMessages(page)).toEqual([{ type: "fixTookEffect", fix: "made-up-close" }]);
});

test("REQ-012: a press fix whose first marker matches two controls clicks nothing", async ({ page }) => {
  // Act
  await openWithEngine(page, "engine-press-two-controls.html", [closeFix]);
  await settle(page);

  // Assert
  expect(await clickedElementCount(page)).toBe(0);
  expect(await sentMessages(page)).toEqual([]);
});

test("REQ-012: a press fix clicks nothing while an exercise is visible", async ({ page }) => {
  // Act
  await openWithEngine(page, "engine-press-with-exercise.html", [closeFix]);
  await settle(page);

  // Assert
  expect(await clickedElementCount(page)).toBe(0);
});

test("REQ-012: a press fix clicks a control that a hide fix has hidden", async ({ page }) => {
  // Arrange
  const sheetFix = hideFix("made-up-sheet", [{ selector: "[data-test='made-up-sheet']" }]);

  // Act
  await openWithEngine(page, "engine-press.html", [sheetFix, closeFix]);
  await settle(page);

  // Assert
  await expect(page.locator("[data-test='made-up-sheet']")).toBeHidden();
  expect(await clickCounts(page, CLOSE_CONTROL)).toEqual([1]);
});

test("REQ-012: a press fix clicks nothing when the exercise arrives in a later part of the page", async ({ page }) => {
  // Arrange
  const deliverRest = await openFirstPartWithEngine(page, "engine-press-with-exercise.html", EXERCISE_START, [closeFix]);

  // Act
  await deliverRest();
  await settle(page);

  // Assert
  expect(await clickedElementCount(page)).toBe(0);
  expect(await sentMessages(page)).toEqual([]);
});

test("REQ-012: a hide fix hides nothing when the exercise arrives in a later part of the page", async ({ page }) => {
  // Arrange
  const deliverRest = await openFirstPartWithEngine(page, "engine-prompt-before-exercise.html", EXERCISE_START, [promptFix]);

  // Act
  await deliverRest();
  await settle(page);

  // Assert
  expect(await hiddenByEngineCount(page)).toBe(0);
  expect(await sentMessages(page)).toEqual([]);
});

test("REQ-012: a press fix acts once the page has arrived, even if its last part adds nothing", async ({ page }) => {
  // Arrange
  const deliverRest = await openFirstPartWithEngine(page, "engine-press-slow-end.html", "<!-- end -->", [closeFix]);
  const clicksWhileLoading = await clickedElementCount(page);

  // Act
  await deliverRest();
  await settle(page);

  // Assert
  expect(clicksWhileLoading).toBe(0);
  expect(await clickCounts(page, CLOSE_CONTROL)).toEqual([1]);
});

test("REQ-012: a press fix clicks nothing when a script adds its control and an exercise together", async ({ page }) => {
  // Arrange
  await openWithEngine(page, "engine-lesson.html", [closeFix]);
  await removeElements(page, EXERCISE);

  // Act
  await addElementsTogether(page, [
    { dataTest: "made-up-sheet", text: "Made-up sheet" },
    { dataTest: "made-up-close", text: "Made-up close" },
    { dataTest: EXERCISE, text: "Made-up exercise" },
  ]);
  await settle(page);

  // Assert
  expect(await clickedElementCount(page)).toBe(0);
});

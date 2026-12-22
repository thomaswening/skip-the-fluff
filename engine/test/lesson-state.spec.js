// Tests of how the fix engine tells the app that a lesson started and ended, on hand-written test pages
// ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), point 6).
// What they check: https://github.com/thomaswening/skip-the-fluff/blob/main/docs/development.md#engine-tests
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { openWithEngine, openFirstPartWithEngine, sentMessages, settle, addElement, removeElements } = require("./engine-harness");

const LESSON_CLOSE = "made-up-lesson-close";
const LESSON_STARTED = { type: "lessonStarted" };
const LESSON_ENDED = { type: "lessonEnded" };

test("REQ-013: a page with a visible lesson marker sends lesson started once", async ({ page }) => {
  // Act
  await openWithEngine(page, "engine-lesson.html", []);
  await settle(page);

  // Assert
  expect(await sentMessages(page)).toEqual([LESSON_STARTED]);
});

test("REQ-013: a page without a lesson sends nothing", async ({ page }) => {
  // Act
  await openWithEngine(page, "engine-prompt.html", []);
  await settle(page);

  // Assert
  expect(await sentMessages(page)).toEqual([]);
});

test("REQ-013: a hidden lesson marker is no lesson", async ({ page }) => {
  // Act
  await openWithEngine(page, "engine-lesson-close-hidden.html", []);
  await settle(page);

  // Assert
  expect(await sentMessages(page)).toEqual([]);
});

test("REQ-013: when the lesson marker goes, lesson ended is sent", async ({ page }) => {
  // Arrange
  await openWithEngine(page, "engine-lesson.html", []);
  await settle(page);

  // Act
  await removeElements(page, LESSON_CLOSE);
  await settle(page);

  // Assert
  expect(await sentMessages(page)).toEqual([LESSON_STARTED, LESSON_ENDED]);
});

test("REQ-037: changes during a lesson send no second lesson started", async ({ page }) => {
  // Arrange
  await openWithEngine(page, "engine-lesson.html", []);
  await settle(page);

  // Act
  await addElement(page, "challenge-made-up-next", "Made-up next exercise");
  await settle(page);

  // Assert
  expect(await sentMessages(page)).toEqual([LESSON_STARTED]);
});

test("REQ-013: a lesson that starts after the page loaded sends lesson started", async ({ page }) => {
  // Arrange
  await openWithEngine(page, "engine-prompt.html", []);
  await settle(page);

  // Act
  await addElement(page, LESSON_CLOSE, "Made-up close");
  await settle(page);

  // Assert
  expect(await sentMessages(page)).toEqual([LESSON_STARTED]);
});

test("REQ-013: lesson started is sent while the rest of the page is still arriving", async ({ page }) => {
  // Act
  await openFirstPartWithEngine(page, "engine-lesson.html", '<div data-test="challenge-made-up">', []);

  // Assert
  expect(await sentMessages(page)).toEqual([LESSON_STARTED]);
});

test("REQ-013: the real lesson markers find the lesson on the lesson test page", async ({ page }) => {
  // Arrange
  const fixesDirectory = path.join(__dirname, "..", "..", "fixes");
  const lessonMarkers = JSON.parse(fs.readFileSync(path.join(fixesDirectory, "lesson-markers.json"), "utf8"));

  // Act
  await openWithEngine(page, "lesson-markers.html", [], { lessonMarkers });
  await settle(page);

  // Assert
  expect(await sentMessages(page)).toEqual([LESSON_STARTED]);
});

test("REQ-013: the real lesson markers find a story on the story test page", async ({ page }) => {
  // Arrange
  const fixesDirectory = path.join(__dirname, "..", "..", "fixes");
  const lessonMarkers = JSON.parse(fs.readFileSync(path.join(fixesDirectory, "lesson-markers.json"), "utf8"));

  // Act
  await openWithEngine(page, "lesson-markers-story.html", [], { lessonMarkers });
  await settle(page);

  // Assert
  expect(await sentMessages(page)).toEqual([LESSON_STARTED]);
});

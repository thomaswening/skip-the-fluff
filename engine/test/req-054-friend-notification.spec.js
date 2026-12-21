// Hand-written tests of the fix for a friend's achievement, on top of its generated cases in fixes.spec.js
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { openWithEngine, settle, clickedElementCount } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-054-friend-notification.html";

const hideFix = {
  ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "req-054-friend-notification.json"), "utf8")),
  name: "req-054-friend-notification",
};
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

test("REQ-054: the friend's achievement is hidden and nothing is pressed", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator("[data-test='notification-button']")).toBeHidden();
  expect(await clickedElementCount(page)).toBe(0);
});

test("REQ-054: a drawer without a friend's profile link and the learning path stay visible", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator("[data-test='made-up-other-drawer']")).toBeVisible();
  await expect(page.locator("[data-test='made-up-learning-path']")).toBeVisible();
});

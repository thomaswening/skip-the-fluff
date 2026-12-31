// Hand-written tests of the fix that dismisses a friend's achievement, on top of its generated cases in fixes.spec.js
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { openWithEngine, settle, clickCounts } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const PAGE = "req-054-friend-notification-dismiss.html";

/** @param {string} name */
function namedFix(name) {
  return { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${name}.json`), "utf8")), name };
}

const hideFix = namedFix("req-054-friend-notification");
const dismissFix = namedFix("req-054-friend-notification-dismiss");
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

test("REQ-054: with both fixes, the friend's achievement is hidden and dismissed, so the page scrolls again", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, dismissFix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator("[data-test='made-up-friend-drawer']")).toBeHidden();
  await expect(page.locator("#root")).not.toHaveCSS("position", "fixed");
});

test("REQ-054: the button that congratulates the friend is never pressed", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, dismissFix], { exerciseMarkers });
  await settle(page);

  // Assert
  expect(await clickCounts(page, "[data-test='notification-button']")).toEqual([0]);
});

test("REQ-054: another drawer without a friend's profile link is not dismissed", async ({ page }) => {
  // Act
  await openWithEngine(page, PAGE, [hideFix, dismissFix], { exerciseMarkers });
  await settle(page);

  // Assert
  expect(await clickCounts(page, "[data-test='made-up-other-drawer'] button")).toEqual([0]);
});

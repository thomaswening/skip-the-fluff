// Hand-written tests of the fix for the "use the app" prompt, on top of its generated cases in fixes.spec.js
// ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 3).
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { test, expect } = require("@playwright/test");
const { openWithEngine, settle } = require("./engine-harness");

const FIXES_DIRECTORY = path.join(__dirname, "..", "..", "fixes");
const NAME = "req-005-app-prompt";
const fix = { ...JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, `${NAME}.json`), "utf8")), name: NAME };
const exerciseMarkers = JSON.parse(fs.readFileSync(path.join(FIXES_DIRECTORY, "exercise-markers.json"), "utf8"));

test("REQ-005: the prompt and the dark layer behind it are hidden, so the page takes taps at once", async ({ page }) => {
  // Act
  await openWithEngine(page, `${NAME}.html`, [fix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.getByText("Get the full experience in the Duolingo app")).toBeHidden();
  await expect(page.locator("[data-test='drawer-backdrop']")).toBeHidden();
});

test("REQ-005: the learning path and another sheet stay visible", async ({ page }) => {
  // Act
  await openWithEngine(page, `${NAME}.html`, [fix], { exerciseMarkers });
  await settle(page);

  // Assert
  await expect(page.locator("[data-test='made-up-path']")).toBeVisible();
  await expect(page.locator("[data-test='made-up-decoy-sheet']")).toBeVisible();
});

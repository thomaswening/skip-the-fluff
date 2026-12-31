// Loads a test page with the fix engine injected as the app injects it, and records the engine's messages.
// What the engine tests check: https://github.com/thomaswening/skip-the-fluff/blob/main/docs/development.md#engine-tests
"use strict";

const fs = require("node:fs");
const http = require("node:http");
const path = require("node:path");
const { pathToFileURL } = require("node:url");

const ENGINE_PATH = path.join(__dirname, "..", "fix-engine.js");
const PAGES_DIRECTORY = path.join(__dirname, "pages");

/** The name the engine looks for its channel under; the same as APP_CHANNEL_NAME in fix-engine.js. */
const APP_CHANNEL_NAME = "skipTheFluffApp";

/** Where the stand-in channel keeps the messages it received, as parsed objects. */
const RECORDED_MESSAGES = "recordedMessagesForTest";

/** The made-up exercise marker of the engine test pages. */
const MADE_UP_EXERCISE_MARKERS = [{ selector: "[data-test^='challenge']" }];

/** The made-up lesson marker of the engine test pages. */
const MADE_UP_LESSON_MARKERS = [{ selector: "[data-test='made-up-lesson-close']" }];

/** The attribute the engine tags hidden elements with; the same as HIDDEN_ATTRIBUTE in fix-engine.js. */
const HIDDEN_ATTRIBUTE = "data-skip-the-fluff-hidden";

/** The attribute in which the click recorder counts the clicks an element received. */
const CLICK_COUNT_ATTRIBUTE = "data-test-click-count";

/** The ID of the element that marks the end of a page's first part, so that a test knows the part has arrived. */
const FIRST_PART_END_ID = "first-part-end-for-test";

/** How often a test looks whether the first part has arrived, in milliseconds. */
const POLLING_MS = 20;

/** The address of this computer, on which pages that arrive in two parts are served. */
const LOCAL_HOST = "127.0.0.1";

/**
 * A switched-on fix that hides elements, with the fields the engine does not use filled in.
 * @param {string} name
 * @param {{ selector: string, text?: string }[]} markers
 */
function hideFix(name, markers) {
  return { name, requirement: "REQ-005", disputed: false, markers, action: "hide" };
}

/**
 * A switched-on fix that presses a control, with the fields the engine does not use filled in.
 * @param {string} name
 * @param {{ selector: string, text?: string }[]} markers
 */
function pressFix(name, markers) {
  return { name, requirement: "REQ-005", disputed: false, markers, action: "press" };
}

/**
 * Counts every click on an element in the element's own attribute. Runs in the page before the engine, so it uses
 * only names passed in.
 * @param {string} countAttribute
 */
function installClickRecorder(countAttribute) {
  document.addEventListener(
    "click",
    (event) => {
      const target = /** @type {Element} */ (event.target);
      target.setAttribute(countAttribute, String(Number(target.getAttribute(countAttribute) ?? "0") + 1));
    },
    true,
  );
}

/**
 * The engine wrapped as the app wraps it: in a function, so nothing becomes a global, called with the configuration.
 * @param {object} configuration
 */
function engineScript(configuration) {
  const engineSource = fs.readFileSync(ENGINE_PATH, "utf8");
  return `(function () {\n${engineSource}\nstartFixEngine(${JSON.stringify(configuration)});\n})();`;
}

/**
 * A stand-in for the app's end of the channel. It runs before the engine, as the WebView's listener does.
 * Runs in the page, so it uses only names passed in.
 */
function installRecordingChannel([channelName, recordName]) {
  const recorded = [];
  globalThis[recordName] = recorded;
  globalThis[channelName] = { postMessage: (message) => recorded.push(JSON.parse(message)) };
}

/**
 * What a test may change about how the engine is started.
 * @typedef {object} EngineOptions
 * @property {object[]} [exerciseMarkers] replaces the made-up exercise marker
 * @property {object[]} [lessonMarkers] replaces the made-up lesson marker
 * @property {{ selector: string, text?: string }} [removedMarker] keeps every element this marker matches out of the
 *   page, as if the website no longer showed it
 */

/**
 * Opens a test page from test/pages with the engine injected before the page's content.
 * @param {import("@playwright/test").Page} page
 * @param {string} pageName file name in test/pages, e.g. `engine-prompt.html`, or an absolute path
 * @param {object[]} fixes the switched-on fixes
 * @param {EngineOptions} [options]
 */
async function openWithEngine(page, pageName, fixes, options = {}) {
  await injectEngine(page, fixes, options);
  await page.goto(pathToFileURL(path.resolve(PAGES_DIRECTORY, pageName)).href);
}

/**
 * Opens a test page with the engine as a slow connection delivers it: only the part before `splitText` has arrived,
 * and the page is still loading. The returned function delivers the rest and waits until the page has loaded.
 * @param {import("@playwright/test").Page} page
 * @param {string} pageName file name in test/pages
 * @param {string} splitText where the second part starts; it must occur exactly once in the page
 * @param {object[]} fixes the switched-on fixes
 * @returns {Promise<() => Promise<void>>}
 */
async function openFirstPartWithEngine(page, pageName, splitText, fixes) {
  const parts = fs.readFileSync(path.join(PAGES_DIRECTORY, pageName), "utf8").split(splitText);
  if (parts.length !== 2) {
    throw new Error(`${pageName} must contain ${splitText} exactly once`);
  }
  const [firstPart, secondPart] = parts;
  const { address, response } = await serveFirstPart(page, firstPart);
  await injectEngine(page, fixes, {});
  await page.goto(address, { waitUntil: "commit" });
  // Polls by time: a page that is still loading and shows nothing draws no frame, so waiting for one would hang.
  await page.waitForFunction((id) => document.getElementById(id) !== null, FIRST_PART_END_ID, { polling: POLLING_MS });
  return async () => {
    (await response).end(splitText + secondPart);
    await page.waitForLoadState("load");
  };
}

/**
 * Serves one page on this computer whose response stays open after the first part and an empty element that marks its
 * end. The server stops when the page closes.
 * @param {import("@playwright/test").Page} page
 * @param {string} firstPart
 * @returns {Promise<{ address: string, response: Promise<http.ServerResponse> }>} `response` is ready once the page was
 *   requested
 */
async function serveFirstPart(page, firstPart) {
  const server = http.createServer();
  page.once("close", () => {
    server.close();
    server.closeAllConnections();
  });
  /** @type {Promise<http.ServerResponse>} */
  const response = new Promise((resolve) => {
    server.once("request", (_request, serverResponse) => {
      serverResponse.writeHead(200, { "Content-Type": "text/html; charset=utf-8" });
      serverResponse.write(`${firstPart}<template id="${FIRST_PART_END_ID}"></template>`);
      resolve(serverResponse);
    });
  });
  await new Promise((resolve) => server.listen(0, LOCAL_HOST, () => resolve(undefined)));
  const { port } = /** @type {import("node:net").AddressInfo} */ (server.address());
  return { address: `http://${LOCAL_HOST}:${port}/`, response };
}

/**
 * Registers the stand-in for the app, the click recorder and the engine to run before the content of the next page.
 * @param {import("@playwright/test").Page} page
 * @param {object[]} fixes the switched-on fixes
 * @param {EngineOptions} options
 */
async function injectEngine(page, fixes, options) {
  const configuration = {
    exerciseMarkers: options.exerciseMarkers ?? MADE_UP_EXERCISE_MARKERS,
    lessonMarkers: options.lessonMarkers ?? MADE_UP_LESSON_MARKERS,
    fixes,
  };
  if (options.removedMarker) {
    // Registered before the engine, so it sees each change first and removes the element before the engine looks.
    await page.addInitScript(installMarkerRemover, options.removedMarker);
  }
  await page.addInitScript(installRecordingChannel, [APP_CHANNEL_NAME, RECORDED_MESSAGES]);
  await page.addInitScript(installClickRecorder, CLICK_COUNT_ATTRIBUTE);
  await page.addInitScript(engineScript(configuration));
}

/**
 * Removes every element a marker matches, now and whenever the page changes. Runs in the page, so it uses only what
 * is passed in. It matches as the engine does: the selector, and the text with runs of white space collapsed.
 * @param {{ selector: string, text?: string }} marker
 */
function installMarkerRemover(marker) {
  const removeMatches = () => {
    for (const element of document.querySelectorAll(marker.selector)) {
      const text = (element.textContent ?? "").replace(/\s+/g, " ").trim();
      if (marker.text === undefined || text.includes(marker.text)) element.remove();
    }
  };
  new MutationObserver(removeMatches).observe(document, { childList: true, subtree: true, characterData: true });
  // The engine also acts on this event, which can come before the observer has seen the page's last elements.
  document.addEventListener("readystatechange", removeMatches);
}

/**
 * The messages the engine sent so far, oldest first.
 * @param {import("@playwright/test").Page} page
 */
function sentMessages(page) {
  return page.evaluate((recordName) => globalThis[recordName], RECORDED_MESSAGES);
}

/**
 * Waits until every change made so far has reached the engine and the screen has been drawn once,
 * so that a test can check that nothing happened.
 * @param {import("@playwright/test").Page} page
 */
function settle(page) {
  return page.evaluate(() => new Promise((resolve) => requestAnimationFrame(() => setTimeout(resolve, 0))));
}

/**
 * Adds an element at the end of the page.
 * @param {import("@playwright/test").Page} page
 * @param {string} dataTest the element's data-test attribute
 * @param {string} text
 */
function addElement(page, dataTest, text) {
  return addElementsTogether(page, [{ dataTest, text }]);
}

/**
 * Adds elements at the end of the page in one go, as the website's own script draws a new screen.
 * @param {import("@playwright/test").Page} page
 * @param {{ dataTest: string, text: string }[]} additions
 */
function addElementsTogether(page, additions) {
  return page.evaluate((elementsToAdd) => {
    for (const { dataTest, text } of elementsToAdd) {
      const element = document.createElement("div");
      element.setAttribute("data-test", dataTest);
      element.textContent = text;
      document.body.append(element);
    }
  }, additions);
}

/**
 * Removes every element with the data-test attribute.
 * @param {import("@playwright/test").Page} page
 * @param {string} dataTest
 */
function removeElements(page, dataTest) {
  return page.evaluate((attributeValue) => {
    document.querySelectorAll(`[data-test='${attributeValue}']`).forEach((element) => element.remove());
  }, dataTest);
}

/**
 * The elements with the data-test attribute and text, as a Playwright locator.
 * @param {import("@playwright/test").Page} page
 * @param {string} dataTest
 * @param {string} text
 */
function elementWith(page, dataTest, text) {
  return page.locator(`[data-test='${dataTest}']`, { hasText: text });
}

/**
 * How many elements carry the engine's hiding attribute.
 * @param {import("@playwright/test").Page} page
 */
function hiddenByEngineCount(page) {
  return page.locator(`[${HIDDEN_ATTRIBUTE}]`).count();
}

/**
 * How many clicks each element the selector matches received, in page order.
 * @param {import("@playwright/test").Page} page
 * @param {string} selector
 */
function clickCounts(page, selector) {
  return page.evaluate(
    ([matchSelector, countAttribute]) =>
      [...document.querySelectorAll(matchSelector)].map((element) => Number(element.getAttribute(countAttribute) ?? "0")),
    [selector, CLICK_COUNT_ATTRIBUTE],
  );
}

/**
 * How many elements of the page received at least one click.
 * @param {import("@playwright/test").Page} page
 */
function clickedElementCount(page) {
  return page.locator(`[${CLICK_COUNT_ATTRIBUTE}]`).count();
}

/** Where the page keeps the player of `startAudio`, which is not on the page, as on the website. */
const AUDIO_PLAYER = "audioPlayerForTest";

/**
 * Starts a silent sound whose address contains `addressPart`, once it has loaded.
 * @param {import("@playwright/test").Page} page
 * @param {string} addressPart
 * @param {number} seconds
 */
function startAudio(page, addressPart, seconds) {
  const soundFile = silentSound(seconds).toString("base64");
  return page.evaluate(
    async ([playerName, address]) => {
      const player = new Audio(address);
      globalThis[playerName] = player;
      await new Promise((resolve) => player.addEventListener("canplaythrough", resolve, { once: true }));
      await player.play();
    },
    [AUDIO_PLAYER, `data:audio/wav;base64,${soundFile}#${addressPart}`],
  );
}

/**
 * How far the sound of `startAudio` has come, in seconds.
 * @param {import("@playwright/test").Page} page
 */
function audioPosition(page) {
  return page.evaluate((playerName) => globalThis[playerName].currentTime, AUDIO_PLAYER);
}

/**
 * A WAV file with silence: one channel, 8 bits, 8,000 samples a second.
 * @param {number} seconds
 */
function silentSound(seconds) {
  const sampleRate = 8000;
  const sampleCount = sampleRate * seconds;
  const header = Buffer.alloc(44);
  header.write("RIFF", 0);
  header.writeUInt32LE(36 + sampleCount, 4);
  header.write("WAVEfmt ", 8);
  header.writeUInt32LE(16, 16);
  header.writeUInt16LE(1, 20);
  header.writeUInt16LE(1, 22);
  header.writeUInt32LE(sampleRate, 24);
  header.writeUInt32LE(sampleRate, 28);
  header.writeUInt16LE(1, 32);
  header.writeUInt16LE(8, 34);
  header.write("data", 36);
  header.writeUInt32LE(sampleCount, 40);
  return Buffer.concat([header, Buffer.alloc(sampleCount, 128)]);
}

/**
 * The computed opacity of every element the selectors match.
 * @param {import("@playwright/test").Page} page
 * @param {string[]} selectors
 */
function opacities(page, selectors) {
  return page.evaluate(
    (selector) => [...document.querySelectorAll(selector)].map((element) => getComputedStyle(element).opacity),
    selectors.join(", "),
  );
}

module.exports = {
  PAGES_DIRECTORY,
  HIDDEN_ATTRIBUTE,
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
  silentSound,
  startAudio,
  audioPosition,
  opacities,
};

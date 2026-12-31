// The fix engine ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md)): injected into every page of the website before its own scripts.
// Whoever injects it wraps this file in a function and calls startFixEngine with the configuration, so nothing
// here becomes a global of the page: `(function () {` + this file + `startFixEngine(` + JSON + `);})();`.
// The type check reads the JSDoc comments: https://github.com/thomaswening/skip-the-fluff/blob/main/docs/development.md#engine-type-check.
// @ts-check
"use strict";

/**
 * One marker of a fix: an element selector, optionally with the text the element must contain.
 * @typedef {object} Marker
 * @property {string} selector
 * @property {string} [text]
 * @property {boolean} [visible] true: a matching element must be visible; false: one must be on the page, but none visible
 *   ([ADR-0008](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0008-ending-audio.md), point 6)
 */

/**
 * One fix file in fixes/ ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), point 3).
 * @typedef {object} Fix
 * @property {string} requirement the ID of the requirement the fix implements
 * @property {boolean} disputed
 * @property {Marker[]} markers all of them must match before the fix acts
 * @property {"hide" | "press" | "endAudio"} action
 * @property {string} [audio] only with `endAudio`: a part of the sound's address
 * @property {string[]} [cover] only with `endAudio`: selectors of the elements to make transparent
 * @property {boolean} [waitingIndicator] only with `endAudio`: whether an indicator shows until the next screen comes
 */

/**
 * A switched-on fix with the name of its file, without `.json`, e.g. `req-005-app-prompt`.
 * @typedef {Fix & { name: string }} NamedFix
 */

/**
 * For each element a press fix's markers matched when it clicked, the names of the fixes that clicked: the control and
 * the screen it was clicked for. Several fixes may name the same control, such as the one continue button below all the
 * screens after a lesson. A passed screen can stay in the page below a new control, as at the end of a story.
 * @typedef {WeakMap<Element, Set<string>>} PressRecord
 */

/**
 * The part of the screen an `endAudio` fix acts on, as the engine last saw it
 * ([ADR-0008](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0008-ending-audio.md)). Times are those of `performance.now()`.
 * @typedef {object} AudioScreen
 * @property {number | undefined} shownSince since when the fix's markers match without a break; undefined while they do not
 * @property {number | undefined} audioEndedAt when the fix ended this screen's sound; undefined before that
 * @property {CSSStyleSheet} coverSheet empty while nothing is covered
 * @property {HTMLElement | undefined} waitingIndicator undefined while none is shown
 */

/**
 * An `endAudio` fix with its screen.
 * @typedef {{ fix: NamedFix, screen: AudioScreen }} AudioFix
 */

/**
 * The players the website has started and the engine has not made up its mind about, each with the time of its start.
 * @typedef {Map<HTMLMediaElement, number>} StartedSounds
 */

/**
 * What the app passes to the engine when it registers it.
 * @typedef {object} EngineConfiguration
 * @property {Marker[]} exerciseMarkers from fixes/exercise-markers.json; any visible match stops every fix
 * @property {Marker[]} lessonMarkers from fixes/lesson-markers.json; a lesson is shown while any of them matches a visible element
 * @property {NamedFix[]} fixes the switched-on fixes
 */

/**
 * The app's end of the message channel, which the WebView's message listener puts into the page
 * ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), point 6).
 * @typedef {object} AppChannel
 * @property {(message: string) => void} postMessage
 */

/** The name under which the app's message listener appears in the page. The app registers it under the same name. */
const APP_CHANNEL_NAME = "skipTheFluffApp";

/** The attribute that marks an element hidden by a fix. Its value is the fix's name. */
const HIDDEN_ATTRIBUTE = "data-skip-the-fluff-hidden";

/** The message types the engine sends ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), point 6). */
const MessageType = Object.freeze({
  FIX_TOOK_EFFECT: "fixTookEffect",
  FIX_FAILED: "fixFailed",
  LESSON_STARTED: "lessonStarted",
  LESSON_ENDED: "lessonEnded",
});

/** How long the page must show the intro or the outro without a break before its sound is ended ([ADR-0008](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0008-ending-audio.md), point 1). */
const STEADY_MS = 50;

/** How long the engine looks at a sound after its start, and covers a screen whose sound has not been ended ([ADR-0008](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0008-ending-audio.md), points 1 and 4). */
const DECISION_LIMIT_MS = 1000;

/** How long a screen stays covered after its sound was ended if no next screen comes ([REQ-010](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-010)). */
const NEXT_SCREEN_LIMIT_MS = 10_000;

/** How often the engine looks at the page while a sound waits for its decision. */
const DECISION_INTERVAL_MS = 10;

/** A player further into its sound than this, in seconds, resumes it rather than starts it. */
const START_TOLERANCE_SECONDS = 0.5;

/** How much of an ended sound is left to play, in seconds, so that the website still notices its end. */
const AUDIO_REST_SECONDS = 0.05;

/** How far, in seconds, a loaded sound's seekable end may fall short of its duration. */
const SEEKABLE_TOLERANCE_SECONDS = 0.1;

/** Marks the waiting indicator's element, which holds the ring in a shadow tree, out of reach of the website's styles. */
const WAITING_INDICATOR_ATTRIBUTE = "data-skip-the-fluff-waiting";

/**
 * A grey that stands out from the website's light and its dark background. The host's declarations are important, because
 * a rule of the website for every `div` would win over them otherwise.
 */
const WAITING_INDICATOR_STYLE = `
  :host {
    position: fixed !important; inset: 0 !important; z-index: 2147483647 !important;
    display: grid !important; place-items: center !important;
    pointer-events: none !important;
  }
  div {
    width: 40px; height: 40px; box-sizing: border-box;
    border: 4px solid #808080; border-top-color: transparent; border-radius: 50%;
    animation: turn 1s linear infinite;
  }
  @keyframes turn { to { transform: rotate(360deg); } }
`;

/** The kind of error reported for a value thrown that is not an Error. */
const UNKNOWN_ERROR_KIND = "unknown";

/**
 * Starts watching the page and applies the switched-on fixes behind the exercise guard.
 * @param {EngineConfiguration} configuration
 */
function startFixEngine(configuration) {
  const appChannel = findAppChannel();
  const activeFixes = configuration.fixes.filter((fix) => fix.action !== "endAudio");
  const audioFixes = configuration.fixes.filter((fix) => fix.action === "endAudio").map((fix) => ({ fix, screen: newAudioScreen() }));
  /** @type {StartedSounds} */
  const startedSounds = new Map();
  const lessonState = { isShown: false };
  /** @type {PressRecord} */
  const pressRecord = new WeakMap();

  addHidingStyleSheet();
  const checkPage = () => {
    reportLessonChange(configuration.lessonMarkers, lessonState, appChannel);
    applyFixes(configuration.exerciseMarkers, activeFixes, pressRecord, appChannel);
    checkAudioScreens();
  };
  const checkAudioScreens = () => {
    if (!isHtmlStillArriving()) {
      applyAudioFixes(configuration.exerciseMarkers, audioFixes, startedSounds, checkAudioScreens, appChannel);
    }
  };
  if (audioFixes.length > 0) {
    watchStartedSounds(startedSounds, checkAudioScreens);
  }
  // Tagging an element is a change too. It starts one more round, which finds nothing new to tag.
  const observer = new MutationObserver(checkPage);
  observer.observe(document, { childList: true, subtree: true, attributes: true, characterData: true });
  // The end of the HTML is no change to an element, so the observer alone could miss the moment fixes may act.
  document.addEventListener("readystatechange", checkPage);
}

/**
 * Tells the app when a lesson starts or ends, for the system bars and the back gesture
 * ([REQ-013](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-013),
 * [REQ-037](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-037)).
 * The page starts without a lesson. IF the check itself fails, THEN the state stays as it was.
 * @param {Marker[]} lessonMarkers
 * @param {{ isShown: boolean }} lessonState changed when a lesson starts or ends
 * @param {AppChannel | undefined} appChannel
 */
function reportLessonChange(lessonMarkers, lessonState, appChannel) {
  let isShown;
  try {
    isShown = lessonMarkers.some((marker) => matchingElements(marker).some(isVisible));
  } catch {
    return;
  }
  if (isShown === lessonState.isShown) {
    return;
  }
  lessonState.isShown = isShown;
  sendToApp(appChannel, { type: isShown ? MessageType.LESSON_STARTED : MessageType.LESSON_ENDED });
}

/**
 * Runs every active fix once, unless an exercise is visible or may still arrive with the rest of the page's HTML.
 * A fix that throws is removed from `activeFixes`.
 * @param {Marker[]} exerciseMarkers
 * @param {NamedFix[]} activeFixes changed: a failed fix is removed
 * @param {PressRecord} pressRecord changed: every control and screen a press fix clicked for
 * @param {AppChannel | undefined} appChannel
 */
function applyFixes(exerciseMarkers, activeFixes, pressRecord, appChannel) {
  if (isHtmlStillArriving() || isExerciseVisibleOrUnknown(exerciseMarkers)) {
    return;
  }
  for (const fix of [...activeFixes]) {
    applyFixSafely(fix, activeFixes, pressRecord, appChannel);
  }
}

/**
 * Whether part of the page's HTML is still missing, so an exercise further down may not be in the page yet
 * ([REQ-012](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-012)).
 * @returns {boolean}
 */
function isHtmlStillArriving() {
  return document.readyState === "loading";
}

/**
 * The exercise guard ([REQ-012](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-012)).
 * IF the guard itself fails, THEN it answers as if an exercise were visible, so no fix acts.
 * @param {Marker[]} exerciseMarkers
 * @returns {boolean}
 */
function isExerciseVisibleOrUnknown(exerciseMarkers) {
  try {
    return exerciseMarkers.some((marker) => matchingElements(marker).some(isVisible));
  } catch {
    return true;
  }
}

/**
 * Applies one fix. IF it throws, THEN it is switched off for the rest of the page and the app is told the kind of
 * error, never page content. A fix throws only on an invalid selector, which throws before anything is hidden
 * ([REQ-025](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-025)).
 * @param {NamedFix} fix
 * @param {NamedFix[]} activeFixes changed: the fix is removed when it fails
 * @param {PressRecord} pressRecord changed: the control and screen a press fix clicked for
 * @param {AppChannel | undefined} appChannel
 */
function applyFixSafely(fix, activeFixes, pressRecord, appChannel) {
  try {
    const changedCount = fix.action === "press" ? applyPressFix(fix, pressRecord) : applyHideFix(fix);
    if (changedCount > 0) {
      sendToApp(appChannel, { type: MessageType.FIX_TOOK_EFFECT, fix: fix.name });
    }
  } catch (error) {
    activeFixes.splice(activeFixes.indexOf(fix), 1);
    sendToApp(appChannel, { type: MessageType.FIX_FAILED, fix: fix.name, errorKind: errorKindOf(error) });
  }
}

/**
 * The screen of an `endAudio` fix before the page has shown it.
 * @returns {AudioScreen}
 */
function newAudioScreen() {
  const coverSheet = new CSSStyleSheet();
  document.adoptedStyleSheets = [...document.adoptedStyleSheets, coverSheet];
  return { shownSince: undefined, audioEndedAt: undefined, coverSheet, waitingIndicator: undefined };
}

/**
 * Wraps the browser's `play`, through which the website starts every sound, since its players are not on the page
 * ([ADR-0008](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0008-ending-audio.md), point 2). The website's call always goes through unchanged.
 * While a started sound waits for its decision, `checkAudioScreens` runs every few milliseconds.
 * @param {StartedSounds} startedSounds changed: each sound started from its beginning is added
 * @param {() => void} checkAudioScreens removes a sound from `startedSounds` once it is ended
 */
function watchStartedSounds(startedSounds, checkAudioScreens) {
  let isLooking = false;
  const lookAgain = () => {
    forgetOldSounds(startedSounds);
    isLooking = startedSounds.size > 0;
    if (isLooking) {
      setTimeout(lookAgain, DECISION_INTERVAL_MS);
      checkAudioScreens();
    }
  };
  const originalPlay = HTMLMediaElement.prototype.play;
  HTMLMediaElement.prototype.play = function play() {
    try {
      startedSounds.delete(this);
      if (this.ended || this.currentTime < START_TOLERANCE_SECONDS) {
        startedSounds.set(this, performance.now());
      }
      if (!isLooking) {
        isLooking = true;
        setTimeout(lookAgain, DECISION_INTERVAL_MS);
      }
    } catch {
      // The sound must play whatever happens here.
    }
    return originalPlay.call(this);
  };
}

/**
 * Leaves the sounds alone that were stopped, or started longer ago than the engine looks at them.
 * @param {StartedSounds} startedSounds changed
 */
function forgetOldSounds(startedSounds) {
  for (const [sound, startedAt] of startedSounds) {
    if (sound.paused || performance.now() - startedAt > DECISION_LIMIT_MS) {
      startedSounds.delete(sound);
    }
  }
}

/**
 * Runs every `endAudio` fix once. A fix that throws is removed, and its screen shows as the website draws it.
 * @param {Marker[]} exerciseMarkers
 * @param {AudioFix[]} audioFixes changed: each screen as it is now; a failed fix is removed
 * @param {StartedSounds} startedSounds changed: an ended sound is removed
 * @param {() => void} checkAudioScreens called again when a time limit is reached
 * @param {AppChannel | undefined} appChannel
 */
function applyAudioFixes(exerciseMarkers, audioFixes, startedSounds, checkAudioScreens, appChannel) {
  if (audioFixes.length === 0) {
    return;
  }
  const isExerciseVisible = isExerciseVisibleOrUnknown(exerciseMarkers);
  for (const audioFix of [...audioFixes]) {
    const { fix, screen } = audioFix;
    try {
      updateAudioScreen(fix, screen, isExerciseVisible, checkAudioScreens);
      if (endAudioOf(fix, screen, startedSounds, checkAudioScreens)) {
        sendToApp(appChannel, { type: MessageType.FIX_TOOK_EFFECT, fix: fix.name });
      }
      drawAudioScreen(fix, screen);
    } catch (error) {
      audioFixes.splice(audioFixes.indexOf(audioFix), 1);
      uncover(screen);
      sendToApp(appChannel, { type: MessageType.FIX_FAILED, fix: fix.name, errorKind: errorKindOf(error) });
    }
  }
}

/**
 * Notes whether the page shows the fix's screen. An exercise that follows a screen whose sound was ended keeps
 * that in mind: the intro's drawing plays on behind the first exercise
 * ([ADR-0008](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0008-ending-audio.md), point 4).
 * @param {NamedFix} fix
 * @param {AudioScreen} screen changed
 * @param {boolean} isExerciseVisible
 * @param {() => void} checkAudioScreens
 */
function updateAudioScreen(fix, screen, isExerciseVisible, checkAudioScreens) {
  const isShown = !isExerciseVisible && fix.markers.every(isMatched);
  if (isShown && screen.shownSince === undefined) {
    screen.shownSince = performance.now();
    screen.audioEndedAt = undefined;
    setTimeout(checkAudioScreens, DECISION_LIMIT_MS);
  } else if (!isShown) {
    screen.shownSince = undefined;
    screen.audioEndedAt = isExerciseVisible ? screen.audioEndedAt : undefined;
  }
}

/**
 * Moves the screen's sound to its end if the page has shown the screen for long enough since the sound started
 * ([REQ-012](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-012)).
 * @param {NamedFix} fix
 * @param {AudioScreen} screen changed when a sound is ended
 * @param {StartedSounds} startedSounds changed: the ended sound is removed
 * @param {() => void} checkAudioScreens
 * @returns {boolean} whether a sound was ended
 */
function endAudioOf(fix, screen, startedSounds, checkAudioScreens) {
  const shownSince = screen.shownSince;
  if (shownSince === undefined) {
    return false;
  }
  const now = performance.now();
  const sound = [...startedSounds].find(
    ([player, startedAt]) => now - Math.max(startedAt, shownSince) >= STEADY_MS && isAudioOf(fix, player) && canJumpToEnd(player),
  )?.[0];
  if (sound === undefined) {
    return false;
  }
  startedSounds.delete(sound);
  sound.currentTime = sound.duration - AUDIO_REST_SECONDS;
  screen.audioEndedAt = now;
  setTimeout(checkAudioScreens, NEXT_SCREEN_LIMIT_MS);
  return true;
}

/**
 * Whether the player plays a sound from the address the fix names.
 * @param {NamedFix} fix
 * @param {HTMLMediaElement} player
 * @returns {boolean}
 */
function isAudioOf(fix, player) {
  return !player.paused && fix.audio !== undefined && player.currentSrc.includes(fix.audio);
}

/**
 * Whether the sound has loaded far enough to be moved to its end.
 * @param {HTMLMediaElement} player
 * @returns {boolean}
 */
function canJumpToEnd(player) {
  const { duration, seekable } = player;
  return Number.isFinite(duration) && seekable.length > 0 && seekable.end(seekable.length - 1) >= duration - SEEKABLE_TOLERANCE_SECONDS;
}

/**
 * Covers the screen or shows it, and adds or removes the waiting indicator
 * ([ADR-0008](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0008-ending-audio.md), points 4 and 5).
 * @param {NamedFix} fix
 * @param {AudioScreen} screen changed: the cover and the indicator
 */
function drawAudioScreen(fix, screen) {
  if (!isToBeCovered(screen)) {
    uncover(screen);
    return;
  }
  const isWaiting = fix.waitingIndicator === true && screen.shownSince !== undefined && screen.audioEndedAt !== undefined;
  cover(fix, screen);
  if (!isWaiting) {
    removeWaitingIndicator(screen);
  } else if (screen.waitingIndicator === undefined) {
    screen.waitingIndicator = newWaitingIndicator();
    document.body.append(screen.waitingIndicator);
  }
}

/**
 * Before its sound is ended, a screen is covered for a moment only. Afterwards, it is covered until the next screen has
 * come, and longer while that is an exercise.
 * @param {AudioScreen} screen
 * @returns {boolean}
 */
function isToBeCovered({ shownSince, audioEndedAt }) {
  const now = performance.now();
  if (audioEndedAt === undefined) {
    return shownSince !== undefined && now - shownSince < DECISION_LIMIT_MS;
  }
  return shownSince === undefined || now - audioEndedAt < NEXT_SCREEN_LIMIT_MS;
}

/**
 * Makes the fix's elements transparent. Unlike hiding, this keeps their place and size, so the website's drawing
 * carries on, and the engine still counts them as visible. Throws on an invalid selector.
 * @param {NamedFix} fix
 * @param {AudioScreen} screen changed: its cover
 */
function cover(fix, screen) {
  if (screen.coverSheet.cssRules.length > 0) {
    return;
  }
  const selector = (fix.cover ?? []).join(", ");
  document.querySelector(selector);
  screen.coverSheet.replaceSync(`${selector} { opacity: 0 !important; transition: none !important; }`);
}

/**
 * Shows the screen as the website draws it.
 * @param {AudioScreen} screen changed: its cover and its indicator
 */
function uncover(screen) {
  if (screen.coverSheet.cssRules.length > 0) {
    screen.coverSheet.replaceSync("");
  }
  removeWaitingIndicator(screen);
}

/**
 * @param {AudioScreen} screen changed
 */
function removeWaitingIndicator(screen) {
  screen.waitingIndicator?.remove();
  screen.waitingIndicator = undefined;
}

/**
 * A turning ring in the middle of the screen that lets every tap through.
 * @returns {HTMLElement}
 */
function newWaitingIndicator() {
  const indicator = document.createElement("div");
  indicator.setAttribute(WAITING_INDICATOR_ATTRIBUTE, "");
  indicator.setAttribute("role", "status");
  indicator.setAttribute("aria-label", "Saving the lesson");
  const shadow = indicator.attachShadow({ mode: "open" });
  const styleSheet = new CSSStyleSheet();
  styleSheet.replaceSync(WAITING_INDICATOR_STYLE);
  shadow.adoptedStyleSheets = [styleSheet];
  shadow.append(document.createElement("div"));
  return indicator;
}

/**
 * Hides the elements of the fix's first marker when all its markers match.
 * @param {NamedFix} fix
 * @returns {number} how many elements were hidden that were not hidden before
 */
function applyHideFix(fix) {
  const matchesPerMarker = fix.markers.map(matchingElements);
  if (!fix.markers.every(isMatched)) {
    return 0;
  }
  const elementsToHide = matchesPerMarker[0].filter((element) => !element.hasAttribute(HIDDEN_ATTRIBUTE));
  for (const element of elementsToHide) {
    element.setAttribute(HIDDEN_ATTRIBUTE, fix.name);
  }
  return elementsToHide.length;
}

/**
 * Clicks the one control the fix's first marker matches when all its markers match, once for each control element
 * and fix, and once for each screen the other markers match. Another fix may still click the same control once.
 * A new control below a screen already clicked for belongs to a later screen, which this fix may not know.
 * IF the first marker matches more than one element, THEN nothing is clicked: the control is not identified with
 * confidence ([REQ-012](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-012)).
 * The control may be hidden by another fix: a click still reaches the website's own handler.
 * @param {NamedFix} fix
 * @param {PressRecord} pressRecord changed: the fix is recorded for the clicked control and its screen
 * @returns {number} 1 when a control was clicked, otherwise 0
 */
function applyPressFix(fix, pressRecord) {
  const matchesPerMarker = fix.markers.map(matchingElements);
  if (!fix.markers.every(isMatched)) {
    return 0;
  }
  const controls = matchesPerMarker[0];
  if (controls.length !== 1) {
    return 0;
  }
  const isPressedFor = (/** @type {Element} */ element) => pressRecord.get(element)?.has(fix.name) ?? false;
  if (matchesPerMarker.some((matches) => matches.every(isPressedFor))) {
    return 0;
  }
  for (const element of matchesPerMarker.flat()) {
    pressRecord.set(element, (pressRecord.get(element) ?? new Set()).add(fix.name));
  }
  const control = controls[0];
  if (control instanceof HTMLElement) {
    control.click();
  } else {
    control.dispatchEvent(new MouseEvent("click", { bubbles: true, cancelable: true }));
  }
  return 1;
}

/**
 * Whether the page shows what the marker asks for, its visibility included.
 * @param {Marker} marker
 * @returns {boolean}
 */
function isMatched(marker) {
  const matches = matchingElements(marker);
  if (matches.length === 0 || marker.visible === undefined) {
    return matches.length > 0;
  }
  return matches.some(isVisible) === marker.visible;
}

/**
 * The elements a marker matches: its selector, and its text if it has one. Throws on an invalid selector.
 * @param {Marker} marker
 * @returns {Element[]}
 */
function matchingElements(marker) {
  const bySelector = [...document.querySelectorAll(marker.selector)];
  const text = marker.text;
  if (text === undefined) {
    return bySelector;
  }
  return bySelector.filter((element) => normalisedText(element).includes(text));
}

/**
 * The element's text with runs of white space collapsed, so a marker text need not repeat the page's line breaks.
 * @param {Element} element
 * @returns {string}
 */
function normalisedText(element) {
  return (element.textContent ?? "").replace(/\s+/g, " ").trim();
}

/**
 * Whether the element takes up space on screen and is not made invisible by CSS.
 * An ancestor with `display: none` leaves the element without a layout box, so its size is zero. `visibility` is
 * inherited, so the element's own computed value covers its ancestors. Opacity is ignored on purpose: an exercise faded out still
 * counts as visible, which errs on the side of [REQ-012](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-012).
 * @param {Element} element
 * @returns {boolean}
 */
function isVisible(element) {
  if (getComputedStyle(element).visibility !== "visible") {
    return false;
  }
  const box = element.getBoundingClientRect();
  return box.width > 0 && box.height > 0;
}

/**
 * Hides every tagged element. A constructed style sheet is not part of the page's elements, so the website's
 * own scripts cannot remove it by rewriting the page.
 */
function addHidingStyleSheet() {
  const styleSheet = new CSSStyleSheet();
  styleSheet.replaceSync(`[${HIDDEN_ATTRIBUTE}] { display: none !important; }`);
  document.adoptedStyleSheets = [...document.adoptedStyleSheets, styleSheet];
}

/**
 * The app's channel, read once at start before the website's own scripts run. Undefined without it.
 * @returns {AppChannel | undefined}
 */
function findAppChannel() {
  const channel = Reflect.get(globalThis, APP_CHANNEL_NAME);
  return typeof channel?.postMessage === "function" ? channel : undefined;
}

/**
 * Sends one message to the app, if there is a channel. Never throws.
 * @param {AppChannel | undefined} appChannel
 * @param {Record<string, string>} message
 */
function sendToApp(appChannel, message) {
  try {
    appChannel?.postMessage(JSON.stringify(message));
  } catch {
    // A message that cannot be sent must not stop the fixes.
  }
}

/**
 * The kind of a thrown value, e.g. `TypeError`. Never its message, which may quote page content.
 * @param {unknown} error
 * @returns {string}
 */
function errorKindOf(error) {
  return error instanceof Error ? error.name : UNKNOWN_ERROR_KIND;
}

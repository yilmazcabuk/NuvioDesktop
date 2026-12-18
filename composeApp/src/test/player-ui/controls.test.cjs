const { after, before, test } = require("node:test");
const assert = require("node:assert/strict");
const { pathToFileURL } = require("node:url");
const { resolve } = require("node:path");
const playwright = require("playwright-core");

const controls = pathToFileURL(resolve(__dirname, "../../main/resources/player-ui/controls.html")).href;
let browser;

before(async () => {
  browser = await playwright[process.env.PLAYER_BROWSER || "chromium"].launch({
    executablePath: process.env.PLAYER_EXECUTABLE,
  });
});

after(() => browser?.close());

async function player(t, options) {
  const page = await browser.newPage(options);
  t.after(() => page.close());
  page.setDefaultTimeout(3000);
  await page.clock.install();
  await page.addInitScript(() => {
    window.events = [];
    window.chrome ??= {};
    window.chrome.webview = { postMessage: message => window.events.push(message) };
  });
  await page.goto(controls);
  await page.evaluate(() => {
    window.playerControls({ controlsVisible: true, holdToSpeedEnabled: true });
    window.playerUpdate({ duration: 100, position: 30, paused: false, volumeLevel: 0.5 });
    window.events.length = 0;
  });
  return page;
}

const hidden = page => page.locator("#playerRoot").evaluate(el => el.classList.contains("chrome-hidden"));
const commands = page => page.evaluate(() => window.events.splice(0).map(e => e.type)
  .filter(type => type !== "keepChromeVisible" && type !== "cursorActivity"));

test("timeline advances between native samples and stops when paused or buffering", async t => {
  const page = await player(t);
  const percent = () => page.locator("#timeline").evaluate(el =>
    parseFloat(el.style.getPropertyValue("--progress")));
  const update = (position, paused = false, loading = false) =>
    page.evaluate(({ position, paused, loading }) =>
      window.playerUpdate({ duration: 100, position, paused, loading, speed: 2 }),
    { position, paused, loading });

  await update(30.25);
  await page.clock.runFor(160);
  assert.ok(await percent() > 30.45);
  await page.clock.runFor(650);
  assert.equal(await percent(), 30.75);

  await update(30.8, true);
  await page.clock.runFor(200);
  assert.equal(await percent(), 30.8);
  await update(30.85, false, true);
  await page.clock.runFor(200);
  assert.equal(await percent(), 30.85);
});

test("position samples smooth out small timing differences and show seeks immediately", async t => {
  const page = await player(t);
  const percent = () => page.locator("#timeline").evaluate(el =>
    parseFloat(el.style.getPropertyValue("--progress")));
  const update = position => page.evaluate(position => window.playerUpdate({
    duration: 100, position, paused: false, speed: 1,
  }), position);

  await update(40);
  await page.clock.runFor(120);
  const beforeSample = await percent();
  await update(40.08);
  assert.ok(await percent() >= beforeSample);
  await page.clock.runFor(60);
  assert.ok(await percent() > beforeSample);
  await update(12);
  assert.ok((await percent()) < 12.05);
});

test("timeline preserves the theme and uses only available sections", async t => {
  const page = await player(t);
  const track = page.locator("#chapterMarks");
  assert.equal(await track.evaluate(el => getComputedStyle(el).maskImage), "none");
  await page.evaluate(() => window.playerControls({
    chapters: [{ startMs: 0, title: "Opening" }, { startMs: 20000, title: "Harbor" }],
    timelineSegments: [{ startMs: 70000, endMs: 80000, label: "Skip outro" }],
    themeAccentColor: "#237654",
  }));
  assert.equal(await page.textContent("#chapterTitle"), "Harbor");
  assert.match(await track.evaluate(el => getComputedStyle(el).maskImage), /20%/);
  assert.equal(await page.locator(".timeline-segment").evaluate(el => getComputedStyle(el).backgroundColor),
    "rgb(35, 118, 84)");
  const box = await page.locator("#seek").boundingBox();
  await page.mouse.move(box.x + box.width * .75, box.y + 16);
  await page.clock.runFor(250);
  assert.equal(await page.textContent("#previewName"), "Skip outro");
  assert.equal(await page.textContent("#previewTime"), "01:15");
  assert.equal(await page.textContent("#previewDelta"), "+00:45");
  assert.deepEqual(await commands(page), ["seekPreview"]);
  await page.evaluate(() => window.seekPreviewFrame(75000, btoa("a".repeat(224 * 126 * 4))));
  assert.equal(await page.isVisible("#previewFrame"), true);
  await page.mouse.move(box.x + 2, box.y + 16);
  await page.evaluate(() => window.seekPreviewFrame(75000, btoa("a".repeat(224 * 126 * 4))));
  assert.equal(await page.isVisible("#previewFrame"), false);
  assert.ok((await page.locator("#seekPreview").boundingBox()).x >= 0);
  await page.mouse.move(200, 100);
  assert.equal(await page.isVisible("#seekPreview"), false);
});

test("moving in a small window requests thumbnails and reuses recent frames", async t => {
  const page = await player(t, { viewport: { width: 520, height: 320 } });
  const box = await page.locator("#seek").boundingBox();
  for (const fraction of [.2, .3, .5]) {
    await page.mouse.move(box.x + box.width * fraction, box.y + 16);
    await page.clock.runFor(50);
  }
  assert.ok((await commands(page)).includes("seekPreview"));
  await page.evaluate(() => window.seekPreviewFrame(50000, btoa("a".repeat(224 * 126 * 4))));
  assert.equal(await page.isVisible("#previewFrame"), true);
  await page.mouse.move(20, 10);
  await page.mouse.move(box.x + box.width / 2, box.y + 16);
  await page.clock.runFor(250);
  assert.equal(await page.isVisible("#previewFrame"), true);
  assert.deepEqual(await commands(page), []);
});

test("dragging supports fine movement and Shift snaps to chapter starts", async t => {
  const page = await player(t);
  await page.evaluate(() => window.playerControls({
    chapters: [{ startMs: 0, title: "Opening" }, { startMs: 50000, title: "Harbor" }],
  }));
  const box = await page.locator("#seek").boundingBox();
  const y = box.y + 16;
  const finishes = () => page.evaluate(() => window.events.filter(e => e.type === "scrubFinish").map(e => e.value));
  await page.keyboard.down("Shift");
  await page.mouse.click(box.x + box.width / 2 + 8, y);
  await page.keyboard.up("Shift");
  assert.deepEqual(await finishes(), [50000]);
  await page.mouse.move(box.x + box.width / 2, y);
  await page.mouse.down();
  await page.mouse.move(box.x + box.width * .8, y - 140);
  await page.mouse.up();
  assert.deepEqual(await finishes(), [50000, 53000]);
  await page.keyboard.press("ArrowRight");
  assert.ok((await finishes()).at(-1) > 53000);
});

test("right timestamp cycles through duration, speed-adjusted finish and remaining", async t => {
  const page = await player(t);
  await page.evaluate(() => {
    window.playerControls({ playbackSpeedLabel: "2x" });
    window.playerUpdate({ duration: 7200, position: 3600, paused: false });
  });
  await page.click("#timeLabel");
  assert.equal(await page.textContent("#timeLabel"), "2:00:00");
  await page.click("#timeLabel");
  const expected = await page.evaluate(() =>
    new Date(Date.now() + 1800000).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" }));
  assert.equal(await page.textContent("#timeLabel"), expected);
  await page.click("#timeLabel");
  assert.equal(await page.textContent("#timeLabel"), "−1:00:00");
});

test("the wheel adjusts volume off the timeline and seeks over it or with shift", async t => {
  const page = await player(t);
  for (const selector of ["#volumeSlider", "#volumeButton", "#playerRoot"]) {
    await page.dispatchEvent(selector, "wheel", { deltaY: 100 });
    assert.deepEqual(await commands(page), ["volumeChange"]);
  }
  await page.dispatchEvent("#seek", "wheel", { deltaY: 100 });
  await page.dispatchEvent("#playerRoot", "wheel", { deltaY: 100, shiftKey: true });
  assert.deepEqual(await commands(page), ["scrubFinish", "scrubFinish"]);
  await page.dispatchEvent("#playerRoot", "wheel", { deltaX: 4, deltaY: 0.5 });
  await page.dispatchEvent("#playerRoot", "wheel", { deltaY: 3, ctrlKey: true });
  assert.deepEqual(await commands(page), []);
});

test("motion reveals idle controls immediately and restarts the timer over video", async t => {
  const page = await player(t);
  await page.clock.runFor(3600);
  assert.equal(await hidden(page), true);
  await page.mouse.move(600, 320);
  assert.equal(await hidden(page), false);
  await page.clock.runFor(3000);
  await page.mouse.move(650, 330);
  await page.clock.runFor(900);
  assert.equal(await hidden(page), false);
  await page.clock.runFor(2800);
  assert.equal(await hidden(page), true);
});

test("pointer hover holds controls until the pointer leaves the button", async t => {
  const page = await player(t);
  await page.click("#volumeButton");
  await page.clock.runFor(3600);
  assert.equal(await hidden(page), false);
  await page.mouse.move(500, 300);
  await page.clock.runFor(3600);
  assert.equal(await hidden(page), true);
});

test("arrow keys adjust a focused volume slider without seeking", async t => {
  const page = await player(t);
  await page.focus("#volumeSlider");
  await page.keyboard.press("ArrowRight");
  assert.deepEqual(await commands(page), ["volumeChange"]);
  await page.focus("#playerRoot");
  await page.keyboard.press("ArrowRight");
  assert.deepEqual(await commands(page), ["keyboardSeekForward"]);
});

test("Skip outro stays above Next episode during resize and auto-hide", async t => {
  const page = await player(t);
  await page.evaluate(() => window.playerControls({
    skipPromptVisible: true, skipPromptLabel: "Skip outro",
    nextEpisodeVisible: true, nextEpisodePlayable: true,
    nextEpisodeTitle: "Signal Point", nextEpisodeStatus: "Playing in 10 seconds",
  }));
  for (const [width, height] of [[1440, 900], [480, 320], [960, 540]]) {
    await page.setViewportSize({ width, height });
    for (const visible of [true, false]) {
      await page.evaluate(controlsVisible => window.playerControls({ controlsVisible }), visible);
      await page.clock.runFor(400);
      const skip = await page.locator("#skipPrompt").boundingBox();
      const next = await page.locator("#nextEpisodeCard").boundingBox();
      assert.ok(skip.y >= 0 && skip.y + skip.height + 10 <= next.y, "prompts need separate hit areas");
    }
  }
  await page.evaluate(() => window.playerControls({ controlsVisible: true, nextEpisodeVisible: false }));
  await page.clock.runFor(500);
  const skip = await page.locator("#skipPrompt").boundingBox();
  const time = await page.locator("#timeLabel").boundingBox();
  assert.ok(time.y - skip.y - skip.height < 48, "skip returns to the original row");
});

test("loading shows only the top-left Back button", async t => {
  const page = await player(t);
  await page.evaluate(() => {
    window.playerControls({ showOpeningOverlay: true });
    window.playerUpdate({ loading: true });
  });
  await page.clock.runFor(400);
  assert.equal(await page.locator("#openingOverlay button").count(), 1);
  const back = await page.locator("#openingBackButton").boundingBox();
  assert.ok(back.x < 80 && back.y < 80);
  await page.click("#openingBackButton");
  assert.deepEqual(await commands(page), ["back"]);
});

test("More groups available actions and keeps an exit control in PiP", async t => {
  const page = await player(t);
  await page.evaluate(() => window.playerControls({
    pipLabel: "Picture in picture", showSources: false, showEpisodes: false,
    showSubmitIntro: false, showExternalPlayer: false,
  }));
  assert.equal(await page.isVisible("#pipButton"), false);
  assert.equal(await page.isVisible("#exitPipButton"), false);
  await page.click("#moreButton");
  const groups = page.locator(".more-group:visible");
  assert.deepEqual(await groups.evaluateAll(items => items.map(el => getComputedStyle(el).borderTopWidth)),
    ["0px", "1px", "1px"]);
  await page.click("#morePanel #pipButton");
  assert.deepEqual(await commands(page), ["pictureInPicture"]);
  await page.evaluate(() => window.playerControls({ isInPip: true, pipLabel: "Exit PiP" }));
  await page.click("#exitPipButton");
  assert.deepEqual(await commands(page), ["pictureInPicture"]);
});

test("external player handoff is available only on supported streams", async t => {
  const page = await player(t);
  await page.click("#moreButton");
  const external = page.locator("#externalPlayerButton");
  assert.equal(await external.isVisible(), false);
  await page.evaluate(() => window.playerControls({ showExternalPlayer: true, externalPlayerLabel: "Open in VLC" }));
  assert.equal(await external.getAttribute("aria-label"), "Open in VLC");
  assert.equal(await external.getAttribute("title"), "Open in VLC");
  await external.click();
  assert.deepEqual(await commands(page), ["external"]);
  assert.equal(await page.isVisible("#morePanel"), false);
  await page.click("#moreButton");
  await page.evaluate(() => window.playerControls({ showExternalPlayer: false }));
  assert.equal(await external.isVisible(), false);
});

test("elapsed and remaining times sit above the scrubber and total duration is selectable", async t => {
  const page = await player(t);
  await page.evaluate(() => window.playerUpdate({ duration: 2900, position: 102.3, paused: false }));
  assert.equal(await page.textContent("#position"), "01:42");
  assert.equal(await page.textContent("#timeLabel"), "−46:38");
  const bar = await page.locator("#seek").boundingBox();
  const left = await page.locator("#position").boundingBox();
  const right = await page.locator("#timeLabel").boundingBox();
  assert.ok(left.y + left.height < bar.y && right.y + right.height < bar.y);
  assert.equal(left.x, bar.x);
  assert.equal(right.x + right.width, bar.x + bar.width);
  await page.click("#timeLabel");
  assert.equal(await page.textContent("#timeLabel"), "48:20");
  assert.deepEqual(await commands(page), []);
});

test("More keeps playback controls visible and handles scrolling and Escape locally", async t => {
  const page = await player(t, { viewport: { width: 480, height: 320 } });
  await page.evaluate(() => window.playerControls({ showSources: true, showEpisodes: true }));
  await page.click("#moreButton");
  await page.clock.runFor(4000);
  assert.equal(await hidden(page), false);
  assert.equal(await page.isVisible("#episodesButton"), true);
  await page.dispatchEvent("#morePanel", "wheel", { deltaY: 100 });
  await page.keyboard.press("Escape");
  assert.equal(await page.isVisible("#morePanel"), false);
  assert.equal(await page.evaluate(() => document.activeElement.id), "moreButton");
  assert.deepEqual(await commands(page), []);
});

test("space activates a focused button and only toggles playback on the video", async t => {
  const page = await player(t);
  await page.focus("#volumeButton");
  await page.keyboard.press("Space");
  assert.deepEqual(await commands(page), ["volumeChangeTemporary"]);
  await page.focus("#playerRoot");
  await page.keyboard.press("Space");
  assert.deepEqual(await commands(page), ["setPlaybackStateQuiet"]);
});

test("the first touch reveals hidden controls without pausing playback", async t => {
  const page = await player(t, { hasTouch: true });
  await page.clock.runFor(3600);
  assert.equal(await hidden(page), true);
  await commands(page);
  await page.touchscreen.tap(540, 300);
  await page.clock.runFor(300);
  assert.equal(await hidden(page), false);
  assert.deepEqual(await commands(page), []);
  await page.touchscreen.tap(700, 300);
  await page.clock.runFor(300);
  assert.deepEqual(await commands(page), ["setPlaybackStateQuiet"]);
});

test("Tab reveals video controls and holds them while keyboard focus is inside", async t => {
  const page = await player(t);
  await page.clock.runFor(3600);
  await page.keyboard.press("Tab");
  assert.equal(await hidden(page), false);
  await page.focus("#volumeSlider");
  await page.clock.runFor(3600);
  assert.equal(await hidden(page), false);
  await page.focus("#playerRoot");
  await page.clock.runFor(3600);
  assert.equal(await hidden(page), true);
});

test("Space restores the original speed on release or focus loss", async t => {
  const page = await player(t);
  for (const blur of [false, true]) {
    await page.keyboard.down("Space");
    await page.clock.runFor(300);
    if (blur) await page.evaluate(() => window.dispatchEvent(new Event("blur")));
    await page.keyboard.up("Space");
    assert.deepEqual(await page.evaluate(() => window.events.splice(0)
      .filter(event => event.type === "setPlaybackSpeed" || event.type === "setPlaybackStateQuiet")
      .map(event => [event.type, event.value])), [["setPlaybackSpeed", 2], ["setPlaybackSpeed", 1]]);
  }
});

test("the wheel leaves scrolling inside player menus alone", async t => {
  const page = await player(t);
  await page.keyboard.press("a");
  await commands(page);
  await page.dispatchEvent("#audioTrackList", "wheel", { deltaY: 100 });
  assert.deepEqual(await commands(page), []);
});

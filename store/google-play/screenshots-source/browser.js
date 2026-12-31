// Drives the headless Chromium that Playwright keeps in its cache, without needing Playwright itself.
// Only what render.js and find-crop.js use. Set CHROME_BIN to use another Chromium browser.
const fs = require('fs'), os = require('os'), path = require('path'), { spawn } = require('child_process');

function findBrowser() {
  if (process.env.CHROME_BIN) return process.env.CHROME_BIN;
  const cache = path.join(os.homedir(), process.platform === 'darwin' ? 'Library/Caches/ms-playwright' : '.cache/ms-playwright');
  const versions = fs.existsSync(cache) ? fs.readdirSync(cache).filter((d) => d.startsWith('chromium_headless_shell-')).sort().reverse() : [];
  for (const v of versions) for (const s of fs.readdirSync(path.join(cache, v))) for (const f of ['chrome-headless-shell', 'headless_shell']) {
    const p = path.join(cache, v, s, f); if (fs.existsSync(p)) return p;
  }
  throw new Error('No browser found. Set CHROME_BIN to a Chromium browser.');
}

module.exports = async function launch() {
  const profile = fs.mkdtempSync(path.join(os.tmpdir(), 'store-pictures-'));
  const child = spawn(findBrowser(), ['--headless', '--remote-debugging-port=0', `--user-data-dir=${profile}`, '--allow-file-access-from-files', '--hide-scrollbars'], { stdio: ['ignore', 'ignore', 'pipe'] });
  const address = await new Promise((ok, no) => {
    let out = ''; child.on('error', no); child.on('exit', () => no(new Error('The browser stopped: ' + out)));
    child.stderr.on('data', (d) => { out += d; const m = out.match(/ws:\/\/\S+/); if (m) ok(m[0]); });
  });
  const socket = new WebSocket(address); await new Promise((ok, no) => { socket.onopen = ok; socket.onerror = no; });
  let last = 0; const waiting = new Map(), listeners = new Set();
  socket.onmessage = ({ data }) => { const m = JSON.parse(data); if (m.id) { const w = waiting.get(m.id); waiting.delete(m.id); if (m.error) w.no(new Error(m.error.message)); else w.ok(m.result); } else listeners.forEach((l) => l(m)); };
  const send = (method, params = {}, sessionId) => new Promise((ok, no) => { const id = ++last; waiting.set(id, { ok, no }); socket.send(JSON.stringify({ id, method, params, sessionId })); });
  return {
    async newPage({ viewport = { width: 1080, height: 1920 } } = {}) {
      const { targetId } = await send('Target.createTarget', { url: 'about:blank' });
      const { sessionId } = await send('Target.attachToTarget', { targetId, flatten: true });
      const call = (method, params) => send(method, params, sessionId);
      await call('Page.enable');
      const page = {
        setViewportSize: ({ width, height }) => call('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: false }),
        async goto(url) {
          const loaded = new Promise((ok) => { const l = (m) => { if (m.sessionId === sessionId && m.method === 'Page.loadEventFired') { listeners.delete(l); ok(); } }; listeners.add(l); });
          await call('Page.navigate', { url }); await loaded;
        },
        async evaluate(f, arg) {
          const r = await call('Runtime.evaluate', { expression: `(${f})(${JSON.stringify(arg) ?? ''})`, awaitPromise: true, returnByValue: true });
          if (r.exceptionDetails) throw new Error(r.exceptionDetails.exception?.description || r.exceptionDetails.text);
          return r.result.value;
        },
        async screenshot({ path: file, clip }) {
          const { data } = await call('Page.captureScreenshot', { format: 'png', captureBeyondViewport: true, ...(clip && { clip: { ...clip, scale: 1 } }) });
          fs.writeFileSync(file, Buffer.from(data, 'base64'));
        },
        async $$(selector) {
          const boxes = await page.evaluate((s) => [...document.querySelectorAll(s)].map((e) => { const q = e.getBoundingClientRect(); return { x: q.x + scrollX, y: q.y + scrollY, width: q.width, height: q.height }; }), selector);
          return boxes.map((clip) => ({ screenshot: ({ path: file }) => page.screenshot({ path: file, clip }) }));
        },
        $: async (selector) => (await page.$$(selector))[0],
        close: () => send('Target.closeTarget', { targetId }),
      };
      await page.setViewportSize(viewport);
      return page;
    },
    async close() { await send('Browser.close').catch(() => {}); socket.close(); child.removeAllListeners('exit'); fs.rmSync(profile, { recursive: true, force: true, maxRetries: 5 }); },
  };
};

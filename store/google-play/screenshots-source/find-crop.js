// Finds the box of a solid-coloured card in a capture, for config.crops.
// node find-crop.js <capture.png> <#hex> [minimum share of a row, default 0.2]
const fs = require('fs'), launch = require('./browser.js');
const [file, hex, min = '0.2'] = process.argv.slice(2);
(async () => {
  const b = await launch();
  const p = await b.newPage();
  console.log(await p.evaluate(async ([d, hex, min]) => {
    const i = new Image(); i.src = d; await i.decode(); const x = new OffscreenCanvas(i.width, i.height).getContext('2d'); x.drawImage(i, 0, 0);
    const D = x.getImageData(0, 0, i.width, i.height).data, c = [1, 3, 5].map((n) => parseInt(hex.slice(n, n + 2), 16)); let l = 1e9, r = -1, runs = [], run = null;
    for (let Y = 0; Y < i.height; Y++) { let a = 1e9, z = -1, n = 0; for (let X = 0; X < i.width; X++) { const o = (Y * i.width + X) * 4; if (Math.abs(D[o] - c[0]) + Math.abs(D[o + 1] - c[1]) + Math.abs(D[o + 2] - c[2]) < 8) { n++; a = Math.min(a, X); z = X; } }
      if (n > i.width * min) { if (!run || Y - run.y1 > 40) runs.push(run = { x0: a, x1: z, y0: Y, y1: Y }); run.x0 = Math.min(run.x0, a); run.x1 = Math.max(run.x1, z); run.y1 = Y; } }
    return `image ${i.width}x${i.height}\n` + (runs.map((q) => `[x ${q.x0}, y ${q.y0}, width ${q.x1 - q.x0 + 1}, height ${q.y1 - q.y0 + 1}]`).join('\n') || 'colour not found');
  }, ['data:image/png;base64,' + fs.readFileSync(file).toString('base64'), hex, +min]));
  await b.close();
})().catch((e) => { console.error(e.message); process.exit(1); });

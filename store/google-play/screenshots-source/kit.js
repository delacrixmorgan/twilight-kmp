// Building blocks for the layouts. Positions are px on the final image, `r` is rotation in degrees.
const cfg = require('./config.js');
const C = cfg.colors, W = cfg.width, H = cfg.height, CW = cfg.captureWidth;
let captures = 'captures/';
const setCaptures = (dir) => { captures = dir; };
const px = (o) => Object.entries(o).filter(([, v]) => v !== undefined).map(([k, v]) => `${k}:${typeof v === 'number' && k !== 'z-index' ? v + 'px' : v}`).join(';');
const rot = (r) => (r ? `rotate(${r}deg)` : undefined);

const css = `${Object.entries(cfg.font.files).map(([w, f]) => `@font-face{font-family:${cfg.font.family};font-weight:${w};src:url(${f})}`).join('')}
*{box-sizing:border-box;margin:0;padding:0}body{font-family:${cfg.font.family};font-weight:500;color:${C.ink}}
.shot,.feature{position:relative;overflow:hidden}.shot{width:${W}px;height:${H}px}.feature{width:1024px;height:500px}
.shot>*,.feature>*{position:absolute}.text{white-space:nowrap}
.headline{letter-spacing:-.025em;line-height:1}
.ui{overflow:hidden}.ui img,.screen img{position:absolute;max-width:none}
.phone{background:#0B0C10}.screen{position:absolute;overflow:hidden}
.status{position:absolute;inset:0 0 auto;display:flex;align-items:center;justify-content:space-between;font-weight:500;z-index:2}
`;

// Headline. Centred unless `x` is given. `max` is the widest it may get: render.js shrinks it to fit.
const headline = (t, { x, y = 90, size = 160, color = C.ink, max = (x === undefined ? W - 120 : W - x - 60) } = {}) =>
  `<div class="headline text" data-max="${max}" style="${px({ left: x ?? 0, top: y, width: x === undefined ? W : undefined, 'text-align': x === undefined ? 'center' : undefined, 'font-size': size, color })}">${t}</div>`;

// A real piece of UI, by its name in config.crops. `h` shows only the top part (in capture px).
const ui = (name, { x, y, w, r, z, h, shadow = 'none' }) => {
  const crop = cfg.crops[name];
  if (!crop) throw new Error(`No crop called "${name}" in config.js`);
  const [file, cx, cy, cw, ch, rad, full = CW] = crop, s = w / cw;
  return `<div class="ui" data-name="${name}" style="${px({ left: x, top: y, width: w, height: (h || ch) * s, 'border-radius': rad * s, transform: rot(r), 'z-index': z, 'box-shadow': shadow })}"><img src="${captures}${file}.png" style="${px({ width: full * s, left: -cx * s, top: -cy * s })}"></div>`;
};

const statusIcons = (c, h) => `<svg height="${h}" viewBox="0 0 64 24" fill="${c}"><path d="M14 21 1 7a20 20 0 0 1 26 0z"/><rect x="40" y="3" width="13" height="19" rx="3"/><rect x="43.5" y="0" width="6" height="5" rx="1.5"/></svg>`;
// A phone showing a whole capture under a clean status bar. Pass file = null and `inner` for a home screen.
// `bg` is the colour behind the status bar: match it to the top of the capture. `light` = white status text.
const phone = (file, { x, y, w, r, z, h, bg = C.midday, light, time = (cfg.times || {})[file] || '09:41', inner = '' }) => {
  const b = w * .026, sw = w - 2 * b, sh = h || sw * 2.17, bar = sw * .09, fg = light ? '#fff' : C.ink;
  return `<div class="phone" style="${px({ left: x, top: y, width: w, height: sh + 2 * b, 'border-radius': w * .125, transform: rot(r), 'z-index': z })}"><div class="screen" style="${px({ left: b, top: b, width: sw, height: sh, 'border-radius': w * .1, background: bg })}">
${inner}<div class="status" style="${px({ height: bar, padding: `0 ${sw * .075}px`, 'font-size': sw * .038, color: fg, background: file ? bg : 'transparent' })}"><span>${time}</span>${statusIcons(fg, sw * .032)}</div>
<div style="position:absolute;z-index:3;left:50%;top:${bar * .25}px;width:${sw * .046}px;height:${sw * .046}px;margin-left:${-sw * .023}px;border-radius:50%;background:#000"></div>
${file ? `<div style="position:absolute;overflow:hidden;inset:${bar}px 0 0"><img src="${captures}${file}.png" style="width:${sw}px;left:0;top:${-cfg.statusBar * sw / CW}px"></div>` : ''}</div></div>`;
};
const shot = (bg, ...parts) => `<div class="shot" style="background:${bg}">${parts.join('')}</div>`;
const feature = (bg, ...parts) => `<div class="feature" style="background:${bg}">${parts.join('')}</div>`;
const page = (body) => `<!doctype html><meta charset="utf-8"><style>${css}</style>${body.join('')}`;

module.exports = { C, W, H, headline, ui, phone, shot, feature, page, setCaptures };

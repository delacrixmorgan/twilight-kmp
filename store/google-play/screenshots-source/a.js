// A: Big numerals. One flat colour, a short line, and the times themselves as large as they'll go.
const { C, headline, ui, shot, feature } = require('./kit.js');
const top = { x: 72, y: 100, size: 148 };
module.exports = (t) => ({
  shots: [
    shot(C.midday, headline(t.shots[0], top), ui('middayRows', { x: 64, y: 560, w: 1140 })),
    shot(C.evening, headline(t.shots[1], top), ui('eveningTime', { x: 64, y: 480, w: 820 }), ui('eveningRuler', { x: 560, y: 960, w: 520 }), ui('eveningLine', { x: 64, y: 1690, w: 560 })),
    shot(C.midday, headline(t.shots[2], top), ui('sheet', { x: 0, y: 640, w: 1080 })),
    shot(C.navy, headline(t.shots[3], { ...top, color: C.paper }), ui('card', { x: 72, y: 560, w: 936 })),
    shot(C.paper, headline(t.shots[4], top), ui('large', { x: 72, y: 500, w: 936 }), ui('wide', { x: 72, y: 1062, w: 936 }), ui('small', { x: 72, y: 1344, w: 440 })),
    shot(C.night, headline(t.shots[5], { ...top, color: C.paper }), ui('nightTime', { x: 64, y: 560, w: 900 }), ui('nightRows', { x: 64, y: 1080, w: 860 })),
  ],
  feature: feature(C.midday, headline(t.feature, { x: 70, y: 150, size: 92, max: 480 }), ui('middayRows', { x: 640, y: 40, w: 460 })),
});

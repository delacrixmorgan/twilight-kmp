// B: The whole phone. Straight and flat, each on another time of day's colour.
const { C, headline, phone, ui, shot, feature } = require('./kit.js');
const top = { y: 100, size: 124 }, body = { x: 190, y: 420, w: 700 };
module.exports = (t) => ({
  shots: [
    shot(C.navy, headline(t.shots[0], { ...top, color: C.paper }), phone('today', body)),
    shot(C.paper, headline(t.shots[1], top), phone('everyone', { ...body, bg: C.evening })),
    shot(C.evening, headline(t.shots[2], top), phone('who', body)),
    shot(C.midday, headline(t.shots[3], top), phone('share', { ...body, bg: C.navy, light: true })),
    shot(C.afternoon, headline(t.shots[4], top), ui('large', { x: 72, y: 480, w: 936 }), ui('wide', { x: 72, y: 1052, w: 936 }), ui('small', { x: 72, y: 1344, w: 440 })),
    shot(C.morning, headline(t.shots[5], top), phone('night', { ...body, bg: C.night, light: true })),
  ],
  feature: feature(C.navy, headline(t.feature, { x: 70, y: 150, size: 80, max: 430, color: C.paper }), ui('large', { x: 540, y: 131, w: 418 })),
});

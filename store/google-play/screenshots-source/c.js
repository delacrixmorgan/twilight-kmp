// C: One day. The set is a story from breakfast to bedtime, and the colour is the sky's.
const { C, headline, ui, shot, feature } = require('./kit.js');
const line = { x: 72, y: 100, size: 148 };
const hour = (bg, words, time, rows, color = C.ink) => shot(bg, headline(words, { ...line, color }), ui(time, { x: 64, y: 520, w: 912, h: 400 }), ui(rows, { x: 64, y: 1050, w: 900 }));
module.exports = (t) => ({
  shots: [
    hour(C.morning, t.shots[0], 'morningTime', 'morningRows'),
    hour(C.midday, t.shots[1], 'middayTime', 'middayRows'),
    hour(C.afternoon, t.shots[2], 'afternoonTime', 'afternoonRows'),
    hour(C.evening, t.shots[3], 'eveningTime', 'eveningRows'),
    shot(C.navy, headline(t.shots[4], { ...line, color: C.paper }), ui('card', { x: 72, y: 560, w: 936 })),
    hour(C.night, t.shots[5], 'nightTime', 'nightRows', C.paper),
  ],
  feature: feature(C.evening, headline(t.feature, { x: 70, y: 150, size: 92, max: 480 }), ui('eveningRows', { x: 640, y: 40, w: 460 })),
});

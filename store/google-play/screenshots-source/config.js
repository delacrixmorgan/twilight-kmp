// Everything about the app lives here, so the layouts stay reusable.
const row = (file, i, n = 1) => [file, 90, 617 + 362 * i, 1120, 362 * n - 30, 0];
module.exports = {
  width: 1080, height: 1920,      // Play phone screenshot, 9:16
  captureWidth: 1620,             // width in px of the images in captures/
  statusBar: 96,                  // px to cut off the top of a capture: phone() draws a clean one
  times: { today: '13:05', everyone: '13:05', two: '13:05', who: '13:05', share: '13:05', morning: '8:30', afternoon: '17:30', night: '22:40' },
  // Marigold at the moment of each capture, so a piece of UI has no edge on the same background.
  colors: { ink: '#1C1C22', paper: '#F3EFE9', white: '#FFFFFF', navy: '#1D2340', morning: '#F7CC90', midday: '#F5CD5D', afternoon: '#F3A850', evening: '#DB7559', night: '#1F2542', accent: '#F5CD5D' },
  font: { family: 'RedHatDisplay', files: { 400: 'fonts/red_hat_display_regular.ttf', 500: 'fonts/red_hat_display_medium.ttf', 600: 'fonts/red_hat_display_semibold.ttf' } },
  // Real pieces of UI, cut from the captures: [file, x, y, width, height, corner radius] in capture px.
  crops: {
    middayRows: row('today', 1, 3), middayAll: row('today', 0, 5), midday2: row('today', 3, 2),
    morningRows: row('morning', 2, 3), afternoonRows: row('afternoon', 2, 3), eveningAll: row('everyone', 0, 5), eveningRows: row('everyone', 2, 3), nightRows: row('night', 2, 3),
    morningTime: ['morning', 90, 100, 760, 400, 0], middayTime: ['today', 90, 100, 760, 400, 0], afternoonTime: ['afternoon', 90, 100, 760, 400, 0], eveningTime: ['everyone', 90, 100, 760, 400, 0], nightTime: ['night', 90, 100, 760, 400, 0],
    eveningRuler: ['everyone', 1190, 1130, 430, 1300, 0],
    eveningLine: ['everyone', 90, 3240, 660, 150, 0],
    sheet: ['who', 0, 1655, 1620, 1570, 0],
    card: ['share', 109, 672, 1402, 1716, 0],
    large: ['widget_large_preview', 0, 0, 981, 558, 78, 981], wide: ['widget_wide_preview', 0, 0, 981, 264, 78, 981], small: ['widget_small_preview', 0, 0, 471, 558, 78, 471],
  },
};

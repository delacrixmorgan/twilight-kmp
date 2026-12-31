// One file per language. Keep the keys the same. <br> sets the line breaks.
const shared = ['Who’s awake<br>right now?', 'When are you<br>all awake?', 'Just these<br>two?', 'Send a time<br>that works', 'On your<br>home screen', 'Late for you?<br>Not for Theo'];
module.exports = {
  a: { shots: shared, feature: 'Who’s awake<br>right now?' },
  b: { shots: shared, feature: 'Who’s awake<br>right now?' },
  c: { shots: ['Theo’s up.<br>Lars isn’t.', 'Lunchtime.<br>Lars is asleep.', 'Give it a<br>few hours.', 'Now.<br>Everyone’s up.', 'Send it<br>to them all.', 'Goodnight,<br>Mum.'], feature: 'Everyone’s<br>awake.' },
};

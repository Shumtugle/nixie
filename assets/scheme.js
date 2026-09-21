/*
 * The side of a page the reader asked for.
 *
 * Saying "day" to the engine settles what the page's own styles do, but not
 * what the engine draws for a page that never said anything: fields, drop
 * downs and buttons keep the scheme of the phone, so a light page can end up
 * with black boxes and dark letters inside them.
 *
 * A page that offers both sides is told which one is wanted. A page that has
 * only one — a site made dark on purpose — is left alone: turning its
 * controls light would look worse than its author's choice.
 */
(function (want) {
  try {
    var root = document.documentElement;
    if (!root) {
      return 'none';
    }
    var had = (getComputedStyle(root).colorScheme || 'normal').toLowerCase();
    var both = had === 'normal' || (had.indexOf('light') >= 0 && had.indexOf('dark') >= 0);
    if (!both) {
      return had;
    }
    var mark = document.getElementById('nx-side');
    if (!mark) {
      mark = document.createElement('style');
      mark.id = 'nx-side';
      root.appendChild(mark);
    }
    mark.textContent = ':root{color-scheme:' + want + '}';
    return want;
  } catch (e) {
    return 'none';
  }
})

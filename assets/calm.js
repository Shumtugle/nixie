(function () {
  /* Calm pages: bars that follow the eye are pinned back into the page,
     motion that loops forever plays once, and sound or picture that started
     by itself is stopped.

     It runs once for each document, when the document has loaded. What the
     page does after that — a search box that opens over the whole screen,
     a menu, a dialog — is the reader's own doing and is left alone: the
     engine reports every change of the address fragment as a finished
     page, and acting on each of those took apart the very things the
     reader had just opened. */
  if (window.__calmDone) {
    return -1;
  }
  window.__calmDone = true;

  if (!document.getElementById('calm-rules')) {
    var rules = document.createElement('style');
    rules.id = 'calm-rules';
    /* Loops end after one pass. Transitions are left as they are: a page
       often waits for one to end before it goes on, and without the end it
       never does. */
    rules.textContent = '*{animation-iteration-count:1!important;'
      + 'scroll-behavior:auto!important}';
    document.documentElement.appendChild(rules);
  }

  var players = document.querySelectorAll('video, audio');
  for (var i = 0; i < players.length; i++) {
    try {
      players[i].autoplay = false;
      players[i].pause();
    } catch (e) {
      /* a player that will not stop is left to play */
    }
  }

  var high = window.innerHeight;
  var focused = document.activeElement;
  var all = document.body ? document.body.getElementsByTagName('*') : [];
  var pinned = 0;
  for (var j = 0; j < all.length; j++) {
    var el = all[j];
    var place = getComputedStyle(el).position;
    if (place !== 'fixed' && place !== 'sticky') {
      continue;
    }
    /* Only bars. A layer taller than a quarter of the screen is a dialog,
       a menu or a panel; a bar that holds a field or the focus is a tool
       in use. Neither is a hook. */
    if (el.getBoundingClientRect().height > high * 0.25) {
      continue;
    }
    if (focused && focused !== document.body && el.contains(focused)) {
      continue;
    }
    if (el.querySelector('input, textarea, select, [contenteditable]')) {
      continue;
    }
    el.style.position = 'static';
    pinned++;
  }
  return pinned;
})()

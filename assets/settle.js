/*
 * The answers back into the page: each line returns to the node it came
 * from, keeping the spaces that stood around it, so nothing shifts.
 */
(function (lines) {
  var box = window.__nixieTurn;
  if (!box) {
    return 0;
  }
  var done = 0;
  for (var i = 0; i < lines.length && i < box.nodes.length; i++) {
    if (!lines[i]) {
      continue;
    }
    var was = box.was[i];
    var head = was.match(/^\s*/)[0];
    var tail = was.match(/\s*$/)[0];
    box.nodes[i].nodeValue = head + lines[i] + tail;
    done++;
  }
  box.now = true;
  return done;
})

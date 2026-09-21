/* The page as it came: every node given its own words back. */
(function () {
  var box = window.__nixieTurn;
  if (!box || !box.now) {
    return 0;
  }
  for (var i = 0; i < box.nodes.length; i++) {
    box.nodes[i].nodeValue = box.was[i];
  }
  box.now = false;
  return box.nodes.length;
})()

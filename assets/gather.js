/*
 * Taking a page apart for translation and putting it back together.
 *
 * Only text nodes travel: the markup, the links and the buttons stay where
 * they are, and a translation that comes back long or short does not break
 * the page. Scripts, styles, fields the reader types into and anything the
 * page itself marks as not to be translated are left alone; so is text
 * that is only figures or punctuation.
 *
 * The originals are kept beside the nodes, so the page can be put back the
 * way it came without loading it again.
 */
(function () {
  var box = window.__nixieTurn;
  if (!box) {
    box = window.__nixieTurn = {nodes: [], was: [], now: null, data: ''};
  }
  if (box.nodes.length === 0) {
    var skip = {SCRIPT: 1, STYLE: 1, NOSCRIPT: 1, TEXTAREA: 1, CODE: 1, PRE: 1, KBD: 1};
    var walk = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, {
      acceptNode: function (node) {
        var text = node.nodeValue;
        if (!text || text.trim().length < 2) {
          return NodeFilter.FILTER_REJECT;
        }
        if (!/[\p{L}]{2}/u.test(text)) {
          return NodeFilter.FILTER_REJECT;
        }
        var up = node.parentNode;
        while (up && up.nodeType === 1) {
          if (skip[up.nodeName]) {
            return NodeFilter.FILTER_REJECT;
          }
          if (up.getAttribute && up.getAttribute('translate') === 'no') {
            return NodeFilter.FILTER_REJECT;
          }
          up = up.parentNode;
        }
        return NodeFilter.FILTER_ACCEPT;
      }
    });
    var node;
    while ((node = walk.nextNode()) && box.nodes.length < 4000) {
      box.nodes.push(node);
      box.was.push(node.nodeValue);
    }
  }
  var lines = [];
  for (var i = 0; i < box.nodes.length; i++) {
    lines.push(box.was[i].replace(/\s+/g, ' ').trim());
  }
  box.data = JSON.stringify(lines);
  return box.data.length;
})()

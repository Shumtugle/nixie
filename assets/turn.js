/*
 * Taking a page apart for translation and putting it back together.
 *
 * What travels is not a scrap of text but a run of words as the reader sees
 * it: a paragraph, a heading, a button. A link or a bold word inside a run
 * goes along as a numbered mark, so a sentence is translated whole and the
 * mark comes back around the right words. The elements themselves never
 * leave the page; only their order and their words change.
 *
 * Every node the page made stays in the page and under its own parent, for
 * the page goes on working with it: what it adds, replaces or rewrites later
 * is noticed and taken in turn, so an article opened without a new page
 * being loaded, or a list that grows as it is read, is translated too.
 *
 * Scripts, code, fields the reader types into and anything the page marks
 * as not to be translated are left alone; so is text that is only figures
 * or punctuation. The words the page came with are kept, so it can be put
 * back exactly as it was without loading it again.
 */
(function () {
  if (window.__nixieTurn) {
    window.__nixieTurn.undo();
  }
  var skip = {SCRIPT: 1, STYLE: 1, NOSCRIPT: 1, TEMPLATE: 1, TEXTAREA: 1, INPUT: 1, SELECT: 1,
    CODE: 1, PRE: 1, KBD: 1, SAMP: 1, VAR: 1, IFRAME: 1, OBJECT: 1, CANVAS: 1, VIDEO: 1, AUDIO: 1,
    SVG: 1, MATH: 1};
  var letters = /\p{L}{2}|[\u3040-\u30ff\u3400-\u9fff\uac00-\ud7af]/u;
  var endless = /[^\s\u3000-\u9fff\uac00-\ud7af\uff00-\uffef]{200}/;
  var units = [];
  var most = 20000;
  /* Elements already gone through; which run a node or an element belongs to; runs by parent. */
  var known = new WeakSet();
  var owner = new WeakMap();
  var under = new WeakMap();
  var restless = new WeakMap();
  var touched = new Set();

  function left(el) {
    return skip[el.nodeName.toUpperCase()] === 1 || el.isContentEditable
      || el.getAttribute('translate') === 'no' || el.classList.contains('notranslate');
  }

  function flat(el) {
    var shown = getComputedStyle(el).display;
    return shown === 'inline' || shown === 'contents';
  }

  function safe(text) {
    return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
  }

  /* An element that may travel inside a run: inline, and everything in it too. */
  function rides(el) {
    if (left(el) || !flat(el) || !letters.test(el.textContent)) {
      return false;
    }
    for (var c = el.firstElementChild; c; c = c.nextElementSibling) {
      if (!left(c) && !flat(c) && letters.test(c.textContent)) {
        return false;
      }
    }
    return true;
  }

  function write(node, unit, home) {
    if (node.nodeType === 3) {
      unit.texts.push(node);
      unit.was.push(node.nodeValue);
      owner.set(node, unit);
      return safe(node.nodeValue.replace(/\s+/g, ' '));
    }
    if (node.nodeType !== 1) {
      return '';
    }
    var n = unit.els.length;
    unit.els.push(node);
    unit.home.push(home);
    if (node.nodeName === 'BR') {
      unit.kids.push(null);
      return '<br id="' + n + '">';
    }
    if (!rides(node)) {
      unit.kids.push(null);
      unit.holes.push(node);
      return '<img id="' + n + '">';
    }
    /* Once a run of its own, now a part of a longer one: its own words first. */
    (under.get(node) || []).forEach(drop);
    owner.set(node, unit);
    var kids = Array.prototype.slice.call(node.childNodes);
    unit.kids.push(kids);
    var inside = '';
    for (var i = 0; i < kids.length; i++) {
      inside += write(kids[i], unit, n);
    }
    return '<span id="' + n + '">' + inside + '</span>';
  }

  function run(parent, nodes) {
    while (nodes.length && nodes[0].nodeType !== 1 && !/\S/.test(nodes[0].nodeValue || '')) {
      nodes.shift();
    }
    while (nodes.length && nodes[nodes.length - 1].nodeType !== 1
        && !/\S/.test(nodes[nodes.length - 1].nodeValue || '')) {
      nodes.pop();
    }
    if (!nodes.length) {
      return;
    }
    /* A run that is one element and nothing beside it is that element's own. */
    if (nodes.length === 1 && nodes[0].nodeType === 1) {
      walk(nodes[0]);
      return;
    }
    var unit = {parent: parent, nodes: nodes, els: [], kids: [], home: [], holes: [], texts: [],
      was: [], put: null, own: [], done: false, gone: false, judged: false};
    var line = '';
    for (var i = 0; i < nodes.length; i++) {
      line += write(nodes[i], unit, -1);
    }
    unit.head = /^\s/.test(line);
    unit.tail = /\s$/.test(line);
    unit.line = line.trim();
    /* Where a space stood beside a mark that is not words: the translation loses these. */
    unit.gaps = unit.els.map(function (_, n) {
      var at = unit.line.indexOf('<img id="' + n + '">');
      var end = at + ('<img id="' + n + '">').length;
      return at < 0 ? null : [/\s$/.test(unit.line.slice(0, at).replace(/<[^>]*>/g, '')),
        /^(<[^>]*>)*\s/.test(unit.line.slice(end))];
    });
    var said = line.replace(/<[^>]*>/g, ' ').replace(/&\w+;/g, ' ');
    /* A word of hundreds of letters is not a word, and the engine would sit over it for a minute. */
    if (letters.test(said) && !endless.test(said)) {
      units.push(unit);
      under.set(parent, (under.get(parent) || []).concat(unit));
    }
    unit.holes.forEach(function (hole) {
      if (!left(hole)) {
        walk(hole);
      }
    });
  }

  function walk(el) {
    if (known.has(el) || units.length >= most || left(el) || !letters.test(el.textContent)) {
      return;
    }
    known.add(el);
    runs(el);
  }

  function runs(el) {
    var nodes = [];
    var kids = Array.prototype.slice.call(el.childNodes);
    for (var i = 0; i < kids.length; i++) {
      var kid = kids[i];
      if (kid.nodeType === 1 && kid.nodeName !== 'BR' && !left(kid) && !flat(kid)
          && getComputedStyle(kid).display.indexOf('inline') !== 0) {
        run(el, nodes);
        nodes = [];
        walk(kid);
      } else {
        nodes.push(kid);
      }
    }
    run(el, nodes);
  }

  /* What comes back holds only the marks that were sent and four entities. */
  function read(line) {
    var top = {mark: -1, inside: []};
    var stack = [top];
    var piece = /<(\/?)(span|img|br)(?:\s+id="(\d+)")?\s*\/?>|[^<]+|</g;
    var m;
    while ((m = piece.exec(line))) {
      var last = stack[stack.length - 1];
      if (!m[2]) {
        last.inside.push(m[0].replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&quot;/g, '"')
          .replace(/&#39;/g, "'").replace(/&nbsp;/g, '\u00a0').replace(/&amp;/g, '&'));
      } else if (m[1]) {
        if (stack.length > 1) {
          stack.pop();
        }
      } else {
        var one = {mark: m[3] === undefined ? -1 : +m[3], inside: []};
        last.inside.push(one);
        if (m[2] === 'span') {
          stack.push(one);
        }
      }
    }
    return top.inside;
  }

  /* The nodes in this order from here on; one that already stands right is not disturbed. */
  function arrange(parent, from, nodes) {
    var at = from;
    nodes.forEach(function (n) {
      if (at === n) {
        at = at.nextSibling;
      } else {
        parent.insertBefore(n, at);
      }
    });
  }

  function wordsOf(list) {
    return list.map(function (one) {
      return typeof one === 'string' ? one : wordsOf(one.inside);
    }).join('');
  }

  function lay(unit, line) {
    var i;
    for (i = 0; i < unit.nodes.length; i++) {
      if (unit.nodes[i].parentNode !== unit.parent) {
        return false;
      }
    }
    var used = [];
    unit.put = new Map();

    /* What an element of the page, or the run itself, holds from now on: everything it held, in a new order. */
    function make(list, kids, home) {
      var out = [];
      var due = false;
      var pool = kids.filter(function (n) { return n.nodeType === 3; });
      function word(text) {
        var n = pool.shift();
        if (!n) {
          n = document.createTextNode('');
          unit.own.push(n);
        }
        n.nodeValue = text;
        out.push(n);
      }
      list.forEach(function (one) {
        if (typeof one === 'string') {
          word(due && !/^[\s.,;:!?)\]\u00bb]/.test(one) ? ' ' + one : one);
          due = false;
          return;
        }
        var el = unit.els[one.mark];
        /* A mark that wandered into another element gives its words and stays at home. */
        if (!el || (unit.home[one.mark] !== home && !used[one.mark])) {
          var said = wordsOf(one.inside);
          if (said) {
            word(said);
          }
          return;
        }
        var gap = unit.gaps[one.mark];
        if (gap && !used[one.mark]) {
          var near = out[out.length - 1];
          if (near && near.nodeType === 3) {
            near.nodeValue = near.nodeValue.replace(/\s+$/, '') + (gap[0] ? ' ' : '');
          } else if (near && gap[0]) {
            word(' ');
          }
          due = gap[1];
        } else if (due) {
          word(' ');
          due = false;
        }
        if (used[one.mark]) {
          if (unit.kids[one.mark] && one.inside.length) {
            var twin = el.cloneNode(false);
            twin.removeAttribute('id');
            twin.appendChild(document.createTextNode(wordsOf(one.inside)));
            unit.own.push(twin);
            out.push(twin);
          }
          return;
        }
        used[one.mark] = true;
        if (unit.kids[one.mark]) {
          fill(one.mark, one.inside);
        }
        out.push(el);
      });
      /* What the translation had no use for stays too, without words. */
      pool.forEach(function (n) {
        n.nodeValue = '';
        out.push(n);
      });
      kids.forEach(function (n) {
        if (n.nodeType === 3) {
          return;
        }
        var mark = n.nodeType === 1 ? unit.els.indexOf(n) : -1;
        if (mark >= 0 && !used[mark]) {
          used[mark] = true;
          if (unit.kids[mark]) {
            fill(mark, []);
          }
          out.push(n);
        } else if (mark < 0) {
          out.push(n);
        }
      });
      return out;
    }

    function fill(mark, inside) {
      var el = unit.els[mark];
      var kids = unit.kids[mark].filter(function (n) { return n.parentNode === el; });
      arrange(el, el.firstChild, make(inside, kids, mark));
    }

    var from = unit.nodes[0];
    arrange(unit.parent, from, make(read((unit.head ? ' ' : '') + line.trim() + (unit.tail ? ' ' : '')),
      unit.nodes, -1));
    unit.texts.forEach(function (n) { unit.put.set(n, n.nodeValue); });
    return true;
  }

  function back(unit) {
    if (!unit.put) {
      return;
    }
    var put = unit.put;
    unit.put = null;
    unit.own.forEach(function (n) {
      if (n.parentNode) {
        n.parentNode.removeChild(n);
      }
    });
    unit.own = [];
    /* A word the page has rewritten since is the page's newest, and stays. */
    unit.texts.forEach(function (n, i) {
      if (n.nodeValue === put.get(n)) {
        n.nodeValue = unit.was[i];
      }
    });
    function order(parent, kids) {
      var mine = kids.filter(function (n) { return n.parentNode === parent; });
      if (!mine.length) {
        return;
      }
      var from = parent.firstChild;
      while (mine.indexOf(from) < 0) {
        from = from.nextSibling;
      }
      /* What the page has put between them since keeps its place. */
      mine.forEach(function (n) {
        while (from && mine.indexOf(from) < 0) {
          from = from.nextSibling;
        }
        if (from === n) {
          from = from.nextSibling;
        } else {
          parent.insertBefore(n, from);
        }
      });
    }
    for (var k = 0; k < unit.els.length; k++) {
      if (unit.kids[k]) {
        order(unit.els[k], unit.kids[k]);
      }
    }
    order(unit.parent, unit.nodes);
  }

  function drop(unit) {
    if (unit.gone) {
      return;
    }
    back(unit);
    unit.gone = true;
    var list = (under.get(unit.parent) || []).filter(function (u) { return u !== unit; });
    under.set(unit.parent, list);
  }

  /* What the page did since the last look: only that part is gone through again. */
  var watch = new MutationObserver(note);

  function note(records) {
    records.forEach(function (r) {
      if (r.type === 'characterData') {
        touched.add(r.target);
      } else if (r.addedNodes.length) {
        touched.add(r.target);
      }
    });
  }

  function look() {
    note(watch.takeRecords());
    if (!touched.size) {
      return;
    }
    var places = new Set();
    touched.forEach(function (n) {
      var unit = owner.get(n);
      var el = unit && !unit.gone ? unit.parent : n.nodeType === 1 ? n : n.parentElement;
      while (el && el !== document.body && !known.has(el)) {
        if (left(el)) {
          return;
        }
        el = el.parentElement;
      }
      for (var up = el; up; up = up.parentElement) {
        if (left(up)) {
          return;
        }
        if (up === document.body) {
          places.add(el);
        }
      }
    });
    touched.clear();
    places.forEach(function (el) {
      var here = under.get(el) || [];
      if (here.length) {
        /* A clock or a ticker would be translated for ever. */
        var times = (restless.get(el) || 0) + 1;
        restless.set(el, times);
        if (times > 12) {
          return;
        }
        here.slice().forEach(drop);
      }
      runs(el);
    });
    watch.takeRecords();
  }

  /* How far a run stands from what the reader is looking at; what is not shown goes last. */
  function away(unit) {
    var r = document.createRange();
    r.setStartBefore(unit.nodes[0]);
    r.setEndAfter(unit.nodes[unit.nodes.length - 1]);
    var box = r.getBoundingClientRect();
    if (!box.width && !box.height) {
      return 1e9;
    }
    if (box.bottom < 0) {
      return 2 * -box.bottom;
    }
    return box.top > innerHeight ? box.top - innerHeight : 0;
  }

  function words(list) {
    var text = '';
    for (var i = 0; i < list.length && text.length < 8000; i++) {
      text += list[i].line.replace(/<[^>]*>/g, ' ') + ' ';
    }
    return text;
  }

  known.add(document.body);
  if (!left(document.body)) {
    runs(document.body);
  }
  units.forEach(function (u) { u.judged = true; });
  watch.observe(document.body, {childList: true, characterData: true, subtree: true});

  window.__nixieTurn = {
    count: units.length,
    sample: words(units),
    from: '',
    whose: null,
    /* The next armful, nearest to the eye first. */
    take: function (weight) {
      look();
      var alive = units.filter(function (u) { return !u.gone && u.nodes[0].isConnected; });
      var open = alive.filter(function (u) { return !u.done; });
      /* What came later may be in another language: enough of it is asked about first. */
      var fresh = open.filter(function (u) { return !u.judged; });
      if (fresh.length) {
        var text = words(fresh);
        var tongue = this.whose && text.length > 300 ? this.whose(text, '') : '';
        fresh.forEach(function (u) {
          u.judged = true;
          u.done = !!tongue && tongue !== this.from;
        }, this);
        open = open.filter(function (u) { return !u.done; });
      }
      var out = {marks: [], lines: [], part: alive.length ? 1 - open.length / alive.length : 1};
      if (!open.length) {
        return out;
      }
      var order = open.map(function (u, i) { return {u: u, far: away(u), i: i}; });
      order.sort(function (a, b) { return a.far - b.far || a.i - b.i; });
      var sum = 0;
      for (var k = 0; k < order.length; k++) {
        var u = order[k].u;
        if (out.lines.length && (sum + u.line.length > weight || out.lines.length >= 24)) {
          break;
        }
        out.marks.push(units.indexOf(u));
        out.lines.push(u.line);
        sum += u.line.length;
      }
      return out;
    },
    lay: function (marks, lines) {
      look();
      var laid = 0;
      for (var k = 0; k < marks.length; k++) {
        var u = units[marks[k]];
        if (!u || u.done || u.gone) {
          continue;
        }
        u.done = true;
        if (lines[k] && lines[k].trim()) {
          try {
            laid += lay(u, lines[k]) ? 1 : 0;
          } catch (moved) {
            /* The page changed under the hand; this run keeps its own words. */
          }
        }
      }
      watch.takeRecords();
      return laid;
    },
    undo: function () {
      watch.disconnect();
      for (var k = units.length - 1; k >= 0; k--) {
        try {
          back(units[k]);
        } catch (moved) {
          /* Whatever the page has already replaced is the page's own business. */
        }
      }
      window.__nixieTurn = null;
    }
  };
  return units.length;
})()

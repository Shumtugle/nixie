/*
 * The hall in front of the mill: it fetches the engine and the models from
 * the application's own files, starts the thread and carries lines to it
 * and back. Everything it is told and everything it answers passes through
 * the one bridge the application gives it.
 */
(function () {
  var hand = null;
  var next = 1;
  var waiting = {};
  var ready = null;
  var loaded = {};

  function bytes(path, kind) {
    return fetch(path).then(function (r) {
      if (!r.ok) {
        throw new Error('no ' + path);
      }
      return kind === 'text' ? r.text() : r.arrayBuffer();
    });
  }

  function ask(said, give) {
    return new Promise(function (done, fail) {
      said.id = next++;
      waiting[said.id] = [done, fail];
      hand.postMessage(said, give || []);
    });
  }

  function start() {
    if (ready) {
      return ready;
    }
    if (typeof WebAssembly !== 'object') {
      return Promise.reject(new Error('old: no engine for this'));
    }
    ready = Promise.all([bytes('/mill/mill.js', 'text'), bytes('/mill/engine.js', 'text'),
      bytes('/mill/engine.wasm')]).then(function (all) {
        /* An engine from before wide arithmetic cannot run this at all: said at once. */
        if (!WebAssembly.validate(all[2])) {
          throw new Error('old: the engine is refused');
        }
        hand = new Worker(URL.createObjectURL(new Blob([all[0]], {type: 'text/javascript'})));
        hand.onmessage = function (e) {
          var w = waiting[e.data.id];
          delete waiting[e.data.id];
          if (w) {
            if (e.data.wrong !== undefined) {
              w[1](new Error(e.data.wrong));
            } else {
              w[0](e.data.got);
            }
          }
        };
        hand.onerror = function (e) {
          var why = new Error(e.message || 'the thread fell');
          Object.keys(waiting).forEach(function (k) { waiting[k][1](why); });
          waiting = {};
        };
        return ask({act: 'start', glue: all[1], wasm: all[2]}, [all[2]]);
      });
    return ready;
  }

  function load(piece) {
    if (!loaded[piece.pair]) {
      loaded[piece.pair] = Promise.all([bytes(piece.model), bytes(piece.lex), bytes(piece.vocab)])
        .then(function (b) {
          return ask({act: 'load', pair: piece.pair, model: b[0], lex: b[1], vocab: b[2]}, b);
        });
    }
    return loaded[piece.pair];
  }

  window.turn = function (job, pieces, lines) {
    start().then(function () {
      /* One after another: two models opened at once would need twice the room. */
      return pieces.reduce(function (before, p) {
        return before.then(function () { return load(p); });
      }, Promise.resolve());
    }).then(function () {
      return ask({act: 'turn', pairs: pieces.map(function (p) { return p.pair; }), lines: lines});
    }).then(function (got) {
      bridge.said(job, JSON.stringify(got));
    }).catch(function (wrong) {
      bridge.failed(job, String(wrong && wrong.message || wrong));
    });
  };
})();

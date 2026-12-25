/*
 * The translator at work, on a thread of its own so that no page waits for
 * it. It is handed its engine and its models as bytes and asks nobody for
 * anything: no network, no storage. Lines arrive with their marks and leave
 * translated, one for one; a language with no model of its own into the one
 * wanted goes through a third, two models in one call.
 */
var Module = {};
var clerk = null;
var shelf = {};

function spread(bytes, step) {
  var room = new Module.AlignedMemory(bytes.byteLength, step);
  room.getByteArrayView().set(new Int8Array(bytes));
  return room;
}

var plan = ['beam-size: 1', 'normalize: 1.0', 'word-penalty: 0', 'max-length-break: 128',
  'mini-batch-words: 1024', 'workspace: 64', 'max-length-factor: 2.0', 'skip-cost: true',
  'cpu-threads: 0', 'quiet: true', 'quiet-translation: true',
  'gemm-precision: int8shiftAlphaAll', 'alignment: soft', ''].join('\n');

var acts = {
  start: function (said) {
    return new Promise(function (done, fail) {
      var names = {int8_prepare_a: 'int8PrepareAFallback', int8_prepare_b: 'int8PrepareBFallback',
        int8_prepare_b_from_transposed: 'int8PrepareBFromTransposedFallback',
        int8_prepare_b_from_quantized_transposed: 'int8PrepareBFromQuantizedTransposedFallback',
        int8_prepare_bias: 'int8PrepareBiasFallback',
        int8_multiply_and_add_bias: 'int8MultiplyAndAddBiasFallback',
        int8_select_columns_of_b: 'int8SelectColumnsOfBFallback'};
      var sums = {};
      Object.keys(names).forEach(function (n) {
        sums[n] = function () { return Module.asm[names[n]].apply(null, arguments); };
      });
      Module.instantiateWasm = function (needs, accept) {
        needs.wasm_gemm = sums;
        WebAssembly.instantiate(said.wasm, needs).then(function (made) {
          accept(made.instance);
        }).catch(fail);
        return {};
      };
      Module.onAbort = function (why) { fail(new Error(String(why))); };
      Module.onRuntimeInitialized = function () {
        clerk = new Module.BlockingService({cacheSize: 0});
        done(true);
      };
      importScripts(URL.createObjectURL(new Blob([said.glue], {type: 'text/javascript'})));
    });
  },
  load: function (said) {
    if (!shelf[said.pair]) {
      var words = new Module.AlignedMemoryList();
      words.push_back(spread(said.vocab, 64));
      shelf[said.pair] = new Module.TranslationModel(plan, spread(said.model, 256),
        spread(said.lex, 64), words, null);
    }
    return Module.HEAP8.length;
  },
  turn: function (said) {
    var lines = new Module.VectorString();
    var how = new Module.VectorResponseOptions();
    said.lines.forEach(function (line) {
      lines.push_back(line);
      how.push_back({alignment: false, html: true, qualityScores: false});
    });
    var ways = said.pairs.map(function (p) { return shelf[p]; });
    var got = ways.length > 1 ? clerk.translateViaPivoting(ways[0], ways[1], lines, how)
      : clerk.translate(ways[0], lines, how);
    lines.delete();
    how.delete();
    var out = said.lines.map(function (_, i) { return got.get(i).getTranslatedText(); });
    got.delete();
    return out;
  }
};

onmessage = function (e) {
  var said = e.data;
  Promise.resolve().then(function () {
    return acts[said.act](said);
  }).then(function (got) {
    postMessage({id: said.id, got: got});
  }).catch(function (wrong) {
    postMessage({id: said.id, wrong: String(wrong && wrong.message || wrong)});
  });
};

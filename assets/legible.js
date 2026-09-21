/*
 * Dark letters on a dark ground, made readable.
 *
 * A site that writes its own night face sometimes never reads it: navy blue
 * on black, grey on charcoal. The words are there, the contrast is not.
 * This walks the text of the page, works out what each line actually sits
 * on, and where the two are too close it lifts the letters — keeping their
 * hue, so the page stays the page — until they can be read.
 *
 * Nothing else is touched: no backgrounds, no borders, no pictures, and no
 * text that was legible to begin with. A reload undoes it all.
 */
(function (least) {
  try {
    var GROUND = [11, 11, 11];

    function parts(colour) {
      var m = (colour || '').match(/rgba?\(([^)]+)\)/);
      if (!m) {
        return null;
      }
      var n = m[1].split(',').map(function (x) { return parseFloat(x); });
      return {r: n[0], g: n[1], b: n[2], a: n.length > 3 ? n[3] : 1};
    }

    function lum(r, g, b) {
      var a = [r, g, b].map(function (v) {
        v = v / 255;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
      });
      return 0.2126 * a[0] + 0.7152 * a[1] + 0.0722 * a[2];
    }

    function ratio(one, two) {
      var a = lum(one[0], one[1], one[2]);
      var b = lum(two[0], two[1], two[2]);
      return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    /* What a line of text really sits on: the first ancestor that paints. */
    function under(node) {
      var up = node;
      while (up && up.nodeType === 1) {
        var back = parts(getComputedStyle(up).backgroundColor);
        if (back && back.a > 0.35) {
          return [back.r, back.g, back.b];
        }
        up = up.parentElement;
      }
      return GROUND;
    }

    function lift(ink, ground) {
      var up = ink.slice();
      for (var step = 0; step < 24; step++) {
        if (ratio(up, ground) >= least) {
          return up;
        }
        up = [
          Math.min(255, Math.round(up[0] + (255 - up[0]) * 0.18 + 6)),
          Math.min(255, Math.round(up[1] + (255 - up[1]) * 0.18 + 6)),
          Math.min(255, Math.round(up[2] + (255 - up[2]) * 0.18 + 6))
        ];
      }
      return [245, 245, 245];
    }

    var seen = new Set();
    var walk = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, {
      acceptNode: function (node) {
        return node.nodeValue && node.nodeValue.trim().length > 0
          ? NodeFilter.FILTER_ACCEPT : NodeFilter.FILTER_REJECT;
      }
    });
    var node;
    var lifted = 0;
    var looked = 0;
    while ((node = walk.nextNode()) && looked < 4000) {
      var host = node.parentElement;
      if (!host || seen.has(host)) {
        continue;
      }
      seen.add(host);
      looked++;
      var style = getComputedStyle(host);
      var ink = parts(style.color);
      if (!ink || ink.a < 0.3) {
        continue;
      }
      var ground = under(host);
      /* Only a dark ground is ours to mend: a light page is the author's. */
      if (lum(ground[0], ground[1], ground[2]) > 0.25) {
        continue;
      }
      if (ratio([ink.r, ink.g, ink.b], ground) >= least) {
        continue;
      }
      var up = lift([ink.r, ink.g, ink.b], ground);
      host.style.setProperty('color', 'rgb(' + up[0] + ',' + up[1] + ',' + up[2] + ')',
        'important');
      lifted++;
    }
    return lifted;
  } catch (e) {
    return -1;
  }
})

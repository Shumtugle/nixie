(function () {
  /* What the live page holds that can be played: its players with their
     alternatives and text tracks, the frames that look like players, the
     links whose path names a media or list file, and the media the page
     describes about itself. Read from the document as it stands now, after
     its scripts have run. Returned as one string of JSON. */
  var out = {title: document.title || '', items: [], links: [], meta: []};

  function abs(u) {
    if (!u) {
      return '';
    }
    try {
      return new URL(u, document.baseURI).href;
    } catch (e) {
      return '';
    }
  }

  var players = document.querySelectorAll('video, audio');
  for (var i = 0; i < players.length && i < 40; i++) {
    var p = players[i];
    var item = {
      tag: p.tagName.toLowerCase(),
      src: p.currentSrc || abs(p.getAttribute('src')),
      title: p.getAttribute('title') || p.getAttribute('aria-label') || '',
      seconds: isFinite(p.duration) ? Math.round(p.duration) : -1,
      live: p.duration === Infinity,
      playing: !p.paused && !p.ended,
      held: !!p.srcObject,
      sources: [],
      tracks: []
    };
    var s = p.querySelectorAll('source');
    for (var j = 0; j < s.length; j++) {
      item.sources.push({src: abs(s[j].getAttribute('src')),
        type: s[j].getAttribute('type') || ''});
    }
    var t = p.querySelectorAll('track');
    for (var k = 0; k < t.length; k++) {
      item.tracks.push({src: abs(t[k].getAttribute('src')),
        label: t[k].label || t[k].srclang || t[k].kind || ''});
    }
    out.items.push(item);
  }

  /* A frame is a page of its own; only the ones that ask for what a
     player needs, or say so in their address, are counted. */
  var frames = document.querySelectorAll('iframe, embed, object');
  for (var f = 0; f < frames.length && out.items.length < 60; f++) {
    var fr = frames[f];
    var src = abs(fr.getAttribute('src') || fr.getAttribute('data'));
    if (src.indexOf('http') !== 0) {
      continue;
    }
    var allow = (fr.getAttribute('allow') || '')
      + (fr.hasAttribute('allowfullscreen') ? ' fullscreen' : '');
    if (/autoplay|encrypted-media|fullscreen|picture-in-picture/.test(allow)
        || /embed|player|video/i.test(src)) {
      out.items.push({tag: 'frame', src: src, title: fr.getAttribute('title') || ''});
    }
  }

  var named = /\.(mp4|webm|ogv|mov|m4v|mkv|mp3|m4a|aac|oga|ogg|opus|wav|flac|weba|m3u8?|mpd|pls|xspf)$/i;
  var anchors = document.querySelectorAll('a[href]');
  for (var a = 0; a < anchors.length && out.links.length < 60; a++) {
    var href = abs(anchors[a].getAttribute('href'));
    var path = '';
    try {
      path = new URL(href).pathname;
    } catch (e) {
      continue;
    }
    if (named.test(path)) {
      out.links.push({src: href,
        title: (anchors[a].textContent || '').replace(/\s+/g, ' ').trim().slice(0, 90)});
    }
  }

  var props = ['og:video', 'og:video:url', 'og:video:secure_url',
    'og:audio', 'og:audio:url', 'og:audio:secure_url'];
  for (var m = 0; m < props.length; m++) {
    var tags = document.querySelectorAll('meta[property="' + props[m] + '"]');
    for (var n = 0; n < tags.length; n++) {
      out.meta.push({src: abs(tags[n].getAttribute('content')),
        sort: props[m].indexOf('audio') > 0 ? 'audio' : 'video', role: 'content', title: ''});
    }
  }

  function walk(node, depth) {
    if (!node || depth > 6 || out.meta.length > 40) {
      return;
    }
    if (Array.isArray(node)) {
      for (var x = 0; x < node.length; x++) {
        walk(node[x], depth + 1);
      }
      return;
    }
    if (typeof node !== 'object') {
      return;
    }
    var type = String(node['@type'] || '');
    if (/VideoObject|AudioObject/.test(type)) {
      var sort = /Audio/.test(type) ? 'audio' : 'video';
      var name = typeof node.name === 'string' ? node.name : '';
      if (typeof node.contentUrl === 'string') {
        out.meta.push({src: abs(node.contentUrl), sort: sort, role: 'content', title: name});
      }
      if (typeof node.embedUrl === 'string') {
        out.meta.push({src: abs(node.embedUrl), sort: sort, role: 'embed', title: name});
      }
    }
    for (var key in node) {
      if (Object.prototype.hasOwnProperty.call(node, key) && typeof node[key] === 'object') {
        walk(node[key], depth + 1);
      }
    }
  }

  var described = document.querySelectorAll('script[type="application/ld+json"]');
  for (var q = 0; q < described.length; q++) {
    try {
      walk(JSON.parse(described[q].textContent), 0);
    } catch (e) {
      /* a broken description is no description */
    }
  }

  return JSON.stringify(out);
})()

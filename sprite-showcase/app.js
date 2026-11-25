(function () {
  "use strict";
  var SETS = window.SPRITE_SETS || [];
  var HOUSE_ORDER = ["gryffindor", "hufflepuff", "ravenclaw", "slytherin"];
  var state = { speed: 1, paused: false, clock: 0 }; // clock in seconds of animation time
  var players = [];
  var imgCache = {};

  function el(tag, cls, text) {
    var e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text !== undefined) e.textContent = text;
    return e;
  }
  function cap(s) { return s ? s.charAt(0).toUpperCase() + s.slice(1) : s; }
  function safeUrl(u) { return /^https?:\/\//i.test(u || "") ? u : ""; }

  function getImg(src) {
    if (!imgCache[src]) {
      var im = new Image();
      im.src = src;
      imgCache[src] = im;
    }
    return imgCache[src];
  }

  // Integer scale so the visible sprite is about 130px tall or wide.
  function scaleFor(w, h) {
    var m = Math.max(w, h);
    return Math.max(2, Math.min(8, Math.floor(130 / m)));
  }

  function cropOf(a) {
    return a.crop || [0, 0, a.frameWidth, a.frameHeight];
  }

  function defaultAnim(c) {
    var a = c.animations, i;
    for (i = 0; i < a.length; i++) if (a[i].name === "walk-down") return a[i];
    for (i = 0; i < a.length; i++) if (/^walk/i.test(a[i].name)) return a[i];
    return a[0];
  }

  function sortChars(chars) {
    function rank(c) {
      var hi = HOUSE_ORDER.indexOf(c.house);
      if (c.role === "student" || c.role === "master") {
        if (hi >= 0) return hi * 10 + (c.role === "student" ? 0 : 1);
        return 45 + (c.role === "master" ? 1 : 0);
      }
      if (c.role === "obstacle") return 50;
      if (c.role === "petrified") return 60;
      return 70;
    }
    return chars.map(function (c, i) { return [rank(c), i, c]; })
      .sort(function (a, b) { return a[0] - b[0] || a[1] - b[1]; })
      .map(function (x) { return x[2]; });
  }

  // A canvas that plays one animation. Call setAnim to switch.
  function makePlayer(anim) {
    var canvas = document.createElement("canvas");
    var p = { canvas: canvas, anim: null };
    p.setAnim = function (a) {
      p.anim = a;
      var c = cropOf(a), s = scaleFor(c[2], c[3]);
      canvas.width = c[2];
      canvas.height = c[3];
      canvas.style.width = c[2] * s + "px";
      canvas.style.height = c[3] * s + "px";
      p.last = -1;
    };
    p.draw = function () {
      var a = p.anim, im = getImg(a.file);
      if (!im.complete || !im.naturalWidth) return;
      var f = Math.floor(state.clock * a.fps) % a.frames;
      if (f === p.last && p.drawn) return;
      p.last = f; p.drawn = true;
      var ctx = canvas.getContext("2d");
      ctx.imageSmoothingEnabled = false;
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      var c = cropOf(a);
      ctx.drawImage(im, f * a.frameWidth + c[0], c[1], c[2], c[3], 0, 0, c[2], c[3]);
    };
    p.setAnim(anim);
    var im0 = getImg(anim.file);
    if (!im0.complete) im0.addEventListener("load", function () { p.drawn = false; });
    players.push(p);
    return p;
  }

  function buildCard(c, showAll) {
    var card = el("div", "card " + c.house);
    if (c.role === "master") card.appendChild(el("span", "badge", "M")).title = "Master";
    else if (c.role === "student") card.appendChild(el("span", "badge", "I")).title = "Individual (student)";
    var stage = el("div", "stage");
    card.appendChild(stage);
    var label = el("div", "label", c.label);
    var role = c.role === "master" ? "Master" : cap(c.role);
    var sub = el("div", "sub", role + (c.originalName ? " · " + c.originalName : ""));
    var btns = el("div", "anims");
    var mine = [];

    function render() {
      mine.forEach(function (p) { var i = players.indexOf(p); if (i >= 0) players.splice(i, 1); });
      mine = [];
      stage.textContent = "";
      btns.textContent = "";
      if (card._showAll) {
        c.animations.forEach(function (a) {
          var fig = el("figure");
          var p = makePlayer(a); mine.push(p);
          fig.appendChild(p.canvas);
          fig.appendChild(el("figcaption", null, a.name));
          stage.appendChild(fig);
        });
      } else {
        var cur = card._anim || defaultAnim(c);
        var p = makePlayer(cur); mine.push(p);
        stage.appendChild(p.canvas);
        if (c.animations.length > 1) {
          c.animations.forEach(function (a) {
            var b = el("button", a === cur ? "on" : "", a.name);
            b.type = "button";
            b.addEventListener("click", function () { card._anim = a; render(); });
            btns.appendChild(b);
          });
        }
      }
    }
    card._showAll = showAll;
    card._render = render;
    render();
    card.appendChild(label);
    card.appendChild(sub);
    card.appendChild(btns);
    return card;
  }

  function buildSet(s) {
    var sec = el("section", "set");
    sec.id = "set-" + s.letter.toLowerCase();
    var head = el("div", "sethead");
    head.appendChild(el("h2", null, "Set " + s.letter));
    head.appendChild(el("span", "pack", s.name));
    sec.appendChild(head);

    var meta = el("p", "meta");
    function add(k, v) { meta.appendChild(el("b", null, k + ": ")); meta.appendChild(document.createTextNode(v + "  \u00b7  ")); }
    add("Author", s.author || "unknown");
    meta.appendChild(el("b", null, "License: "));
    var url = safeUrl(s.sourceUrl);
    if (url) {
      var a = el("a", null, s.license || "see source");
      a.href = url; a.target = "_blank"; a.rel = "noopener";
      meta.appendChild(a);
      meta.appendChild(document.createTextNode("  \u00b7  "));
    } else meta.appendChild(document.createTextNode((s.license || "unknown") + "  \u00b7  "));
    add("Frame size", s.frameSize || "?");
    sec.appendChild(meta);
    if (s.notes) sec.appendChild(el("p", "notes", s.notes));

    var bar = el("div", "setbar");
    var lab = el("label");
    var chk = el("input"); chk.type = "checkbox";
    lab.appendChild(chk); lab.appendChild(document.createTextNode("Show all animations"));
    bar.appendChild(lab);
    sec.appendChild(bar);

    var row = el("div", "row");
    row.tabIndex = 0;
    var cards = sortChars(s.characters).map(function (c) {
      var card = buildCard(c, false); row.appendChild(card); return card;
    });
    chk.addEventListener("change", function () {
      cards.forEach(function (card) { card._showAll = chk.checked; card._render(); });
    });
    sec.appendChild(row);
    return sec;
  }

  function kinds(s) {
    var found = { walk: false, idle: false, attack: false, death: false };
    s.characters.forEach(function (c) {
      c.animations.forEach(function (a) {
        var n = a.name.toLowerCase();
        if (/walk|run/.test(n)) found.walk = true;
        if (/idle|stand/.test(n)) found.idle = true;
        if (/attack|cast|spell/.test(n)) found.attack = true;
        if (/death|die|dead|hurt|hit/.test(n)) found.death = true;
      });
    });
    return found;
  }
  function needsAttribution(s) {
    return !/^\s*(cc0|public domain|unlicense)/i.test(s.license || "") && !/^\s*not required/i.test(s.attribution || "") && !/credit not required|no credit needed/i.test(s.license || "");
  }

  function buildTable() {
    var t = document.getElementById("cmp");
    var hr = el("tr");
    ["Set", "Name", "License", "Frame size", "Characters", "Animations", "Attribution required"].forEach(function (h) {
      hr.appendChild(el("th", null, h));
    });
    var thead = el("thead"); thead.appendChild(hr); t.appendChild(thead);
    var tb = el("tbody");
    SETS.forEach(function (s) {
      var k = kinds(s), have = [];
      if (k.walk) have.push("walk"); if (k.idle) have.push("idle");
      if (k.attack) have.push("attack/cast"); if (k.death) have.push("hurt/death");
      var tr = el("tr");
      var first = el("td"); var link = el("a", null, s.letter); link.href = "#set-" + s.letter.toLowerCase();
      first.appendChild(link); tr.appendChild(first);
      [s.name, s.license || "unknown", s.frameSize || "?", String(s.characters.length),
       have.join(", ") || "none", needsAttribution(s) ? "Yes" : "No"].forEach(function (v) {
        tr.appendChild(el("td", null, v));
      });
      tb.appendChild(tr);
    });
    t.appendChild(tb);

    var cr = document.getElementById("credits");
    cr.appendChild(el("h3", null, "Credits"));
    SETS.forEach(function (s) {
      cr.appendChild(el("p", "credit", "Set " + s.letter + ": " + (s.attribution || (s.name + " by " + (s.author || "unknown") + ", " + (s.license || "unknown license")))));
    });
  }

  function init() {
    var host = document.getElementById("sets");
    var nav = document.getElementById("setnav");
    if (!SETS.length) {
      var box = el("div", "empty");
      box.appendChild(el("p", null, "No sprite sets found yet."));
      var p2 = el("p", null, "Open a terminal in the sprite-showcase folder and run ");
      p2.appendChild(el("code", null, "python3 build.py"));
      p2.appendChild(document.createTextNode(", then reload this page."));
      box.appendChild(p2);
      host.appendChild(box);
      document.getElementById("choose").style.display = "none";
      return;
    }
    SETS.forEach(function (s) {
      var a = el("a", null, s.letter);
      a.href = "#set-" + s.letter.toLowerCase();
      a.title = s.name;
      nav.appendChild(a);
      host.appendChild(buildSet(s));
    });
    buildTable();

    var speed = document.getElementById("speed"), out = document.getElementById("speedOut");
    speed.addEventListener("input", function () { state.speed = parseFloat(speed.value); out.textContent = state.speed + "x"; });
    var pb = document.getElementById("pause");
    pb.addEventListener("click", function () {
      state.paused = !state.paused; pb.textContent = state.paused ? "Play all" : "Pause all";
    });
    var seg = document.getElementById("bgseg");
    seg.addEventListener("click", function (e) {
      var bg = e.target.getAttribute && e.target.getAttribute("data-bg");
      if (!bg) return;
      document.body.className = "bg-" + bg;
      Array.prototype.forEach.call(seg.children, function (b) { b.classList.toggle("on", b === e.target); });
    });

    var last = performance.now();
    function tick(now) {
      var dt = (now - last) / 1000; last = now;
      if (!state.paused) state.clock += Math.min(dt, 0.25) * state.speed;
      for (var i = 0; i < players.length; i++) players[i].draw();
      requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
  }
  init();
})();

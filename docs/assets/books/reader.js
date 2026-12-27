(() => {
  "use strict";

  const script = document.currentScript;
  const directory = new URL(".", script.src);
  const asset = name => new URL(name, directory).href;
  const read = key => {
    try { return JSON.parse(localStorage.getItem(key)); } catch { return null; }
  };
  const save = (key, value) => {
    try { localStorage.setItem(key, JSON.stringify(value)); } catch { /* Private browsing. */ }
  };
  const key = (lang, slug) => "ssca:book:" + lang + ":" + slug;
  const sheet = document.querySelector(".ssca-bookshelf");

  function refreshShelf() {
    for (const item of sheet.querySelectorAll(".ssca-volume")) {
      const saved = read(key(sheet.dataset.lang, item.dataset.book));
      if (!saved?.label) continue;
      const marker = item.querySelector("small");
      marker.textContent = (sheet.dataset.lang === "cn" ? "续读 · " : "Resume · ") +
        (saved.id === "moonlight" ? "" : "#" + saved.id + " · ") + saved.label;
      marker.hidden = false;
    }
  }

  if (sheet) {
    refreshShelf();
    window.addEventListener("pageshow", refreshShelf);
    window.addEventListener("storage", refreshShelf);
  }

  const root = document.querySelector(".ssca-reader");
  if (!root) return;

  const {lang, book} = root.dataset;
  const text = (cn, en) => lang === "cn" ? cn : en;
  const progressKey = key(lang, book);
  const soundKey = "ssca:book-sound";
  const sounds = [1, 2, 3].map(i => {
    const sound = new Audio();
    sound.preload = "none";
    sound.src = asset("flip" + i + ".ogg");
    return sound;
  });
  let audible = read(soundKey) !== false;
  let currentSound = -1;

  function turnSound() {
    if (!audible) return;
    currentSound = (currentSound + 1) % sounds.length;
    const sound = sounds[currentSound];
    sound.currentTime = 0;
    sound.play()?.catch(() => {});
  }

  const image = new Image();
  image.src = asset("book.png");
  const glyphs = new Promise((resolve, reject) => {
    if (window.sscaBookFont) return resolve(window.sscaBookFont);
    const font = document.createElement("script");
    font.src = asset("glyphs.js");
    font.onload = () => resolve(window.sscaBookFont);
    font.onerror = reject;
    document.head.append(font);
  });

  Promise.all([image.decode(), glyphs]).then(([, font]) => mount(font)).catch(error => {
    root.querySelector(".ssca-reader-ui").hidden = true;
    root.querySelector("details").open = true;
    console.warn("SSCA book assets unavailable. Using continuous text.", error);
  });

  function mount(font) {
    const chapters = Array.from(root.querySelectorAll("section[data-id]"), section => ({
      ...section.dataset,
      pages: JSON.parse(section.dataset.pages)
    }));
    const byId = id => chapters.findIndex(chapter => chapter.id === String(id));
    const transcript = root.querySelector(".ssca-transcript");
    const ui = root.querySelector(".ssca-reader-ui");
    const controls = (name, value) => {
      const el = ui.querySelector("[data-ui=" + name + "]");
      if (value) el.textContent = value;
      return el;
    };
    const multiple = chapters.length > 1;
    const saved = read(progressKey);
    const positions = saved?.positions instanceof Object ? {...saved.positions} : {};
    let chapterIndex = Math.max(0, byId(saved?.id));
    let pageIndex = 0;
    let hover = "";

    ui.innerHTML = [
      '<div class="ssca-reader-actions">',
      '<label class="ssca-volume-select"><span data-ui="heading"></span>',
      '<select data-ui="chapters"></select></label>',
      '<button type="button" class="mc-button" data-ui="sound"></button>',
      '<button type="button" class="mc-button" data-ui="expand"></button></div>',
      '<div class="ssca-book-view inset">',
      '<div class="ssca-paper" tabindex="0" role="group">',
      '<canvas aria-hidden="true" width="616" height="736"></canvas>',
      '<button type="button" class="ssca-hit" data-ui="back"></button>',
      '<button type="button" class="ssca-hit" data-ui="next"></button>',
      '<span data-ui="body" aria-live="polite" aria-atomic="true"></span></div>',
      '<button type="button" class="mc-button ssca-done" data-ui="done"></button>',
      '</div>',
      '<div class="ssca-page-track">',
      '<button class="mc-button" type="button" data-ui="previousVolume"></button>',
      '<label><span data-ui="label"></span><input type="range" min="1" value="1" data-ui="page"></label>',
      '<button class="mc-button" type="button" data-ui="nextVolume"></button>',
      '</div><div class="ssca-book-meta"><span data-ui="author"></span><span data-ui="keys"></span></div>'
    ].join("");

    const canvas = ui.querySelector("canvas");
    const paper = ui.querySelector(".ssca-paper");
    const ctx = canvas.getContext("2d");
    ctx.imageSmoothingEnabled = false;
    const select = controls("chapters");
    const back = controls("back");
    const next = controls("next");
    const range = controls("page");
    const volumeBack = controls("previousVolume", text("上册", "Prev. vol."));
    const volumeNext = controls("nextVolume", text("下册", "Next vol."));
    const expand = controls("expand");
    const sound = controls("sound");
    const done = controls("done", text("完成", "Done"));
    controls("heading", multiple ? text("选册", "Volume") : text("书名", "Title"));
    controls("keys", text("← → 翻页  ·  Home / End 首末页", "← → to turn  ·  Home / End for first and last"));
    range.setAttribute("aria-label", text("跳转页码", "Go to page"));
    paper.setAttribute("aria-label", text("成书阅读区", "Written book"));
    back.setAttribute("aria-label", text("上一页", "Previous page"));
    next.setAttribute("aria-label", text("下一页", "Next page"));
    select.disabled = !multiple;
    volumeNext.hidden = volumeBack.hidden = !multiple;

    for (const chapter of chapters) {
      let name = chapter.title;
      if (book === "story_collection" || book === "soreth_east_road") {
        name = chapter.pages[0].split("\n")[0].trim();
        if (lang === "en") name = chapter.title.replace(/^.*?(Chapter \d+|Epilogue)$/, "$1");
      } else if (book === "azure_harbor") {
        name = name.replace(/^.*?(-|: )/, "").replace(/》$/, "");
      }
      const id = chapter.id === "moonlight" ? "" : "#" + chapter.id + " · ";
      const entry = new Option(id + name, chapter.id);
      entry.title = chapter.title;
      select.add(entry);
    }

    // The texture begins two GUI pixels below the screen origin. Only the
    // transparent side margins are cropped. Render Unihex at its native 2× grid.
    let scale = 4;
    const crop = 16;
    const draw = (value, x, y) => {
      for (const c of value) {
        const [advance, density, offset, bits] = font[c];
        const size = scale / density;
        // The glyph atlas insets its UVs. At odd GUI scales the texel on a
        // half-pixel boundary belongs to the half facing the glyph centre.
        const span = Math.max((advance - 1) * density, 32 - Math.clz32(Math.max(0, ...bits)));
        const edge = (i, length) => i * 2 <= length || i === length ? Math.floor(i * size) : Math.ceil(i * size);
        bits.forEach((row, iy) => {
          const top = edge(iy, bits.length);
          const height = edge(iy + 1, bits.length) - top;
          for (let ix = 0; row; row >>>= 1, ix++) {
            if (!(row & 1)) continue;
            const left = edge(ix, span);
            ctx.fillRect((x-crop)*scale + left, (y+offset)*scale + top, edge(ix+1, span)-left, height);
          }
        });
        x += advance;
      }
    };
    const width = value => Array.from(value).reduce((sum, c) => sum + font[c][0], 0);

    function paint() {
      const chapter = chapters[chapterIndex];
      const page = chapter.pages[pageIndex];
      const number = pageIndex + 1;
      const count = chapter.pages.length;
      const label = text("第" + number + "页/共" + count + "页", "Page " + number + " of " + count);
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      ctx.drawImage(image, crop, 0, 154, 184, 0, 0, canvas.width, canvas.height);
      ctx.fillStyle = "#000";
      draw(label, 148 - width(label), 16);
      page.split("\n").forEach((line, i) => draw(line, 36, 30 + 9*i));
      const arrow = (role, x, y) => ctx.drawImage(image, hover === role ? 23 : 0, y, 23, 13,
        (x-crop)*scale, 157*scale, 23*scale, 13*scale);
      if (!back.hidden) arrow("back", 43, 205);
      if (!next.hidden) arrow("next", 116, 192);
      return label;
    }

    function visit(index, page, play = true, record = true) {
      if (index < 0 || index >= chapters.length) return;
      const chapter = chapters[index];
      const count = chapter.pages.length;
      const target = Math.max(0, Math.min(count - 1, Number(page ?? positions[chapter.id]) || 0));
      if (play && (index !== chapterIndex || target !== pageIndex)) turnSound();
      chapterIndex = index;
      pageIndex = target;
      back.hidden = target === 0;
      next.hidden = target === count - 1;
      volumeBack.disabled = index === 0;
      volumeNext.disabled = index === chapters.length - 1;
      select.value = chapter.id;
      select.title = chapter.title;
      range.max = count;
      range.value = target + 1;
      range.disabled = count === 1;
      const label = paint();
      controls("label", label);
      controls("body", label + "\n" + chapter.pages[target]);
      controls("author", (chapter.id === "moonlight" ? text("特别资料", "Special reading") :
        "ID " + chapter.id) + " · " + chapter.author);
      if (record) {
        positions[chapter.id] = target;
        save(progressKey, {id: chapter.id, positions, label});
        const hash = "#book-" + chapter.id + (target ? "-p" + (target + 1) : "");
        if (location.hash !== hash) history.replaceState(history.state, "", hash);
      }
    }

    function openLink() {
      const match = /^#book-(\d+|moonlight)(?:-p(\d+))?$/.exec(location.hash);
      if (match && byId(match[1]) >= 0) {
        visit(byId(match[1]), Number(match[2] || 1) - 1, false, true);
      } else {
        visit(chapterIndex, undefined, false, false);
      }
    }
    function move(step) {
      const page = pageIndex + step;
      if (page < 0 && chapterIndex > 0) {
        visit(chapterIndex - 1, chapters[chapterIndex-1].pages.length - 1);
      } else if (page >= chapters[chapterIndex].pages.length && chapterIndex+1 < chapters.length) {
        visit(chapterIndex + 1, 0);
      } else {
        visit(chapterIndex, page);
      }
    }

    function soundState() {
      sound.setAttribute("aria-pressed", String(audible));
      sound.textContent = audible ? text("音效开", "Sound on") : text("音效关", "Sound off");
    }
    sound.addEventListener("click", () => {
      audible = !audible;
      save(soundKey, audible);
      soundState();
      if (audible) turnSound();
    });

    function enlarged() {
      return document.fullscreenElement === ui || ui.classList.contains("ssca-wide");
    }
    function showState() {
      expand.setAttribute("aria-pressed", String(enlarged()));
      expand.textContent = enlarged() ? text("退出", "Exit") : text("全屏", "Full screen");
    }
    async function zoom() {
      if (document.fullscreenElement === ui) await document.exitFullscreen();
      else if (ui.classList.contains("ssca-wide")) ui.classList.remove("ssca-wide");
      else {
        try { await ui.requestFullscreen(); }
        catch { ui.classList.add("ssca-wide"); }
      }
      showState();
    }
    document.addEventListener("fullscreenchange", showState);
    expand.addEventListener("click", zoom);
    done.addEventListener("click", () => {
      if (enlarged()) zoom();
      else location.assign(new URL("../", location.href));
    });

    for (const button of [back, next]) {
      const enter = () => { hover = button.dataset.ui; paint(); };
      const leave = () => { hover = ""; paint(); };
      const turn = () => move(button === back ? -1 : 1);
      button.addEventListener("pointerenter", enter);
      button.addEventListener("pointerleave", leave);
      button.addEventListener("focus", enter);
      button.addEventListener("blur", leave);
      button.addEventListener("click", turn);
      // A horizontal swipe can suppress the browser's next synthetic click.
      // Handle taps once, leaving drags and cancelled touches to the browser.
      let touch;
      button.addEventListener("touchstart", event => { touch = event.touches[0]; }, {passive: true});
      button.addEventListener("touchend", event => {
        const end = event.changedTouches[0];
        if (!touch || !end || Math.hypot(end.clientX-touch.clientX, end.clientY-touch.clientY) > 10) return;
        event.preventDefault();
        touch = null;
        turn();
      }, {passive: false});
    }
    let start;
    paper.addEventListener("pointerdown", event => {
      if (event.target === canvas) start = [event.clientX, event.clientY];
    });
    paper.addEventListener("pointercancel", () => { start = null; });
    paper.addEventListener("pointerup", event => {
      if (!start) return;
      const dx = event.clientX - start[0], dy = event.clientY - start[1];
      start = null;
      if (Math.abs(dx) > 32 && Math.abs(dx) > 1.4 * Math.abs(dy)) move(dx < 0 ? 1 : -1);
    });
    volumeBack.addEventListener("click", () => visit(chapterIndex-1));
    volumeNext.addEventListener("click", () => visit(chapterIndex+1));
    select.addEventListener("change", () => visit(byId(select.value)));
    range.addEventListener("input", () => visit(chapterIndex, Number(range.value)-1, false));
    range.addEventListener("change", turnSound);
    window.addEventListener("hashchange", openLink);
    document.addEventListener("keydown", event => {
      if (event.ctrlKey || event.altKey || event.metaKey || event.defaultPrevented ||
          event.target.closest?.("input,textarea,select,[contenteditable]")) return;
      if (event.key === "Escape" && ui.classList.contains("ssca-wide")) return void zoom();
      const box = paper.getBoundingClientRect();
      if (box.bottom < 0 || box.top > innerHeight) return;
      switch (event.key) {
        case "ArrowLeft": case "PageUp": move(-1); break;
        case "ArrowRight": case "PageDown": move(1); break;
        case "Home": visit(chapterIndex, 0); break;
        case "End": visit(chapterIndex, chapters[chapterIndex].pages.length-1); break;
        default: return;
      }
      event.preventDefault();
    });

    openLink();
    showState();
    soundState();
    transcript.open = false;
    ui.hidden = false;
    function resize() {
      const desired = Math.max(2, Math.min(6, Math.round(paper.clientWidth * devicePixelRatio / 154)));
      if (scale === desired) return;
      scale = desired;
      canvas.width = 154 * scale;
      canvas.height = 184 * scale;
      ctx.imageSmoothingEnabled = false;
      paint();
    }
    resize();
    new ResizeObserver(resize).observe(paper);
    if (location.hash.startsWith("#book-")) requestAnimationFrame(() => ui.scrollIntoView({block: "nearest"}));
  }
})();

(() => {
  'use strict';
  const one = s => document.querySelector(s);
  const base = document.body.dataset.base;
  const en = document.documentElement.lang === 'en';
  const menu = one('#menu'), nav = one('#nav'), language = one('#language');
  const dialog = one('#search'), input = dialog.querySelector('input'), results = dialog.querySelector('.matches');
  const find = one('#wiki-search'), sound = new Audio(base+'assets/wiki/button-click.ogg');
  sound.volume = .18;
  function showMenu(on) {
    nav.classList.toggle('open', on);
    menu.setAttribute('aria-expanded', String(on));
    if (on) {
      one('#hide').focus();
      if(current) tree.scrollTop=current.offsetTop - tree.clientHeight / 2;
    }
  }
  menu.addEventListener('click', () => showMenu(true));
  one('#hide').addEventListener('click', () => { showMenu(false); menu.focus(); });
  document.addEventListener('click', e => {
    if (!nav.contains(e.target) && !menu.contains(e.target)) showMenu(false);
    if (e.target.closest('.mc-button, .tree summary, .action, #wiki-search') && !e.target.closest('.ssca-reader')) {
      sound.currentTime = 0;
      sound.play().catch(() => {});
    }
  });
  const tree = nav.querySelector('.tree'), current = nav.querySelector('[aria-current=page]');
  if (current) {
    const delta = current.getBoundingClientRect().bottom - tree.getBoundingClientRect().bottom;
    if (delta > 0) tree.scrollTop = delta + tree.clientHeight / 2;
  }
  for (const table of document.querySelectorAll('article table')) {
    if (table.closest('.table-scroll')) continue;
    const wrap = document.createElement('div');
    wrap.className = 'table-scroll';
    wrap.tabIndex = 0;
    table.before(wrap);
    wrap.append(table);
    const indicator = document.createElement('div');
    indicator.className='table-hint';
    indicator.textContent=en?'↔ Swipe for more columns':'↔ 左右滑动表格查看更多列';
    wrap.before(indicator);
    const sync = () => {
      const overflow=wrap.scrollWidth>wrap.clientWidth+2;
      indicator.hidden=!overflow;
      if (overflow) wrap.setAttribute('aria-label',indicator.textContent);
    };
    if (window.ResizeObserver) {
      const resize = new ResizeObserver(sync);
      resize.observe(wrap);
      resize.observe(table);
    }
    sync();
  }
  const heads=[...document.querySelectorAll('article h2[id]')];
  if(heads.length>=5 && !document.querySelector('.ssca-reader, .ssca-bookshelf')){
    const jump = document.createElement('details'), title = document.createElement('summary'), list = document.createElement('div');
    jump.className='jump inset';
    title.textContent=(en?'On this page':'本页目录')+' · '+heads.length;
    for(const h of heads){
      const a=document.createElement('a');
      a.href='#'+encodeURIComponent(h.id);
      a.textContent=h.textContent;
      a.onclick=()=>{jump.open=false;};
      list.append(a);
    }
    jump.append(title,list);
    heads[0].before(jump);
  }
  // Old heading URLs point at a section, a skill row or an exact game book.
  const article = one('article');
  const oldLinks = JSON.parse(article?.dataset.anchors || '{}');
  const skillRows = new Map();
  for (const link of document.querySelectorAll('article tr a[href*="/tutorials/"][href*="#"]')) {
    const row = link.closest('tr');
    if (!row || !link.hash) continue;
    const key = link.hash.slice(1);
    if (!skillRows.has(key)) skillRows.set(key, row);
  }
  for (const [key, row] of skillRows) {
    if (!row.id && !document.getElementById('skill-' + key)) row.id = 'skill-' + key;
  }
  function resolveFragment() {
    let old;
    try { old = decodeURIComponent(location.hash.slice(1)); } catch { return; }
    if (!old) return;
    const dest = Object.hasOwn(oldLinks, old) ? oldLinks[old] : old;
    if (dest === old && !old.startsWith('skill-')) return;
    const element = dest.startsWith('@lesson:') ? skillRows.get(dest.slice(8))
      : document.getElementById(dest === '@top' ? 'main' : dest);
    const book = /^book-(?:[0-9]+|moonlight)(?:-p[0-9]+)?$/.test(dest);
    const id = book ? dest : element?.id;
    if (!id) return;
    if (old !== id) history.replaceState(history.state, '', '#' + encodeURIComponent(id));
    if (book) return;
    const scrollToTarget = () => {
      if (location.hash === '#' + encodeURIComponent(id)) {
        element.scrollIntoView({block:'start', inline:'nearest'});
      }
    };
    requestAnimationFrame(scrollToTarget);
    document.fonts.ready.then(scrollToTarget);
  }
  resolveFragment();
  addEventListener('hashchange', resolveFragment);
  const mirror = language.href;
  function setLanguageTarget() {
    language.href = mirror + location.search + location.hash;
  }
  setLanguageTarget();
  language.addEventListener('click', setLanguageTarget);
  addEventListener('hashchange', setLanguageTarget);
  let loaded = false, catalog = null;
  function entries() {
    if (catalog) return catalog;
    const articles = window.sscaIndex.filter(([url]) => url.startsWith('en/') === en);
    const targets = (window.sscaTargets || []).filter(([, , , english]) => Boolean(english) === en);
    catalog = [...articles, ...targets].map(([path, title, text, , parent, code, offsets]) => ({
      path, title, text, parent, code, offsets, heading: title.toLowerCase(),
      index: [title, parent || '', code || '', text].join(' ').toLowerCase(),
      content: text.toLowerCase()
    }));
    return catalog;
  }
  function renderHits() {
    if (!window.sscaIndex) return;
    const q = input.value.toLowerCase().trim().split(/\s+/).filter(Boolean);
    results.replaceChildren();
    const phrase = q.join(' ');
    const longest = [...q].sort((a,b)=>b.length-a.length);
    const ranked = [];
    for (const entry of entries()) {
      if (!q.length && entry.code) continue;
      if (!q.every(k => entry.index.includes(k))) continue;
      const score = q.reduce((n,k) => n + (entry.heading === k ? 70 :
        entry.code === k ? 68 : entry.heading.startsWith(k) ? 30 :
        entry.heading.includes(k) ? 16 : entry.content.includes(k) ? 3 : 1),0);
      const exact = phrase && entry.content.includes(phrase);
      const term = exact ? phrase : longest.find(k => entry.content.includes(k));
      const offset = term ? entry.content.indexOf(term) : 0;
      ranked.push({entry, score:score+(exact ? 4 : 0), offset, term});
    }
    for (const {entry,offset,term} of ranked.sort((a,b)=>b.score-a.score).slice(0,q.length ? 32 : 8)) {
      const a = document.createElement('a');
      let path = entry.path;
      if (entry.code) {
        const kind = document.createElement('span');
        if (entry.offsets) {
          const page = entry.offsets.filter(n => n <= offset).length;
          if (page > 1) path += '-p' + page;
          kind.textContent = (en ? 'Book · p. ' : '书页 · ') + page;
        } else {
          kind.textContent = en ? '▶ Clip' : '▶ 演示';
        }
        kind.className = 'search-kind';
        a.append(kind);
      }
      a.href = base + path;
      a.append(document.createTextNode(entry.title));
      if (entry.parent && entry.parent !== entry.title) {
        const parent = document.createElement('span');
        parent.className = 'search-parent';
        parent.textContent = entry.parent;
        a.append(parent);
      }
      if (entry.text) {
        const start = Math.max(offset - 22,0);
        const snippet = entry.text.slice(start,start+104);
        const desc = document.createElement('small');
        if (start) desc.append('…');
        if (term) {
          const i = offset - start;
          const mark = document.createElement('mark');
          mark.textContent = snippet.slice(i,i+term.length);
          desc.append(snippet.slice(0,i),mark,snippet.slice(i+term.length));
        } else desc.append(snippet);
        if (entry.text.length > start+104) desc.append('…');
        a.append(desc);
      }
      results.append(a);
    }
    if (!ranked.length) results.textContent = en ? 'No matching entries.' : '没有匹配的条目。';
  }
  function openSearch() {
    showMenu(false);
    if (!dialog.open) dialog.showModal();
    input.select();
    if (loaded) return renderHits();
    const index = document.createElement('script');
    loaded = true;
    index.src = base+'assets/wiki/find.js';
    results.textContent = en?'Loading…':'读取目录中…';
    index.onload=renderHits;
    index.onerror=()=>{ loaded=false; results.textContent = en?'Search unavailable. Try again.':'搜索索引加载失败，请重试。'; };
    document.head.append(index);
  }
  find.setAttribute('aria-label',en?'Search the Wiki':'搜索 Wiki');
  find.addEventListener('click',openSearch);
  input.addEventListener('input',renderHits);
  input.addEventListener('keydown',e=>{
    if (e.isComposing || e.keyCode===229) return;
    if (e.key==='Enter' || e.key==='ArrowDown') {
      e.preventDefault();
      const a=results.querySelector('a');
      if (a) e.key==='Enter' ? a.click() : a.focus();
    }
  });
  dialog.addEventListener('click',e=>{
    if (e.target!==dialog) return;
    const r=dialog.getBoundingClientRect();
    if (e.clientX<r.left || e.clientX>r.right || e.clientY<r.top || e.clientY>r.bottom) dialog.close();
  });
  results.addEventListener('keydown',e=>{
    if (e.key==='ArrowDown'||e.key==='ArrowUp') {
      e.preventDefault();
      (e.key==='ArrowDown'?e.target.nextElementSibling:e.target.previousElementSibling||input)?.focus();
    }
  });
  document.addEventListener('keydown',e=>{
    if (e.key==='Escape' && nav.classList.contains('open')) showMenu(false);
    if ((e.key==='/'||((e.metaKey||e.ctrlKey)&&e.key.toLowerCase()==='k')) &&
        !e.target.closest('input,textarea,select,[contenteditable]')) {
      e.preventDefault();openSearch();
    }
  });
})();

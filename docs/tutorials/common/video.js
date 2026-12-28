(() => {
  'use strict';
  const data = window.SSCA_TUTORIAL;
  const $ = id => document.getElementById(id);
  const observation = document.createElement('p');
  observation.className='observation';
  observation.hidden=true;
  observation.setAttribute('aria-live','polite');
  $('notice').after(observation);
  const params = new URLSearchParams(location.search);
  const video = $('video'), menu = $('chapters'), quality = $('quality');
  const languages = ['zh_cn','en_us'];
  let en = params.get('lang') === languages[1], page = -1;
  let state = {};
  try {
    const obj = JSON.parse(params.get('state') || '{}');
    if (obj && typeof obj === 'object') state = obj;
  } catch {}
  const tr = (zh,us) => en ? us : zh;
  const label = (id,zh,us) => { $(id).textContent = tr(zh,us); };
  const locale = () => languages[Number(en)];
  const text = lesson => lesson.text[locale()];
  const sound = new Audio('../common/button-click.ogg');
  sound.volume = .15;
  menu.setAttribute('tabindex','-1');
  const keys = {
    cast:['施法键','cast key'], switch:['切换法术键','switch spell key'],
    primary:['主技能键','primary skill'], secondary:['副技能键','secondary skill'],
    tertiary:['主动能力 3','active ability 3'], sneak:['潜行','sneak'], sprint:['疾跑','sprint'],
    jump:['跳跃','jump'], attack:['攻击','attack'], use:['使用','use']
  };
  const sizes = [...quality.options].map(o=>o.value);
  const hdBase = document.querySelector('meta[name="ssca-hd"]')?.content;
  let startupTimer;
  let preference;
  try { preference = localStorage.getItem('ssca.quality'); } catch {}
  const defaultSize = navigator.connection?.saveData ? '480p' : innerWidth<=690 ? '720p' : '1080p';
  quality.value = [preference, defaultSize].find(q=>sizes.includes(q)) || sizes[0];
  let otherView=false, revision=0, soundBlocked=false, resume=null, filtered=false;
  const everyPageHasVideo=data.lessons.every(lesson=>lesson.media);
  const matchesFilter=lesson=>everyPageHasVideo ? lesson.kind==='ACTIVE' : Boolean(lesson.media);
  const matchingCount=data.lessons.filter(matchesFilter).length;
  const hasFilter=!data.kind && data.form!=='ssc_addon:progression' &&
    matchingCount>0 && matchingCount<data.lessons.length;
  document.querySelector('.filters').hidden=!hasFilter;
  const hashId=()=>{
    try { return decodeURIComponent(location.hash.slice(1)); } catch { return ''; }
  };
  const current=()=>data.lessons[page];
  const sourceFor=q=>{
    const m=otherView?current().alternate:current().media;
    const file=m.slice(m.indexOf('/')+1);
    const parent=m.startsWith('shared/')?'../common/media/':m.startsWith('nest/')?'../orcafis-nest/media/':'media/';
    return parent+q+'/'+file;
  };
  function play() {
    const issued=revision;
    const result=video.play();
    if (result) result.catch(err=>{
      if (issued!==revision || err.name!=='NotAllowedError' || video.paused===false || video.hidden) return;
      soundBlocked=true;
      video.muted=true;
      video.play().catch(()=>{});
      describe();
    });
  }
  function loadVideo(preserve=false, fallback=false) {
    if (!current().media) return;
    const request = ++revision;
    clearTimeout(startupTimer);
    const level=quality.value;
    const hd=hdBase && ['4k','2k','1080p'].includes(level);
    const local=sourceFor(level)+'.mp4';
    const src=hd ? new URL(local,hdBase).href : local;
    $('retry').hidden=true;
    if (!fallback) {
      if (!preserve) resume = {at:0,playing:params.get('autoplay')!=='0',speed:video.playbackRate};
      else if (!resume) resume = {at:video.currentTime,playing:!video.paused&&!video.ended,speed:video.playbackRate};
    }
    video.pause();
    $('duration').textContent='';
    video.poster=sourceFor('4k')+'.jpg';
    video.onloadedmetadata=()=>{
      if (request!==revision) return;
      clearTimeout(startupTimer);
      $('duration').textContent=Number.isFinite(video.duration) ? Math.round(video.duration)+' s' : '';
      const intent=resume;
      resume=null;
      if (intent) {
        video.playbackRate=intent.speed;
        if (intent.at>0) video.currentTime=Math.min(intent.at,Math.max(0,video.duration-.04));
        if (intent.playing) play();
      }
    };
    function lowerQuality(timeout=false) {
      if (request!==revision) return;
      clearTimeout(startupTimer);
      // A network failure at the HD host should go straight to the local copy.
      const networkError=timeout || video.error?.code===2;
      const next=hd && networkError ? sizes.indexOf('720p') : sizes.indexOf(level)+1;
      if (next<sizes.length) {
        if (!resume) resume={at:video.currentTime,playing:!video.paused&&!video.ended,speed:video.playbackRate};
        quality.value=sizes[next];
        loadVideo(true,true);
      } else {
        label('retry','载入失败，点击重试','Could not load video. Retry');
        $('retry').hidden=false;
      }
    }
    video.onerror=()=>{ if(video.error) lowerQuality(); };
    if (hd) startupTimer=setTimeout(()=>lowerQuality(true),15000);
    video.src=src;
    video.load();
  }
  function replaceTokens(element,value,info) {
    element.replaceChildren();
    const parts=value.split(/\{(primary|secondary|tertiary|attack|use|sprint|jump|sneak|cast|switch)\}/);
    parts.forEach((part,i)=>{
      if (i%2===0) element.append(document.createTextNode(part));
      else {
        const key=document.createElement('kbd');
        const input=typeof info[part]==='string' ? info[part] : params.get(part);
        key.textContent=(input || keys[part][Number(en)]).slice(0,96);
        element.append(key);
      }
    });
  }
  function describe() {
    const lesson=current(), t=text(lesson), info=state[lesson.id] || {};
    const has=Boolean(lesson.media);
    const title=data.title[locale()];
    $('heading').textContent=title;
    $('pages').textContent=(page+1)+' / '+data.lessons.length;
    $('title').parentElement.dataset.position=(page+1)+'/'+data.lessons.length;
    document.title=t.title+' · '+title+' · SSCA Wiki';
    document.documentElement.lang=tr('zh-CN','en');
    label('lang','English','中文');
    label('wiki','全部教程','Guides');
    const webRoot=location.hostname==='127.0.0.1' && !location.pathname.includes('/tutorials/') ? 'https://shape-shifter-curse-addon.readthedocs.io/zh-cn/latest/' : '../../';
    const base=webRoot+(en?'en/':'');
    $('wiki').href=base+'videos/';
    $('article').href=base+data.article+'/';
    label('article','查资料','Guide');
    label('prev','上一页','Previous');
    label('toc','目录','Contents');
    label('next',page===visible().at(-1)?'回到首篇':'下一页',page===visible().at(-1)?'First':'Next');
    $('prev').disabled=page===visible()[0];
    const videoCount=data.lessons.filter(l=>l.media).length;
    label('all','全部 '+data.lessons.length,'All '+data.lessons.length);
    if (everyPageHasVideo) label('only-video','主动技能 '+matchingCount,'Active '+matchingCount);
    else label('only-video','视频 '+matchingCount,'Video '+matchingCount);
    $('all').setAttribute('aria-pressed',String(!filtered));
    $('only-video').setAttribute('aria-pressed',String(filtered));
    $('only-video').disabled=!hasFilter;
    $('duration').hidden=!has;
    $('related').hidden=has||!videoCount;
    if(!has&&videoCount){
      const section=$('related');
      section.replaceChildren();
      const h=document.createElement('h3');
      h.textContent=tr('这个形态的实机演示','Gameplay clips for this form');
      section.append(h);
      data.lessons.forEach((l,i)=>{
        if(!l.media)return;
        const a=document.createElement('a');
        a.href='#'+l.id;
        a.textContent='▶ '+text(l).title;
        a.onclick=e=>{e.preventDefault();select(i)};
        section.append(a);
      });
    }
    label('quality-label','清晰度','Quality');
    quality.setAttribute('aria-label',tr('清晰度','Video quality'));
    localizeDeck();
    muteLabel();
    label('how','如何触发','How to use');
    label('what','实际效果','Effect');
    label('tip','小提示','Tip');
    if(data.kind==='research'||data.kind==='nest'){
      label('how','操作步骤','Steps');label('what','检查结果','Result');
    }
    const kinds={ACTIVE:tr('主动技能','Active'),TRAIT:tr('特性','Trait'),PASSIVE:tr('被动','Passive')};
    $('tag').textContent=data.kind==='nest'?tr('家庭','Family'):data.form==='ssc_addon:progression'?tr('操作','Guide'):data.kind==='research'?tr('研究台','Research'):kinds[lesson.kind]||kinds.TRAIT;
    $('title').textContent=t.title;
    $('notice').textContent=[
      lesson.development ? tr('此功能从 '+lesson.development+' 开始提供。','Available starting with '+lesson.development+'.') : '',
      lesson.meter?tr('数值面板仅用于演示，读数来自游戏。','The readout is a teaching overlay using live game values.'):'',
      info.locked?tr('尚未解锁。可以先了解该能力。','Not yet unlocked. You can preview the ability here.'):'',
      Number.isFinite(info.cooldown)&&info.cooldown>0 ? tr('基础冷却 '+info.cooldown+' 秒','Base cooldown '+info.cooldown+' s'):'',
      soundBlocked&&video.muted&&has?tr('浏览器以静音播放。可用播放器音量键打开游戏音效。','Your browser muted playback. Unmute for game audio.'):''
    ].filter(Boolean).join(' · ');
    $('other-view').hidden=!lesson.alternate;
    if (lesson.angle==='water') label('other-view',otherView?'岸边':'水下',otherView?'Shore':'Dive');
    else if(lesson.alternate) label('other-view',otherView?'旁观视角':'本人视角',otherView?'Observer':'Player');
    const measured=lesson.observation?.[locale()];
    observation.hidden=!measured;
    observation.replaceChildren();
    if (measured) {
      const tag=document.createElement('strong');
      tag.textContent=tr('实测','In this clip');
      observation.append(tag,document.createTextNode(measured));
    }
    const camera = lesson.angle==='water' ? (otherView?tr('水下','Dive'):tr('岸边','Shore')) :
      lesson.view==='follow' ? tr('跟随视角','Follow camera') :
      otherView||lesson.view==='self' ? tr('本人视角','Player view') : tr('旁观视角','Observer view');
    $('view').textContent=has ? camera : tr('图文说明','Field notes');
    $('pick').hidden=$('enlarge').hidden=video.hidden=!has;
    $('graphic').hidden=has;
    if (!has) {
      $('art').src='../common/icons/'+lesson.icon;
      $('topic').textContent=t.title;
    }
    for(const k of ['trigger','effect','note'])replaceTokens($(k),t[k] || '',info);
    menu.setAttribute('aria-label',tr('目录','Contents'));
    menu.replaceChildren();
    data.lessons.forEach((l,i)=>{
      const a=document.createElement('a'),num=document.createElement('span'),badge=document.createElement('i');
      a.hidden=filtered&&!matchesFilter(l);
      a.href='#'+encodeURIComponent(l.id);
      num.textContent=String(i+1).padStart(2,'0');
      if (l.media) {
        badge.textContent='▶';badge.setAttribute('aria-label',tr('视频','Video'));
      }
      a.append(num,document.createTextNode(text(l).title),badge);
      if(i===page)a.setAttribute('aria-current','page');
      a.addEventListener('click',e=>{
        if (e.ctrlKey||e.shiftKey||e.metaKey) return;
        e.preventDefault(); select(i);
      });
      menu.append(a);
    });
    const item=menu.children[page];
    if(item.offsetTop<menu.scrollTop||item.offsetTop+item.offsetHeight>menu.clientHeight+menu.scrollTop)menu.scrollTop=item.offsetTop-80;
  }
  function visible(){
    return data.lessons.map((l,i)=>!filtered||matchesFilter(l)?i:-1).filter(i=>i>=0);
  }
  function step(amount){
    const indices=visible(), n=indices.indexOf(page)+amount;
    if(n>=0) select(indices[n%indices.length]);
  }
  $('all').onclick=()=>{filtered=false;describe();};
  $('only-video').onclick=()=>{if(!hasFilter)return;filtered=true;if(matchesFilter(current()))describe();else select(visible()[0]);};
  function hideMenu(){menu.classList.remove('open');$('toc').setAttribute('aria-expanded','false');}
  function select(index,push=true) {
    if (index<0 || index>=data.lessons.length) return;
    hideMenu();
    const changed=page!==index;
    if(changed && deck.classList.contains('expanded'))exitDeck();
    page=index;
    if(changed)otherView=false;
    if(!matchesFilter(current()))filtered=false;
    if(push && hashId()!==current().id)history.pushState(null,'','#'+encodeURIComponent(current().id));
    describe();
    if(changed) {
      if(current().media)loadVideo();
      else {
        ++revision;
        resume=null;
        video.onerror=video.onloadedmetadata=null;
        video.pause();video.removeAttribute('src');video.removeAttribute('poster');video.load();
        $('retry').hidden=true;
      }
      window.scrollTo(0,0);
    }
  }
  function fromLocation() {
    const hash=hashId()||params.get('lesson')||'';
    const key=data.aliases?.[hash] || hash;
    select(Math.max(0,data.lessons.findIndex(l=>l.id===key)),false);
  }
  $('other-view').onclick=()=>{
    if(!current().alternate)return;
    otherView=!otherView;
    describe();
    loadVideo(false);
  };
  quality.onchange=()=>{
    try { localStorage.setItem('ssca.quality',quality.value); } catch {}
    loadVideo(true);
  };
  $('retry').onclick=()=>loadVideo(false);
  $('prev').onclick=()=>step(-1);
  $('next').onclick=()=>step(1);
  $('lang').onclick=()=>{
    en=!en;
    params.set('lang',locale());
    history.replaceState(null,'',location.pathname+'?'+params+location.hash);
    describe();
  };
  $('toc').onclick=()=>{
    menu.classList.toggle('open');
    $('toc').setAttribute('aria-expanded',String(menu.classList.contains('open')));
    menu.children[page].focus();
  };
  // Keep the video element mounted when zooming or rotating the device.
  const deck=$('deck'), screen=$('screen'), pan=$('pan');
  let zoom=1, dx=0, dy=0, previousFocus;
  function zoomLayout() {
    const w=screen.clientWidth, h=screen.clientHeight;
    const vw=Math.min(w,h*16/9),vh=vw*9/16;
    const bound=(n,max)=>Math.min(Math.max(n,-max),max);
    dx=bound(dx,Math.max(0,(vw*zoom-w)/2));
    dy=bound(dy,Math.max(0,(vh*zoom-h)/2));
    video.style.transform=zoom===1?'':'translate('+dx+'px,'+dy+'px) scale('+zoom+')';
    pan.hidden=zoom===1;
    $('scale-down').disabled=zoom<=1;
    $('scale-up').disabled=zoom>=4;
    $('scale').textContent=String(Math.round(zoom*10)/10)+'×';
    video.controls=!deck.classList.contains('expanded');
  }
  function resizeBy(step) {
    const old=zoom;
    zoom=Math.max(1,Math.min(4,zoom+step));
    dx*=zoom/old;dy*=zoom/old;
    zoomLayout();
  }
  function playLabel(){
    label('watch',video.paused?'播放':'暂停',video.paused?'Play':'Pause');
  }
  function localizeDeck() {
    const expanded=deck.classList.contains('expanded');
    label('enlarge',expanded?'退出':'放大',expanded?'Close':'Expand');
    $('scale-up').setAttribute('aria-label',tr('放大画面','Zoom in'));
    $('scale-down').setAttribute('aria-label',tr('缩小画面','Zoom out'));
    $('position').setAttribute('aria-label',tr('播放进度','Seek'));
    $('enlarge').setAttribute('aria-expanded',String(expanded));
    $('scale').setAttribute('aria-label',tr('恢复原比例','Reset zoom'));
    if (matchMedia('(pointer:coarse)').matches) {
      label('pinch-hint','双指缩放，拖动画面查看细节','Pinch to zoom. Drag to move the view.');
    } else {
      label('pinch-hint','用滚轮缩放，拖动画面查看细节','Scroll to zoom. Drag to move the view.');
    }
    $('focus-title').textContent=text(current()).title;
    playLabel();
  }
  function shrink() {
    if(!deck.classList.contains('expanded'))return;
    zoom=1;dx=dy=0;pointers.clear();gesture=null;moved=false;
    deck.classList.remove('expanded');
    document.body.classList.remove('watching');
    document.querySelectorAll('header,aside,.caption,#notice,.observation,#notes,#related,footer').forEach(el=>el.inert=false);
    zoomLayout();localizeDeck();
    previousFocus?.focus({preventScroll:true});
  }
  function exitDeck() {
    if(document.fullscreenElement===deck)document.exitFullscreen().catch(shrink);
    shrink();
  }
  $('enlarge').onclick=()=>{
    if(deck.classList.contains('expanded')){exitDeck();return;}
    hideMenu();previousFocus=document.activeElement;
    deck.classList.add('expanded');
    document.body.classList.add('watching');
    document.querySelectorAll('header,aside,.caption,#notice,.observation,#notes,#related,footer').forEach(el=>el.inert=true);
    localizeDeck();zoomLayout();
    if(document.fullscreenEnabled && deck.requestFullscreen) {
      deck.requestFullscreen().then(zoomLayout).catch(()=>zoomLayout());
    }
    $('enlarge').focus({preventScroll:true});
  };
  document.addEventListener('fullscreenchange',()=>{
    if(!document.fullscreenElement)shrink();
    else zoomLayout();
  });
  $('scale-up').onclick=()=>resizeBy(.5);
  $('scale-down').onclick=()=>resizeBy(-.5);
  $('scale').onclick=()=>resizeBy(-4);
  const togglePlay=()=>video.paused?play():video.pause();
  $('watch').onclick=togglePlay;
  // Keep the midpoint of a two-finger gesture on the same part of the frame.
  // Prevent the browser from moving the page while the magnified frame
  // is being manipulated, including WebKit versions without full touch-action.
  screen.addEventListener('touchmove',event=>{
    if (deck.classList.contains('expanded') && (event.touches.length>1 || zoom>1) && event.cancelable) event.preventDefault();
  },{passive:false});
  const pointers=new Map();
  let gesture=null, moved=false;
  function pointerState() {
    const [a,b]=pointers.values();
    if (!a) return null;
    const r=screen.getBoundingClientRect();
    return {
      x:(b?(a.x+b.x)/2:a.x)-r.left-r.width/2,
      y:(b?(a.y+b.y)/2:a.y)-r.top-r.height/2,
      length:b?Math.max(1,Math.hypot(b.x-a.x,b.y-a.y)):0,
      dx,dy,zoom
    };
  }
  screen.addEventListener('pointerdown',e=>{
    if (!deck.classList.contains('expanded') || e.target.closest('button') || e.button!==0 || pointers.size>=2) return;
    if (!pointers.size) moved=false;
    pointers.set(e.pointerId,{x:e.clientX,y:e.clientY});
    screen.setPointerCapture(e.pointerId);
    gesture=pointerState();
    if (pointers.size>1) moved=true;
  });
  screen.addEventListener('pointermove',e=>{
    if (!pointers.has(e.pointerId) || !gesture) return;
    pointers.set(e.pointerId,{x:e.clientX,y:e.clientY});
    const next=pointerState();
    if (Math.hypot(next.x-gesture.x,next.y-gesture.y)>5) moved=true;
    if (gesture.length) {
      zoom=Math.min(4,Math.max(1,Math.round(gesture.zoom*next.length/gesture.length*100)/100));
    }
    if (zoom===1 && !gesture.length) return;
    const factor=zoom/gesture.zoom;
    dx=next.x-(gesture.x-gesture.dx)*factor;
    dy=next.y-(gesture.y-gesture.dy)*factor;
    zoomLayout();
  });
  function releasePointer(e) {
    if (!pointers.delete(e.pointerId)) return;
    gesture=pointerState();
  }
  for (const event of ['pointerup','pointercancel','lostpointercapture']) screen.addEventListener(event,releasePointer);
  screen.addEventListener('click',e=>{
    if (deck.classList.contains('expanded') && !moved && !e.target.closest('button')) togglePlay();
  });
  screen.addEventListener('wheel',e=>{
    if (!deck.classList.contains('expanded') || e.ctrlKey || e.metaKey) return;
    e.preventDefault();
    resizeBy(e.deltaY<0 ? .5 : -.5);
  },{passive:false});
  video.addEventListener('play',playLabel);
  video.addEventListener('pause',playLabel);
  video.addEventListener('timeupdate',()=>{
    if (Number.isFinite(video.duration) && video.duration) {
      const clock=s=>Math.floor(s/60)+':'+String(Math.floor(s%60)).padStart(2,'0');
      const time=clock(video.currentTime)+' / '+clock(video.duration);
      $('position').value=1000*video.currentTime/video.duration;
      $('position').setAttribute('aria-valuetext',time);
      $('elapsed').textContent=time;
    }
  });
  $('position').oninput=e=>{if(Number.isFinite(video.duration))video.currentTime=video.duration*Number(e.target.value)/1000;};
  $('speaker').onclick=()=>{
    video.muted=!video.muted;
    if(!video.volume)video.volume=.6;
  };
  function muteLabel(){
    const mute=video.muted||video.volume===0;
    label('speaker',mute?'开声音':'静音',mute?'Unmute':'Mute');
  }
  video.addEventListener('volumechange',muteLabel);
  if(window.ResizeObserver)new ResizeObserver(zoomLayout).observe(screen);
  else window.addEventListener('resize',zoomLayout);
  document.addEventListener('keydown',e=>{
    if(!deck.classList.contains('expanded'))return;
    if(e.key==='Escape'){exitDeck();return;}
    if(e.target.closest('input,select'))return;
    if(e.key===' ' && !e.target.closest('button')){e.preventDefault();togglePlay();}
    if(e.key==='+'||e.key==='=')resizeBy(.5);
    if(e.key==='-')resizeBy(-.5);
    if(e.key==='0')resizeBy(-4);
    if(zoom>1&&e.key.startsWith('Arrow')){
      dx+=e.key==='ArrowLeft'?40:e.key==='ArrowRight'?-40:0;
      dy+=e.key==='ArrowUp'?40:e.key==='ArrowDown'?-40:0;
      e.preventDefault();zoomLayout();
    }
  });
  video.onvolumechange=()=>{if(!video.muted&&soundBlocked){soundBlocked=false;describe();}};
  document.addEventListener('click',e=>{
    if(!menu.contains(e.target)&&e.target!==$('toc'))hideMenu();
    if (e.target.closest('.control,nav a')&&!video.muted){sound.currentTime=0;sound.play().catch(()=>{});}
  });
  addEventListener('keydown',e=>{
    if(deck.classList.contains('expanded'))return;
    if(e.key==='Escape')hideMenu();
    if(e.target.closest('video,select,input')||e.ctrlKey||e.altKey||e.metaKey)return;
    if (['ArrowLeft','PageUp','ArrowRight','PageDown'].includes(e.key)){
      e.preventDefault();
      step(['ArrowLeft','PageUp'].includes(e.key)?-1:1);
    }
  });
  addEventListener('popstate',hideMenu);
  addEventListener('hashchange',fromLocation);
  fromLocation();
})();

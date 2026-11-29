(() => {
  "use strict";
  const $=id=>document.getElementById(id), assets=window.BOUGH_ASSETS;
  const slots={mainhand:"主手",offhand:"副手",head:"头部",chest:"胸部",legs:"腿部",feet:"脚部"};
  const seed={mainhand:"iron_sword",offhand:"bow",head:"iron_helmet",chest:"iron_chestplate",legs:"iron_leggings",feet:"iron_boots"};
  const selected=Object.fromEntries(Object.entries(seed).map(([k,v])=>[k,"minecraft:"+v]));
  const groups=new Set(["sword","axe","bow","crossbow","shield","trident","block","tool","item","armor"].map(s=>"#"+s));
  const validId=s=>/^[a-z0-9_.-]+:[a-z0-9_./-]+$/.test(s);
  const neutral=()=>({position:[0,0,0],rotation:[0,0,0],scale:1});
  const blank=()=>({version:1,poses:{upright:{},feral:{}}});
  const storeKey="ssca.bough.equipment.v1";
  const openWings=location.hash==="#elytra" || document.body.dataset.item==="elytra";
  if(openWings)selected.chest="minecraft:elytra";
  const defaults=checked(assets.defaults);
  let config=blank(),pose="upright",slot=openWings?"chest":"mainhand",scope="exact",viewer,timer;
  function checked(raw) {
    if(raw?.version!==1||!raw.poses||typeof raw.poses!=="object"||Array.isArray(raw.poses))throw Error("无法识别配置版本");
    const clean=blank(),dict=x=>x&&typeof x==="object"&&!Array.isArray(x);
    for(const [p,ss] of Object.entries(raw.poses)){
      if(!Object.hasOwn(clean.poses,p)||!dict(ss))throw Error("姿态字段无效");
      for(const [s,items] of Object.entries(ss)) {
        if(!Object.hasOwn(slots,s)||!dict(items))throw Error("装备槽无效");
        clean.poses[p][s]={};
        for(const [id,t] of Object.entries(items)) {
          if(!(id==="*"||groups.has(id)||validId(id))||!dict(t))throw Error("物品标识无效");
          for(const [key,limit] of [["position",128],["rotation",360]])if(!Array.isArray(t[key])||t[key].length!==3||t[key].some(n=>!Number.isFinite(n)||Math.abs(n)>limit))throw Error("坐标超出范围");
          if(!Number.isFinite(t.scale)||t.scale<.05||t.scale>8)throw Error("缩放超出范围");
          clean.poses[p][s][id]={position:t.position.slice(),rotation:t.rotation.slice(),scale:t.scale};
        }
      }
    }
    return clean;
  }
  function tell(text){$("notice").textContent=text;$("notice").classList.add("show");clearTimeout(timer);timer=setTimeout(()=>$("notice").classList.remove("show"),4200);}
  try {const raw=localStorage.getItem(storeKey);if(raw)config=checked(JSON.parse(raw));} catch {tell("本地草稿无法读取，可重新导入资源包。");}
  function save(){try{localStorage.setItem(storeKey,JSON.stringify(config));$("saved").textContent="草稿已保存在本机";}catch{$("saved").textContent="当前浏览器无法保存，请导出";}}
  function key(){const item=assets.items[selected[slot]];return scope==="all"?"*":scope==="group"?"#"+item.category:scope==="custom"?$("custom").value.trim():selected[slot];}
  function mergedConfig() {
    const result=structuredClone(defaults);
    for(const [pose,slots] of Object.entries(config.poses))for(const [slot,entries] of Object.entries(slots))
      Object.assign(result.poses[pose][slot]??={},entries);
    return result;
  }
  function effective(){
    const k=key(), group="#"+assets.items[selected[slot]].category, entries={...defaults.poses[pose][slot],...config.poses[pose][slot]};
    return entries[k] || (scope!=="all" && entries[group]) || entries["*"] || neutral();
  }
  function wearingWings(){return slot==="chest" && selected[slot]==="minecraft:elytra";}
  function renderView(){if(viewer)viewer.set({pose,slot,source:assets.items[selected[slot]],wings:wearingWings(),
    action:$("wing-action").value,transform:effective(),leftHanded:$("left-hand").checked});}
  const fields=[];
  function makeControls(name,title,unit,min,max,step) {
    const fs=document.createElement("fieldset"),legend=document.createElement("legend");legend.textContent=title+" ";
    const hint=document.createElement("small");hint.textContent=unit;legend.append(hint);fs.append(legend);
    for(const [i,label] of (name==="scale"?["×"]:["X","Y","Z"]).entries()){
      const row=document.createElement("div");row.className="rowhead";
      const axis=document.createElement("span");axis.className="axis"+i;axis.textContent=label;row.append(axis);
      const range=document.createElement("input"),number=document.createElement("input");range.type="range";number.type="number";
      for(const input of [range,number]){input.min=min;input.max=max;input.step=step;input.setAttribute("aria-label",title+" "+label+(input===range?" 滑块":" 数值"));row.append(input);}
      function change(input) {
        const v=input.valueAsNumber,k=key();
        if(!Number.isFinite(v)||v<min||v>max||(!validId(k)&&!groups.has(k)&&k!=="*"))return;
        const next=structuredClone(effective());if(name==="scale")next.scale=v;else next[name][i]=v;
        (config.poses[pose][slot]??={})[k]=next;
        (input===range?number:range).value=v;save();renderView();$("reset").disabled=false;
      }
      range.oninput=()=>change(range);number.oninput=()=>change(number);number.onblur=()=>refresh();
      fields.push({name,i,range,number});fs.append(row);
    }
    $("controls").append(fs);
  }
  makeControls("position","位置","模型像素",-128,128,.25);makeControls("rotation","旋转","度",-360,360,1);makeControls("scale","缩放","倍率",.05,8,.05);
  function refresh(){
    const src=assets.items[selected[slot]],hand=slot.endsWith("hand"),k=key(),t=effective(),invalid=scope==="custom"&&!validId(k);
    $("slot-heading").textContent=slots[slot];$("custom-label").hidden=scope!=="custom";$("hand-label").hidden=pose==="feral"||!hand;
    $("wing-action-label").hidden=!wearingWings();
    $("target").textContent=invalid?"请输入完整的命名空间和物品 ID":scope==="custom"?k+" · 借用"+src.label+"预览":k;
    $("reset").disabled=!(config.poses[pose][slot]||{})[k];
    for(const {name,i,range,number} of fields){number.value=range.value=name==="scale"?t.scale:t[name][i];range.disabled=number.disabled=invalid;}
    for(const b of document.querySelectorAll("[data-pose]")) b.setAttribute("aria-pressed",b.dataset.pose===pose);
    for(const b of document.querySelectorAll("[data-slot]")) b.setAttribute("aria-pressed",b.dataset.slot===slot);
    const anchor=pose==="feral"&&hand?(slot==="mainhand"?"嘴部":"背部"):slots[slot];
    let posture=pose==="upright"?"站立":"趴下";
    if(wearingWings() && $("wing-action").value==="sneak")posture=pose==="feral"?"坐下":"站立潜行";
    if(wearingWings() && $("wing-action").value==="glide")posture+=" · 平飞展开";
    $("view-caption").textContent=posture+" / "+anchor+" · "+src.label;
    renderView();
  }
  function chooseSlot(next){
    slot=next;$("item").replaceChildren();
    for(const [id,src] of Object.entries(assets.items))if(slot.endsWith("hand")||src.slot===slot)$("item").add(new Option(src.label,id));
    $("item").value=selected[slot];refresh();
  }
  for(const [id,name] of Object.entries(slots)){
    const b=document.createElement("button"),icon=document.createElement("img");icon.className="sloticon";icon.alt="";
    const src=assets.items[selected[id]];icon.src=(src.held||src.flat||src).texture;
    b.dataset.slot=id;b.append(icon,document.createTextNode(name));b.onclick=()=>chooseSlot(id);$("slots").append(b);
  }
  $("item").onchange=e=>{selected[slot]=e.target.value;refresh();};$("scope").onchange=e=>{scope=e.target.value;refresh();};
  $("wing-action").onchange=refresh;
  $("custom").oninput=refresh;$("left-hand").onchange=refresh;
  for(const b of document.querySelectorAll("[data-pose]"))b.onclick=()=>{pose=b.dataset.pose;refresh();};
  $("camera").onclick=()=>viewer?.reset();$("axes").onclick=e=>{const on=e.currentTarget.getAttribute("aria-pressed")!=="true";e.currentTarget.setAttribute("aria-pressed",on);viewer?.axes(on);};
  $("reset").onclick=()=>{const entries=config.poses[pose][slot];if(entries){delete entries[key()];if(!Object.keys(entries).length)delete config.poses[pose][slot];save();refresh();}};
  $("export").onclick=()=>{const a=document.createElement("a"),url=URL.createObjectURL(BoughPack.zip(mergedConfig()));a.href=url;a.download="Bough-attachments.zip";a.click();setTimeout(()=>URL.revokeObjectURL(url),15000);tell("已导出 Bough-attachments.zip");};
  $("import").onclick=()=>$("file").click();$("file").onchange=async()=>{
    const file=$("file").files[0];if(!file)return;
    try{const incoming=checked(await BoughPack.read(file));config=incoming;save();refresh();tell("已载入配置");}catch(e){tell("导入失败 · "+e.message);}finally{$("file").value="";}
  };
  $("help").onclick=()=>$("instructions").showModal();$("close-help").onclick=()=>$("instructions").close();
  try{viewer=BoughViewer.create($("scene"));}catch(e){$("render-error").hidden=false;$("render-error").textContent=e.message;}
  chooseSlot(slot);
})();

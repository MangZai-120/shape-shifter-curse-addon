/* A Minecraft resource pack with two stored UTF-8 files. Opening file:// requires no web server. */
window.BoughPack = (() => {
  const encode = text => new TextEncoder().encode(text);
  const decode = data => new TextDecoder("utf-8", {fatal:true}).decode(data);
  const path = "assets/ssc_addon/bough_attachments.json";
  const table = Array.from({length:256}, (_,i) => {
    let crc = i;
    for (let k=0;k<8;k++) crc = crc & 1 ? (crc >>> 1) ^ 0xedb88320 : crc >>> 1;
    return crc >>> 0;
  });
  function crc32(data) {
    let crc = -1;
    for (const byte of data) crc = (crc >>> 8) ^ table[(crc ^ byte) & 255];
    return (crc ^ -1) >>> 0;
  }
  function header(length, fields) {
    const data = new Uint8Array(length), view = new DataView(data.buffer);
    for (const [offset,size,value] of fields) view["setUint"+size](offset,value,true);
    return data;
  }
  function zip(config) {
    const local = [], directory = [];
    let offset = 0, directoryLength = 0;
    for (const [name, content] of [["pack.mcmeta",JSON.stringify({pack:{pack_format:15,description:"树妖装备位置"}})],[path,JSON.stringify(config,null,2)]]) {
      const key=encode(name), data=encode(content), crc=crc32(data);
      const entry=header(30,[[0,32,0x04034b50],[4,16,20],[6,16,2048],[12,16,33],[14,32,crc],[18,32,data.length],[22,32,data.length],[26,16,key.length]]);
      local.push(entry,key,data);
      directory.push(header(46,[[0,32,0x02014b50],[4,16,20],[6,16,20],[8,16,2048],[14,16,33],[16,32,crc],[20,32,data.length],[24,32,data.length],[28,16,key.length],[42,32,offset]]),key);
      offset+=entry.length+key.length+data.length; directoryLength+=46+key.length;
    }
    return new Blob([...local,...directory,header(22,[[0,32,0x06054b50],[8,16,2],[10,16,2],[12,32,directoryLength],[16,32,offset]])],{type:"application/zip"});
  }
  async function read(file) {
    if (file.size>4*1024*1024) throw Error("配置文件超过 4 MB");
    const bytes=new Uint8Array(await file.arrayBuffer()), view=new DataView(bytes.buffer);
    if (view.byteLength<4 || view.getUint32(0,true)!==0x04034b50) return JSON.parse(decode(bytes).replace(/^\uFEFF/,""));
    let end=bytes.length-22;
    while (end>=0 && view.getUint32(end,true)!==0x06054b50) end--;
    if (end<0) throw Error("ZIP 目录缺失");
    let at=view.getUint32(end+16,true);
    for (let i=0;i<view.getUint16(end+10,true);i++) {
      if (view.getUint32(at,true)!==0x02014b50) throw Error("ZIP 目录无效");
      const nameLength=view.getUint16(at+28,true), name=decode(bytes.slice(at+46,at+46+nameLength));
      if (name===path) {
        const method=view.getUint16(at+10,true), loc=view.getUint32(at+42,true);
        if(view.getUint32(at+24,true)>1024*1024) throw Error("配置过大");
        const start=loc+30+view.getUint16(loc+26,true)+view.getUint16(loc+28,true);
        let content=bytes.slice(start,start+view.getUint32(at+20,true));
        if(method===8) content=new Uint8Array(await new Response(new Blob([content]).stream().pipeThrough(new DecompressionStream("deflate-raw"))).arrayBuffer());
        else if(method!==0) throw Error("不支持此 ZIP 压缩格式");
        if(crc32(content)!==view.getUint32(at+16,true)) throw Error("配置校验失败");
        return JSON.parse(decode(content));
      }
      at+=46+nameLength+view.getUint16(at+30,true)+view.getUint16(at+32,true);
    }
    throw Error("资源包中没有树妖位置配置");
  }
  return {zip,read};
})();

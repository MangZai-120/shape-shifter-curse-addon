/* Coordinates are in model pixels, Y up. Matrices use column vectors and column-major storage. */
window.BoughViewer = (() => {
  const rad=Math.PI/180, zero=[0,0,0], one=[1,1,1];
  const identity=()=>[1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1];
  function mul(a,b) {
    const c=new Array(16);
    for(let col=0;col<4;col++) for(let row=0;row<4;row++) {
      let n=0; for(let i=0;i<4;i++) n+=a[4*i+row]*b[4*col+i]; c[4*col+row]=n;
    }
    return c;
  }
  const chain=(...ms)=>ms.reduce(mul);
  function translate(x,y,z) {const m=identity();m.splice(12,3,x,y,z);return m;}
  function scale(x,y,z) {const m=identity();m[0]=x;m[5]=y;m[10]=z;return m;}
  function rotation(degrees,x,y,z) {
    const t=degrees*rad,c=Math.cos(t),s=Math.sin(t),v=1-c;
    return [c+x*x*v,y*x*v+z*s,z*x*v-y*s,0,x*y*v-z*s,c+y*y*v,z*y*v+x*s,0,x*z*v+y*s,y*z*v-x*s,c+z*z*v,0,0,0,0,1];
  }
  const rx=n=>rotation(n,1,0,0),ry=n=>rotation(n,0,1,0),rz=n=>rotation(n,0,0,1);
  const zyx=([x,y,z])=>chain(rz(z),ry(y),rx(x));
  function point(m,[x,y,z]) {return [0,1,2].map(i=>m[i]*x+m[4+i]*y+m[8+i]*z+m[12+i]);}
  const negate=v=>v.map(n=>-n);
  const geoPos=([x,y,z])=>[-x,y,z], geoRot=([x,y,z])=>[-x,-y,z];
  function cubeQuads(cube,mirror) {
    const [w,h,d]=cube.size, [x,y,z]=cube.origin, f=cube.inflate||0;
    const l=-x-w-f,r=-x+f,b=y-f,t=y+h+f,n=z-f,s=z+d+f;
    const vertices=[[l,b,n],[l,b,s],[l,t,n],[l,t,s],[r,t,n],[r,t,s],[r,b,n],[r,b,s]];
    const faces=[[3,2,0,1],[4,5,7,6],[2,4,6,0],[5,3,1,7],[3,5,4,2],[0,6,7,1]];
    const [u,v]=cube.uv, W=Math.floor(w),H=Math.floor(h),D=Math.floor(d);
    const rects=[[u+D+W,v+D,D,H],[u,v+D,D,H],[u+D,v+D,W,H],[u+D+W+D,v+D,W,H],[u+D,v,W,D],[u+D+W,v+D,W,-D]];
    return rects.map(([u,v,du,dv],i)=>{
      const face=faces[mirror && i<2 ? 1-i : i];
      const u1=mirror?u:u+du,u2=mirror?u+du:u;
      return {vertices:face.map(j=>vertices[j]),uv:[[u1,v],[u2,v],[u2,v+dv],[u1,v+dv]].map(([x,y])=>[x/BOUGH_ASSETS.geometry.description.texture_width,y/BOUGH_ASSETS.geometry.description.texture_height])};
    });
  }
  function append(mesh,quads,m) {
    for(const q of quads) {
      const v=q.vertices.map(p=>point(m,p));
      const a=v[1].map((n,i)=>n-v[0][i]),b=v[2].map((n,i)=>n-v[0][i]);
      const nx=a[1]*b[2]-a[2]*b[1],ny=a[2]*b[0]-a[0]*b[2],nz=a[0]*b[1]-a[1]*b[0],length=Math.hypot(nx,ny,nz);
      if(length<.00001) continue;
      const light=.78+.22*Math.abs((nx*.28+ny*.85+nz*.45)/length);
      for(const i of [0,1,2,0,2,3])mesh.push(...v[i],...q.uv[i],light);
    }
  }
  function tree(pose) {
    const mesh=[],frames={},sockets={},anim=BOUGH_ASSETS.poses[pose];
    for(const b of BOUGH_ASSETS.geometry.bones) {
      const a=anim[b.name]||{}, pivot=geoPos(b.pivot);
      const rot=(b.rotation||zero).map((x,i)=>x+(a.rotation||zero)[i]);
      const socket=chain(frames[b.parent]||identity(),translate(...geoPos(a.position||zero)),translate(...pivot),zyx(geoRot(rot)),scale(...(a.scale||one)));
      sockets[b.name]=socket;
      const frame=mul(socket,translate(...negate(pivot)));frames[b.name]=frame;
      for(const c of b.cubes||[]) {
        const pivot=geoPos(c.pivot||zero);
        const m=c.rotation?chain(frame,translate(...pivot),zyx(geoRot(c.rotation)),translate(...negate(pivot))):frame;
        append(mesh,cubeQuads(c,Boolean(c.mirror)),m);
      }
    }
    return {mesh,sockets};
  }
  function attachment(state,sockets) {
    const {pose,slot,source,transform,leftHanded}=state;
    const hand=["mainhand","offhand"].includes(slot);
    let mesh=source,anchor,mode,left=false;
    if(state.wings) {
      const hinge=point(sockets.UpBody,[0,9,7]);
      if(pose==="feral" && state.action!=="glide") hinge[1]-=1.25;
      anchor=translate(...hinge);
    } else if(!hand) anchor=translate(0,source.originHeight,0);
    else if(pose==="feral") {
      const mouth=slot==="mainhand";mode=mouth?"ground":"fixed";
      anchor=mul(sockets[mouth?"bough_mouth_item":"bough_back_item"],scale(...Array(3).fill(mouth?1.25:.8)));
      if(mouth) anchor=chain(anchor,translate(1,-2,1),rotation(42,Math.SQRT1_2,Math.SQRT1_2,0));
      mesh=source.flat||source.held||source;
    } else {
      left=slot==="mainhand"?leftHanded:!leftHanded;
      mode="thirdperson_"+(left?"left":"right")+"hand";
      // Vanilla BipedEntityModel ITEM pose, at rest with the small periodic arm bob omitted.
      anchor=chain(translate(0,24,0),rx(180),translate(left?5:-5,2,0),rx(-18),rx(-90),ry(180),translate(left?-1:1,2,-10));
      mesh=source.held||source;
    }
    const {position,rotation:r,scale:size}=transform;
    const pivot=chain(anchor,translate(...position),zyx(r));
    let model=mul(pivot,scale(size,size,size));
    if(hand) {
      const display=mesh.display[mode]||{},[tx,ty,tz]=display.translation||zero,[x,y,z]=display.rotation||zero;
      const side=left?-1:1;
      model=chain(model,translate(tx*side,ty,tz),rx(x),ry(y*side),rz(z*side),scale(...(display.scale||one)));
    }
    const vertices=[];
    if(state.wings) {
      const dorsal=Math.atan2(sockets.UpBody[10],sockets.UpBody[9])/rad;
      const mountPitch=pose==="feral"?dorsal-(state.action==="glide"?45:0):dorsal+23;
      model=mul(model,rx(mountPitch));
      // SSC 1.10.0 sets each ModelPart's pitch, yaw and roll. The WebGL mesh is Y-up.
      let [pitch,yaw,roll]=state.action==="glide"?[20,0,-90]:state.action==="sneak"?[40,5,-45]:[15,0,-15];
      if(pose==="feral"){pitch+=70;yaw+=45;roll+=70;}
      for(const [part,side] of [["left",1],["right",-1]]) {
        const wing=chain(model,translate(side*5,0,0),rz(-side*roll),ry(-side*yaw),rx(pitch));
        append(vertices,mesh.quads.filter(q=>q.part===part),wing);
      }
    } else append(vertices,mesh.quads,model);
    return {vertices,texture:mesh.texture,pivot};
  }
  function create(canvas) {
    const gl=canvas.getContext("webgl",{alpha:true,antialias:true,preserveDrawingBuffer:true});
    if(!gl) throw Error("浏览器未启用 WebGL。请打开硬件加速后重新加载。");
    const program=gl.createProgram();
    for(const [type,source] of [[gl.VERTEX_SHADER,"attribute vec3 p;attribute vec2 uv;attribute float light; uniform mat4 camera;varying vec2 tex;varying float shade;void main(){gl_Position=camera*vec4(p,1.0);tex=uv;shade=light;}"],[gl.FRAGMENT_SHADER,"precision mediump float;uniform sampler2D image;uniform vec4 tone;varying vec2 tex;varying float shade;void main(){vec4 c=texture2D(image,tex)*tone;if(c.a<0.14)discard;gl_FragColor=vec4(c.rgb*shade,c.a);}"]]) {
      const shader=gl.createShader(type);gl.shaderSource(shader,source);gl.compileShader(shader);
      if(!gl.getShaderParameter(shader,gl.COMPILE_STATUS))throw Error(gl.getShaderInfoLog(shader));gl.attachShader(program,shader);
    }
    gl.linkProgram(program);if(!gl.getProgramParameter(program,gl.LINK_STATUS))throw Error(gl.getProgramInfoLog(program));gl.useProgram(program);
    const camera=gl.getUniformLocation(program,"camera"),tone=gl.getUniformLocation(program,"tone");
    const buffer=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,buffer);
    for(const [name,size,off] of [["p",3,0],["uv",2,12],["light",1,20]]){const loc=gl.getAttribLocation(program,name);gl.enableVertexAttribArray(loc);gl.vertexAttribPointer(loc,size,gl.FLOAT,false,24,off);}
    gl.enable(gl.DEPTH_TEST);gl.depthFunc(gl.LEQUAL);gl.enable(gl.BLEND);gl.blendFunc(gl.SRC_ALPHA,gl.ONE_MINUS_SRC_ALPHA);
    const textures=new Map(),trees={},grid=[];
    for(let n=-80;n<=80;n+=4)for(const p of [[n,-.2,-80],[n,-.2,80],[-80,-.2,n],[80,-.2,n]])grid.push(...p,0,0,1);
    let pose,model,item,wingView=false,hasAxes=false,yaw=64,pitch=10,zoom=1,pan=[0,0],pointer,frame=0;
    function requestDraw(){if(!frame) frame=requestAnimationFrame(draw);}
    function texture(url) {
      if(textures.has(url)) return textures.get(url);
      const t=gl.createTexture();textures.set(url,t);gl.bindTexture(gl.TEXTURE_2D,t);
      gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.NEAREST);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MAG_FILTER,gl.NEAREST);
      for(const k of [gl.TEXTURE_WRAP_S,gl.TEXTURE_WRAP_T])gl.texParameteri(gl.TEXTURE_2D,k,gl.CLAMP_TO_EDGE);
      gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,1,1,0,gl.RGBA,gl.UNSIGNED_BYTE,new Uint8Array([255,255,255,url?0:255]));
      if(url){const img=new Image();img.onload=()=>{gl.bindTexture(gl.TEXTURE_2D,t);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,gl.RGBA,gl.UNSIGNED_BYTE,img);requestDraw();};img.src=url;}
      return t;
    }
    function batch(vertices,url,primitive,color) {
      gl.bindTexture(gl.TEXTURE_2D,texture(url));gl.uniform4fv(tone,color);
      gl.bufferData(gl.ARRAY_BUFFER,vertices instanceof Float32Array?vertices:new Float32Array(vertices),gl.DYNAMIC_DRAW);
      gl.drawArrays(primitive,0,vertices.length/6);
    }
    function draw() {
      frame=0;if(!item)return;
      const ratio=Math.min(devicePixelRatio||1,2),w=Math.max(1,Math.round(canvas.clientWidth*ratio)),h=Math.max(1,Math.round(canvas.clientHeight*ratio));
      if(canvas.width!==w||canvas.height!==h){canvas.width=w;canvas.height=h;}
      gl.viewport(0,0,w,h);gl.clearColor(0,0,0,0);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);
      const bounds=model.bounds,cy=(bounds.min[1]+bounds.max[1])/2,cz=(bounds.min[2]+bounds.max[2])/2;
      const half=Math.max((bounds.max[1]-bounds.min[1])*.68,Math.hypot(bounds.max[0]-bounds.min[0],bounds.max[2]-bounds.min[2])*.60*h/w,21)/zoom;
      const view=chain(scale(h/w/half,1/half,-1/220),translate(pan[0],pan[1],0),rx(pitch),ry(yaw),translate(0,-cy,-cz));
      gl.uniformMatrix4fv(camera,false,view);gl.depthMask(false);batch(grid,null,gl.LINES,[.42,.53,.40,.28]);gl.depthMask(true);
      batch(model.mesh,BOUGH_ASSETS.texture,gl.TRIANGLES,[1,1,1,1]);batch(item.vertices,item.texture,gl.TRIANGLES,[1,1,1,1]);
      if(hasAxes){gl.disable(gl.DEPTH_TEST);for(let i=0;i<3;i++){const axis=[0,0,0];axis[i]=6;
        batch([...point(item.pivot,zero),0,0,1,...point(item.pivot,axis),0,0,1],null,gl.LINES,[[.82,.15,.14,1],[.1,.55,.16,1],[.05,.36,.83,1]][i]);}gl.enable(gl.DEPTH_TEST);}
    }
    function set(state) {
      if(state.wings!==wingView){wingView=state.wings;reset();}
      let clip=state.pose;
      if(state.wings && state.action==="glide")clip="glide";
      if(state.wings && state.action==="sneak")clip=state.pose==="feral"?"sitting":"sneak";
      if(pose!==clip){pose=clip;if(!trees[pose]) {
        const m=tree(pose),min=[Infinity,Infinity,Infinity],max=negate(min);
        for(let i=0;i<m.mesh.length;i+=6)for(let a=0;a<3;a++){min[a]=Math.min(min[a],m.mesh[i+a]);max[a]=Math.max(max[a],m.mesh[i+a]);}
        m.mesh=new Float32Array(m.mesh);m.bounds={min,max};trees[pose]=m;
      }model=trees[pose];}
      item=attachment(state,model.sockets);item.vertices=new Float32Array(item.vertices);requestDraw();
    }
    const clamp=(n,a,b)=>Math.max(a,Math.min(b,n));
    function reset(){yaw=wingView?145:64;pitch=wingView?18:10;zoom=1;pan=[0,0];requestDraw();}
    canvas.onpointerdown=e=>{canvas.focus();pointer=[e.clientX,e.clientY];canvas.setPointerCapture(e.pointerId);};
    canvas.onpointermove=e=>{if(!pointer)return;const dx=e.clientX-pointer[0],dy=e.clientY-pointer[1];pointer=[e.clientX,e.clientY];
      if(e.shiftKey||e.buttons===2){pan[0]+=dx*.085/zoom;pan[1]-=dy*.085/zoom;}else{yaw+=dx*.48;pitch=clamp(pitch+dy*.38,-85,85);}requestDraw();};
    canvas.onpointerup=canvas.onpointercancel=()=>{pointer=null;};canvas.oncontextmenu=e=>e.preventDefault();
    canvas.addEventListener("wheel",e=>{e.preventDefault();zoom=clamp(zoom*Math.exp(-e.deltaY*.0015),.35,4);requestDraw();},{passive:false});
    canvas.onkeydown=e=>{const step=6;if(e.key==="ArrowLeft")yaw-=step;else if(e.key==="ArrowRight")yaw+=step;else if(e.key==="ArrowUp")pitch=clamp(pitch-step,-85,85);else if(e.key==="ArrowDown")pitch=clamp(pitch+step,-85,85);else if(["=","+"].includes(e.key))zoom=clamp(zoom*1.12,.35,4);else if(e.key==="-")zoom=clamp(zoom/1.12,.35,4);else return;e.preventDefault();requestDraw();};
    new ResizeObserver(requestDraw).observe(canvas);
    return {set,reset,axes(v){hasAxes=v;requestDraw();}};
  }
  return {create};
})();

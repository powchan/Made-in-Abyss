/* One colour per saved block, with a small brightness shift for the top face.
 * The selector and the magnification inset always read the original palette. */
(() => {
  const el = key => document.getElementById(key);
  if(!el('verticalSurvey')) return;
  const book=JSON.parse(el('directory').textContent);
  const survey=book.cutaway;
  const {axis,left,top,width:w,height:h,palette,pins}=survey;
  const map=el('profileMap'), zone=el('sampleGrid');
  const face=map.getContext('2d'), zoom=zone.getContext('2d');
  const cards=el('probeBands'), input=el('cutCoord'), height=el('cutHeight');
  const planes=Array.from(document.querySelectorAll('[data-cut]'));
  const shifts=Array.from(document.querySelectorAll('[data-offset]'));
  const sign=n=>String(n).replace('-','−');
  const clamp=(v,m)=>Math.min(m-1,Math.max(0,v));
  const lookup=survey.sections.map(record=>{
    const bytes=atob(record),out=new Uint8Array(w*h);
    let line=0;
    for(let i=0;i<bytes.length;i+=2) {
      const end=line+bytes.charCodeAt(i)+1;
      out.fill(bytes.charCodeAt(i+1),line,end);
      line=end;
    }
    if(line!==out.length)throw Error('Missing survey data');
    return out;
  });
  const colour=hex=>[hex>>16,(hex>>8)&255,hex&255];
  function ink(id) {
    const name=id.split(':')[1];
    if (name==='air') return null;
    if (name==='water')return 0x287c9c;
    if (/(ice|snow)$/.test(name)||name==='snow_block') return 0xeaf7fe;
    if (/cave_vines|_leaves|short_grass|_berry|_herb|lichen|^fern$|_vine|moss_block|grass_block/.test(name))return 0x71977e;
    if (/eternal_flower|_tulip|azure_bluet|mushroom$|_bud$/.test(name))return 0xe9aea0;
    if (/root|mushroom_stem|_log$|wood$/.test(name))return 0x886850;
    if (/dairakazura|_cap$/.test(name))return 0x92a168;
    if (/glass|lantern|lamp|froglight|shroomlight|glow/.test(name))return 0xffdc94;
    if (/amethyst|crying_obsidian|whorl_tissue|spiracle/.test(name))return 0xaa7f95;
    if (/whorl_rib|bone_block|hot_sinter/.test(name))return 0xdabfa7;
    if (/relic_bed|hatch|expedition_cache/.test(name))return 0xea6044;
    if (/copper|chain|cave_rope|wool|bookshelf|_glyph|_pillar|_mosaic|_tiles|_bricks|_planks|_weave|_fence/.test(name))return 0xb38458;
    if (name.endsWith('_ore'))return 0x9c8783;
    if (name==='bedrock')return 0x192938;
    if (name.includes('obsidian'))return 0x302f46;
    if (name.includes('blackstone'))return 0x3e4056;
    if (/deepslate|basalt/.test(name))return 0x3f505e;
    if (/dirt|dripstone|granite|podzol/.test(name))return 0x645958;
    if (/terracotta|sandstone/.test(name))return 0x795f54;
    if (name.includes('calcite')||name.includes('diorite'))return 0x72818b;
    if (name==='tuff')return 0x43565d;
    if (name.endsWith('_crag'))return 0x3c4c58;
    return 0x50616b;
  }
  const pigments=palette.map(ink).map(n=>n===null?null:colour(n));
  const open=palette.indexOf('minecraft:air');
  const sky=[0xffefcd,0xdce8e0,0xabcdbf,0xbccfda,0xc4d8d9,0x9fbfd4,0xe2c8ac,0x9c96af].map(colour);
  function paint(matrix) {
    const pic=face.createImageData(w,h);
    for(let y=0;y<h;y++) {
      const i=Math.floor(y/96),blend=(y%96)/96;
      const air=sky[i].map((v,k)=>v+(sky[i+1][k]-v)*blend);
      for(let x=0;x<w;x++) {
        const pos=y*w+x,block=matrix[pos],base=pigments[block];
        const c=base||air;
        const lift=base&&y>0&&matrix[pos-w]===open?24:0;
        const shade=base&&y+1<h&&matrix[pos+w]===open?10:0;
        const edge=!base&&((x>0&&matrix[pos-1]!==open)||(x<w-1&&matrix[pos+1]!==open))?15:0;
        for(let k=0;k<3;k++)pic.data[pos*4+k]=c[k]+lift-shade-edge;
        pic.data[pos*4+3]=255;
      }
    }
    return pic;
  }
  // Rendering is deferred until the reader opens this chapter.
  const start=pins[4];
  let mode=start[0],x=start[1]-left[mode],y=top-start[2];
  const atlas=[];
  const source=document.createElement('canvas');
  source.width=w; source.height=h;
  const area=source.getContext('2d');
  for(let i=0;i<7;i++) {
    const button=document.createElement('button');
    button.type='button';
    button.innerHTML='<b>'+book.roman[i]+'</b><small>'+book.names[i]+'</small>';
    button.title=book.names[i]+' · 查看'+survey.names[palette.indexOf('deepwell:'+pins[i][3])];
    button.setAttribute('aria-label',button.title);
    button.onclick=()=>place(...pins[i]);
    cards.append(button);
  }
  function redraw(dir) {
    mode=dir;
    const pic=atlas[mode] || (atlas[mode]=paint(lookup[mode]));
    area.putImageData(pic,0,0);
    face.putImageData(pic,0,0);
    face.setLineDash([4,5]);
    face.lineWidth=1;
    face.strokeStyle='rgba(247,248,236,.57)';
    face.beginPath();
    for(let j=1;j<7;j++){face.moveTo(0,96*j+.5);face.lineTo(w,96*j+.5);}
    face.stroke();
    face.lineDashOffset=4;
    face.strokeStyle='rgba(54,66,83,.57)';
    face.stroke();
    face.lineDashOffset=0;
    el('compassLine').textContent=mode?'北　→　南　 ·　X '+sign(axis[0]):'西　→　东　 ·　Z '+sign(axis[1]);
    el('cutAxis').textContent=mode?'Z':'X';
    input.min=String(left[mode]); input.max=String(left[mode]+w-1);
    planes.forEach((b,i)=>b.setAttribute('aria-pressed',String(i===mode)));
    shifts[0].textContent=(mode?'北':'西')+' 176 格';
    shifts[2].textContent=(mode?'南':'东')+' 176 格';
  }
  function place(dir,horizontal,level) {
    if(dir!==mode || !atlas[dir]) redraw(dir);
    x=clamp(Math.round(horizontal)-left[mode],w);
    y=clamp(top-Math.round(level),h);
    const tier=Math.floor(y/96), position=left[mode]+x;
    const X=mode?axis[0]:position,Z=mode?position:axis[1];
    const id=lookup[mode][x+w*y];
    input.value=position;
    height.value=top-y;
    el('sampleName').textContent=survey.names[id];
    el('samplePosition').textContent='X '+sign(X)+'   Y '+sign(top-y)+'   Z '+sign(Z);
    el('sampleCode').textContent=palette[id];
    el('sectionRoute').textContent='看'+book.names[tier]+'的走法 →';
    el('sectionRoute').href='#'+book.ids[tier];
    for (const [i,b] of Array.from(cards.children).entries()) b.setAttribute('aria-pressed',String(i===tier));
    shifts.forEach(b=>b.setAttribute('aria-pressed',String(position===axis[mode]+Number(b.dataset.offset))));
    const sx=100*(x+.5)/w+'%',sy=100*(y+.5)/h+'%';
    el('aimColumn').style.left=el('aimRing').style.left=sx;
    el('aimRow').style.top=el('aimRing').style.top=sy;
    zoom.fillStyle='#37434a';
    zoom.fillRect(0,0,49,23);
    zoom.imageSmoothingEnabled=false;
    zoom.drawImage(source,x-24,y-11,49,23,0,0,49,23);
    let gap=0,all=0;
    for(let i=0;i<h;i++) {
      if(lookup[mode][i*w+x]!==open)continue;
      if(gap===i)gap++;
      all++;
    }
    const note=gap<h?'到 Y '+sign(top-gap)+' 遇到'+survey.names[lookup[mode][x+w*gap]]+'。':'整列都是空气。';
    el('columnReading').textContent='从 Y 287 往下，连续 '+gap+' 格是空气，'+note+'这一列共有 '+all+' 格空气。';
  }
  for(const b of planes) b.onclick=()=>{
    const next=Number(b.dataset.cut);
    place(next,left[mode]+x-axis[mode]+axis[next],top-y);
  };
  for(const b of shifts) b.onclick=()=>place(mode,axis[mode]+Number(b.dataset.offset),top-y);
  for(const item of [input,height]) {
    const update=()=>{
      const value=item.valueAsNumber;
      if(!Number.isInteger(value) || !item.validity.valid) {
        item.value=item===input?left[mode]+x:top-y;
        return;
      }
      place(mode,item===input?value:left[mode]+x,item===height?value:top-y);
    };
    item.onchange=update;
    item.onkeydown=e=>{if(e.key==='Enter')update()};
  }
  map.onclick=e=>{
    const box=map.getBoundingClientRect();
    place(mode,left[mode]+Math.floor(w*(e.clientX-box.left)/box.width),top-Math.floor(h*(e.clientY-box.top)/box.height));
  };
  map.onkeydown=e=>{
    const step={ArrowUp:[0,1],ArrowDown:[0,-1],ArrowLeft:[-1,0],ArrowRight:[1,0]}[e.key];
    if(!step || e.ctrlKey || e.metaKey || e.altKey)return;
    e.preventDefault();
    const n=e.shiftKey?16:1;
    place(mode,left[mode]+x+n*step[0],top-y+n*step[1]);
  };
  let pending=null;
  el('seeCuts').addEventListener('click',()=>{
    const field=el('height');
    if(field.validity.valid && Number.isInteger(field.valueAsNumber))pending=field.valueAsNumber;
  });
  function show() {
    if(pending!==null) {
      place(mode,axis[mode],pending);
      pending=null;
    } else if(!atlas[mode]) place(mode,left[mode]+x,top-y);
  }
  document.addEventListener('showCutaway',show);
  if(!el('cutaway').hidden)show();
})();

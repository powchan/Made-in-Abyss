// Original low-resolution pixel art. Run "node tools/expedition-art.mjs" to rebuild all versions.
// No source artwork, game textures or third-party libraries are used.
import { mkdirSync, writeFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { deflateSync } from 'node:zlib'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '../src/main/resources/assets/deepwell')
const write = (name, bytes) => {
  mkdirSync(dirname(resolve(root, name)), {recursive:true})
  writeFileSync(resolve(root,name), bytes)
}
const json = (name,obj) => write(name + '.json',JSON.stringify(obj,null,2)+'\n')
const int = i => {const b=Buffer.alloc(4); b.writeUInt32BE(i>>>0); return b}
function chunk(type, data) {
  const b = Buffer.concat([Buffer.from(type),data])
  let c = -1
  for (const v of b) {
    c ^= v
    for (let j=0; j<8; j++) c = (c>>>1) ^ ((c&1) ? 0xedb88320 : 0)
  }
  return Buffer.concat([int(data.length),b,int(~c)])
}
function png(w,h,raw) {
  return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),
    chunk('IHDR', Buffer.concat([int(w),int(h),Buffer.from([8,6,0,0,0])])),
    chunk('IDAT', deflateSync(raw,{level:9})),chunk('IEND',Buffer.alloc(0))])
}
class Canvas {
  constructor(w=32,h=w) { this.w=w; this.h=h; this.raw=Buffer.alloc((w*4+1)*h) }
  dot(x,y,c) {
    x=Math.round(x); y=Math.round(y)
    if (x<0 || x>=this.w || y<0 || y>=this.h) return
    const n=(this.w*4+1)*y+x*4+1
    this.raw.writeUInt32BE(c==null ? 0 : ((c<<8)|255)>>>0, n)
  }
  fill(x,y,w,h,c) {
    for(let i=x;i<x+w;i++) for(let j=y;j<y+h;j++) this.dot(i,j,c)
  }
  disk(cx,cy,r,c) {
    for(let i=Math.floor(cx-r); i<=cx+r; i++) for(let j=Math.floor(cy-r); j<=cy+r; j++)
      if((i-cx)**2+(j-cy)**2<=r*r) this.dot(i,j,c)
  }
  line(x,y,u,v,c,width=1) {
    const steps=Math.ceil(Math.max(1,Math.abs(x-u),Math.abs(y-v)))
    for(let i=0;i<=steps;i++) this.disk(Math.round(x+(u-x)*i/steps),Math.round(y+(v-y)*i/steps),width*.5,c)
  }
  poly(points,color) {
    for(let j=0;j<this.h;j++) for(let i=0;i<this.w;i++) {
      let inside=false
      for(let n=0,m=points.length-1;n<points.length;m=n++) {
        const [x,y]=points[n], [u,v]=points[m]
        if ((j<y)!=(j<v) && i<(u-x)*(j-y)/(v-y)+x) inside=!inside
      }
      if(inside) this.dot(i,j,color)
    }
    for(let i=0;i<points.length;i++) this.line(...points[i],...points[(i+1)%points.length],color)
  }
  export(path) { write(path+'.png',png(this.w,this.h,this.raw)) }
}

const ink=0x151923, brass=[0x442939,0x86472e,0xc37738,0xefa84f,0xffd779,0xfff5be]
const aqua=[0x092933,0x10565e,0x168587,0x36c5b5,0x78f6d6,0xe5fff3]
const amethyst=[0x231a37,0x512c70,0x8650ac,0xad78e0,0xe8abff,0xffeeff]
const ochre=[0x4c2224,0x902f22,0xd2501d,0xf79531,0xffda69,0xfffccc]
const steel=[0x1b2835,0x2b3d4a,0x486373,0x75909a,0xafbec0,0xe8ece1]
function gem(c, x, y, w, h, p) {
  c.poly([[x,y-h],[x+w,y-1],[x,y+h],[x-w,y+1]],p[0])
  c.poly([[x,y-h+2],[x+w-1,y-1],[x,y+h-2],[x-w+1,y+1]],p[2])
  c.poly([[x,y-h+2],[x-1,y],[x-w+2,y+1]],p[4])
  c.poly([[x,y-h+2],[x+w-2,y-1],[x,y]],p[3])
  c.poly([[x-w+1,y+1],[x,y],[x,y+h-2]],p[3])
  c.line(x,y,x,y+h-3,p[4])
  c.line(x-w+2,y+1,x+1,y,p[5])
  c.dot(x-1,y-3,p[5])
}
function star(c,x,y,r,p) {
  for (let j=-r;j<=r;j++) for(let i=-r;i<=r;i++){
    let a=Math.abs(i),b=Math.abs(j)
    if(a+b>r || a*b>r*.67) continue
    c.dot(x+i,y+j,p[a+b<r*.5?5:4])
  }
}
function saveItem(c, id, hand=false) {
  c.export('textures/item/'+id)
  json('models/item/'+id,{parent:'minecraft:item/'+(hand?'handheld':'generated'),textures:{layer0:'deepwell:item/'+id}})
}
function meter() {
  const c=new Canvas()
  c.disk(16,5,5,ink); c.disk(16,5,4,brass[3]); c.disk(16,5,2,null)
  c.fill(11,5,10,5,ink); c.fill(12,6,8,3,brass[2])
  for(let i=12;i<=18;i+=2)c.fill(i,6,1,3,brass[4])
  const cx=15.5,cy=18
  c.disk(cx,cy,13.8,ink)
  for (let y=5;y<=31;y++) for(let x=2;x<30;x++) {
    const d=Math.hypot(x-cx,y-cy), t=(x-cx+y-cy)/14
    if(d<12.6)c.dot(x,y,brass[t<-.5?5:t<.3?3:t<.7?2:1])
    if(d<11)c.dot(x,y,brass[d<10?4:1])
    if(d<9.8)c.dot(x,y,aqua[d>8?1:0])
    if(d<8.2 && d>7)c.dot(x,y,aqua[2])
  }
  for(let k=0;k<12;k++) {
    const a=Math.PI*k/6
    c.line(cx+7*Math.cos(a),cy+7*Math.sin(a),cx+8.2*Math.cos(a),cy+8.2*Math.sin(a), k%3?brass[3]:brass[5])
  }
  c.poly([[22,10],[17,19],[14,17]],aqua[5])
  c.poly([[22,10],[18,19],[16,18]],aqua[3])
  c.poly([[10,25],[14,17],[17,19]],0xe85c3a)
  c.disk(16,18,2,brass[2]); c.disk(16,18,1.3,brass[5])
  c.line(10,14,12,12,aqua[5]); c.dot(13,12,aqua[4])
  return c
}
saveItem(meter(),'field_meter')
{
  const c=new Canvas()
  c.line(4,27,19,12,ink,7); c.line(4,27,19,12,brass[1],5)
  c.line(3,26,18,11,brass[3],2)
  for(let j=4;j<15;j+=3) c.line(j-2,29-j,j+2,33-j,steel[0],1)
  c.line(2,25,6,29,ink,4); c.line(2,25,6,29,brass[3],2); c.line(2,24,5,27,brass[5])
  c.poly([[7,13],[14,6],[24,16],[17,23],[12,22],[7,17]],ink)
  c.poly([[8,13],[14,8],[23,16],[17,22],[11,20]],steel[2])
  c.line(8,13,17,22,brass[2],3);c.line(8,12,16,20,brass[4])
  c.line(12,9,20,17,steel[4],2)
  c.disk(14,16,4,ink); c.disk(14,16,3,brass[3]);c.disk(14,16,2,aqua[2]);c.dot(13,15,aqua[5])
  c.poly([[12,8],[16,4],[30,0],[31,1],[27,15],[23,19]],ink)
  c.poly([[14,8],[17,5],[29,2],[26,14],[23,17]],aqua[2])
  c.poly([[14,8],[17,5],[29,2],[19,12]],aqua[4])
  c.line(16,6,28,3,aqua[5]);c.line(15,7,23,15,aqua[5])
  c.line(20,4,27,11,aqua[0],2); c.line(20,5,26,11,aqua[3])
  c.line(24,3,28,7,aqua[0]); c.line(23,4,27,8,aqua[5])
  c.line(12,7,24,19,ink,3); c.line(12,7,24,19,brass[3],2);c.line(12,6,22,16,brass[5])
  saveItem(c,'bedrock_drill',true)
}
{
  const c=new Canvas()
  c.poly([[3,18],[8,12],[12,20],[22,10],[29,8],[26,22],[15,29],[6,27]],aqua[0])
  c.poly([[5,18],[8,14],[14,25],[9,25]],aqua[3])
  c.poly([[16,25],[23,13],[27,11],[24,21]],aqua[4])
  c.line(18,25,25,20,aqua[2],2)
  gem(c,15,15,7,14,aqua)
  star(c,5,9,3,aqua)
  saveItem(c,'echo_flake')
}
{
  const c=new Canvas()
  c.poly([[3,13],[8,5],[23,5],[29,14],[16,30]],ink)
  c.poly([[5,13],[9,6],[22,6],[27,14],[16,28]],ochre[2])
  c.poly([[5,13],[9,6],[14,7],[10,13]],ochre[4])
  c.poly([[10,13],[15,6],[22,7],[20,13]],ochre[5])
  c.poly([[10,13],[20,13],[16,28]],ochre[3])
  c.line(5,13,26,13,ochre[4]); c.line(10,13,16,26,ochre[5])
  c.line(22,7,26,12,ochre[3]);star(c,24,6,4,brass)
  saveItem(c,'prism')
}
{
  const c=new Canvas()
  for (let k=0;k<8;k++) {
    let a=k*Math.PI/4
    c.line(16+9*Math.cos(a),16+9*Math.sin(a),16+13*Math.cos(a),16+13*Math.sin(a),amethyst[2],3)
  }
  c.disk(16,16,12,amethyst[0]); c.disk(16,16,10.5,amethyst[3]);c.disk(16,16,9,amethyst[1])
  c.disk(16,16,7,amethyst[2]);star(c,16,16,11,amethyst)
  c.disk(16,16,2,aqua[4]); c.dot(15,15,aqua[5])
  saveItem(c,'wellstar')
}
{
  const c=new Canvas()
  c.disk(16,5,5,ink);c.disk(16,5,4,brass[3]);c.disk(16,5,2,null)
  c.disk(16,26,5,ink); c.disk(16,26,4,amethyst[3]); c.disk(15,25,2,amethyst[5])
  c.poly([[4,26],[5,22],[8,19],[9,11],[13,7],[19,7],[23,11],[24,19],[27,22],[28,26]],ink)
  c.poly([[7,23],[10,19],[10,12],[14,8],[18,8],[22,12],[22,19],[25,23]],brass[2])
  c.poly([[9,20],[11,12],[14,9],[17,9],[16,20]],brass[4])
  c.fill(6,22,21,3,brass[3]);c.fill(6,22,21,1,brass[5]);c.fill(8,20,17,2,brass[0])
  gem(c,16,15,5,8,amethyst)
  star(c,25,5,3,brass)
  saveItem(c,'star_chime')
}
// Hand-painted ores with a different host rock for each depth.
function hash(x,y,t=0) {
  let v=(Math.imul(x+13,1597334677)^Math.imul(y+18,3812015801)^t)>>>0
  v=Math.imul((v^(v>>>16)),2246822507)
  return ((v^(v>>>13))>>>0)/4294967296
}
function tile(id,palette,crystal) {
  const c=new Canvas(16)
  for(let j=0;j<16;j++) for(let i=0;i<16;i++) {
    const r=.5*hash(i>>1,j>>1)+.3*hash(i,j)+.2*hash(i>>2,j>>1,3342)
    c.dot(i,j,palette[Math.floor(r*palette.length)])
  }
  if(crystal) {
    for(const [x,y,n] of [[4,4,1],[11,2,0],[13,9,0],[3,11,0],[8,10,1],[9,13,0]]){
      c.line(x-1,y+1,x+1+n,y-1-n,crystal[0],3)
      c.line(x-1,y+1,x+1+n,y-1-n,crystal[2],2)
      c.line(x-1,y,x+n,y-1-n,crystal[4])
      c.dot(x+n,y-1-n,crystal[5])
      c.dot(x+1,y+1,crystal[1])
    }
  }
  c.export('textures/block/'+id)
  json('models/block/'+id,{parent:'minecraft:block/cube_all',textures:{all:'deepwell:block/'+id}})
  json('models/item/'+id,{parent:'deepwell:block/'+id})
  json('blockstates/'+id,{variants:{'':{model:'deepwell:block/'+id}}})
}
tile('echo_ore',[0x505757,0x646a69,0x777a75,0x828681,0x92948b],aqua)
tile('prism_ore',[0x22212e,0x30303b,0x40414b,0x515460,0x636977],ochre)
tile('star_ore',[0x140f21,0x211c2d,0x282436,0x363144,0x403a51],amethyst)

function casing(c,tint=brass){
  for(let y=0;y<c.h;y++) for(let x=0;x<c.w;x++) {
    let d=Math.min(x,y,c.h-y-1,c.w-x-1)
    const q=hash(x>>1,y>>1)
    let col=steel[q<.1?2:1]
    if (d===0 || d===3) col=ink
    if (d===1) col=tint[(x===1 || y===1)?4:2]
    if (d===2) col=tint[(x===2 || y===2)?2:1]
    c.dot(x,y,col)
  }
  for (const sx of [3,c.w-4]) for(const sy of [3,c.h-4]){
    c.disk(sx,sy,2,ink);c.disk(sx,sy,1.4,tint[2]);c.dot(sx,sy,tint[5])
  }
}
function dial(id,p,tint,arrow) {
  const c=new Canvas(32)
  casing(c,tint)
  for(let y=0;y<32;y++) for(let x=0;x<32;x++) {
    const d=Math.hypot(x-15.5,y-15.5), a=Math.atan2(y-15.5,x-15.5)
    if(d<13.5) c.dot(x,y,ink)
    if(d<12.5) c.dot(x,y,tint[(x+y)<32?3:1])
    if(d<11.5) c.dot(x,y,p[0])
    if(d<10 && d>8.5 && Math.sin(a*8)>.1)c.dot(x,y,p[2])
    if(d<6.5 && d>5.5)c.dot(x,y,p[1])
  }
  if(arrow) {
    c.poly([[15,5],[25,17],[20,17],[20,25],[11,25],[11,17],[6,17]],ink)
    c.poly([[15,6],[23,16],[18,15],[18,24],[13,24],[13,15],[8,16]],p[3])
    c.poly([[15,6],[15,23],[13,23],[13,15],[8,16]],p[5])
    c.poly([[16,8],[22,15],[17,14],[16,21]],p[4])
    c.fill(13,20,6,2,p[0]);c.fill(13,23,6,1,p[5])
  }
  c.export('textures/block/'+id)
}
function relay(id,p,tint,off) {
  const name=id+(off?'_off':'')
  if(off){p=[0x1c2024,0x2e343d,0x454857,0x636779,0x777980,0x94999a]; tint=steel}
  dial(name+'_dial',p,tint,true)
  let c=new Canvas(16)
  for(let i=0;i<16;i++)for(let j=0;j<16;j++){
    let dist=Math.min(i,j,15-i,15-j)
    c.dot(i,j,dist<=1?tint[dist+1]:dist===2?ink:steel[1])
    if (i===3||i===12)c.dot(i,j,tint[2])
    if (j===5||j===10)c.dot(i,j,tint[3])
    if (i>3 && i<12 && j>5 && j<10)c.dot(i,j,p[(i===4 || i===11)?1:3])
    if (i===j&&i>5&&i<10)c.dot(i,j,p[5])
  }
  c.export('textures/block/'+name+'_side')
  c=new Canvas(16)
  for(let j=0;j<16;j++)for(let i=0;i<16;i++)c.dot(i,j,p[Math.min(5,1+(i%4)+(j%4===0?1:0))])
  c.export('textures/block/'+name+'_core')
  const textures={particle:'deepwell:block/'+name+'_side',side:'deepwell:block/'+name+'_side',
    dial:'deepwell:block/'+name+'_dial',core:'deepwell:block/'+name+'_core'}
  function box(from,to,wall='side',up='side',down='side') {
    const faces={}
    for(const face of ['north','east','west','south','up','down'])
      faces[face]={uv:[0,0,16,16],texture:'#'+(face==='up'?up:face==='down'?down:wall)}
    return {from,to,faces}
  }
  const elements=[box([1,0,1],[15,3,15]),box([3,3,3],[13,5,13]),box([5,5,5],[11,11,11],'core','core','core'),
    box([3,11,3],[13,12,13]),box([1,12,1],[15,15,15],'side','dial')]
  for (let x of [2,12]) for(let z of [2,12])elements.push(box([x,3,z],[x+2,12,z+2]))
  if(id==='deep_relay')for(let x of [1,13]) for(let z of [1,13])elements.push(box([x,14,z],[x+2,16,z+2],'core','core','core'))
  json('models/block/'+name,{parent:'minecraft:block/block',textures,elements})
}
for(const id of ['relay','deep_relay']){
  const variants={}
  for(let off of [false,true]){
    relay(id,id==='relay'?aqua:amethyst,brass,off)
    for(let [i,dir] of ['north','east','south','west'].entries())
      variants['facing='+dir+',powered='+off]={model:'deepwell:block/'+id+(off?'_off':''),y:90*i}
  }
  json('blockstates/'+id,{variants})
  json('models/item/'+id,{parent:'deepwell:block/'+id})
}

{
  const side=new Canvas()
  casing(side)
  side.fill(5,6,22,20,ink)
  for (let x=6;x<28;x+=5) {
    side.fill(x,8,3,16,brass[1]);side.fill(x,8,1,16,brass[4])
  }
  side.line(4,16,27,16,aqua[2],2)
  side.line(4,15,27,15,aqua[4])
  gem(side,16,16,8,12,aqua)
  side.export('textures/block/gate_side')
  const frames=16
  const strip=new Canvas(32,32*frames)
  for(let k=0;k<frames;k++) {
    const c=new Canvas()
    casing(c)
    for (let x=0;x<32;x++)for(let y=0;y<32;y++){
      const d=Math.hypot(x-15.5,y-15.5), a=Math.atan2(y-15.5,x-15.5)
      if(d<=14)c.dot(x,y,ink)
      if(d<=13)c.dot(x,y,brass[Math.cos(a+2.1)>.2?4:2])
      if (d>10 && d<=12 && Math.cos(a*12)<-.05)c.dot(x,y,aqua[0])
      if (d<=10) {
        let wave=Math.cos(3*a+1.22*d-k*Math.PI/8)
        let value=d<2?0:wave>.85?4:wave>.48?3:wave>0?2:1
        c.dot(x,y,aqua[value])
      }
      if(d<3.2)c.dot(x,y,ink)
    }
    for(let j=0;j<32;j++)c.raw.copy(strip.raw,(k*32+j)*129,j*129,(j+1)*129)
  }
  strip.export('textures/block/gate_top')
  write('textures/block/gate_top.png.mcmeta', JSON.stringify({animation:{frametime:3,interpolate:true}})+'\n')
  json('models/block/gate',{parent:'minecraft:block/cube_column',textures:{end:'deepwell:block/gate_top',side:'deepwell:block/gate_side'}})
  json('blockstates/gate',{variants:{'':{model:'deepwell:block/gate'}}})
}
{
  const c=new Canvas(80)
  for(let y=0;y<80;y++)for(let x=0;x<80;x++){
    const d=Math.hypot(x-39.5,y-39.5), a=Math.atan2(y-39.5,x-39.5)
    let color=0x101922
    if(d<39)color=brass[2]
    if(d<37)color=ink
    if(d<34)color=brass[4]
    if(d<32)color=aqua[0]
    if(d<30 && d>27 && Math.cos(a*24)>.6)color=aqua[3]
    if(d<24)color=aqua[Math.max(0,Math.round(1.7+1.4*Math.sin(3*a+d*.7)))]
    if(d<12)color=ink
    c.dot(x,y,color)
  }
  c.poly([[39,69],[24,29],[40,35],[55,29],[40,69]],ink)
  c.poly([[39,66],[26,31],[39,37],[53,31],[40,66]],brass[2])
  c.poly([[39,66],[26,31],[39,37]],brass[5])
  c.poly([[39,38],[52,32],[39,51]],brass[4])
  star(c,40,21,11,brass);c.export('icon')
}
export {Canvas,ink,brass,aqua,amethyst,ochre,steel,gem,star,json,write,root}

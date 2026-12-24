// All 1.1 assets are procedural, drawn in pixel space by the mod's own sprite generator.
// Run with Node, no network, image libraries or extracted textures.
import {Canvas,ink,brass as gold,aqua,amethyst as violet,ochre as fire,steel,gem,star,json} from './textures.mjs'
import './expedition-blocks.mjs'
import './station-models.mjs'
import './expedition-creatures.mjs'

const preview=new Canvas(320,320)
let cell=0
const pink=[0x34192c,0x712c49,0xaf4160,0xe87383,0xffb4b0,0xfff1d5]
const leaf=[0x192e2e,0x29513e,0x508446,0x85b84e,0xc7ee76,0xffffb5]
const snow=[0x1a2744,0x345481,0x568fc9,0x8ecae7,0xc7f3fd,0xf8ffff]
const bone=[0x372531,0x69433e,0xa87854,0xdfb788,0xffe4b4,0xffffe9]
function item(id,draw,held=false) {
  const c=new Canvas()
  draw(c)
  // A fine ink silhouette separates pale objects from both the recipe book and stone.
  const visible=(i,j)=>i>=0&&i<32&&j>=0&&j<32&&c.raw[129*j+i*4+4]>0
  const outline=[]
  for(let x=0;x<32;x++)for(let y=0;y<32;y++)
    if(!visible(x,y)&&(visible(x-1,y)||visible(x,y+1)||visible(x+1,y)||visible(x,y-1))) outline.push([x,y])
  for(const [x,y] of outline)c.dot(x,y,ink)
  c.export('textures/item/'+id)
  if(process.argv.includes('--preview')) {
    for(let x=0;x<32;x++)for(let y=0;y<32;y++) {
      const v=c.raw.readUInt32BE(y*129+x*4+1)
      preview.dot((cell%8)*40+4+x,Math.floor(cell/8)*40+4+y,(v&255)?v>>>8:0x394656)
    }
    cell++
  }
  json('models/item/'+id,{parent:'minecraft:item/'+(held?'handheld':'generated'),textures:{layer0:'deepwell:item/'+id}})
}
function tube(c,x,y,u,v,w,p){
  c.line(x,y,u,v,p[0],w+2);c.line(x,y,u,v,p[2],w)
  c.line(x-1,y-1,u-1,v-1,p[4],Math.max(1,w*.32))
}
function bead(c,x,y,r,p){
  c.disk(x,y,r,p[0]);c.disk(x,y,r-1,p[2]);c.disk(x-.5,y-1,r-1.7,p[3])
  c.disk(x-r*.25,y-r*.32,r*.28,p[4]); c.dot(x-r*.35,y-r*.36,p[5])
}
function ring(c,x,y,r,p){
  c.disk(x,y,r,p[0]);c.disk(x,y,r-1,p[2]);c.disk(x,y-1,r-2,p[4]);c.disk(x,y,r-3,p[0]);c.disk(x,y,r-4,null)
}
function plume(c,x,y,w,h,p){
  c.poly([[x,y],[x+w*.06,y-h*.54],[x+w*.28,y-h*.9],[x+w,y-h],[x+w*.74,y-h*.32]],p[1])
  c.poly([[x+Math.sign(w),y-2],[x+w*.24,y-h*.76],[x+w*.88,y-h*.92]],p[3])
  c.line(x+Math.sign(w),y-1,x+w*.8,y-h*.85,p[4])
}
for(const [n,[name,p]] of [['red',pink],['blue',snow],['moon',gold],['black',steel],['white',bone]].entries()){
  item(name+'_whistle',c=>{
    const tint=[fire,aqua,snow,violet,pink][n]
    ring(c,9,8,5,gold)
    tube(c,6,23,17,12,7,p)
    c.poly([[3,24],[7,20],[11,24],[7,28]],p[2]);c.line(4,23,9,28,p[4],2)
    c.line(6,22,10,26,p[0]);c.line(10,17,14,21,gold[3],2)
    bead(c,19,13,9,p)
    if(n===4){
      plume(c,17,14,-6,11,bone);plume(c,20,16,9,11,bone)
      c.poly([[16,15],[23,13],[24,23],[20,27],[16,21]],bone[4]);c.line(19,20,21,24,bone[2])
      c.fill(20,21,1,3,ink)
    }
    if(n===2){ c.disk(19,13,6,gold[5]);c.disk(21,11,5,p[1]);star(c,23,9,3,snow) }
    else {bead(c,19,13,5,n===4?pink:tint);c.disk(19,13,2,ink);c.dot(18,12,p[5])}
    for(let i=0;i<n;i++)c.fill(16+i*2,19,1,2,gold[5])
    c.dot(13,9,p[5]);c.dot(11,14,gold[5])
  })
}
item('pottery_shard',c=>{
  c.poly([[4,8],[22,4],[28,10],[21,17],[20,25],[9,28],[6,19]],bone[2])
  c.poly([[4,8],[22,4],[26,10],[18,17],[18,24],[9,26],[6,19]],bone[3])
  c.line(5,8,22,4,bone[5],2);c.line(6,12,25,8,aqua[1],3);c.line(6,11,24,7,aqua[3])
  c.line(10,15,14,21,pink[1],2);c.line(14,21,20,12,pink[1],2);c.dot(14,16,bone[5])
})
item('soft_fluff',c=>{
  for(const [x,y,r] of [[10,21,6],[19,21,7],[23,14,6],[12,13,8],[17,9,6]])bead(c,x,y,r,bone)
  c.disk(16,16,7,bone[4]);c.disk(14,14,4,bone[5]);plume(c,6,14,-2,9,bone)
  c.line(13,19,16,21,bone[3]);c.line(16,21,20,17,bone[3]);c.line(22,21,25,19,bone[5])
})
item('cliff_silk',c=>{
  tube(c,4,21,11,28,4,gold);tube(c,20,4,27,11,4,gold)
  for(let i=0;i<12;i++) {
    c.line(6+i,19-i,13+i,26-i,snow[i%3+2],3)
    c.line(6+i,18-i,9+i,21-i,snow[5])
  }
  c.line(17,23,23,25,snow[3],2);c.line(23,25,28,20,snow[5]);c.line(12,16,21,16,snow[1])
})
function vial(c,p) {
  c.fill(11,4,10,11,steel[1]); c.fill(13,5,6,11,steel[4])
  bead(c,16,20,10,snow); c.fill(12,10,8,5,snow[3])
  c.disk(16,20,8,p[2]); c.disk(16,19,7,p[3]); c.fill(9,14,15,4,snow[4]);c.line(10,18,22,16,p[5],2)
  c.fill(10,6,12,3,gold[2]);c.fill(11,6,10,1,bone[5]);c.fill(12,2,8,4,bone[2]);c.fill(12,2,8,1,gold[4])
  star(c,12,20,3,p)
}
item('cup_dew',c=>vial(c,pink))
item('sea_salt',c=>{
  gem(c,20,14,6,10,snow);gem(c,10,19,7,8,bone);gem(c,22,22,7,6,snow)
  star(c,9,16,4,snow);c.fill(3,26,4,2,bone[5]);c.fill(14,27,3,2,snow[4])
})
item('value_pearl',c=>{
  bead(c,16,16,12,pink);bead(c,16,16,9,gold)
  c.disk(16,15,6,gold[1]);c.disk(16,16,4,fire[3]); c.fill(15,12,2,7,bone[5]); star(c,10,9,5,bone)
})
item('venom_spine',c=>{
  c.poly([[3,28],[8,17],[26,4],[29,2],[19,20],[10,27]],pink[1])
  c.poly([[5,25],[9,17],[28,3],[16,19]],bone[4]); c.line(8,21,24,7,bone[5])
  c.line(9,17,13,23,pink[3],2);c.line(12,15,16,20,violet[2],2)
  bead(c,6,25,4,leaf);bead(c,23,21,3,leaf)
},true)
item('lantern_shell',c=>{
  c.poly([[2,20],[5,11],[12,5],[22,6],[29,14],[26,23],[16,27],[7,26]],aqua[1])
  for(let i=0;i<3;i++){
    const x=4+i*7
    c.poly([[x,20],[x+3,i===1?6:10],[x+7,i===1?7:14],[x+6,22],[x+3,25]],aqua[2+i%2])
    c.line(x+1,19,x+3,i===1?6:11,aqua[4],2);c.line(x+2,21,x+5,22,gold[4],2)
  }
  gem(c,16,14,4,6,fire)
})
item('primal_heart',c=>{
  for(let i=0;i<6;i++){let a=i*Math.PI/3;plume(c,16,16,13*Math.cos(a),14*Math.sin(a),i%2?gold:violet)}
  gem(c,16,16,10,13,violet);gem(c,16,16,6,9,fire);star(c,15,14,4,bone)
})
item('sealed_relic',c=>{
  c.poly([[5,11],[11,4],[21,3],[27,9],[25,24],[19,29],[7,25]],bone[1])
  c.poly([[5,11],[11,4],[19,4],[23,12],[15,24],[8,24]],bone[2])
  tube(c,6,9,24,22,3,gold);tube(c,9,24,23,7,3,bone);gem(c,15,16,6,7,aqua)
  c.fill(13,13,5,1,ink);c.fill(17,14,1,3,ink);c.fill(15,16,2,2,ink);c.dot(15,19,ink)
})
item('mail_balloon',c=>{
  c.line(8,13,13,26,gold[3]);c.line(24,13,19,26,gold[3]);c.line(16,12,16,25,bone[4])
  bead(c,16,10,9,bone)
  c.disk(16,10,7,bone[4]);c.disk(16,9,6,bone[5])
  for(let s of [-1,1]){
    c.line(16,2,16+s*5,9,pink[2],2);c.line(16+s*5,9,16+s*3,17,pink[3],2)
  }
  c.line(8,12,24,12,gold[2],2);gem(c,16,12,4,4,aqua)
  c.fill(11,23,11,7,bone[1]);c.fill(12,23,9,5,bone[4]);c.line(12,23,16,26,pink[2]);c.line(16,26,20,23,pink[2])
})
item('lantern_berry',c=>{
  c.line(16,12,22,3,bone[2],3);plume(c,17,11,-11,7,leaf);plume(c,18,11,10,4,leaf)
  bead(c,11,17,7,fire);bead(c,21,16,6,gold);bead(c,16,23,6,fire);star(c,12,16,3,bone)
})
for (const [n,name] of ['herb_soup','salt_stew','shell_chowder'].entries())item(name,c=>{
  const p=[pink,fire,aqua][n]
  c.poly([[3,14],[29,14],[26,23],[21,27],[11,27],[6,23]],bone[1])
  c.line(6,18,10,24,bone[3],3);c.line(10,25,20,25,bone[2],2)
  for(let y=10;y<21;y++)for(let x=2;x<30;x++){
    const q=(x-15.5)**2/170+(y-15)**2/27
    if(q<=1)c.dot(x,y,q>.72?gold[4]:p[2+(x*y%3)])
  }
  for(let i=0;i<3;i++)c.fill(8+6*i,14-i%2,4,3,[leaf,gold,bone][(n+i)%3][4])
  c.line(12,9,10,6,bone[4]);c.line(10,6,13,3,bone[5]);c.line(19,8,17,5,bone[5])
})
for (const name of ['leafear','spineback','lantern_claw'])
  json('models/item/'+name+'_spawn_egg',{parent:'minecraft:item/template_spawn_egg'})

// Two finds in each layer, in the order used by the in-game catalogue.
item('star_compass',c=>{
  ring(c,21,6,5,gold)
  bead(c,15,17,12,gold);c.disk(15,17,9,aqua[0])
  for(let i=0;i<8;i++){
    const a=i*Math.PI/4
    c.line(15+6*Math.cos(a),17+6*Math.sin(a),15+8*Math.cos(a),17+8*Math.sin(a),gold[4])
  }
  c.poly([[21,9],[17,19],[13,15]],pink[3]);c.poly([[9,25],[17,19],[13,15]],snow[4])
  bead(c,15,17,3,gold);star(c,7,9,3,bone)
})
item('ember_lens',c=>{
  tube(c,5,27,15,17,5,bone);c.line(4,25,7,28,gold[4],2)
  bead(c,19,12,10,steel);bead(c,19,12,8,fire);star(c,17,10,5,gold)
  star(c,26,23,3,fire);c.fill(25,4,2,2,fire[5])
},true)
item('wind_mantle',c=>{
  c.poly([[3,10],[11,4],[21,4],[29,11],[25,23],[18,27],[15,23],[8,29],[4,23]],aqua[0])
  c.poly([[5,12],[11,6],[13,13],[7,25]],aqua[2]);c.poly([[13,12],[20,6],[26,10],[25,22],[18,25]],aqua[3])
  c.poly([[20,10],[20,20],[24,21],[23,10]],aqua[2])
  for(let s of [-1,1]){plume(c,16,14,12*s,9,leaf);c.line(16,14,16+s*10,9,gold[4],2)}
  gem(c,16,13,4,5,gold);c.line(18,17,20,24,bone[4])
})
item('silk_spindle',c=>{
  tube(c,4,27,26,5,3,steel)
  for(let i=0;i<7;i++)c.line(8+i,18-i,13+i,23-i,snow[2+i%4],3)
  tube(c,11,8,22,19,4,gold);tube(c,6,17,14,25,3,gold)
  gem(c,22,9,6,6,violet);c.line(17,22,25,26,bone[5]);c.line(25,26,29,20,bone[4])
})
item('cliff_hook',c=>{
  c.line(2,29,11,19,gold[1],3);c.line(2,29,11,19,gold[4])
  tube(c,9,23,23,9,4,steel)
  c.poly([[12,3],[25,5],[28,8],[29,20],[24,16],[24,10],[20,7],[13,8],[8,12]],steel[1])
  c.line(12,4,24,6,steel[5],2);c.line(25,7,28,17,steel[3],2)
  c.line(10,18,15,23,gold[4],2);ring(c,8,23,5,gold);gem(c,22,9,3,4,fire)
},true)
item('sounding_pick',c=>{
  tube(c,5,27,23,7,4,bone)
  c.poly([[5,4],[15,3],[25,7],[29,18],[27,23],[21,12],[12,8]],steel[2])
  c.line(5,4,15,4,snow[5],2);c.line(16,4,24,8,snow[3],2);c.line(24,8,28,18,steel[3],2)
  gem(c,21,10,5,6,fire);c.line(5,20,11,25,gold[4],2);star(c,10,11,3,snow)
},true)
item('thorn_salve',c=>{
  vial(c,leaf);plume(c,17,11,10,9,pink);plume(c,13,11,-10,7,pink)
  c.fill(14,15,4,10,bone[5]);c.fill(11,18,10,4,bone[5]);c.fill(15,16,2,8,pink[2]);c.fill(12,19,8,2,pink[2])
})
item('ward_shell',c=>{
  c.poly([[4,8],[16,3],[28,8],[26,20],[16,29],[6,20]],gold[2])
  c.poly([[6,9],[16,5],[26,9],[24,19],[16,26],[8,19]],pink[1])
  c.poly([[7,10],[16,6],[16,25],[9,19]],pink[3])
  c.line(6,8,16,4,gold[5],2);c.line(16,4,26,8,gold[4],2)
  gem(c,16,15,7,9,bone);gem(c,16,15,4,6,pink)
})
item('tide_lung',c=>{
  ring(c,16,14,12,aqua)
  for(let i=0;i<2;i++){const x=9+14*i;bead(c,x,14,7,gold);bead(c,x,14,5,snow);tube(c,x,21,16,26,3,aqua)}
  c.fill(11,22,11,6,steel[0]);for(let i=0;i<5;i++)c.fill(12+2*i,23,1,4,gold[4])
  gem(c,16,8,4,5,aqua)
})
item('frost_eye',c=>{
  c.poly([[2,17],[9,8],[23,7],[29,15],[22,23],[10,24]],snow[2])
  c.poly([[3,17],[10,11],[22,10],[28,15],[21,21],[11,22]],bone[5])
  bead(c,16,16,8,snow);c.poly([[16,10],[19,16],[16,22],[13,16]],ink)
  for(let x of [8,16,24]){c.line(x,10,x+1,4,aqua[3],2);c.line(x-2,22,x,27,snow[4],2)}
  star(c,13,14,3,snow)
})
item('fate_mirror',c=>{
  tube(c,7,27,14,18,5,gold);bead(c,18,12,10,gold);bead(c,18,12,8,violet)
  c.line(13,15,20,7,snow[5],2);c.line(16,18,23,10,snow[4])
  gem(c,11,21,4,5,pink);star(c,24,7,4,bone)
})
item('life_stone',c=>{
  c.poly([[3,9],[10,4],[16,8],[23,4],[28,10],[26,18],[15,29],[6,21]],bone[1])
  c.poly([[4,10],[10,6],[16,10],[23,6],[27,11],[24,18],[15,27],[6,19]],bone[4])
  c.line(6,12,10,7,bone[5],3);c.line(13,14,16,10,pink[2]);c.line(16,10,21,13,pink[2])
  c.line(6,13,13,20,bone[2],2);c.line(25,12,18,20,bone[2],2)
  gem(c,16,16,5,7,pink);star(c,15,14,3,bone)
})
item('sun_cannon',c=>{
  tube(c,5,26,23,8,6,steel);tube(c,6,21,11,26,3,gold)
  c.poly([[6,13],[23,3],[28,8],[18,24],[12,21]],gold[1])
  c.line(8,13,24,4,gold[4],3);c.line(17,22,27,8,gold[3],3);c.line(21,4,28,10,steel[4],3)
  bead(c,15,15,6,fire);star(c,15,15,4,gold);star(c,27,5,4,gold)
},true)
item('soul_lamp',c=>{
  ring(c,16,7,5,gold);bead(c,16,17,10,steel);bead(c,16,17,8,violet)
  plume(c,14,22,5,12,aqua);star(c,16,16,4,snow)
  for(let x of [9,23])c.line(x,11,x,24,gold[3],2)
  tube(c,9,10,23,10,3,gold);tube(c,9,25,23,25,3,gold);gem(c,16,25,4,4,aqua)
})
item('abyss_crown',c=>{
  c.poly([[3,8],[10,14],[16,3],[22,14],[29,8],[26,24],[16,28],[6,24]],gold[1])
  c.poly([[4,10],[11,16],[16,6],[21,16],[28,10],[25,23],[16,25],[7,23]],gold[3])
  c.line(7,21,16,24,gold[5],2);c.line(16,24,25,21,gold[5],2)
  for (const x of [7,25])gem(c,x,16,3,4,aqua)
  gem(c,16,16,6,10,violet);star(c,15,15,4,bone)
})
for(const [id,p] of [['deprivation',steel],['hollowing',pink],['blessing',gold]]){
  const c=new Canvas(18)
  c.disk(9,9,8,p[0]);c.disk(9,9,7,p[2]);c.disk(9,9,6,p[0])
  if(id==='blessing'){star(c,9,9,7,gold);gem(c,9,9,3,4,aqua)}
  else if(id==='deprivation'){c.line(4,8,9,11,p[4],2);c.line(9,11,14,8,p[4],2);c.line(4,14,14,4,p[3],2)}
  else {c.disk(9,8,5,bone[4]);c.disk(7,8,2,p[0]);c.disk(11,8,2,p[0]);c.line(9,10,9,14,p[3])}
  c.export('textures/mob_effect/'+id)
}
if(process.argv.includes('--preview'))preview.export('../../../../../.cache/expedition-icons')

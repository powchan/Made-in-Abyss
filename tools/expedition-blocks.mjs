import {Canvas,ink,brass as gold,steel,aqua,amethyst as purple,ochre as amber,gem,star,json} from './textures.mjs'
const chalk=[0x3f3837,0x635850,0x928472,0xb3a58c,0xd2c4a6,0xf4e7c4]
const cedar=[0x28232d,0x452f35,0x713d37,0x925440,0xb47451,0xe5a46a]
const rose=[0x34182d,0x703449,0xa94666,0xea8095,0xffbfb0,0xfff3d8]
const mint=[0x162d30,0x234843,0x3d7b58,0x84ad5c,0xb5dc73,0xe6ff97]
const ice=[0x21394b,0x375a6e,0x61899a,0x8cc3c7,0xb6e3de,0xe4ffed]
const layers=['rim','forest','fault','goblets','sea','city','vortex']
const clamp=(v,l=0,h=255)=>Math.max(l,Math.min(h,Math.round(v)))
const tone=(c,n)=>[16,8,0].reduce((val,s)=>val|(clamp(((c>>s)&255)+n)<<s),0)
let seed = 6740931
function rand(n){seed=(Math.imul(seed,1103515245)+12345)>>>0;return Math.floor((seed/4294967296)*n)}
const path=id=>'deepwell:block/'+id
const tex=(id,c)=>c.export('textures/block/'+id)
const model=(id,parent,texs,extra={})=>json('models/block/'+id,{parent:'minecraft:block/'+parent,textures:texs,...extra})
const item=id=>json('models/item/'+id,{parent:path(id)})
const sprite=(id,tex=id)=>json('models/item/'+id,{parent:'minecraft:item/generated',textures:{layer0:path(tex)}})
const state=(id,variants={'':{model:path(id)}})=>json('blockstates/'+id,{variants})
const cube=(id,c)=>{tex(id,c);model(id,'cube_all',{all:path(id)});state(id);item(id)}
function noise(p,mode=2,width=16) {
  const c=new Canvas(width)
  for(let y=0;y<width;y++)for(let x=0;x<width;x++)
    c.dot(x,y,tone(p[mode],rand(19)-9+8*Math.sin(Math.floor(x/2)*2+Math.floor(y/2)*5)))
  return c
}
function brick(p,size,plank=false){
  const c=new Canvas(16)
  for(let y=0;y<16;y++)for(let x=0;x<16;x++){
    const dx=(x+((y>>2)%2)*5)%size, dy=y%4
    const shade=dy===3||dx===size-1 ? 1:dy===0 || dx===0 ? 3 : 2
    c.dot(x,y,tone(p[shade],(rand(19)-9)+(plank ? 8*Math.sin(x*.8+dy*2) : rand(9)-4)))
  }
  return c
}
function frame(c,p,inset=0){
  const a=inset,b=15-a
  c.line(a,a,b,a,p[4]);c.line(a,a,a,b,p[3]);c.line(a,b,b,b,p[1]);c.line(b,a,b,b,p[0])
}
function mark(c,p) {
  for(let s of [-1,1]){
    c.line(7.5+s*5,5,7.5+s,10,p[1],2)
    c.line(7.5+s*5,4,7.5+s,9,p[4]);c.line(7.5+s*3,4,7.5+s,6,p[3])
  }
  c.fill(7,3,2,2,p[5]);c.fill(7,9,2,4,p[3]);c.fill(7,12,2,1,p[5])
}
{
  const c=noise(chalk,3)
  frame(c,chalk);mark(c,steel);c.line(3,13,5,13,chalk[2]);c.line(11,2,13,2,chalk[2])
  cube('prayer_stone',c)
}
for(const [id,base,trim,detail] of [['engraved_stone',steel,steel,aqua],['sun_tile',chalk,gold,gold],['gold_inlay',cedar,gold,gold],['beacon_lamp',aqua,gold,amber]]){
  const c=noise(base,id==='beacon_lamp'?4:2)
  frame(c,trim)
  if(id==='engraved_stone')mark(c,detail)
  else if(id==='beacon_lamp'){
    c.fill(2,2,12,12,aqua[4]);c.fill(3,3,10,10,aqua[5])
    for(let i of [2,12]){c.fill(i,0,2,16,gold[2]);c.fill(0,i,16,2,gold[2])}
    gem(c,8,8,5,6,amber);star(c,7,7,3,gold)
  }else{
    for(let i of [1,13])for(let j of [1,13])c.fill(i,j,2,2,trim[4])
    c.poly([[7,1],[14,7],[8,14],[1,8]],trim[2])
    c.poly([[7,2],[13,7],[8,13],[2,8]],trim[4])
    c.poly([[7,4],[11,7],[8,11],[4,8]],base[1]);c.fill(7,7,2,2,detail[5])
    if(id==='gold_inlay') {
      c.fill(0,6,16,3,gold[3]);c.fill(6,0,3,16,gold[3]);gem(c,7,7,4,5,aqua)
    }
  }
  cube(id,c)
}
cube('shell_bricks',brick(ice,8))
{
  const c=noise(ice,2)
  for(let i=0;i<14;i++){let x=rand(16),y=rand(16);c.fill(x,y,2+rand(3),2+rand(3),ice[3+rand(2)]);c.dot(x,y,ice[5])}
  star(c,9,6,4,ice);cube('salt_rock',c)
}
cube('inverted_planks',brick(cedar,16,true))
{
  const side=new Canvas(16), end=noise(cedar,4)
  for(let x=0;x<16;x++) for(let y=0;y<16;y++){
    const v=(x+Math.round(Math.sin(y*.5+x)))%6
    side.dot(x,y,tone(cedar[1+(v>1?1:0)+(v>3?1:0)],rand(19)-9))
    const d=Math.max(Math.abs(x-7.5),Math.abs(y-7.5))
    end.dot(x,y,tone(cedar[d>6?1:d%2<1?3:4],rand(17)-8))
  }
  tex('inverted_log',side);tex('inverted_log_top',end)
  for(let h of [false,true])model('inverted_log'+(h?'_horizontal':''),'cube_column'+(h?'_horizontal':''),{end:path('inverted_log_top'),side:path('inverted_log')})
  state('inverted_log',{'axis=x':{model:path('inverted_log_horizontal'),x:90,y:90},'axis=y':{model:path('inverted_log')},'axis=z':{model:path('inverted_log_horizontal'),x:90}})
  item('inverted_log')
}
// A solar crest or crescent sits in a different sediment matrix for each stratum.
for(let i=0;i<7;i++){
  const layer=layers[i], id='relic_bed_'+layer, p=[mint,aqua,amber,rose,ice,gold,purple][i], vars={}
  const ground=noise([chalk,cedar,steel,chalk,ice,cedar,steel][i],2)
  for(let j=0;j<39;j++){
    const x=rand(16),y=rand(16)
    ground.fill(x,y,1+rand(3),1+rand(2),tone(p[rand(2)+1],rand(35)-17))
  }
  for(let j=0;j<4;j++){
    let x=j%2?14:1,y=j<2?1:14
    ground.fill(x-1,y-1,3,3,p[1]);ground.dot(x,y,p[5])
  }
  for(const moon of [false,true])for(let stage=0;stage<3;stage++){
    const c=new Canvas(16);c.raw=Buffer.from(ground.raw)
    const r=4+stage
    c.disk(7.5,7.5,r+1,p[0])
    c.disk(7.5,7.5,r,p[3+stage])
    if(moon)c.disk(9,6,r-1,p[0])
    else {c.disk(7.5,7.5,r-1,p[1]);star(c,8,8,stage+3,p)}
    if(stage>=1)c.line(0,10,5,stage===2?7:9,p[4])
    if(stage===2){c.line(11,7,15,4,p[5]);c.line(8,12,9,15,p[5]);c.dot(3,2,p[5])}
    const name=id+'_'+(moon?'moon':'sun')+stage
    tex(name,c);model(name,'cube_all',{all:path(name)})
    vars['dust='+stage+',moon='+moon]={model:path(name)}
  }
  state(id,vars)
}
function petals(c,x,y,p,k=1){
  for(let i=0;i<6;i++){
    let a=i*Math.PI/3
    const u=x+Math.cos(a)*k*4,v=y+Math.sin(a)*k*4
    c.disk(u,v,2.9*k,p[2]);c.disk(u,v-1,2.4*k,p[4]);c.dot(u-1,v-1,p[5])
  }
  c.disk(x,y,2.5*k,gold[2]);c.disk(x,y-1,1.6*k,gold[5])
}
for(let k=0;k<3;k++){
  const id=['eternal_flower','lantern_bush','cup_bulb'][k],vars={}
  for(let ripe of [false,true]){
    const c=new Canvas()
    for(let j=0;j<3;j++){
      let x=16+(j-1)*8, y=[15,9,17][j]
      c.line(16,31,x,y,mint[1],3);c.line(15,31,x-1,y,mint[3])
      for(let s of [-1,1]){
        let u=x+s*6,v=y+7
        c.poly([[x,y+13],[u,v],[u,v-4],[x,y+7]],mint[2])
        c.line(x,y+12,u,v-3,mint[4])
      }
      if(!ripe){c.disk(x,y+4,3,mint[3]);c.disk(x-1,y+3,1,mint[5]);continue}
      if(k===0)petals(c,x,y,chalk,j===1?1:.72)
      if(k===1){
        c.disk(x,y+2,5,amber[1]);c.disk(x,y+2,4,amber[3]);star(c,x-1,y,3,gold)
        c.line(x-3,y-3,x+3,y-3,mint[3],2)
      }
      if(k===2){
        c.poly([[x-5,y-2],[x-3,y+6],[x,y+9],[x+4,y+4],[x+5,y-2]],rose[2])
        c.fill(x-4,y-1,8,3,rose[4]);c.line(x,y+6,x+2,y-1,rose[3],2);c.line(x-3,y-3,x+3,y-3,rose[5],2)
      }
    }
    const n=id+(ripe?'':'_bud')
    tex(n,c);model(n,'cross',{cross:path(n)})
    vars['ripe='+ripe]={model:path(n)}
  }
  state(id,vars);sprite(id)
}
{
  const c=new Canvas(16)
  c.disk(8,8,4,aqua[3]);star(c,8,8,5,gold);c.disk(8,8,2,gold[5])
  tex('glow_spore',c);model('glow_spore','cross',{cross:path('glow_spore')});state('glow_spore')
}

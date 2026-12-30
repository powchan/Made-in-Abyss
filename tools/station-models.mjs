import {Canvas,json,brass,steel,aqua,ochre,amethyst,gem,star} from './textures.mjs'
const path=id=>'deepwell:block/'+id
const state=(id,variants={'':{model:path(id)}})=>json('blockstates/'+id,{variants})
const item=id=>json('models/item/'+id,{parent:path(id)})
const palettes={copper:brass,dark:steel,jade:aqua,coral:ochre,garnet:amethyst}
for(const [id,p] of Object.entries(palettes)){
  const c=new Canvas(16)
  for(let x=0;x<16;x++)for(let y=0;y<16;y++){
    const rim=x%8===0||y%8===0, seam=x%8===7||y%8===7
    c.dot(x,y,p[seam?1:rim?4:(x+y*7)%12>5?2:3])
  }
  c.export('textures/block/gear_'+id)
}
function shape(id,boxes){
  const tx={particle:path(boxes[0][0])},elements=[]
  for(const [key,x,y,z,X,Y,Z] of boxes){
    tx[key]=path(key)
    const faces={}
    for(const dir of ['up','down','east','west','north','south'])
      faces[dir]={texture:'#'+key}
    elements.push({from:[x,y,z],to:[X,Y,Z],faces})
  }
  json('models/block/'+id,{parent:'minecraft:block/block',textures:tx,elements})
}
function unit(id,boxes){shape(id,boxes);state(id);item(id)}
const oak='inverted_planks',gold='gear_copper',night='gear_dark',teal='gear_jade',lamp='beacon_lamp',a='engraved_stone',ivory='prayer_stone',gemstone='gear_garnet',r='gear_coral'
// Wrapped fibre and brass ties sit flush. Projecting bands and internal
// end caps used to eclipse the player camera each time it crossed a knot.
{
  const c=new Canvas(16)
  const flax=[0x48302c,0x80513a,0xb17145,0xd89959,0xf6ce86,0xffdf9c]
  for(let y=0;y<16;y++)for(let x=0;x<16;x++){
    const u=x%4,twist=(y+u)&3
    const level=twist===0?1:twist===1?3:twist===2?4:2
    c.dot(x,y,flax[level+(u===1?1:u===3?-1:0)])
  }
  for(let x=0;x<16;x++){
    c.dot(x,6,brass[x%4===1?4:2]);c.dot(x,7,brass[x%4===1?3:1])
    c.dot(x,8,brass[0])
  }
  c.export('textures/block/cave_rope')
  const faces={up:{texture:'#rope',cullface:'up'},down:{texture:'#rope',cullface:'down'}}
  for(const [i,d] of ['north','east','south','west'].entries())
    faces[d]={texture:'#rope',uv:[4*i,0,4*i+4,16]}
  json('models/block/cave_rope',{parent:'minecraft:block/block',
    textures:{particle:path('cave_rope'),rope:path('cave_rope')},
    elements:[{from:[6.75,0,6.75],to:[9.25,16,9.25],faces}]})
}
// Corner guide wires leave a free sightline through the moving cage.
const guide=[]
for(const x of [1,15])for(const z of [1,15]){
  guide.push([night,x-.68,0,z-.68,x+.68,16,z+.68])
  guide.push([gold,x-.92,6,z-.92,x+.92,8,z+.92])
}
shape('hoist_cable',guide)
state('cave_rope',{'guided=false':{model:path('cave_rope')},'guided=true':{model:path('hoist_cable')}})
{
  const c=new Canvas()
  for(let i=0;i<4;i++){
    c.disk(15,16,13-i*3,brass[0]);c.disk(15,16,12-i*3,brass[3]);c.disk(15,16,11-i*3,brass[4]);c.disk(15,16,10-i*3,null)
  }
  for(let i=0;i<4;i++)c.line(14+i*3,5,9+i*3,26,brass[i%2?1:3],2)
  c.line(25,21,28,27,brass[2],3)
  c.export('textures/item/cave_rope')
  json('models/item/cave_rope',{parent:'minecraft:item/generated',textures:{layer0:'deepwell:item/cave_rope'}})
}
const feet=[]
for(let x of [1,12])for(let z of [1,12])feet.push([oak,x,0,z,x+3,11,z+3],[gold,x-.25,1,z-.25,x+3.25,3,z+3.25])
unit('appraisal_bench',[...feet,[oak,1,5,1,15,6.5,15],[night,0,10,0,16,12,16],[oak,0,12,0,16,13,16],
  [ivory,2,13,3,9,13.65,12],[gold,10,13,8,15,14,13],[gold,11.5,14,9.5,13.5,16,11.5],
  [teal,9,15,8,14,16,12],[night,9,13,3,14,14,5],[gold,13,13,2,15,14.5,6]])
unit('mail_box',[[oak,1,1,2,15,12,14],[night,1,0,2,15,2,14],[gold,1,11,2,15,13,14],
  [teal,2,13,2,14,14,14],[teal,3,14,2,13,15,14],[night,2,8,1.9,14,10,2.2],
  [ivory,4,4,1.8,12,8,2],[r,7,5,1.5,9,7,2.2],[gold,14.5,6,5,15.5,16,6],[r,14.4,13,6,15.7,16,10],
  [ivory,4,4,14,12,8,14.2],[r,7,5,14,9,7,14.35]])
const scale=[[a,0,0,0,16,2,16],[gold,2,2,2,14,3,14],[a,5,3,5,11,5,11],[gold,7,5,7,9,16,9],
    [gold,1,13,7,15,14,9],[gemstone,6.5,11.5,6.5,9.5,15,9.5]]
for(const x of [3,13])scale.push([gold,x-.35,7,7.5,x+.35,13,8.5],[gold,x-2.8,6,5,x+2.8,7,11],[teal,x-1,7,7,x+1,8,9])
unit('value_scale',scale)
unit('relic_stand',[[a,1,0,1,15,2,15],[gold,2,2,2,14,3,14],[a,4,3,4,12,9,12],
  [teal,3.8,5,3.8,12.2,7,12.2],[gold,2,9,2,14,10,14],[a,1,10,1,15,12,15],[lamp,4,12,4,12,12.4,12]])
unit('calling_bell',[[a,0,0,0,16,2,16],[gold,0,2,0,2,15,16],[gold,14,2,0,16,15,16],[night,0,14,0,16,16,16],
  [gold,6,12,6,10,14,10],[gemstone,4,6,4,12,12,12],[gold,3,5,3,13,7,13],[gold,2.5,4,2.5,13.5,5,13.5],
  [lamp,7,2,7,9,5,9],[lamp,6,8,3.8,10,11,12.2]])
const pot=[[night,3,0,3,13,2,13],[night,2,2,2,14,8,14],[gold,2,5,2,14,6,14],
    [night,1,7,1,15,10,3],[night,1,7,13,15,10,15],[night,1,7,3,3,10,13],[night,13,7,3,15,10,13],
    [gold,0,8,5,2,11,11],[gold,14,8,5,16,11,11]]
const vars={}
for(let i=0;i<=10;i++){
  const id='expedition_pot'+(i?'_'+i:'')
  const extras=i? [[[gemstone,r,teal][(i-1)%3],3,8,3,13,i>=4?9.75:9,13]]:[]
  if(i>=7){
    extras[0]=[i<9?r:gold,3,8,3,13,9.25,13]
    extras.push([ivory,4,9,5,7,9.75,7],[r,5,9.2,5.5,7,10,6.5],[ivory,8,9,9,11,10,11],
                [teal,9,9.2,4,10,10,5],[gold,6,9.15,9,7,9.8,10])
    if(i>=8)extras.push([ivory,7,9,7,8,9.7,8],[ivory,11,9,5,12,9.7,6])
    if(i==10)for(let j=0;j<9;j++){
      const x=4+((j*5)%7),z=4+((j*7)%8)
      extras.push(['sainona_leaf',x,9.26,z,x+2,10.1,z+.8])
    }
  }
  if(i>=4&&i<7) extras.push([ivory,5,9.5,4,7,10,6],[teal,6,9.5,9,10,10.5,10],[gold,10,9.5,6,12,10,8])
  shape(id,pot.concat(extras))
  vars['meal='+i]={model:path(id)}
}
state('expedition_pot',vars);item('expedition_pot')

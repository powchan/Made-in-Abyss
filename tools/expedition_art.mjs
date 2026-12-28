/**
 * Regenerate the field set with Node 18+ (no artwork or third-party packages needed).
 * Pixels are designed on a 16-unit grid. A single texture can be a strip of
 * animation frames. The same source goes through the Fabric and Forge pack ports.
 */
import { deflateSync } from 'node:zlib'
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
const tools=dirname(fileURLToPath(import.meta.url))
const res=resolve(tools,'../src/main/resources'), assets=res+'/assets/deepwell', data=res+'/data/deepwell'
const read=p=>JSON.parse(readFileSync(p,'utf8'))
const {blocks,items,messages}=read(tools+'/expedition.json')
function write(p,b){mkdirSync(dirname(p),{recursive:true});writeFileSync(p,b)}
const save=(p,s)=>write(p,JSON.stringify(s,null,2)+'\n')
const abs=Math.abs, round=Math.round, floor=Math.floor, cos=Math.cos, sin=Math.sin, hypot=Math.hypot
const clamp=(v,lo,hi)=>Math.min(hi,Math.max(lo,v))
function word(n){const b=Buffer.alloc(4);b.writeUInt32BE(n>>>0);return b}
function chunk(id,data){
  let crc=-1
  const bytes=Buffer.concat([Buffer.from(id),data])
  for (let b of bytes){crc^=b;for(let i=0;i<8;i++)crc=crc&1?(crc>>>1)^0xedb88320:crc>>>1}
  return Buffer.concat([word(data.length),bytes,word(~crc)])
}
function png(path,frames){
  const pixels=[]
  for (const a of frames)for (const row of a){
    pixels.push(0)
    for(const c of row){
      const v=c?parseInt(c.slice(0,6),16):0
      pixels.push(v>>16,v>>8&255,v&255,c?(c.length===8?parseInt(c.slice(6),16):255):0)
    }
  }
  const n=frames[0].length,w=frames[0][0].length
  if(frames.some(a=>a.length!==n||a.some(row=>row.length!==w)))throw new Error('Inconsistent image dimensions '+path)
  const header=Buffer.concat([word(w),word(n*frames.length),Buffer.from([8,6,0,0,0])])
  write(path,Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',header),
    chunk('IDAT',deflateSync(Buffer.from(pixels),{level:9})),chunk('IEND',Buffer.alloc(0))]))
}
const seq=(n,f)=>Array.from({length:n},(_,i)=>f(i))
const hash=(x,y,seed=7)=>{
  let v=Math.imul(x+51,47206957)^Math.imul(1799+y,94872109)^Math.imul(seed,22222513)
  v=Math.imul(v^(v>>>15),1978633); return (v^(v>>>14))>>>0
}
function brush(n=16){
  const a=seq(n,()=>seq(n,()=>null))
  function dot(x,y,c){if(x>=0&&x<n&&y>=0&&y<n)a[y][x]=c}
  function rect(x,y,u,v,c){for(let i=x;i<=u;i++)for(let j=y;j<=v;j++)dot(i,j,c)}
  function stroke(x,y,u,v,c){
    const k=Math.max(1,abs(x-u),abs(y-v))
    for(let i=0;i<=k;i++)dot(round(x+(u-x)*i/k),round(y+(v-y)*i/k),c)
  }
  function disc(x,y,rx,ry,c){for(let i=0;i<n;i++)for(let j=0;j<n;j++)
    if(((x-i)/rx)**2+((y-j)/ry)**2<=1.03)dot(i,j,c)}
  function outline(c){const copy=a.map(b=>[...b]);for(let y=0;y<n;y++)for(let x=0;x<n;x++)
    if(!copy[y][x] && (copy[y-1]?.[x]||copy[y+1]?.[x]||copy[y][x+1]||copy[y][x-1]))dot(x,y,c)}
  return {a,dot,rect,stroke,disc,outline}
}
const pigments={
  slate:'182731 273f51 4b6571 6c8185 b68554 ebd598 fff4d2',
  wood:'36232c 563340 724035 955835 b77748 cc9460 e7c18e',
  tooth:'301f39 56263a 8b3841 a74747 d16549 efb47e f5dfaa',
  petal:'34505a 486a6b 5d8381 739894 88a89c a6b8a1 d1c593',
  petrified:'3e3839 635753 786d67 918577 a89b88 bcae92 d9c9a9',
  petrified_end:'524242 624e48 80695a 957962 b79978 cfb389 e2ca9f',
  fibre:'354b56 425f66 587378 6a8688 829998 9eb0a6 bac7b3',
  pore:'3c4251 567485 5d9c9c 78c1b3 9bd3c7 c3e5d4 fff2ca',
  ice:'365579 507a92 6f99ae 8cb4c9 b4d5df d7efed f5fff6',
  sand:'633e3e 8b5c46 ad7658 c49167 dbaf7f ead39a ffecbc',
  metal:'152734 253746 4a5561 907155 c1985b 9fe5eb f8ffff',
  sinter:'6e434c 8d5351 b67258 d79868 ecba79 f1d499 ffe6ba',
  rust:'362731 55343d 864536 995439 c57240 e18e4a f8c66a',
  horn:'271834 562637 8d3447 b44949 c67d51 e8b866 f7e0a0',
  paper:'37232c 663637 894c35 a9643b ba8948 deb979 f5df9b',
  rib:'3f2b3d 6d4450 89645f b98675 d1997f e7bb94 f8d7ac',
  vein:'1c172b 382238 4d2741 6d334a 934754 d07064 f2ae8c',
  eye:'1f1126 42223c 632a47 953f50 b05057 dc7d57 fab973',
  amber:'231e2a 49393b 6d5044 907355 cda360 f3c668 ffec94',
  cot:'412631 6f3f44 a45e3b cd8957 e0ab6d f5d995 fff8cb',
  pupil:'100d19 211b2f 35263b 613344 854f4b cb845a ffe6a5',
  lap:'252333 4d373d 87534b a87058 dba76f f2dab0 fffbea',
  hatch:'142832 153c46 427379 638d96 754036 d7915b f8e5ad',
  winch:'1d292d 314247 397271 5b9386 b47945 e5aa63 fff0bd',
  hob:'1e2531 34343a 484947 665744 97724f b7855f dbc592',
  heat:'232333 3b3940 875140 bd6038 e98b4a fdb865 fff0a2',
  hobside:'282a34 38373a 4c4140 684f42 927256 bd895f d7ae77',
  on:'88452a c56234 e79a43 f4ba54 fcd676 fff4bc fffff1',
  flow:'29586c 447e93 5da3ae 6cbec9 98d6da c2ecdf f1fff8',
  nest:'301c26 553233 875331 a27443 b99956 d7b86b f1d492',
  hotnest:'3c2937 724031 8a492c b36b32 d78646 e2af52 f4d280',
}
function tile(kind,f=0,ripe=true){
  const {a,dot,rect,stroke,disc}=brush()
  const col=pigments[kind].split(' ')
  const [k,s,m,c,b,l,h]=col
  for(let y=0;y<16;y++)for(let x=0;x<16;x++){
    const dx=x-7.5,dy=y-7.5,r=hypot(dx,dy),e=Math.min(x,y,15-x,15-y)
    const q=hash(x,y,kind.length+4),v=2+floor(hash(x>>1,y>>1,kind.charCodeAt(1))%3)
    let i=v+(q%4===0?-1:q%10===1?1:0)
    switch(kind){
      case 'flow':{
        const t=(y+f*2+floor(x/3)*3+hash(x,0)%3)%16
        const v=(x+round(1.1*sin(.39*(y+f*2))+.56*sin(.79*x))+32)%16
        const u=(y+f*2+floor(x/4)+2*(x%3))%16
        i=v%6===1&&t<9?(t<2?6:4):(t<3&&x%2===1?5:v%5===3?1:2+(v+floor(u/4))%2)
        break
      }
      case 'ice':
        // Smooth, low-contrast flow lines and a few trapped air bubbles.
        // The previous diagonal repeat became a grid from beneath the lake.
        i=2+(q%13===0?1:0)
        if((y+round(1.7*sin(x*Math.PI/8))+16)%16===8)i=3
        if(q%59===1||x===10&&y===5)i=5
        if(x===10&&y===6)i=0
        break
      case 'wood':{
        let p=(x+round(1.2*sin(y*.39+x*.81))+33)%8
        i=p===0?1:p===1?5:p<5?2+q%2:3+q%2
        break
      }
      case 'vein':{
        let channel=(y+round(2*sin(x*.39))+16-(x>>1))%8
        let crossing=(x+round(2*sin(y*.39))+32)%16
        if(crossing<2||channel===0)i=1
        if(crossing===1||channel===1)i=4+q%2
        break
      }
      case 'petal':{
        // Shallow mossed ridges run out from the rib of the frond.
        const rib=(x+round(1.4*sin(y*.393))+16)%16
        const branch=(y+floor((rib<8?rib:16-rib)*.68)+16)%8
        i=2+((v+q%2)%3)
        if(branch===0&&rib>1&&rib<15)i=4+q%2
        else if(branch===1)i=2
        if(rib<2)i=rib===0?1:4
        if(q%31===1&&rib>3)i=6
        break
      }
      case 'petrified':{
        // Pale silicified grain is continuous at the block boundaries.
        const grain=(x+round(1.3*sin(y*Math.PI/8+sin(x*1.8)))+16)%16
        i=[1,3,4,5,3,2,3,4,2,1,3,4,3,3,4,5][grain]
        if(q%7===0)i+=q%3-1
        if((grain===2||grain===11)&&y>6&&q%5!==0)i+=1
        if((3*x-y+32)%37===0&&q%3===1)i=0
        break
      }
      case 'petrified_end':{
        const d=hypot(dx+.9,dy-.84)+.28*cos(dx*2.04+dy*.81)
        i=d>7.22?(q%3)+1:d<1.3?1:d%2.23<.75?3:q%3===1?6:5
        if((dy>1&&abs(dx+1-dy*.5)<.55||dy<0&&dx>3&&abs(dy+dx*.8)<.6)&&r>2)i=1
        break
      }
      case 'fibre':{
        const streak=(x+round(sin(.392699*y+.5*cos(x*.78)))+32)%16
        const channel=[1,4,3,2,2,3,4,5,3,1,3,4,4,3,2,2][streak]
        i=channel+(q%6===0?1:q%11===0?-1:0)
        // Worn bronze folds in the thin membrane, not a solid band.
        const edge=(y+round(1.35*cos(x*.392699))+18)%16
        if(edge===2||edge===3&&q%3!==1){
          dot(x,y,['a58961','b49468','d2b382','917c5b'][q%4])
          continue
        }
        break
      }
      case 'rib':
        i=round(2+2*cos(x*.785+sin(y*.39))+.65*cos(y*.79))+q%2;break
      case 'sinter':
      case 'sand':{
        const j=(y+round(1.6*sin(x*.39+floor(y/6)))+32)%8
        i=j===1?2:j<=3?3:4+q%2
        break
      }
      case 'rust':if((x+y)%15<2||q%11===0)i=1;else if(q%17===1)i=6;break
      case 'tooth':i=r<3?0:r<4?1:r<5&&((x+y)%2===0)?6:r<6?4:2+q%2;break
      case 'pore':i=r<2?0:r<3?5:r<4?2:r<6?4+q%2:2+q%2;break
      case 'eye':i=r<5?1:r<6?4:2+q%2;break
      case 'cot':{
        const lobe=hypot(dx*.78,dy+1.7*cos(dx*.48))
        i=e<1?0:e===1?4:lobe<3.7?4+q%2:lobe<5?2:3+q%2
        if(y>10&&abs(dx)<6)i=y<13?1:2
        if(y===4&&abs(dx)<3)i=6
        break
      }
      case 'pupil':{
        const gap=[1,.85,.12,.76][f%4]
        const d=hypot(dx*.75,dy/gap)
        i=e<1?1:(x+y)%6===0?2:0
        if(d<5.2)i=3
        if(d<4.4)i=1
        if(d<3.2)i=4+q%2
        if(d<2.3)i=0
        if(d<3.2&&x===6&&y===6)i=6
        if(e===2&&abs(dx)<4)i=2
        break
      }
      case 'lap':{
        i=e===0?1:r<2?1:r<3?5:r<4?4:r<5.8?5+q%2:r<6.75?0:2+q%2
        if(abs(dy)<1&&r>4)i=4
        if(abs(dx)===5.5&&abs(dy)===5.5)i=6
        break
      }
      case 'amber':
      case 'hatch':{
        i=e===0?0:e===1?4+(q&1):e===2?0:1+(q%3)
        if((x===y||x+y===15)&&e>2&&e<6)i=3
        if(abs(dx)===5.5&&abs(dy)===5.5)i=6
        break
      }
      case 'winch':{
        const p=abs(dx)+abs(dy)
        i=e===0?0:p>9?2+q%2:r>5.4?0:r>4.2?4+q%2:1
        if(r<2.5)i=5
        if(r<1)i=0
        if(p>4&&p<6&&(abs(dx)<1||abs(dy)<1))i=6
        if(abs(dx)===abs(dy)&&abs(dx)===5.5)i=6
        break
      }
      case 'hob':
      case 'heat':{
        const ring=abs(r-5)<.62||abs(r-3)<.56||r<1.55
        i=e===0?0:e===1?(y<x?4:3):ring?(kind==='heat'?5+q%2:2+q%2):1+q%2
        if(abs(dx)>4&&abs(dy)>4&&abs(dx)<6&&abs(dy)<6)i=6
        if(abs(dx)<1&&abs(dy)>4||abs(dy)<1&&abs(dx)>4)i=0
        break
      }
      case 'hobside':
        i=e===0?0:y===1||y===13?5+q%2:y===2||y===14||x<3||x>12?3:1+q%2
        if(abs(dx)<=3&&y>=6&&y<=10)i=y===8&&abs(dx)<2?6:y===6||abs(dx)>2?4:0
        if((x===3||x===12)&&(y===4||y===11))i=5
        break
      case 'on':i=abs(dx)+abs(dy)<5?5+q%2:abs(dx)+abs(dy)<7?2+q%2:e<1?0:1+q%2;break
      case 'nest':
      case 'hotnest':if(r>7.3||y<6)continue;i=1+q%3;break
      default:i=e===0?0:e===1?4:e===2?1:q%2+1
    }
    const alpha=kind==='flow'?['38','52','60','79','a3','ca','ed'][i]:
                kind==='hatch'?(e<3?'ff':i===3?'73':'28'):
                kind==='ice'?(i<3?'47':i<5?'60':'8e'):
                ''
    dot(x,y,col[clamp(i,0,6)]+alpha)
  }
  if(kind==='slate'){
    rect(4,4,11,4,l);rect(5,6,8,6,b);rect(10,6,11,6,b)
    rect(5,8,10,8,l);rect(5,10,7,10,b);rect(10,10,11,10,b)
    for(const x of [1,14])for(const y of [1,14])dot(x,y,h)
  }else if(kind==='metal'){
    for(let j=0;j<4;j++){
      const v=4+j*2
      stroke(4,v,7,v+2,j===1?l:b);stroke(8,v+2,11,v,j===1?l:b)
    }
    for(let x of [1,14])for(let y of [1,14])dot(x,y,h)
  }else if(kind==='paper'){
    rect(3,3,12,11,l);rect(4,4,11,10,h)
    for(let y of [5,7,9])rect(5,y,y===9?8:10,y,c)
    disc(11,10,1.6,1.6,'ae3c38');dot(11,9,'ff8954')
  }else if(kind==='horn'){
    disc(7.5,7.5,4.8,4.8,b);disc(7.5,7.5,3.5,3.5,k);disc(7.5,7.5,2.3,2.3,s)
    stroke(7,7,7,12,l);stroke(8,7,8,12,h)
  }else if(kind==='eye'){
    const eye=[1.2,2.2,3.1,2.2][f]
    disc(7.5,7.5,5.3,eye+.7,s);disc(7.5,7.5,4.3,eye,l)
    disc(7.5,7.5,1.7,eye,k);dot(9,7,h)
  }else if(kind==='sand'){
    for(let x of [2,6,10]){
      stroke(x+3,3,x+1,7,s);stroke(x+1,7,x,11,m);dot(x,12,l)
    }
  }else if(kind.endsWith('nest')){
    const normal=kind==='nest'
    if(ripe)for(let [x,y] of [[6,7],[10,6]]){
      disc(x,y,2.8,3.7,k);disc(x,y,2.1,3,normal?'3e3447':'c75634')
      disc(x-.4,y-1,1.4,1.7,normal?'66556c':'f29041');dot(x-1,y-2,normal?'b7b4b2':'fff0a1')
    }
    for(const [x,y,u,v] of [[0,8,11,13],[4,14,15,8],[1,9,13,12],[3,11,13,10],[2,12,12,13]]){
      stroke(x,y+1,u,v+1,s);stroke(x,y,u,v,b);stroke(x,y,u-4,v,l)
    }
  }
  return a
}
function sprig(id,f,ripe){
  const {a,dot,rect,stroke,disc}=brush()
  const leaf='54825c',high='9dc068',dark='275451',light='f7e487'
  switch(id){
    case 'SILK_LINE':
      for(let x=0;x<16;x++){
        let y=round(10+2*cos((x-8)*.32))
        dot(x,y,'82a1aa')
        if(x%3===1){dot(x,y+1,'53829a');dot(x,y,'e4fff9')}
      }
      stroke(0,13,14,6,'a9c3bb');dot(10,9,'ffffff');dot(4,12,'f2ffff')
      break
    case 'MIST_BUD':
      stroke(7,15,9,4,dark);stroke(8,15,10,5,leaf)
      for(const [x,y,u,v] of [[7,11,1,8],[9,10,14,6],[8,7,5,3],[9,6,12,1]]){
        for(let i=-1;i<2;i++)stroke(x,y+i,u,v+i,i>0?leaf:high)
        stroke(x,y,u,v,light)
      }
      dot(12,0,'ffe3a4');break
    case 'FRUIT_VINE':
      for (let i=0;i<3;i++){
        const x=2+i*5,y=[7,12,6][i]
        stroke(7,0,x,4,dark);stroke(x,4,x,y,leaf)
        stroke(x,4,x+(i===2?-3:3),2,high);dot(x,5,light)
        if(ripe){
          disc(x,y,2.2,2.8,'832d36');disc(x,y-1,1.9,2,'d74740')
          dot(x-1,y-1,'ffc05a');dot(x-1,y-2,'fff4ab')
        }else dot(x,y,'c6ce78')
      }
      break
    case 'FALSE_BLOOM':
      stroke(7,15,7,6,dark);stroke(8,15,8,6,leaf)
      for(let i of [-1,1]){
        const x=i>0?14:1,v=9+((f===1&&i===1)||(f===3&&i===-1)?1:0)
        stroke(7,14,x,v,dark);stroke(8,14,x,v+1,dark)
        stroke(7,13,x,v-1,leaf);stroke(7,12,x,v-2,high)
        dot(x,v,'c43930');dot(x-i,v,'ffc762')
      }
      for(let i=0;i<5;i++){
        const x=7.5+3*cos(i*1.257),y=5+3*sin(i*1.257)
        disc(x,y,2.1,2.3,'c2d1bc');disc(x,y-.6,2,2,'fff4d4')
      }
      disc(7.5,5,1.7,1.7,'eca857');dot(7,4,'fff29f')
      break
    case 'WATER_CAP':
      for(let [x,j] of [[4,4],[11,5],[7,8]]){
        let y=ripe?15-j:13
        rect(x-1,y,x,15,'c3e5b6')
        disc(x,y,3.1,2.1,'418c95')
        disc(x,y-1,2.8,2.0,'66c5bd')
        dot(x-1,y-2,'fffef1');dot(x+1,y,'b6e5b9')
      }
      break
  }
  return a
}

function icon(key){
  const {a,dot,rect,stroke,disc,outline}=brush()
  const bone='f2deaa',shine='fffad1',edge='4c2b34',stalk='578253'
  if(['TROUT','ROAST_TROUT','HAMA','CURED'].includes(key)){
    const raw=key==='TROUT'||key==='HAMA',deep=key==='HAMA'||key==='CURED'
    const colors=raw?(deep?['34324c','6d5481','946681','e18a62']:['2d4656','3f817f','7db497','eab77c'])
      :['673531','ab5338','dd8d4b','f5b85a']
    for(let i=-2;i<=2;i++)stroke(5,10,2,13+i,colors[(i+2)%3])
    for(let i=0;i<9;i++){
      let x=4+i,y=11-i*.78,w=round(1+2*sin(i*.39))
      stroke(x,round(y),x-w,round(y)-w,colors[1])
      stroke(x,round(y),x+w,round(y)+w,colors[3])
      dot(x,round(y),colors[2])
      if(i%3===1)dot(x-1,round(y)-1,colors[0])
      if(deep&&i%2===0)stroke(x-2,round(y)-2,x-4,round(y)-3,colors[1])
    }
    disc(11,5,2.7,2.8,colors[1]);disc(11,4,1.2,1.2,bone);dot(11,4,edge)
    if(key==='CURED')for(let i=0;i<5;i++)dot(5+i,10-i,shine)
    if(!raw)for(let i=4;i<=8;i+=2)stroke(i,12-i+3,i+2,12-i+5,colors[0])
  }else if(['EGG','SPRING_EGG','HOT_EGG','CYST','ROAST_EGG'].includes(key)){
    let colors={EGG:['26243c','474055','796e7c','beb9bd'],SPRING_EGG:['9d382c','cf592f','fa9f47','fdd483'],
      ROAST_EGG:['8f3826','cb662d','ec9433','ffdb83'],HOT_EGG:['c08155','f4d597','f6a33b','ffeead'],CYST:['284555','4f8986','94ccc2','d8f2bc']}[key]
    disc(7.5,9,5.2,5.2,colors[0]);disc(7.5,7,4.6,5.5,colors[1])
    disc(7,8,4,4,colors[1]);disc(6.5,6.5,3.4,4,colors[2])
    if(key==='HOT_EGG'){disc(7.5,8,4,5,shine);disc(7.5,9,3,3.2,colors[2]);dot(9,8,colors[0])}
    else if(key==='CYST')for(let i=0;i<8;i++)dot(6+round(1.9*sin(i)),4+i,colors[0])
    else for(let i=1;i<6;i++)dot(7+round(3*cos(i*2)),5+i,colors[1])
    disc(6,4,1.4,1.1,colors[3]);dot(5,5,shine)
  }else if(key==='FRUIT'){
    for(let [x,y] of [[6,7],[10,9],[6,11]]){
      disc(x,y,3.5,3.2,'94313c');disc(x,y-1,3.1,2.5,'dc4932')
      disc(x-1,y-2,1.6,1.5,'fc9247');dot(x-1,y-2,shine)
    }
    stroke(7,5,9,1,stalk);disc(5,3,2.6,1.4,stalk);stroke(4,2,6,3,'a2ba59')
    disc(11,3,2.4,1.4,stalk);stroke(10,3,13,2,'a2ba59')
  }else if(key==='MUSHROOM'){
    for(let [x,y] of [[10,9],[6,5]]){
      rect(x-1,y,x+1,13,'8ea188');rect(x-1,y,x,12,'f2e9b9')
      disc(x,y+1,4.1,2.4,'347985');disc(x,y,4.1,2.7,'57b1b0')
      disc(x,y-1,3.2,2.4,'87ddd3');dot(x-1,y-2,shine);dot(x+1,y,'c4fbde')
    }
  }else if(key==='SAMPLE'){
    disc(7.5,9,5.2,5.3,'cde3db');disc(7.5,9,4.25,4.27,'366976')
    disc(7.5,10,4,3,'539c99');rect(5,3,10,5,'9bcabb')
    rect(5,1,10,2,'9d7d4e');rect(6,1,9,1,bone);rect(5,6,5,8,shine)
    stroke(9,6,7,9,'edf6bd');stroke(7,9,9,11,'edf6bd');dot(6,12,bone)
  }else if(key==='PLUME'){
    stroke(2,12,12,3,'45605a');stroke(3,13,13,4,'93bc6c')
    for(let i=0;i<3;i++){
      disc(5+i*3,10-i*3,2.8,2.4,'83ac60');disc(5+i*3,10-i*3,1.9,1.9,'ddd85e')
      dot(5+i*3,9-i*3,shine)
    }
  }else if(['STEW','FISH_SOUP','HOT_POT'].includes(key)){
    disc(7.5,10,6.6,4.2,'69382d');disc(7.5,9,6.6,3.6,'c17a3b');disc(7.5,8,6.6,3.5,bone)
    disc(7.5,8,5.6,2.4,key==='FISH_SOUP'?'61a798':key==='HOT_POT'?'b3472c':'de8d3b')
    rect(4,6,5,7,'cde179');rect(7,7,8,8,shine);rect(9,5,11,6,key==='FISH_SOUP'?'674064':'853639')
    dot(4,8,stalk);dot(10,8,'ffcf59')
    stroke(4,4,5,2,'d4d5cd');stroke(8,4,7,1,'eef0d5')
  }else {
    let raw=key==='CUT'||key==='STEAK',large=key.startsWith('STEAK')
    if(!large){stroke(5,10,2,13,bone);stroke(6,10,3,13,bone);disc(2,13,1.3,1.4,shine)}
    let colors=raw?['9c3e44','d55551','fa8c73']:['753431','af4a2e','de833a']
    disc(8,large?9:8,large?6.4:5.2,5,colors[0])
    disc(9,7,5.3,4.7,colors[1]);disc(9,6,4.9,3.8,colors[2])
    disc(10,6,3.1,3.1,colors[1])
    if(raw){disc(10,6,1.6,1.4,bone);stroke(5,6,8,3,bone)}
    else for(let i=0;i<3;i++)stroke(5+i*2,5-i,7+i*2,9-i,colors[0])
    dot(7,4,bone)
  }
  outline('342335')
  return a
}
function diving(){
  const {a,disc,stroke,outline}=brush(18)
  disc(8.5,8.5,7.3,7.3,'305266')
  disc(8.5,8.5,6.3,6.3,'102d45')
  for(let j of [5,9])for(let s of [-1,1])for(let l=0;l<2;l++)stroke(8+(s+1)/2,j+3+l,8+(s+1)/2+s*4,j+l,'c1efe6')
  outline('182232')
  return a
}
const blockRoot='deepwell:block/',itemRoot='deepwell:item/'
const sprite=t=>({parent:'minecraft:item/generated',textures:{layer0:t}})
const strings=['zh_cn','en_us'].map(code=>read(assets+'/lang/'+code+'.json'))
function tr(key,zh,en){strings[0][key]=zh;strings[1][key]=en}
const miners=Object.fromEntries(['pickaxe','axe','hoe'].map(k=>[k,read(res+'/data/minecraft/tags/blocks/mineable/'+k+'.json')]))
const special={REMAINS:null,HATCH:null,LAP:null,COCOON:null,DARK_EYE:null,HOIST:null,UPSTREAM:null,MIMIC:null,CRADLE:null,TOLL:null,FALSE_BLOOM:null,SILK_LINE:'cliff_silk',
               RIM_SEAL:null,CASE:null,NEST:null,THERMAL:null}
const cube=(t)=>({parent:'minecraft:block/cube_all',textures:{all:blockRoot+t}})
// A turned brass tube, double collar and two blue lenses on a dark oak shoe.
// Faces share a tiny atlas. The view points north before the blockstate turn.
// Chalk-white plates, fluted runners and dark paired hinges. The design is
// built from scratch and has no baked lighting or image dependencies.
// A kneeling group is built from reliefs, not armour stands. One original
// limestone atlas supplies dry bone, shadows, packed soil and the plinth.
function burialModels(id){
  const {a,dot}=brush(32)
  const colors=[
    ['b49b78','ccb392','dac59e','e5d5b5','f8eac8'],
    ['68543c','857052','9b835d','b6a07c','ccba9d'],
    ['1d1815','241c19','302520','43352b','5c4b34'],
    ['614731','755034','816144','937851','a18b5e'],
    ['514938','625d46','6e6a4f','83795b','93886b'],
    ['40332a','574632','60533e','7e6b4d','917d5e'],
    ['c5a575','d5b989','ead7b0','f2dfb6','fff4cf'],
    ['565f39','62633d','747543','757a47','889452']]
  for(let i=0;i<8;i++)for(let u=0;u<8;u++)for(let v=0;v<16;v++){
    const value=(13*u+31*v+7*u*v+i*13)%43
    const level=v===15?0:v===0?4:value<3?1:value>39?4:(v+u*7)%4===1?3:2
    dot((i%4)*8+u,(i>>2)*16+v,colors[i][level])
  }
  png(assets+'/textures/block/'+id+'.png',[a])
  const uv=i=>[(i%4)*4,(i>>2)*8,(i%4)*4+4,(i>>2)*8+8]
  const pieces=[]
  function part(x,y,z,w,h,d,i,top=i){
    const faces=Object.fromEntries(['up','down','north','south','east','west'].map(side=>
      [side,{texture:'#bone',uv:uv(side==='up'?top:i)}]))
    pieces.push({from:[x,y,z],to:[x+w,y+h,z+d],faces})
  }
  // Seated facing north. Both knees drawn up, two hands meeting at the chest.
  part(.5,0,.5,15,1.2,15,5,4)
  part(3,1.2,5,10,1.3,8,1,0)
  part(7,2,9,2,9,2,0)
  part(4,8.2,8.25,8,1.2,2.4,0,6)
  for(let h of [4.3,5.8,7.3])part(5,h,7.1,6,.72,4.6,1,0)
  part(7.45,4.2,6.7,1.1,4.5,.7,0)
  for(let x of [2.55,11.45]){
    const left=x<8
    part(x,1.1,2.1,2,1.8,8,1,0)
    part(x+.15,2.5,2.1,1.7,2.9,2,0,6)
    part(left?4:10.7,4.8,7.65,1.3,4,1.65,0,6)
    part(left?4:10.7,4.65,4.15,1.3,1.1,4,1,0)
    part(left?4.9:8,5.2,3.9,3.1,1.05,1.12,0)
    part(left?6.62:8.05,6.15,3.72,1.33,3.35,1.85,6)
    part(left?6.26:9.01,7.6,3.5,.73,1.12,1.5,1)
  }
  // Recessed eye sockets, a narrow jaw and a low brow.
  part(4.7,10.6,5.35,6.6,4.8,5.7,0,6)
  part(5.35,9.62,5.05,5.3,1.02,4.1,1,0)
  part(4.94,13.18,4.96,6.12,1.35,1.18,0,6)
  for(let x of [5.35,8.75])part(x,11.42,5.1,1.9,1.82,.3,2)
  part(7.5,10.84,5,1,.98,.56,2)
  part(5.86,10.17,4.91,4.28,.55,.42,0)
  for(let x of [6.78,7.91,9.04])part(x,10.16,4.81,.17,.45,.22,1)
  const model=()=>({parent:'minecraft:block/block',textures:{particle:blockRoot+id,bone:blockRoot+id},elements:pieces})
  save(assets+'/models/block/'+id+'.json',model())
  part(.18,.36,.19,5.32,5.7,15.5,3,4)
  part(3.56,.88,.1,10.6,3.42,10.41,5,3)
  part(10,.14,1.17,5.9,6.4,13.98,3,4)
  part(.66,5.55,1.3,6.58,2.28,10.81,3,7)
  part(1.8,6.28,7.4,4.33,3.5,6.13,5,3)
  part(9.8,5.7,4.8,4.7,3.17,9.7,5,3)
  save(assets+'/models/block/'+id+'_buried.json',model())
}
function vesselModel(id){
  const {a,rect,dot}=brush(32)
  const colors=[
    ['918f8b','b3b2ac','dad9ce','eeeae0','fbf9ee'],
    ['232128','343236','433a3a','645150','ad8066'],
    ['654338','91583c','bb8653','d6a263','ffe4a5'],
    ['4f5456','6c7777','919a94','b3b8b0','dedccc']]
  for(let i=0;i<4;i++){
    let ox=(i%2)*16,oy=(i>>1)*16
    for(let y=0;y<16;y++)for(let x=0;x<16;x++){
      const edge=Math.min(x,y,15-x,15-y)
      const p=hash(x+i*16,y,733)%31
      dot(x+ox,y+oy,colors[i][edge===0?1:y===1||x===1?4:p<5?2:p>28?4:3])
    }
  }
  for(let z of [3,12]){
    dot(z,3,'c3bcaf');dot(z,12,'b3b7ad');dot(z,13,'ffffef')
  }
  rect(7,5,8,10,'c3bfaf');rect(5,7,10,8,'c3bfaf')
  rect(7,7,8,8,'ede8d7');dot(7,6,'fffff1')
  png(assets+'/textures/block/'+id+'.png',[a])
  const uv=[[0,0,8,8],[8,0,16,8],[0,8,8,16],[8,8,16,16]]
  let parts=[]
  function part(from,to,i,top=i){
    parts.push({from,to,faces:Object.fromEntries(['up','down','north','east','south','west']
      .map(side=>[side,{texture:'#body',uv:uv[side==='up'?top:i]}]))})
  }
  part([3,1,.5],[13,7.9,15.5],0)
  part([2.6,7.9,.3],[13.4,8.6,15.7],1)
  part([2.5,8.6,.4],[13.5,10.34,15.6],0)
  part([3.5,10.34,.6],[12.5,11.54,15.4],0)
  part([4.5,11.54,1.5],[11.5,12,14.5],0)
  for(let x of [3.1,10.9])part([x,0,0],[x+2,1.1,16],3)
  for(let z of [1.45,13.18]){
    part([2.23,1.18,z],[13.77,7.89,z+1.37],3)
    part([2,6.33,z-.04],[14,8.84,z+1.41],1)
    for(let x of [1.82,13.81])part([x,6.96,z+.36],[x+.37,8.22,z+1],2)
    part([2.26,8.86,z],[13.74,10.45,z+1.37],3)
    part([3.4,10.45,z],[12.6,11.62,z+1.37],0)
  }
  for(let z of [.09,15.44]){
    part([6,5,z],[10,9,z+.47],1)
    part([6.81,5.74,z-.08],[9.19,8.26,z+.55],2)
    part([7.66,6.05,z-.16],[8.34,7.98,z+.63],1)
  }
  return {parent:'minecraft:block/block',textures:{body:blockRoot+id,particle:'#body'},elements:parts}
}
function remnantAtlas(){
  const skin=['612f43','823b49','a74855','b75759','c66a67']
  const ridge=['b75f5c','ce7673','e99984','ffc89d','ffe0ae']
  return Array.from({length:16},(_,y)=>Array.from({length:64},(_,x)=>{
    const f=hash(x,y,116)%13
    return (y>=8&&y<12?ridge:skin)[f<2?1:f===5?4:f<8?2:3]
  }))
}
png(assets+'/textures/entity/remnant.png',[remnantAtlas()])
function scopeModel(id){
  const {a,rect,dot,disc}=brush()
  const stripes=[
    ['251d27','503239','724438','985d42','b78652','684238','503239','30212b'],
    ['422430','955333','d18841','f1b764','ffe098','cb8639','875138','50333a'],
    ['0e1d29','183540','24575b','347375','56978e','406662','213f4b','192633'],
    ['251d27','753d45','9c4344','c04d43','f5845a','b84f47','7e373d','442a32']
  ]
  stripes.forEach((stripe,j)=>stripe.forEach((c,y)=>rect((j%2)*8,floor(j/2)*8+y,(j%2)*8+7,floor(j/2)*8+y,c)))
  for(let y=0;y<16;y++)for(let x=0;x<16;x++)if(hash(x,y,399)%5===0&&y%8!==0)a[y][x]=stripes[(x>>3)+2*(y>>3)][y%8-1]
  rect(9,9,14,14,'18283b');disc(11.5,11.5,2.86,2.86,'225263')
  disc(12,12,2,2,'378591');rect(10,10,11,11,'ecfaff');dot(13,13,'75d6d6')
  png(assets+'/textures/block/'+id+'.png',[a])
  const uv=[[0,0,8,8],[8,0,16,8],[0,8,8,16],[8,8,16,16]]
  const part=(from,to,material,front,back)=>({from,to,faces:Object.fromEntries(
    ['up','down','north','east','south','west'].map(side=>[side,{texture:'#body',
       uv:uv[side==='north'&&front!=null?front:side==='south'&&back!=null?back:material]}]))})
  return {parent:'minecraft:block/block',textures:{body:blockRoot+id,particle:'#body'},elements:[
    part([2,0,2],[14,1.4,14],0),part([3,1.4,3],[13,2,13],1),part([4,2,4],[12,3,12],2),
    part([6,3,6],[10,7,10],1),part([4,5,6],[6,11,10],0),part([10,5,6],[12,11,10],0),
    part([3,8,7],[4,11,9],1),part([12,8,7],[13,11,9],1),
    part([5,7,2],[11,13,6],1),part([4,6,0],[12,14,2],2,3),part([4.5,6.5,2],[11.5,13.5,3],1),
    part([6,8,6],[10,12,13],2),part([5.5,7.5,11],[10.5,12.5,12],1),
    part([6.5,8.5,13],[9.5,11.5,15],1),part([6,8,15],[10,12,16],2,null,3),
    part([9,3,7],[14,4,9],2),part([13,3,6],[15,5,10],1)
  ]}
}
// A still surface. Most of the movement is a hairline filament below it.
// Seamless wave fields and culled internal faces keep the pool continuous.
function sampleSurface(f){
  const {a,dot}=brush(32)
  const palette=['13455991','174d628a','1d586e88','23637a83','2a6f8582','3c80957e','518f9f88','78b2b8a2']
  const wave=Math.PI*2/32
  for(let z=0;z<32;z++)for(let x=0;x<32;x++){
    const a1=wave*x,b=wave*z,cycle=f*Math.PI/6
    const t=sin(2*b+.73*cos(a1)+.22*sin(cycle))+cos(3*a1+2*b+.72*sin(2*b))*.5
          +.36*sin(3*b-a1+.6*cos(2*a1))+.18*cos(2*a1-6*b+.48*cos(cycle))
    const shade=clamp(round(3.3+1.29*t+(hash(x,z,33)%4)*.13),0,7)
    dot(x,z,palette[shade])
  }
  for(let k=0;k<11;k++){
    const x=6+k*2,z=12+floor(1.9*sin(k*.59+f*.38)+2.6*cos(k*.45))
    dot(x,z,k===4||k===7?'b7d5bbba':'83b7b882')
  }
  return a
}
function vapour(){
  const {a,dot}=brush(64)
  for(let y=0;y<64;y++)for(let x=0;x<64;x++){
    const u=(x-31.5)/31,v=(y-31.5)/31
    const curl=sin(v*9+u*5+sin(u*10))+cos(u*14-3*v)+.4*sin(v*21+u*10)
    const r=hypot(u+.046*curl,v*1.11+.08*sin(u*7))
    const skirt=clamp(1-r*r,0,1)**1.55
    const alpha=clamp(round((148+14*curl+hash(x,y,3)%12)*skirt),0,191)
    if(alpha>0)dot(x,y,(y>33?'92cadb':'deedf3')+alpha.toString(16).padStart(2,'0'))
  }
  return a
}
png(assets+'/textures/block/cup_vapour.png',[vapour()])
function shape(style,texture){
  if(texture==='dairakazura'){
    png(assets+'/textures/block/dairakazura_fibre.png',[tile('fibre')])
    return {parent:'minecraft:block/cube_column',textures:{end:blockRoot+texture,side:blockRoot+'dairakazura_fibre'}}
  }
  if(texture==='cup_pore'){
    // Declare the sprite as a particle texture for the pre-atlas clients.
    const block=cube(texture)
    block.textures.particle=blockRoot+'cup_vapour'
    return block
  }
  if(['cross','cap','nest','hotnest'].includes(style))return {parent:'minecraft:block/cross',textures:{cross:blockRoot+texture}}
  if(style==='hob')return {parent:'minecraft:block/cube_bottom_top',
    textures:{top:blockRoot+texture,side:blockRoot+'hearth_plate_side',bottom:blockRoot+'hearth_plate_side'}}
  if(style==='shiver')return {parent:'minecraft:block/block',ambientocclusion:false,
    textures:{all:blockRoot+texture,particle:'#all'},elements:[{from:[0,0,0],to:[16,14,16],
      faces:Object.fromEntries(['up','down','north','west','south','east'].map(k=>[k,k==='up'?{texture:'#all'}:{texture:'#all',cullface:k}]))}]}
  return cube(texture)
}
// Small differences in height, direction and number of stems break up
// the regular block grid. The warm centre stays visible on every real flower.
function springFlowers() {
  const list=[{model:blockRoot+'eternal_flower',weight:2}]
  for(const [i,stems] of [
      [[4,6,.79],[10,10,.74]],[[9,4,1.03],[4,9,.65]],
      [[3,10,.6],[12,6,.92],[6,6,.72]],[[5,9,.82]],[[7,8,.91],[12,10,.53]]
  ].entries()) {
    const {a,dot,disc,stroke}=brush()
    const name='eternal_flower_'+(i+1)
    const base=[4,9,6,11,6][i]
    for(const [x,y,s] of stems) {
      stroke(base,15,x,y+1,'264949')
      stroke(base+1,15,x+1,y+1,'588465')
      for(let sign of [-1,1]){
        stroke(base,15,base+sign*4,11,'426d50')
        stroke(base+sign,15,base+sign*4,12,'80a65d')
        stroke(base+sign,14,base+sign*5,13,'62874d')
      }
    }
    for(const [x,y,s] of stems) {
      for(let k=0;k<5;k++){
        const u=x+2.55*s*cos(i*.51+k*1.257),v=y+2.35*s*sin(i*.51+k*1.257)
        disc(u,v+.6,2*s,1.84*s,'bfa986')
        disc(u,v,2*s,1.94*s,'fff3cc')
        dot(round(u),round(v-.45),i%2?'fffef3':'fffce9')
      }
      disc(x,y,1.3*s,1.35*s,'eaa45c')
      dot(x,y,'f2cf63')
    }
    png(assets+'/textures/block/'+name+'.png',[a])
    save(assets+'/models/block/'+name+'.json',shape('cross',name))
    list.push({model:blockRoot+name,weight:i===3?1:2})
  }
  const file=assets+'/blockstates/eternal_flower.json'
  const state=read(file)
  state.variants['ripe=true']=list
  save(file,state)
}
springFlowers()

for(const [key,id,zh,en,style,tip,detail] of blocks){
  const growing=['NEST','THERMAL','WATER_CAP','FRUIT_VINE'].includes(key), lamp=key==='STONE_LIGHT'||key==='HEATER'
  if(key==='HEATER')png(assets+'/textures/block/hearth_plate_side.png',[tile('hobside')])
  const cut=['cross','cap','nest','hotnest'].includes(style)
  const variants={}
  if(key==='FOSSIL'){
    png(assets+'/textures/block/'+id+'.png',[tile(style)])
    png(assets+'/textures/block/'+id+'_end.png',[tile(style+'_end')])
    const textures={end:blockRoot+id+'_end',side:blockRoot+id}
    save(assets+'/models/block/'+id+'.json',{parent:'minecraft:block/cube_column',textures})
    save(assets+'/models/block/'+id+'_horizontal.json',{parent:'minecraft:block/cube_column_horizontal',textures})
    variants['axis=y']={model:blockRoot+id}
    variants['axis=z']={model:blockRoot+id+'_horizontal',x:90}
    variants['axis=x']={model:blockRoot+id+'_horizontal',x:90,y:90}
  }else if(key==='REMAINS'){
    burialModels(id)
    for(const [rot,side] of ['north','east','south','west'].entries())
      for(const exposed of [false,true])
        variants['exposed='+exposed+',facing='+side]={model:blockRoot+id+(exposed?'':'_buried'),y:rot*90}
  }else if(key==='SCOPE'||key==='VESSEL'){
    save(assets+'/models/block/'+id+'.json',key==='SCOPE'?scopeModel(id):vesselModel(id))
    for(const [rot,side] of ['north','east','south','west'].entries())variants['facing='+side]={model:blockRoot+id,y:rot*90}
  }else for(let suffix of growing?['','_bud']:lamp?['','_lit']:['']){
    const name=id+suffix
    const path=assets+'/textures/block/'+name+'.png'
    const frameCount=style==='flow'?8:style==='shiver'?12:style==='eye'||style==='pupil'||key==='FALSE_BLOOM'?4:1
    const frames=seq(frameCount,f=>style==='shiver'?sampleSurface(f):['cap','cross'].includes(style)?sprig(key,f,!suffix):tile(lamp&&suffix?(style==='hob'?'heat':'on'):style,f,!suffix))
    png(path,frames)
    if(frameCount>1)save(path+'.mcmeta',{animation:{frametime:style==='flow'?2:style==='pupil'?21:style==='eye'?12:6}})
    variants[growing?'ripe='+(!suffix):lamp?'lit='+!!suffix:'']={model:blockRoot+name}
    save(assets+'/models/block/'+name+'.json',shape(style,name))
  }
  save(assets+'/blockstates/'+id+'.json',{variants})
  save(assets+'/models/item/'+id+'.json',cut?sprite(blockRoot+id):{parent:blockRoot+id})
  const drop=key in special?special[key]:id
  save(data+'/loot_tables/blocks/'+id+'.json',{type:'minecraft:block',pools:drop?[{rolls:1,
    entries:[{type:'minecraft:item',name:'deepwell:'+drop}],conditions:[{condition:'minecraft:survives_explosion'}]}]:[]})
  const tool=['wood','tooth','paper'].includes(style)?'axe':['petal','pore','cap','nest','hotnest'].includes(style)?'hoe':'pickaxe'
  if(!cut&&style!=='flow'&&!miners[tool].values.includes('deepwell:'+id))miners[tool].values.push('deepwell:'+id)
  tr('block.deepwell.'+id,zh,en)
  tr('block.deepwell.'+id+'.tip',tip,detail)
}
for(const [tool,d] of Object.entries(miners))save(res+'/data/minecraft/tags/blocks/mineable/'+tool+'.json',d)
for(const [key,id,zh,en,n,tip,detail] of items){
  tr('item.deepwell.'+id,zh,en)
  if(tip)tr('item.deepwell.'+id+'.tip',tip,detail)
  png(assets+'/textures/item/'+id+'.png',[icon(key)])
  save(assets+'/models/item/'+id+'.json',sprite(itemRoot+id))
}
png(assets+'/textures/mob_effect/diving.png',[diving()])
function traceIcon(){
  const {a,disc,stroke,dot,outline}=brush(18)
  disc(8.5,8.5,7,7,'245258');disc(8.5,8.5,6.3,6.3,'17273b')
  for(const x of [4,7,10,13]){
    const z=(x===4||x===13)?6:4
    disc(x,z,1.2,1.6,'d6deb2')
  }
  disc(8.5,10,3.6,2.8,'86c7af')
  stroke(4,14,14,4,'27182e');stroke(3,14,14,3,'e1755f')
  outline('131a2d');dot(12,5,'ffe48b')
  return a
}
png(assets+'/textures/mob_effect/masked_trail.png',[traceIcon()])
function mirageIcon(){
  const {a,disc,stroke,dot,outline}=brush(18)
  const iris=(x,y,h,b)=>{
    disc(x,y,6,2.8,b);disc(x,y,3,3,h)
    disc(x,y,1,2,'36253d');dot(x+1,y-1,'fffdd7')
    stroke(x-6,y,x-3,y-3,h);stroke(x+3,y+3,x+6,y,h)
  }
  iris(7,6,'67a8b1','c7f1d9')
  iris(10,11,'bf77ba','ffe69d')
  for(const [x,y] of [[2,13],[4,11],[12,3],[14,2]])dot(x,y,'ffc481')
  outline('201329')
  return a
}
png(assets+'/textures/mob_effect/fault_vision.png',[mirageIcon()])
// Eight ceramic, keratin and eye pigments used by the articulated body
// features. These panels follow the same 64 x 32 layout as the fauna rig.
function hollowAtlas(){
  const panels=[
    ['191c29','202338','333243','53404d'],
    ['ab8061','d2ac86','efd49c','fff1c3'],
    ['4a2935','754341','9e634e','cd8d69'],
    ['732e36','9b3939','d35e43','ff9865'],
    ['13333a','245158','37716b','55988a'],
    ['0b111e','0f111f','171729','1f1c29'],
    ['46bca4','77ecd0','9dffea','efffeb'],
    ['cf742c','f3ac39','ffd462','fff8bb']]
  return Array.from({length:128},(_,y)=>Array.from({length:128},(_,x)=>{
    const k=floor(y/32)*2+floor(x/64), u=x%64,v=y%32
    const g=(x*11+y*23+((x*31+y*7)^((x+y)*17)))%29
    const band=(v+floor(1.35*sin(.75*u)+.8*cos(u*.32-v*.28)))&7
    const tone=k>=5?(g<=2?1:g>25?3:2):band===0?1:band===1?3:g<2?0:g>21?1:2
    return panels[k][tone]
  }))
}
png(assets+'/textures/entity/hollow.png',[hollowAtlas()])

// Spare cloth, red gussets, a leather mail bag and a wax-sealed flap.
function dispatchAtlas(){
  const panels=[
    ['bf8c5d','dcb079','f6dba1','fff1cc'],
    ['682430','963337','bc4240','dc6147'],
    ['392328','583430','804433','aa6442'],
    ['744629','a36732','daa14d','ffe69c'],
    ['b58f6f','e1c49a','fff1c6','fff8dd'],
    ['4c3029','784936','a96f46','e6b973'],
    ['0a2027','153940','21545a','43857e'],
    ['650f24','841523','bf2021','f84027']]
  return Array.from({length:128},(_,y)=>Array.from({length:128},(_,x)=>{
    const k=floor(y/32)*2+floor(x/64), u=x%64, v=y%32
    const grain=(x*19+y*7+(x^y)*11+(x*37^y*31))%31
    const seam=u%8
    const n=k===0?seam===0?0:seam===1?3:grain===0?1:2:
       grain>24?3:grain<4?1:grain===19?0:2
    return panels[k][n]
  }))
}
png(assets+'/textures/entity/dispatch.png',[dispatchAtlas()])
tr('effect.deepwell.diving','绝界行','Last Dive')
for(const [k,[zh,en]] of Object.entries(messages))tr('deepwell.expedition.'+k,zh,en)
// Standalone silhouettes in aged brass, verdigris and shell.
function relicIcon(id) {
  const {a,rect,dot,disc,stroke,outline}=brush()
  const k='241d30',s='534054',o='8e5153',b='ca784a',w='edb668',l='fff1ba',
        sky='79dabe',deep='275064',m='398887',g='a2afad',sil='ebf4e7',red='b43d32'
  switch(id) {
    case 'geburo_tuft':
      // Two pale tufts meet a dark braid under a red string. Thin
      // blue-green beads are drops of fluid, not a second socket.
      for(const side of [-1,1]){
        const x=side<0?7:8
        stroke(x,7,x+side*5,3,s);stroke(x,6,x+side*4,2,w)
        stroke(x,5,x+side*3,1,sil);stroke(x,5,x+side*5,4,l)
        stroke(x,7,x+side*5,6,g);stroke(x,8,x+side*4,8,s)
        stroke(x,8,x+side,12,o);stroke(x,12,x+side*3,14,s)
        stroke(x,9,x+side*4,12,w);stroke(x+side,10,x+side*4,11,l)
      }
      rect(6,6,9,9,o);stroke(5,7,10,6,red);stroke(6,9,9,8,b)
      stroke(6,6,9,7,'ff895e');dot(8,8,l);dot(5,5,sky);dot(11,5,sky)
      stroke(2,6,2,8,m);dot(2,7,sky);dot(1,8,deep);dot(2,8,sil)
      break
    case 'recollection':
      // Flattened brass ring and a chipped plate, with an open pupil.
      stroke(8,13,11,11,o);stroke(10,12,13,13,b);dot(13,12,w);dot(13,14,o)
      disc(7,7,6.2,6.3,s);disc(7,7,5.7,5.6,b);disc(7,7,4.5,4.5,w)
      disc(7,7,4,4,k);disc(7,7,3.4,3.3,deep)
      stroke(4,9,7,5,m);stroke(5,9,8,6,sky);stroke(9,9,10,7,m);dot(6,7,sil)
      stroke(3,4,5,2,l);stroke(4,12,6,13,o);rect(12,5,14,9,s);rect(12,5,13,7,g)
      rect(5,1,8,2,b);rect(5,1,7,1,l);dot(13,8,red);dot(11,10,l);dot(9,4,l)
      break
    case 'sun_sphere':
      disc(7.5,8,5.2,6.4,o);disc(7,7,4.6,5.5,b);disc(7,7,4,4.5,w)
      disc(6,6,3,4,l);disc(7,6,1.5,2.3,'fffcf5')
      stroke(3,6,12,10,o);stroke(2,7,10,11,w);stroke(3,8,10,11,s)
      rect(6,8,9,11,deep);rect(7,8,8,10,sky);dot(7,9,sil)
      rect(6,1,9,2,w);rect(6,1,7,1,l)
      break
    case 'scale_umbrella':
      rect(7,1,8,13,o);rect(7,10,7,13,w);rect(6,13,8,14,b);dot(5,12,l);dot(7,14,l)
      for(let x=1;x<=14;x++){
        let u=abs(7.5-x)
        let height=round(2+u*u*.12)
        for(let y=height;y<=9-(x%3===1?0:1);y++){
          let q=(x+2*floor(y/2))%4
          dot(x,y,y===height?l:y===8?o:y%2===0?[deep,m,m,sky][q]:[sky,deep,m,g][q])
        }
      }
      stroke(7,2,4,8,w);stroke(8,2,11,8,b)
      break
    case 'frost_weave':
      for(let x=2;x<=13;x++){
        let h=round(2*sin(.53*x)),v=round((14-x)/3)
        for(let y=0;y<8;y++)
          dot(x,y+2+h+v,y===0?l:y===7?deep:(x+y)%5===0?sil:([g,m,sky,sky][(x-y+16)%4]))
        if(x%2===1)stroke(x,10+h+v,x-1,11+h+v,sky)
      }
      dot(10,1,l);dot(4,12,l);break
    case 'gold_shaker':
      disc(8,9.5,5.8,5.1,deep);disc(7.5,9,4.6,4.7,m)
      rect(6,3,9,6,s);rect(4,2,11,4,b);rect(5,1,10,3,w);rect(6,1,9,2,o)
      for(let y of [7,11]){rect(3,y,12,y+1,o);rect(4,y,11,y,w);rect(5,y,7,y,l)}
      rect(6,8,9,11,deep);disc(7,9,1.2,1.5,w);dot(7,9,l);dot(11,10,l)
      dot(2,3,l);dot(1,8,w);dot(13,6,w);break
    case 'weather_vane':
      rect(7,3,8,14,b);rect(7,6,7,13,w);stroke(1,10,14,10,l);stroke(2,9,4,8,w);stroke(2,11,4,12,o)
      disc(8,6,4.2,3.3,deep);disc(7,5,3.8,2.5,m);stroke(9,4,13,2,l);stroke(9,6,14,4,w)
      stroke(11,6,13,5,b);stroke(6,7,10,5,sky);disc(5,4,2,2,w);dot(5,3,k);dot(3,4,l)
      rect(4,1,6,1,red);dot(2,4,w);rect(6,13,9,14,s);dot(9,11,l);break
    case 'ghost_seek':
      stroke(1,8,4,3,o);stroke(2,6,6,3,l);stroke(10,7,13,2,b);dot(14,2,l)
      stroke(2,9,13,9,w)
      for(let x of [4,11]){
        disc(x,9,3.5,3.8,b);disc(x,8,3,3,w);disc(x,9,2.55,2.64,deep)
        disc(x,9,2,2,m);stroke(x-1,10,x+1,8,sky);dot(x-1,8,sil);dot(x,11,sky)
      }
      break
    case 'iron_shears':
      for(let i of [-1,1]){
        let x=i===1?11:4
        disc(x,11,3,3,b);disc(x,11,2,2,w);disc(x,11,1.5,1.5,deep)
        stroke(x,10,8-i*5,1,g);stroke(x+1,9,9-i*5,1,sil);stroke(x+1,8,10-i*4,3,s)
      }
      disc(8,7,1.8,1.8,b);dot(8,7,l);break
    case 'water_cup':
      rect(6,7,9,13,o);rect(7,8,8,13,w);rect(4,13,11,14,b);rect(5,13,8,13,l)
      disc(8,6,5.6,4.6,b);disc(7,5,5.1,4,w)
      disc(7.5,4,6.5,2.9,l);disc(7.5,4,5.5,1.9,deep);disc(7,4,4,1.2,sky)
      stroke(3,5,9,4,sil);rect(3,6,4,9,m);stroke(4,5,3,10,sky);dot(3,11,sil)
      disc(8,8,1.5,1.5,deep);dot(8,8,sky);break
    case 'thousand_wedge':
      for(let i=0;i<10;i++){
        let x=2+i,y=13-i
        for(let j=-floor(i*.27);j<=floor(i*.24);j++)dot(x+j,y+j,j===0?l:j<0?g:o)
      }
      stroke(8,2,13,7,o);stroke(9,1,14,6,w);stroke(7,4,11,8,b);stroke(9,2,13,6,s)
      disc(11,4,2.4,2.4,b);disc(11,4,1.6,1.6,red);dot(10,3,l);break
    case 'blaze_reap':
      stroke(2,14,11,5,o);stroke(1,13,10,4,w);stroke(1,12,9,4,b)
      for(let i of [3,5,7])stroke(i-1,13-i,i+1,15-i,s)
      for(let i=0;i<3;i++)stroke(4+i,2,12+i,10,i===1?g:s)
      stroke(5,1,11,4,sil);stroke(10,4,13,8,deep)
      disc(9,5,3,3,s);disc(9,5,2,2,o);disc(9,5,1.3,1.3,red);dot(9,5,l)
      stroke(10,10,13,7,w);stroke(11,11,14,8,g);dot(11,10,l)
      break
    case 'star_thread':
      stroke(5,2,12,7,w);stroke(4,3,10,9,o)
      for(let i=0;i<6;i++)stroke(5+i,4+i,2+i,9+i,[deep,m,sky,sil,sky,m][i])
      stroke(1,9,7,14,b);stroke(1,8,7,13,l);stroke(8,13,13,4,g)
      stroke(12,4,14,2,w);stroke(10,6,14,6,l);stroke(12,4,12,8,sil);dot(12,6,l)
      stroke(10,11,13,10,sky);stroke(13,10,13,13,m);dot(12,14,sky);break
    case 'unheard_bell':
      disc(7.5,12,2.4,2.4,o);disc(7.5,12,1.6,1.4,w)
      disc(7,3,2,2,b);dot(7,3,k);disc(7.5,8,4.8,5.4,deep);disc(7,8,3.5,4,m)
      stroke(6,5,5,9,sky);stroke(4,10,11,10,l);rect(3,11,12,12,o);rect(2,11,13,11,w)
      rect(4,3,10,4,b);rect(5,3,8,3,l);stroke(7,7,11,7,w);stroke(9,5,9,9,l)
      dot(9,7,sil);dot(3,6,w);break
  }
  outline(k)
  return a
}
const variations=read(tools+'/field_relics.json')
for(const [id,zh,en,cnTip,enTip] of variations.items){
  png(assets+'/textures/item/'+id+'.png',[relicIcon(id)])
  save(assets+'/models/item/'+id+'.json',sprite(itemRoot+id))
  tr('item.deepwell.'+id,zh,en)
  tr('item.deepwell.'+id+'.tip',cnTip,enTip)
}
for(const [id,labels] of Object.entries(variations.strings))tr(id,...labels)

for(const [j,code] of ['zh_cn','en_us'].entries())save(assets+'/lang/'+code+'.json',strings[j])
function unlock(name,source) {
  const recipe='deepwell:'+name
  const have={trigger:'minecraft:inventory_changed',conditions:{items:[{items:['deepwell:'+source]}]}}
  const known={trigger:'minecraft:recipe_unlocked',conditions:{recipe}}
  save(data+'/advancements/recipes/'+name+'.json',{parent:'minecraft:recipes/root',
    criteria:{have,known},requirements:[['have','known']],rewards:{recipes:[recipe]}})
}
function recipes(name,count,...ids){
  unlock(name,ids.find(id=>!id.includes(':')))
  save(data+'/recipes/'+name+'.json',{type:'minecraft:crafting_shapeless',category:'misc',
    ingredients:ids.map(id=>({item:id.includes(':')?id:'deepwell:'+id})),result:{item:'deepwell:'+name,count}})
}
unlock('hearth_plate','pottery_shard')
save(data+'/recipes/hearth_plate.json',{type:'minecraft:crafting_shaped',category:'misc',pattern:[' E ','BPB',' C '],
  key:{E:{item:'deepwell:echo_flake'},P:{item:'deepwell:pottery_shard'},B:{item:'minecraft:brick'},C:{item:'minecraft:copper_ingot'}},
  result:{item:'deepwell:hearth_plate',count:1}})
recipes('vibration_stone',2,'echo_flake','minecraft:glowstone_dust','minecraft:amethyst_shard')
recipes('water_cap',1,'water_mushroom','minecraft:mycelium')
recipes('salt_hamashirama',1,'hamashirama','sea_salt')
recipes('abyss_stew',1,'minecraft:bowl','gankimasu','dark_egg','water_mushroom')
recipes('ottobasu_pot',1,'minecraft:bowl','ottobasu_meat','sea_salt','minecraft:carrot')
recipes('hamashirama_soup',1,'minecraft:bowl','salt_hamashirama','minecraft:kelp')
for(const [id,meal] of [['gankimasu','roast_gankimasu'],['neritantan_meat','neritantan_roast'],['ottobasu_meat','ottobasu_roast'],['spring_egg','baked_spring_egg']])
  for(const [mode,ticks] of [['smelting',200],['smoking',100],['campfire_cooking',600]]){
    unlock(meal+'_'+mode,id)
    save(data+'/recipes/'+meal+'_'+mode+'.json',{type:'minecraft:'+mode,category:'food',
      ingredient:{item:'deepwell:'+id},result:'deepwell:'+meal,experience:0.35,cookingtime:ticks})
  }
console.log('Regenerated',blocks.length,'field blocks,',items.length,'items,',variations.items.length,'additional items, 19 recipes and two languages.')

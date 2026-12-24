import {Canvas} from './textures.mjs'
// Each skin is an eight-panel 128px atlas. Model UVs pick the coat, paws, eyes and shell.
const colors={
  leafear:[0x80a457,0xf7dfac,0x744730,0xef9677,0xfffae5,0x201c1e,0xffdd70,0x496d3a],
  spineback:[0x8f3e55,0xc98573,0x482439,0x7ccc73,0xffd6a0,0x140f20,0xeaf786,0x622f4a],
  lantern_claw:[0x317791,0xc1d6a6,0x183451,0xffae52,0xffecc4,0x111222,0xffdd5f,0x51b6bc],
  abyss_emperor:[0x513675,0xe3a85f,0x271e3a,0xd37937,0xffdea0,0x130d20,0xff4b5a,0x9570b8]
}
const tone=(col,d)=>[16,8,0].reduce((n,shift)=>n|(Math.min(255,Math.max(0,Math.round(((col>>shift)&255)+d)))<<shift),0)
for(const [id,p] of Object.entries(colors)){
  const c=new Canvas(128)
  for(let k=0;k<8;k++)for(let x=0;x<64;x++)for(let y=0;y<32;y++){
    const n=((x*37+y*41+Math.imul(x+4,y+3)*31+k*13)%17)-8
    const fur=(id==='leafear'||id==='spineback')
    const line=(x+Math.floor((y+1)/3)*2)%6
    let d=k===5?0:k===6||k===4?n*.35:n
    if(k===0||k===7||k===2){
      if(fur) d+=line===0&&y%3!==2?-17:line===1&&y%3!==0?11:0
      else d+=y%5===0?-15:y%5===1?11:(x+(y%5)*2)%10===0?13:0
      if(k===7)d+=Math.abs((x%7)-3)===y%5?21:0
    }
    c.dot(64*(k%2)+x,32*(k>>1)+y,tone(p[k],d))
  }
  c.export('textures/entity/'+id)
}

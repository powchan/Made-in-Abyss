// Original pixel art for the seven forests, quarries and working gardens.
import {Canvas,ink,brass,steel,aqua,gem,star,root} from '../textures.mjs'
import {readFileSync,writeFileSync} from 'node:fs'
import {resolve} from 'node:path'
const bands=JSON.parse(readFileSync(resolve(root,'../../deepwell-depths.json'),'utf8'))
const mix=(a,b,q)=>[16,8,0].reduce((s,k)=>s|(Math.round((1-q)*((a>>k)&255)+q*((b>>k)&255))<<k),0)
function colors(rgb){return [mix(rgb,0x0a1023,.76),mix(rgb,0x0e1721,.5),mix(rgb,0x101224,.23),rgb,mix(rgb,0xfff1ce,.27),mix(rgb,0xfffee5,.62),mix(rgb,0xffffff,.87)]}
function rand(x,y,z){
    let n=Math.imul(x+7829,38227)^Math.imul(y-23771,88289)^Math.imul(z+9673,71297)
    n=Math.imul(n^(n>>>14),0x5bd1e995)
    return ((n^(n>>>12))>>>0)/4294967296
}
function outline(c){
    const set=(i,j)=>i>=0&&j>=0&&i<c.w&&j<c.h&&c.raw[j*(c.w*4+1)+i*4+4]>0
    let todo=[]
    for(let i=0;i<c.w;i++)for(let j=0;j<c.h;j++)
        if(!set(i,j)&&(set(i-1,j)||set(i+1,j)||set(i,j-1)||set(i,j+1)))todo.push([i,j])
    for(const [i,j] of todo)c.dot(i,j,ink)
    return c
}
const preview=new Canvas(34*25,34*7)
function copy(c,u,v){
    let s=Math.floor(32/c.w)
    for(let x=0;x<c.w;x++)for(let y=0;y<c.h;y++){
        const col=c.raw.readUInt32BE(y*(4*c.w+1)+x*4+1)
        preview.fill(u*34+x*s,v*34+y*s,s,s,(col&255)?col>>>8:0x354247)
    }
}
const motifs=[
[[3,9],[4,6],[7,3],[10,5],[11,9],[12,10],[3,10]],
[[3,5],[6,3],[7,6],[9,6],[11,3],[13,7],[8,12],[3,5]],
[[3,11],[8,3],[10,7],[13,6],[8,13],[6,8],[3,11]],
[[2,5],[5,7],[8,3],[10,7],[13,5],[10,11],[6,11],[2,5]],
[[3,6],[8,3],[13,6],[12,9],[8,13],[4,9],[3,6]],
[[3,10],[3,5],[8,9],[12,5],[12,10],[8,12],[3,10]],
[[4,4],[10,3],[13,7],[11,11],[6,12],[4,9],[6,6],[9,6],[9,9],[7,9]]]
function motif(c,i,t,dx=0,dy=0){
    let pts=motifs[i]
    for(let j=0;j<pts.length-1;j++){
        let [x,y]=pts[j],[u,v]=pts[j+1]
        c.line(x+dx,y+dy,u+dx,v+dy,j%2?t[3]:t[4])
    }
    if(i!==6){c.dot(8+dx,8+dy,t[6]);c.dot(8+dx,12+dy,t[5])}
}
const sample='log planks leaves crag bricks tiles mosaic pillar glyph ore metal jet thorn glass lamp nest berry herb cap fruit leaf mushroom ingot fiber tea'.split(' ')
for(const [i,band] of bands.entries()){
    let [wood,rock,trim,leaf,metal]=band.colors.map(s=>colors(parseInt(s,16)))
    const id=band.id+'_'
    function art(k,draw,size=16,cat='block'){
        let c=new Canvas(size)
        draw(c)
        if(cat==='item'&&k!=='door')outline(c)
        c.export('textures/'+cat+'/'+id+k)
        if(sample.includes(k))copy(c,sample.indexOf(k),i)
    }
    const it=(k,f)=>art(k,f,32,'item')
    const pix=(k,f)=>art(k,c=>{for(let x=0;x<16;x++)for(let y=0;y<16;y++)c.dot(x,y,f(x,y,rand(x,y,i+91)))})
    const grit=(x,y)=>rand((x/2)|0,(y/2)|0,i*2+11)
    for(let s=0;s<=1;s++){
        let base=s?'stripped_log':'log'
        let p=s?colors(mix(wood[4],trim[2],.21)):wood
        pix(base,(x,y,r)=>{
            let col=(x+Math.round(Math.sin((y+i+x*.24)*.5)*.9))&15
            let q=rand(col,(y/6)|0,i)
            let a=col%5
            return mix(p[a===0&&q<.84?1:a===1?3:2],p[q>.76?4:2],r*.46)
        })
        pix(base+'_end',(x,y,r)=>{
            const u=Math.max(Math.abs(x-7.5),Math.abs(y-7.5)),d=Math.hypot(x-6,y-8)
            return u>=7&&!s?p[1]:mix(p[(Math.floor(d+.3*r)%3===0)?2:3],p[4],r*.45)
        })
    }
    pix('planks',(x,y,r)=>{
        let a=(x+5*(y>>2))&15,b=y%4
        return b===3||a===0?wood[1]:mix(wood[b===0?4:3],wood[r>.84?5:2],.41*grit(x,y))
    })
    pix('leaves',(x,y,r)=>{
       let a=grit(x,y)
       if(a<.23&&r<.73)return null
       if(r>.972)return trim[4]
       return leaf[Math.floor(Math.min(5,1+a*2.8+r*1.35))]
    })
    pix('ladder',(x,y,r)=>x===1||x===14?wood[1]:x===2||x===13?wood[4]:y%4===1&&x>2&&x<14?wood[4]:y%4===2&&x>2&&x<14?wood[2]:null)
    art('trapdoor',c=>{
        c.fill(0,0,16,16,wood[1]);c.fill(1,1,14,14,wood[4]);c.fill(2,2,12,12,wood[2])
        for(let x of [3,9])for(let y of [3,9])c.fill(x,y,4,4,null)
        c.line(6,14,9,14,trim[4]);for(let x of [2,12])c.fill(x,0,2,3,steel[3])
    })
    function door(c,top){
        for(let x=0;x<16;x++)for(let y=0;y<16;y++)c.dot(x,y,wood[x===0||x===15?0:x%4===1?2:3])
        c.fill(1,1,14,14,wood[4]);c.fill(2,2,12,12,wood[1])
        c.fill(3,3,10,10,top?null:wood[2])
        if(!top){motif(c,i,trim);c.fill(12,1,3,2,trim[4]);c.fill(0,11,3,2,steel[2])}
        else{c.line(7,2,7,13,wood[4]);c.line(2,7,13,7,wood[4]);c.fill(0,3,3,2,steel[2]);c.fill(7,7,2,2,metal[4])}
    }
    art('door_top',c=>door(c,true))
    art('door_bottom',c=>door(c,false))
    it('door',c=>{
        for(let s=0;s<2;s++){
            let t=new Canvas(16);door(t,s===0)
            for(let x=0;x<16;x++)for(let y=0;y<16;y++){
                let col=t.raw.readUInt32BE(y*65+x*4+1)
                c.dot(8+x,16*s+y,(col&255)?col>>>8:null)
            }
        }
    })
    function rawrock(c){
        for(let x=0;x<16;x++)for(let y=0;y<16;y++){
            let a=grit(x,y),r=rand(x,y,i)
            let q=(Math.sin((x+y*2)*Math.PI/8+3*i)+1)*.5
            let color=mix(rock[2],rock[4],(.55*a+.3*r+.15*q)*.82)
            c.dot(x,y,r<.03?mix(color,trim[4],.37):color)
        }
    }
    art('crag',rawrock)
    art('ore',c=>{
        rawrock(c)
        for(let [x,y,s] of [[2,3,2],[9,3,2],[6,8,3],[13,8,2],[2,13,1],[10,13,2]]){
            c.disk(x,y,s,metal[0]);c.disk(x,y,s-1,metal[3]);c.dot(x,y-1,metal[5]);c.dot(x+1,y+1,metal[2])
        }
    })
    for(let form of ['ashlar','bricks','tiles','rubble','mosaic','metal','weave','pillar','pillar_end','glyph']){
        const p=form==='metal'?metal:form==='weave'?colors(mix(metal[2],trim[4],.35)):rock
        art(form,c=>{
            for(let x=0;x<16;x++)for(let y=0;y<16;y++){
                const w=form==='bricks'?8:form==='rubble'?4:form==='pillar'?4:form==='tiles'?8:16
                const h=form==='bricks'||form==='rubble'?4:form==='tiles'?8:16
                let a=(x+((form==='bricks'||form==='rubble')?(y>>2)*(w>>1):0))%w,b=y%h
                let r=rand(x,y,i*232+1)
                if(form==='rubble'){a=(a+(r<.22?1:0))%w;b=(b+(r>.8?1:0))%h}
                let q=a===w-1||b===h-1?1:a===0||b===0?4:3
                if(form==='weave')q=2+(x+y)%2
                if(form==='metal'&&x+y>10&&x+y<15)q++
                if(form==='tiles'&&((x>>3)^(y>>3)))q--
                c.dot(x,y,mix(p[q],p[2],r*.4))
            }
            if(['mosaic','glyph','pillar_end','weave'].includes(form)){
                for(let x of [1,13])for(let y of [1,13])c.fill(x,y,2,2,trim[3])
                if(form==='glyph'){c.fill(2,2,12,12,p[1]);motif(c,i,metal)}
                else if(form==='pillar_end'){c.fill(3,3,10,10,p[1]);c.fill(4,4,8,8,p[4]);c.fill(5,5,6,6,p[3])}
                else {
                    for(let x=0;x<16;x++)for(let y=0;y<16;y++){
                        const d=Math.abs(x-7.5)+Math.abs(y-7.5)
                        if(d===6||d===2)c.dot(x,y,trim[4])
                        if(d===7)c.dot(x,y,p[1])
                    }
                }
            }
            if(form==='pillar')for(let y of [0,14]){c.fill(0,y,16,2,p[1]);c.fill(0,y,16,1,trim[3])}
        })
    }
    pix('glass',(x,y,r)=>x===0||y===0?metal[4]:x===15||y===15?metal[2]:x+y===6||x+y===22?metal[5]:null)
    pix('grate',(x,y,r)=>y===0||y===15?metal[1]:x%5===0?metal[3]:((x+y)%8===0||(x-y)%8===0)?metal[2]:null)
    for(let k of ['jet','thorn','lamp','nest']){
        art(k,c=>{
            const p=k==='nest'?wood:rock,q=k==='thorn'?colors(0xea6c39):metal
            for(let x=0;x<16;x++)for(let y=0;y<16;y++){
                let d=Math.min(x,y,15-x,15-y)
                c.dot(x,y,d===0?p[1]:d===1?p[4]:d===2?trim[2]:p[0])
            }
            if(k==='jet'){
                for(let y of [3,7]){
                    c.line(3,y+4,7,y,q[4],2);c.line(8,y,12,y+4,q[3],2)
                }
            }else if(k==='thorn'){
                for(let x of [5,10])for(let y of [7,12]){
                    c.poly([[x-2,y],[x,y-4],[x+1,y]],q[3]);c.line(x-2,y,x,y-4,q[5])
                }
            }else if(k==='lamp'){
                c.fill(3,3,10,10,q[5]);motif(c,i,wood);c.fill(7,7,2,2,q[6])
            }else{
                for(let y=1;y<16;y+=3)c.line(0,y,15,y-2,p[2])
                c.disk(8,8,5,p[1]);c.disk(8,8,4,ink)
                for(let x of [6,10])c.disk(x,8,1,trim[5])
                c.fill(4,12,9,1,leaf[4])
            }
        })
    }
    // Root, stem and fruit silhouettes differ by environment, not only by colour.
    function sprig(c,x,y,d,h,v=leaf) {
        c.poly([[x,y],[x+4*d,y-1],[x+6*d,y-h],[x+3*d,y-h+1],[x,y-2]],v[1])
        c.line(x,y-1,x+5*d,y-h+1,v[4])
        c.line(x+1*d,y-3,x+4*d,y-h+1,v[3])
    }
    function mushroom(c,x,y,q,r) {
        c.line(x,y,x+1,y-5,brass[4],2)
        c.line(x+1,y,x+2,y-4,brass[2])
        c.line(x-r,y-4,x+r,y-4,q[1])
        c.poly([[x-r,y-5],[x-r+2,y-7],[x,y-8-(i%3)],[x+r-1,y-7],[x+r,y-5]],q[3])
        c.line(x-r+1,y-6,x,y-8,q[5]);c.dot(x+2,y-6,q[5])
    }
    for(let k of ['sapling','berry','herb','cap']){
        for(let young of (k==='sapling'?[false]:[true,false])){
            art(k+(young?'_bud':''),c=>{
                if(k==='cap'){
                    mushroom(c,5,15,metal,young?2:4)
                    if(!young)mushroom(c,10,10,trim,4)
                    return
                }
                let h=young?6:k==='berry'?10:13
                let q=k==='herb'?metal:leaf
                c.line(7,15,7,16-h,k==='sapling'?wood[1]:q[1],2)
                c.line(8,15,8,16-h,k==='sapling'?wood[3]:q[3])
                for(let n=0;n<h-1;n+=4){
                    sprig(c,8,15-n,1,4+(i%4),q)
                    sprig(c,7,14-n,-1,5+i%3,q)
                }
                if(k==='berry'&&!young){
                    for(let [x,y] of [[4,10],[9,5],[12,12]]){
                        c.disk(x,y,2,trim[2]);c.disk(x,y-1,1,trim[4]);c.dot(x-1,y-1,trim[6])
                    }
                }else if(k==='herb'&&!young){
                    c.disk(8,3,2,trim[3]);star(c,8,3,2,trim)
                }
            })
        }
    }
    it('ingot',c=>{
        c.poly([[2,18],[6,12],[19,6],[26,8],[29,16],[13,25],[2,22]],metal[1])
        c.poly([[3,18],[7,12],[14,15],[13,23],[3,21]],metal[3])
        c.poly([[14,15],[25,10],[28,16],[14,23]],metal[2])
        c.poly([[6,12],[19,6],[25,9],[14,15]],metal[4])
        c.line(6,12,14,15,metal[6]);c.line(14,15,13,22,metal[5]);c.line(15,15,25,10,metal[5])
        for(let j=0;j<=i;j++)c.line(16+j*1.65,18-j,17+j*1.65,19-j,metal[4])
    })
    it('raw',c=>{
        for(let [x,y,r] of [[10,13,6],[18,10,7],[23,17,6],[14,20,8],[7,24,4]]) {
            c.disk(x,y,r,rock[1]);c.disk(x-1,y-1,r-1,rock[3]);gem(c,x,y-1,r-1,r-1,metal)
        }
    })
    it('leaf',c=>{
        for(let n=0;n<3;n++){
            sprig(c,15,27-6*n,1,6+i%3,metal)
            sprig(c,14,24-6*n,-1,4+i%2,leaf)
        }
        c.line(14,28,16,7,leaf[3],2);gem(c,16,8,4,6,trim)
    })
    it('fruit',c=>{
        c.line(17,13,21,3,wood[3],2);sprig(c,19,10,-1,6)
        for(let [x,y,r] of [[[15,19,8]],[[12,16,6],[19,20,7]],[[14,16,5],[18,22,5],[20,12,4]],[[11,16,6],[21,16,6],[16,22,6]],[[12,15,7],[19,20,8]],[[16,20,5],[12,15,4],[19,12,5],[19,22,4]],[[15,17,10]]][i]){
            c.disk(x,y,r,trim[1]);c.disk(x,y-1,r-1,trim[3]);c.disk(x-2,y-3,r/2,trim[4]);c.disk(x-3,y-4,1.5,trim[6])
            if(i===6)gem(c,x,y+1,4,5,metal)
        }
    })
    it('fiber',c=>{
        for(let x=0;x<7;x++){
            let n=x*2
            c.line(6+n,26,10+n,17,leaf[1+x%4],2);c.line(10+n,17,6+n,7-(x%3)*2,trim[1+x%4],2)
        }
        c.line(10,14,22,17,wood[4],2);c.line(10,18,21,15,wood[2],2)
    })
    it('mushroom',c=>{mushroom(c,10,20,trim,7);mushroom(c,19,15,metal,8);mushroom(c,19,26,metal,6)})
    it('tea',c=>{
        c.disk(15,19,10,steel[4]);c.disk(15,18,9,steel[1])
        c.fill(11,5,9,10,steel[3]);c.fill(10,5,11,3,steel[5]);c.fill(12,2,7,4,wood[3])
        c.disk(15,20,8,metal[3]);c.fill(9,14,13,2,metal[5]);c.line(8,17,9,23,steel[5],2)
        c.fill(13,2,6,1,wood[5]);motif(c,i,brass,8,12)
    })
}
if(process.argv.includes('--preview'))preview.export('../../../../../.cache/depth-resources')
export {bands,colors,mix,rand,motif,outline}

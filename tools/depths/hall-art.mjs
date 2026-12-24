// Raised brass, local enamel and an ivory inlay for readable numbers in dim caves.
import {bands,colors,rand,mix,motif,outline} from './art.mjs'
import {Canvas,ink,brass,steel,star,gem} from '../textures.mjs'
const preview=new Canvas(36*17,36*7)
function show(c,x,y) {
    let s=Math.floor(32/c.w)
    for(let i=0;i<c.w;i++)for(let j=0;j<c.h;j++){
        const v=c.raw.readUInt32BE((4*c.w+1)*j+i*4+1)
        preview.fill(x*36+i*s+2,y*36+j*s+2,s,s,(v&255)?v>>>8:0x2b343b)
    }
}
function ring(c,x,y,r,p,width=2) {
    for(let i=-r;i<=r;i++)for(let j=-r;j<=r;j++){
        let a=Math.hypot(i,j)
        if(a>r+.3||a<r-width+.2)continue
        c.dot(x+i,y+j,p[a<=r-width+1?(i+j>0?2:3):i+j>0?1:4])
    }
}
const forms='guide rune_0 rune_1 rune_2 vault altar cache workshop trap trophy trophy_lit ward ward_lit'.split(' ')
let scroll=new Canvas()
scroll.disk(15,16,12,ink);scroll.disk(15,16,10,steel[2]);ring(scroll,15,16,12,brass,3)
scroll.disk(15,16,8,steel[0]);ring(scroll,15,16,7,steel,1)
for(let i=0;i<8;i++){
    let a=i*Math.PI/4
    scroll.line(15+7*Math.sin(a),16+7*Math.cos(a),15+10*Math.sin(a),16+10*Math.cos(a),brass[4])
}
scroll.poly([[24,4],[17,18],[13,15]],0xf67d52)
scroll.poly([[6,27],[17,18],[13,15]],0xa4fae9)
scroll.line(15,16,24,4,0xffdea4);scroll.disk(15,16,2,brass[2]);scroll.dot(15,15,brass[5])
outline(scroll).export('textures/item/ruin_chart')
for(let [i,b] of bands.entries()){
    let [wood,rock,p,leaf,q]=b.colors.map(s=>colors(parseInt(s,16)))
    let name=b.id+'_'
    const t=colors(mix(q[3],0xffd965,.6)),a=colors(parseInt(b.animals[8].tint,16))
    for(let [n,form] of forms.entries()){
        let c=new Canvas(16)
        let v=form==='cache'||form==='workshop'?wood:form.startsWith('rune')?p:rock
        for(let y=0;y<16;y++)for(let x=0;x<16;x++){
            let d=Math.min(x,15-x,y,15-y)
            let shade=x===0||y===0?3:d===0?0:d===1?2:1+(rand(x,y,i+n)<.31?1:0)
            c.dot(x,y,v[shade])
        }
        for(let x of [1,12])for(let y of [1,12]){
            c.fill(x,y,3,3,v[0]);c.fill(x,y,2,2,t[3]);c.dot(x,y,t[5])
        }
        let lit=form.endsWith('_lit')
        if(form==='guide'){
            c.fill(4,2,8,12,t[1]);c.fill(4,2,7,11,t[4]);c.fill(3,2,10,2,t[5]);c.fill(3,11,10,2,t[3])
            for(let y=5;y<11;y+=2)c.fill(5,y,y===7?3:5,1,p[1])
            c.fill(9,9,3,4,0xbd4534);c.dot(10,10,0xffd679)
        }else if(form.startsWith('rune')){
            c.fill(3,2,10,12,v[0]);c.fill(2,3,12,10,v[0])
            for(let x=3;x<=12;x++)c.dot(x,2,p[4]),c.dot(x,13,p[3])
            for(let x=0;x<n;x++){
                const l=7-2*(n-1)+4*x
                c.fill(l,4,2,8,p[4]);c.fill(l,4,1,7,0xfffbe6)
                c.fill(l,4,2,1,0xffef94);c.fill(l,11,2,1,0xffef94)
            }
        }else if(form==='vault'){
            for(let x of [2,11]){c.fill(x,2,3,12,t[2]);c.fill(x,2,1,11,t[4])}
            c.fill(0,6,16,4,t[1]);c.fill(0,6,16,2,t[4])
            gem(c,7.5,7.5,6,7,t);c.disk(7.5,7,1.6,q[0]);c.fill(7,7,2,4,q[0])
        }else if(form==='altar'){
            c.fill(2,2,12,12,p[0]);c.fill(1,5,14,6,p[0])
            ring(c,8,8,6,t);motif(c,i,a);star(c,8,8,3,p)
        }else if(form==='cache'){
            for(let y of [3,7,11]){
                c.fill(0,y,16,1,v[0]);c.fill(0,y+1,16,1,v[3])
            }
            for(let x of [2,12]){c.fill(x,0,2,16,steel[2]);c.fill(x,0,1,16,steel[4])}
            c.fill(5,5,6,6,p[1]);c.fill(7,5,2,6,p[5]);c.fill(5,7,6,2,p[5])
        }else if(form==='workshop'){
            for(let x of [2,12]){c.fill(x,0,2,16,t[2]);c.fill(x,0,1,16,t[4])}
            c.fill(3,2,10,12,steel[0]);c.fill(2,4,12,8,steel[0]);motif(c,i,p)
            c.fill(4,13,8,1,t[4])
        }else if(form==='trap'){
            c.line(3,11,7,3,0x9f3e30,2);c.line(7,3,12,11,0x9f3e30,2);c.fill(3,11,10,2,0xdd6339)
            c.fill(7,5,2,4,0xffbb69);c.fill(7,10,2,1,0xffec98)
        }else if(form.startsWith('trophy')){
            let d=lit?t:a
            c.fill(2,2,12,12,d[0]);ring(c,8,8,6,d,1);motif(c,i,lit?p:d)
            if(lit)star(c,7,7,4,t)
            c.fill(5,13,6,1,lit?t[5]:d[2])
        }else{
            let d=lit?colors(0xe45423):p
            for(let y=-4;y<=4;y++){
                let x=Math.abs(y)
                c.fill(x+1,y+8,14-2*x,1,d[lit?5:3])
            }
            c.disk(7.5,8,3,d[lit?3:1]);c.fill(7,6,2,5,lit?d[6]:d[0]);c.dot(6,6,d[5])
        }
        c.export('textures/block/'+name+form);show(c,n,i)
    }
    let token=new Canvas()
    token.disk(15,16,12,t[0]);token.disk(15,16,10,p[1]);ring(token,15,16,12,t,3);ring(token,15,16,9,a,1)
    motif(token,i,q,7,8)
    for(let j=0;j<3;j++)token.fill(11+j*4,26,2,4,j===1?p[3]:t[3])
    star(token,21,7,4,p)
    outline(token).export('textures/item/'+name+'token');show(token,13,i)
    let c=new Canvas()
    const bar=(x,y,u,v,d,w=3)=>{c.line(x,y,u,v,d[1],w);c.line(x,y-1,u,v-1,d[4],Math.max(1,w-2))}
    switch(i){
        case 0:
            c.fill(7,7,13,19,wood[2]);c.fill(9,7,8,18,q[3])
            for(let j=6;j<27;j+=3)c.line(7,j,19,j-2,p[(j%2)+3])
            for(let j of [5,25])bar(4,j,22,j,t,4)
            c.line(19,19,27,22,p[4]);c.line(27,22,25,14,p[5]);star(c,25,13,3,q)
            break
        case 1:
            c.poly([[2,8],[14,12],[28,6],[26,16],[29,23],[23,26],[12,23],[7,25],[5,20]],p[2])
            for(let x of [5,10,15,20,25])c.line(x,10,x+2,22,p[3])
            bar(3,8,14,12,t);bar(14,12,28,6,t);gem(c,14,14,5,6,q)
            for(let x of [9,16,23])star(c,x,21,2,p)
            break
        case 2:
            for(let j=4;j>=0;j--){
                let x=j*4
                c.poly([[7+x,9+j*2],[12+x,2+j*3],[10+x,15+j*2],[5+x,23],[3+x,18]],p[j%2+3])
                c.line(4+x,18,10+x,6+j*3,p[5])
            }
            bar(4,24,24,13,wood,4);gem(c,8,23,6,6,q)
            break
        case 3:
            for(let x of [7,14,21]){
                bar(x,6,x+4,19,steel);star(c,x,5,3,t)
            }
            c.poly([[3,12],[14,15],[25,12],[27,24],[20,28],[9,28],[5,23]],wood[2])
            bar(4,13,15,16,t);bar(15,16,25,13,t)
            c.fill(13,16,4,10,p[4]);c.fill(10,19,10,4,p[4]);star(c,14,20,2,p)
            break
        case 4:
            c.poly([[2,4],[16,9],[28,3],[27,12],[21,23],[13,28],[4,19],[12,16]],p[2])
            for(let x of [5,11,17,23,27]){c.line(x,6,15,23,p[4]);c.line(x,7,14,18,q[3])}
            ring(c,15,23,5,t);star(c,18,14,4,q)
            break
        case 5:
            ring(c,16,8,6,t,3)
            c.poly([[12,10],[20,10],[28,23],[25,27],[5,27],[3,23]],t[2])
            c.poly([[12,10],[15,10],[11,23],[4,23]],t[4])
            bar(5,24,26,24,t);gem(c,17,18,6,7,p)
            break
        case 6:
            ring(c,15,16,12,q,3);ring(c,15,16,8,p,2)
            for(let [x,y] of [[15,5],[26,16],[15,27],[4,16]]){bar(15,16,x,y,steel);gem(c,x,y,3,4,t)}
            gem(c,15,16,7,8,p);star(c,12,14,4,q)
    }
    outline(c).export('textures/item/'+name+'prize');show(c,14,i)
    c=new Canvas()
    if(i===0){
        for(let n=0;n<4;n++){
            bar(5+5*n,10-n*2,9+5*n,27-n*3,t,4)
            c.disk(5+5*n,10-n*2,2,a[1]);c.dot(5+5*n,10-n*2,p[4])
        }
        bar(5,18,26,10,wood,4);gem(c,16,15,5,6,p)
    }else if(i===1){
        ring(c,9,22,5,t)
        c.poly([[4,14],[10,9],[19,8],[28,3],[27,10],[17,13],[21,19],[16,24],[10,24]],a[3])
        bar(5,14,25,6,q);gem(c,13,16,6,6,p);c.fill(15,14,5,2,ink);star(c,23,18,4,t)
    }else if(i===2){
        bar(5,27,20,12,wood,5);bar(7,15,17,25,t,5)
        c.poly([[9,9],[29,2],[22,22]],steel[3])
        for(let n=0;n<4;n++)bar(12+n*4,9-2*n,22+n*2,19-4*n,steel)
        gem(c,11,20,5,6,p)
    }else if(i===3){
        ring(c,15,16,11,leaf,4)
        for(let j=0;j<6;j++){
            let x=15+10*Math.sin(j*Math.PI/3),y=16+10*Math.cos(j*Math.PI/3)
            for(let k of [-1,1]){c.disk(x+k*2,y,2,p[3]);c.disk(x,y+k*2,2,p[4])}
            c.disk(x,y,1.5,t[4])
        }
        star(c,15,11,5,t)
    }else if(i===4){
        bar(5,28,23,7,q,4);bar(13,13,23,20,steel)
        for(let x of [11,18,25])gem(c,x,10+(x-18)*.3,x===18?6:4,x===18?8:6,p)
        star(c,21,5,5,p)
    }else if(i===5){
        for(let y of [4,26])bar(5,y,25,y,t,4)
        for(let x of [6,24])bar(x,5,x,26,t)
        c.poly([[8,6],[22,6],[11,24],[20,24]],p[2])
        c.poly([[8,9],[22,9],[15,15]],t[4]);c.poly([[8,24],[22,24],[15,18]],t[3])
        c.line(15,14,15,22,t[4]);star(c,20,8,3,t)
    }else{
        ring(c,15,16,10,p)
        bar(5,26,25,6,t,3)
        for(let j of [0,1]){
            let x=j?23:8,y=j?8:23,d=j?a:q
            c.disk(x,y,6,d[1]);c.disk(x-1,y-1,5,d[3]);c.fill(x-3,y-1,7,2,d[6]);if(j)c.fill(x-1,y-3,2,7,d[6])
        }
        star(c,15,15,5,t)
    }
    outline(c).export('textures/item/'+name+'arm');show(c,15,i)
    show(scroll,16,i)
}
if(process.argv.includes('--preview'))preview.export('../../../../../.cache/depth-ruins')

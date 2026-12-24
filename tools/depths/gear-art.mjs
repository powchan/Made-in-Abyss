// Hand-built UV panels for vanilla biped equipment. Every layer uses its local
// ore colour and fabric, and has a different visor, hem and breastplate inlay.
import {bands,colors,rand,mix,motif,outline} from './art.mjs'
import {Canvas,ink,brass,steel,star,gem} from '../textures.mjs'
const preview=new Canvas(36*15,36*7)
const show=(c,k,i)=>{
    const n=4*c.w+1
    for(let y=0;y<c.h;y++)for(let x=0;x<c.w;x++){
        const v=c.raw.readUInt32BE(n*y+x*4+1)
        preview.dot(k*36+x+2,i*36+y+2,(v&255)?v>>>8:0x28343a)
    }
}
function box(c,x,y,w,h,col){
    c.fill(x,y,w,h,col[1]);c.fill(x+1,y+1,w-2,h-2,col[3])
    c.line(x,y,x+w-1,y,col[4]);c.line(x,y+1,x,y+h-2,col[3])
    c.dot(x+1,y+1,col[5]);c.dot(x+w-2,y+h-2,col[2])
}
function bar(c,x,y,u,v,t,w=3){
    c.line(x,y,u,v,t[1],w+1);c.line(x,y-1,u,v-1,t[3],w-1)
    c.line(x,y-1,u,v-1,t[5])
}
const badges=[
    ['..gg..','.gggg.','..gg..','..gg..','.g..g.'],
    ['g....g','gg..gg','.gggg.','..gg..','...g..'],
    ['.g....','..ggg.','gggggg','...g..','..g...'],
    ['..gg..','g.gg.g','.gggg.','..gg..','..gg..'],
    ['..gg..','.g..g.','g....g','.g..g.','..gg..'],
    ['g.gg.g','.gggg.','..gg..','..gg..','.gggg.'],
    ['.gggg.','g....g','g.gg.g','g..gg.','.gg...']
]
for(let [i,b] of bands.entries()){
    const [wood,rock,trim,leaf,m]=b.colors.map(s=>colors(parseInt(s,16)))
    const z=colors(mix(rock[1],m[2],.38)),stripe=colors(mix(trim[3],0xffd765,.25))
    const dark=colors(mix(m[1],0x232838,.6))
    const icon=(c,k,n)=>{outline(c).export('textures/item/'+b.id+'_'+k);show(c,n,i)}
    const badge=(c,x,y,a=1)=>{
        for(let [v,r] of badges[i].entries())for(let [u,ch] of [...r].entries())
            if(ch==='g')c.fill(x+u*a,y+v*a,a,a,stripe[u+v<5?5:3])
    }
    const a=new Canvas(64,32),p=new Canvas(64,32)
    // The inner layer appears only under the cuirass and greaves.
    box(a,8,0,8,8,m);box(a,16,0,8,8,z)
    for(let x of [0,8,16,24]){
        box(a,x,8,8,8,m);a.fill(x,10,8,1,stripe[4])
        if(x===8){
            a.fill(9,11,6,5,null);a.fill(8,11,1,5,m[2]);a.fill(15,11,1,5,m[2])
            a.fill(10,9,4,1,stripe[2]);a.fill(11,9,2,2,stripe[5])
            if(i===1||i===4||i===6){a.fill(9,14,6,2,z[2]);a.fill(10,14,4,1,stripe[4])}
            if(i===2||i===5)a.fill(11,11,2,2,m[4])
            if(i===5)a.fill(9,15,6,1,stripe[3])
        }else{
            if(x===24)badge(a,25,10)
            else {a.fill(x+2,11,4,4,z[2]);a.fill(x+3,11+i%2,2,2,stripe[3])}
        }
    }
    // Body and shoulder plates. Keep the gauntlet translucent gap above the cuff.
    for(let [x,w] of [[16,4],[20,8],[28,4],[32,8]]){
        box(a,x,20,w,12,z);box(a,x,20,w,7,m)
        a.fill(x,27,w,1,m[2]);a.fill(x,29,w,2,dark[2]);a.fill(x,30,w,1,stripe[3])
        if(w===8){a.fill(x+1,21,6,5,m[1]);badge(a,x+1,21);a.fill(x+3,29,2,2,stripe[5])}
        p.fill(x,26,w,6,dark[2]);p.fill(x,30,w,1,stripe[3])
    }
    box(a,20,16,8,4,m);box(a,28,16,8,4,z);box(a,44,16,4,4,m);box(a,48,16,4,4,dark)
    for(let x=40;x<56;x+=4){
        box(a,x,20,4,5,m);a.fill(x,24,4,1,stripe[4])
        box(a,x,27,4,4,z);a.fill(x,28,3,1,m[4]);a.dot(x+1,30,stripe[5])
        if(i===4||i===6)a.fill(x+1,25,2,2,m[2])
    }
    for(let x=0;x<16;x+=4){
        box(p,x,20,4,12,dark);box(p,x,20,4,4,z)
        p.fill(x+1,24,2,3,m[2]);p.fill(x,25,4,1,stripe[3]);p.dot(x+1,25,stripe[5])
        box(a,x,27,4,5,m);a.fill(x,27,4,1,stripe[4]);a.fill(x,31,4,1,dark[1])
        if(i%2===0)a.fill(x+1,26,2,3,m[4])
    }
    box(a,8,16,4,4,dark);box(p,4,16,4,4,dark);box(p,8,16,4,4,dark)
    a.export('textures/models/armor/'+b.id+'_layer_1')
    p.export('textures/models/armor/'+b.id+'_layer_2')
    show(a,13,i)
    let c=new Canvas()
    c.fill(5,9,22,14,z[2]);box(c,5,8,22,6,m);box(c,8,5,16,5,m)
    c.fill(5,12,22,3,stripe[3]);c.fill(8,13,16,1,stripe[5]);c.fill(9,15,14,10,null)
    for(let x of [5,22])box(c,x,15,5,11,m)
    if(i===1||i===4||i===6){box(c,10,20,12,6,z);c.fill(11,21,10,1,stripe[4])}
    if(i===2||i===5)box(c,14,13,4,7,m)
    gem(c,15,10,4,5,stripe)
    if(i===0||i===2||i===3||i===5)for(let x of [6,25])bar(c,x,11,x+(x<10?-3:3),4,stripe)
    if(i===6)star(c,16,7,5,trim)
    icon(c,'helmet',0)
    c=new Canvas()
    box(c,7,6,18,21,z);box(c,6,6,20,14,m)
    c.fill(11,3,10,4,null);c.fill(13,7,6,2,z[1]);c.fill(10,10,12,10,m[1]);badge(c,10,10,2)
    for(let x of [2,22]){box(c,x,5,8,10,m);c.fill(x,12,8,2,stripe[4])}
    c.fill(7,23,18,3,stripe[3]);gem(c,15,24,4,4,stripe)
    icon(c,'chestplate',1)
    c=new Canvas()
    for(let x of [6,18]){box(c,x,7,8,21,z);box(c,x,12,8,9,m);c.fill(x,19,8,2,stripe[3]);c.fill(x,26,8,2,m[2])}
    box(c,6,4,20,7,m);c.fill(6,6,20,2,stripe[3]);gem(c,15,7,4,4,stripe)
    icon(c,'leggings',2)
    c=new Canvas()
    for(let x of [6,19]){box(c,x,7,9,17,z);box(c,x-3,19,12,7,m);box(c,x-1,7,11,5,m);c.fill(x-3,25,12,2,z[1]);c.fill(x,12,9,2,stripe[4])}
    icon(c,'boots',3)
    for(let [j,k] of ['sword','pickaxe','axe','hoe','shovel'].entries()){
        c=new Canvas()
        bar(c,4,28,22,10,wood,3);bar(c,4,28,10,22,z,4);bar(c,6,26,7,25,stripe,3)
        if(j===0){
            c.poly([[9,18],[20,6],[29,2],[26,11],[14,23]],m[2])
            c.poly([[9,18],[20,6],[29,2],[12,20]],m[4])
            c.line(13,18,27,4,m[5]);c.line(14,21,26,9,m[3])
            bar(c,6,13,19,26,stripe,3);gem(c,12,20,4,5,m)
            if(i===3||i===6)star(c,22,8,4,stripe)
        }else if(j===1){
            c.poly([[6,4],[15,3],[22,6],[28,13],[29,24],[24,16],[17,10]],m[2])
            c.line(6,4,15,3,m[4]);c.line(15,3,23,7,m[5]);c.line(23,7,28,14,m[4]);c.line(28,14,29,23,m[3])
            gem(c,21,9,4,5,stripe)
        }else if(j===2){
            c.poly([[7,8],[16,2],[29,11],[26,18],[18,20],[15,16],[18,13],[12,11]],m[2])
            c.poly([[7,8],[16,2],[26,10],[17,9]],m[4]);c.line(7,8,15,2,m[5]);bar(c,16,4,27,14,stripe)
        }else if(j===3){
            c.poly([[6,3],[16,3],[27,12],[23,16],[14,8]],m[2]);bar(c,8,4,17,5,m)
            bar(c,17,6,25,13,m,4);c.line(6,3,17,4,m[5]);gem(c,20,10,3,4,stripe)
        }else{
            c.poly([[14,10],[22,3],[29,2],[28,10],[21,17],[16,16]],m[2])
            c.poly([[14,10],[22,3],[29,2],[21,11],[16,16]],m[4]);c.line(15,10,22,3,m[5])
            bar(c,13,14,18,19,stripe);gem(c,20,11,3,4,m)
        }
        icon(c,k,4+j)
    }
    c=new Canvas()
    for(let x of [4,16]){box(c,x,8,11,15,m);box(c,x+3,11,5,9,z)}
    for(let y of [9,16,20])bar(c,11,y,20,y-2,stripe)
    star(c,7,8,3,m)
    icon(c,'binding',9)
    let fruit=colors(mix(trim[4],0xdd5621,.4))
    c=new Canvas()
    c.poly([[3,14],[11,6],[22,7],[29,16],[25,23],[15,27],[5,23]],wood[2])
    c.poly([[3,14],[11,6],[22,7],[29,16],[15,22]],brass[3])
    for(let x=8;x<23;x+=6){c.disk(x,13+Math.floor(4*rand(x,0,i)),3,fruit[2]);c.dot(x-1,13+Math.floor(4*rand(x,0,i)),fruit[5])}
    bar(c,5,19,19,24,leaf);bar(c,19,24,27,17,leaf)
    icon(c,'ration',10)
    for(let j=0;j<2;j++){
        c=new Canvas()
        let cap=j?colors(mix(trim[3],0x9e4321,.65)):trim
        bar(c,4,28,28,4,wood)
        for(let k=0;k<3;k++){
            let x=10+k*6,y=21-k*6
            c.disk(x,y,5,k%2?leaf[2]:fruit[2]);c.disk(x,y-1,4,k%2?leaf[4]:fruit[4])
            bar(c,x-5,y-2,x+3,y+5,cap,4)
            if(j)for(let z of [-2,2])c.line(x+z-1,y-2,x+z+1,y+1,wood[1])
        }
        if(j){star(c,17,5,3,brass);star(c,24,19,2,brass)}
        icon(c,j?'meal':'skewer',11+j)
    }
}
let journal=new Canvas()
journal.poly([[2,6],[17,2],[27,6],[29,25],[12,29],[3,25]],0x532e2d)
box(journal,4,5,23,22,brass)
journal.fill(6,6,20,19,0x235154);journal.fill(6,6,3,20,0x174042)
journal.fill(11,26,13,2,0xffebbf)
journal.fill(21,22,3,8,0xc74436)
for(let y of [9,15,21])bar(journal,3,y,8,y,brass,2)
for(let [x,y] of [[13,14],[16,11],[20,11],[23,14]])journal.disk(x,y,1.5,brass[4])
journal.disk(18,17,3,brass[3]);journal.disk(16,19,2,brass[4]);journal.disk(20,19,2,brass[4])
star(journal,21,6,3,brass);outline(journal).export('textures/item/field_journal')
if(process.argv.includes('--preview'))preview.export('../../../../../.cache/depth-gear')

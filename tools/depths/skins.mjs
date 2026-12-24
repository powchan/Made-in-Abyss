// A hand-drawn set of repeating material panels for the articulated animal rigs.
import {Canvas,gem,star,brass,steel} from '../textures.mjs'
import {bands,mix,colors,rand,outline,motif} from './art.mjs'
const preview=new Canvas(9*36,7*36)
for(let [i,b] of bands.entries())for(let s of b.animals){
    let n=s.slot,coat=parseInt(s.tint,16),accent=parseInt(b.colors[2],16),gemtone=parseInt(b.colors[4],16)
    let base=[coat,mix(coat,0xfff7db,.72),mix(coat,0x170e24,.6),accent,0xf5dfa8,0x161324,gemtone,mix(coat,gemtone,.38)]
    let c=new Canvas(128,128)
    for(let a=0;a<8;a++){
        let p=colors(base[a]),u=64*(a%2),v=32*Math.floor(a/2)
        for(let x=0;x<64;x++)for(let y=0;y<32;y++){
            const rough=rand(x,y,n*9+i)
            let col=mix(p[3],rough<.4?p[1]:p[5],.18*rand(x>>1,y>>1,n))
            if(a===0||a===7) {
                // Spots, pinions, scutes and bands of colour run along the body.
                let band=n+i*2, ix=(x+(y>>2)*2+band)%7,iy=(y+band*3)%6
                let mark=[ix===2&&iy<4,Math.abs(ix-3)+Math.abs(iy-3)<2,iy===0||iy===1&&ix<3,
                    (x+y*2)%7===0,(x+Math.abs(iy-3))%6<2,(ix+iy)%4===0,ix===1||iy===1&&ix<4][band%7]
                if(mark)col=mix(col,a===7?base[3]:base[2],a===7?.47:.39)
                if(n===8&&((x+y*3+4*i)%17===2))col=mix(col,0xffd152,.72)
            }
            if(a===6)col=(x+y)%4?mix(p[3],p[5],rough):p[6]
            if(a===4&&x%3===0)col=mix(col,0xffffff,.28)
            if(a===5)col=0x151225
            c.dot(x+u,y+v,col)
        }
    }
    c.export('textures/entity/'+s.id)
    const q=colors(coat),a=colors(accent),p=colors(gemtone),d=new Canvas()
    const line=(...args)=>d.line(...args)
    if(n===0){
        for(let [x,y] of [[17,13],[11,17],[21,17],[15,21],[14,14]]){
            d.disk(x,y,8,q[1]);d.disk(x,y-1,7,q[3]);d.disk(x-1,y-3,5,q[4])
        }
        line(11,13,13,10,q[6],2);line(17,9,18,11,q[5],2)
    }else if(n===1){
        d.poly([[15,3],[21,12],[26,19],[23,26],[15,29],[8,26],[6,19]],q[1])
        d.disk(16,20,8,q[3]);d.disk(15,17,6,p[3]);d.disk(12,14,2,p[5]);d.disk(18,21,3,p[2])
        line(10,22,14,25,a[4],2)
    }else if(n===2){
        d.poly([[5,25],[10,9],[26,2],[27,10],[22,20],[11,24]],q[1])
        d.poly([[6,22],[12,10],[25,4],[24,11]],q[4])
        line(4,28,25,6,a[4],2);line(8,18,16,11,q[5],2)
        for(let t=0;t<=i;t++)line(11+t*1.8,23-t*1.6,14+t*1.8,22-t*1.6,p[3])
    }else if(n===3){
        d.poly([[5,6],[16,3],[26,6],[25,22],[15,28],[6,22]],q[1])
        d.poly([[7,8],[16,5],[24,8],[23,20],[15,25],[8,20]],q[3])
        motif(d,i,a,8,8);line(8,9,15,6,q[5])
    }else if(n===4){
        d.poly([[9,2],[21,6],[24,15],[18,25],[6,29],[13,20],[13,13]],q[1])
        d.poly([[12,4],[19,7],[20,16],[14,24],[17,14]],a[5])
        line(8,28,18,15,a[4],2);line(9,6,20,11,q[2],3)
    }else if(n===5){
        for(let t=0;t<3;t++){
            let x=9+t*6,y=13-t*2
            d.poly([[x-6,y+3],[x-1,y-5],[x+4,y-3],[x+5,y+10],[x,y+13],[x-4,y+10]],q[1])
            d.poly([[x-4,y+2],[x-1,y-4],[x+3,y-2],[x+2,y+8],[x,y+11]],q[3])
            line(x-2,y,x,y-4,a[4],2)
        }
    }else if(n===6){
        d.disk(16,16,12,q[1]);d.disk(16,15,10,q[3]);gem(d,16,16,8,10,p);d.disk(13,11,2,p[6])
    }else if(n===7){
        for(let h of [0,8]){
            d.disk(10+h,16+h/2,8,q[1]);d.disk(10+h,15+h/2,7,q[3]);gem(d,10+h,15+h/2,5,6,a)
        }
        star(d,15,8,4,a)
    }else {
        for(let x of [5,25]){
            let sign=x===5?-1:1
            d.poly([[x,3],[x-4*sign,9],[x-6*sign,14],[x-9*sign,15],[x-6*sign,20],[x,15]],a[2])
            line(x,4,x-3*sign,14,a[4],2)
        }
        gem(d,15.5,18,10,11,brass);gem(d,15.5,17,8,9,p)
        motif(d,i,q,8,10);star(d,15,6,4,brass)
    }
    outline(d).export('textures/item/'+b.id+'_'+s.reward)
    for(let x=0;x<32;x++)for(let y=0;y<32;y++){
        const v=d.raw.readUInt32BE(129*y+4*x+1)
        preview.dot(n*36+x+2,i*36+y+2,(v&255)?v>>>8:0x354247)
    }
}
if(process.argv.includes('--preview'))preview.export('../../../../../.cache/depth-drops')

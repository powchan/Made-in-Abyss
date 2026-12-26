'use strict';
const {pages,inventory,cat,recipes,roman,layers,relics,icons,models,shots}=DB
const $=q=>document.querySelector(q), $$=q=>Array.from(document.querySelectorAll(q))
const by=(id)=>document.getElementById(id)
const svg=(key,size=18)=>'<svg width="'+size+'" height="'+size+'" class="si" aria-hidden="true"><use href="#g-'+key+'"/></svg>'
const pic=(key,size=30)=>'<img width="'+size+'" height="'+size+'" alt="" class="pix" data-pix="'+key+'">'
const safe=s=>String(s).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;')
const root=by('maincontent')
let pageKey='',slide=0,face=0,category='all',shelf=-1,listPage=0,picked=0,toastTimer
const pictureMap={leafear:'lantern_berry',spineback:'venom_spine',lantern_claw:'lantern_shell',abyss_emperor:'primal_heart',camp:'expedition_pot'}
const drawings=new Map()
function sketch(k) {
  const canvas=document.createElement('canvas')
  canvas.width=canvas.height=32
  const c=canvas.getContext('2d')
  if(k.endsWith('_egg')){
    const [main,dark]=DB.eggColors[k]||({leafear:['#b5cc7c','#6a513e'],spineback:['#904457','#ffcfb2'],lantern_claw:['#317f88','#f2bb69']})[k.slice(0,-10)]
    for(let y=1;y<15;y++)for(let x=1;x<15;x++){
      const r=((x-7.5)/(5+y*.095))**2+((y-8)/7.2)**2
      if(r<=1){c.fillStyle=r>.84?'#342f28':((x*6+y*7)%11<3?dark:main);c.fillRect(x*2,y*2,2,2)}
    }
  }else{
    function stroke(x,y,u,v,col,w){c.beginPath();c.moveTo(x,y);c.lineTo(u,v);c.lineWidth=w;c.strokeStyle=col;c.stroke()}
    const arrow=k==='spectral_arrow'
    stroke(4,28,26,6,'#503a30',5);stroke(4,28,26,6,arrow?'#dab762':'#bd8151',2.5)
    if(arrow){stroke(17,5,27,5,'#cf8d22',4);stroke(27,5,27,15,'#cf8d22',4);stroke(4,21,4,28,'#a59d96',3);stroke(4,28,11,28,'#a59d96',3)}
    else {stroke(14,9,22,17,'#94522e',8);stroke(19,5,27,13,'#7a6e62',9);stroke(19,5,27,13,'#e0daca',6)}
  }
  return canvas.toDataURL()
}
function bake(k){
  if(icons[k])return Promise.resolve(icons[k])
  if(drawings.has(k))return drawings.get(k)
  if(pictureMap[k])return bake(pictureMap[k])
  if(pages[k] && pages[k].icon!==k)return bake(pages[k].icon)
  if(!models[k]){
      if(k.endsWith('_spawn_egg')||k==='spectral_arrow'||k==='brush'){icons[k]=sketch(k);return Promise.resolve(icons[k])}
      throw Error('Missing icon '+k)
  }
  // Orthographic views of the mod's cuboid models, using its own face textures.
  const pending=(async()=>{
    const textures={}
    await Promise.all(Array.from(new Set(models[k].flatMap(box=>box.slice(2)))).map(async id=>{
      const tex=new Image();tex.src=icons[id];await tex.decode();textures[id]=tex
    }))
    const ca=document.createElement('canvas')
    ca.width=ca.height=160
    const c=ca.getContext('2d')
    c.imageSmoothingEnabled=false
    const P=(x,y,z)=>[80+(x-z)*4.55,82+(x+z-16)*2.32-(y-8)*5.08]
    const plane=(tex,o,u,v,shade)=>{
      c.save();c.setTransform(u[0]-o[0],u[1]-o[1],v[0]-o[0],v[1]-o[1],o[0],o[1])
      const im=textures[tex];c.drawImage(im,0,0,im.width,im.width,0,0,1.004,1.004)
      if(shade){c.fillStyle='rgba(7,23,24,'+shade+')';c.fillRect(0,0,1.004,1.004)}
      c.restore()
    }
    function distance(a) {return a[1][1]*2+.18*(a[0][0]+a[1][0]+a[0][2]+a[1][2])}
    for(const [[x,y,z],[X,Y,Z],top,front,right] of [...models[k]].sort((a,b)=>distance(a)-distance(b))){
       plane(front,P(x,Y,Z),P(X,Y,Z),P(x,y,Z),.12)
       plane(right,P(X,Y,Z),P(X,Y,z),P(X,y,Z),.29)
       plane(top,P(x,Y,z),P(X,Y,z),P(x,Y,Z),0)
    }
    icons[k]=ca.toDataURL()
    return icons[k]
  })()
  drawings.set(k,pending)
  return pending
}
function populate(scope=root){
  scope.querySelectorAll('img[data-art]:not([src])').forEach(im=>{im.src=DB.art[im.dataset.art]})
  scope.querySelectorAll('img[data-shot]:not([src])').forEach(im=>{
    im.src=shots[im.dataset.shot]
  })
  scope.querySelectorAll('img[data-pix]:not([src])').forEach(im=>{
    bake(im.dataset.pix).then(url=>{im.src=url})
  })
}
const storeKey='deepwell-wiki.1'
const studyIds=new Set(Object.entries(DB.course).flatMap(([key,v])=>v.steps.map((_,i)=>key+'.'+i)))
const tripIds=new Set(Object.entries(DB.journey).flatMap(([key,v])=>v.checks.map((_,i)=>key+'.'+i)))
let memory={book:[],pack:[],fav:[],study:[],trail:[],note:''},persist=true
try{
  const raw=JSON.parse(localStorage.getItem(storeKey)||'{}')
  for(const key of ['book','pack','fav'])if(Array.isArray(raw[key]))memory[key]=[...new Set(raw[key].filter(id=>typeof id==='string'&&(key==='book'?relics.includes(id):Object.hasOwn(key==='pack'?DB.packNames:pages,id))))]
  if(Array.isArray(raw.study))memory.study=[...new Set(raw.study.filter(id=>studyIds.has(id)))]
  if(Array.isArray(raw.trail))memory.trail=[...new Set(raw.trail.filter(id=>tripIds.has(id)))]
  if(typeof raw.note==='string')memory.note=raw.note.slice(0,3000)
}catch{persist=false}
function writeMemory(){
  try{localStorage.setItem(storeKey,JSON.stringify(memory));persist=true}catch{persist=false}
}
function say(s){clearTimeout(toastTimer);by('toast').textContent=s;by('toast').classList.add('up');toastTimer=setTimeout(()=>by('toast').classList.remove('up'),2300)}
function mark(){
  const on=memory.fav.includes(pageKey)
  const button=by('bookmark')
  if(button){
    button.innerHTML=svg('mark',17)+'<span>'+(on?'已收藏':'收藏')+'</span>'
    button.setAttribute('aria-pressed',String(on))
    button.setAttribute('aria-label',on?'移除收藏':'收藏当前词条')
  }
  by('fav-total').textContent=memory.fav.length
  by('fav-total').hidden=!memory.fav.length
  root.querySelectorAll('[data-list]').forEach(i=>i.checked=memory[i.dataset.list].includes(i.value))
  root.querySelectorAll('[data-progress]').forEach(n=>{
    const id=n.dataset.progress
    n.textContent=(id==='pack'?'已准备 ':'已收集 ')+memory[id].length+' / '+(id==='pack'?9:15)+(persist?'':' · 当前仅本次有效')
  })
  if(by('coverage'))by('coverage').style.width=(memory.book.length*100/15)+'%'
  if(['home','saved','guides'].includes(pageKey)||Object.hasOwn(DB.course,pageKey))markLessons()
  if(['home','saved','start','guides','journey'].includes(pageKey)||Object.hasOwn(DB.journey,pageKey))markJourney()
}
function favorite(k){
   memory.fav=memory.fav.includes(k)?memory.fav.filter(v=>v!==k):[k,...memory.fav]
   writeMemory();mark();say((memory.fav.includes(k)?'已加入我的笔记':'已取消收藏')+(persist?'':'，仅本次打开有效'))
   if(pageKey==='saved')notes()
}
function one(k,desc,unclick=false){
  return '<a class="mini" href="#'+k+'">'+pic(pages[k].icon,34)+'<span>'+pages[k].title+'<small>'+safe(desc||pages[k].label)+'</small></span>'+svg('right',16)+'</a>'
}
function notes(){
  by('favorites').innerHTML=memory.fav.map(k=>one(k)).join('')||'<p class="blank">还没有收藏。点开一篇词条，点击标题旁的书签就能在这里找到它。</p>'
  by('pack-review').innerHTML='<p>已准备 '+memory.pack.length+' / 9　<a class="wiki" href="#start">打开行囊清单 →</a></p>'
  by('book-review').innerHTML='<p>已收集 '+memory.book.length+' / 15　<a class="wiki" href="#relics">管理收藏清单 →</a></p><div class="mini-list">'+memory.book.map(k=>one(k)).join('')+'</div>'
  by('personal').value=memory.note
  by('memory-msg').textContent=persist?'':'浏览器限制了本地存储。请在关掉页面前导出笔记。'
  populate()
}
function notesText(){
  const list=(ids,pack=false)=>ids.length?ids.map(k=>'• '+(pack?DB.packNames[k]:pages[k].title)).join('\n'):'暂无'
  return '来自深渊　/　我的探窟笔记　2.1.0\n\n'+memory.note+'\n\n已收藏\n'+list(memory.fav)+'\n\n已准备的行囊\n'+list(memory.pack,true)+'\n\n已收集的遗物\n'+list(memory.book)+'\n\n七层全程攻略\n'+journeyNotes()+'\n\n探窟教程进度\n'+lessonNotes()
}
function exportNotes(){
  const str=notesText()
  const a=document.createElement('a')
  a.href=URL.createObjectURL(new Blob(['\uFEFF'+str],{type:'text/plain;charset=utf-8'}));a.download='探窟笔记.txt';a.click()
  setTimeout(()=>URL.revokeObjectURL(a.href),1000)
}
function runFilter(reset=true){
  const isRec=pageKey==='recipes',size=isRec?12:36
  const raw=by('filter').value.trim().toLowerCase()
  const words=raw.split(/\s+/)
  const box=isRec?by('craft-list'):by('items')
  const keys=(isRec?Object.keys(recipes):inventory).filter(k=>{
    const region=isRec?recipes[k].region:(DB.regions[k]??-2)
    const g=isRec?recipes[k].group:cat[k]
    if((shelf!==-1&&shelf!==region)||(category!=='all'&&category!==g))return false
    if(!raw)return true
    const text=(isRec?recipes[k].text:pages[k].title+' '+k+' '+pages[k].tags+' '+pages[k].text).toLowerCase()
    return words.every(w=>text.includes(w))
  })
  if(raw)keys.sort((a,b)=>Number(pages[b]?.title===raw)-Number(pages[a]?.title===raw))
  const count=Math.ceil(keys.length/size)
  listPage=reset?0:Math.min(Math.max(0,count-1),Math.max(0,listPage))
  const controls=count<2?'':'<button aria-label="上一页" data-turn="-1" '+(!listPage?'disabled':'')+'>'+svg('left',16)+'</button><label><span class="sr">跳至第几页</span><select class="go-page" aria-label="跳页">'+Array.from({length:count},(_,i)=>'<option value="'+i+'" '+(i===listPage?'selected':'')+'>'+(i+1)+'</option>').join('')+'</select> / '+count+'</label><button aria-label="下一页" data-turn="1" '+(listPage===count-1?'disabled':'')+'>'+svg('right',16)+'</button>'
  let list=keys.slice(listPage*size,(listPage+1)*size).map(k=>isRec?recipes[k].html:one(k)).join('')
  if(!list)list='<p class="blank">没有匹配的'+(isRec?'配方。白笛和冠冕请看下方的鉴定台说明。':'词条。')+' <button data-reset="yes">重置筛选</button>　<button id="wider">搜索全站</button></p>'
  box.className=isRec?'recipes':'mini-list'
  box.innerHTML=list
  by('counter').textContent=keys.length+(isRec?' 条配方':' 条记录')
  by('turner').innerHTML=by('page-tail').innerHTML=controls
  $$('[data-filter]').forEach(x=>x.setAttribute('aria-pressed',String(x.dataset.filter===category)))
  $$('[data-shelf]').forEach(x=>x.setAttribute('aria-pressed',String(+x.dataset.shelf===shelf)))
  if(current()===pageKey)try{history.replaceState({id:pageKey,shelf,category,listPage,query:by('filter').value},'')}catch{}
  populate(box)
}
function changePage(page){
  listPage=page
  runFilter(false)
  $('.browsebar').scrollIntoView({block:'start'})
  by('turner').querySelector('select')?.focus({preventScroll:true})
}
function planGear(){
  const layer=by('plan-layer').value, way=by('plan-source').value
  const people=Number(by('plan-count').value)
  const cost=Object.create(null)
  const add=(amount,key)=>{for(const [k,n] of Object.entries(recipes[layer+'_'+key].cost))cost[k]=(cost[k]||0)+amount*n}
  for(const button of $$('[data-gear]')){
    const key=button.dataset.gear,id=layer+'_'+key
    if(button.dataset.prefix!==layer){
      button.innerHTML=pic(id,28)+'<span>'+pages[id].title+'</span>'
      button.dataset.prefix=layer
    }
    if(button.getAttribute('aria-pressed')==='true')add(people,key)
  }
  const req=by('requirements')
  const binding=layer+'_binding',fibre=layer+'_fiber'
  const n=cost[binding]||0
  if(!n){delete req.dataset.ingots;delete req.dataset.bindings;delete req.dataset.fibres;req.innerHTML='<p>点上面的图标选择要做的装备。</p>';populate(by('tailor'));return}
  const spec='binding_'+way
  const bCount=recipes[layer+'_'+spec].count
  const batches=Math.ceil(n/bCount)
  add(batches,spec)
  const fCount=recipes[fibre].count
  const units=Math.ceil(cost[fibre]/fCount)
  add(units,'fiber')
  const present=(k,amount)=>k==='stick'?'<span>木棍 × '+amount+'</span>':'<a href="#'+k+'">'+pic(k,26)+'<span>'+pages[k].title+' × '+amount+'</span></a>'
  const raw=[layer+'_ingot',layer+'_leaf',layer+'_mushroom',layer+(way==='forage'?'_wild_coat':'_wild_fang'),'stick']
  req.innerHTML='<h3>需要采集</h3><div class="needs">'+raw.filter(k=>cost[k]).map(k=>present(k,cost[k])).join('')+'</div>'+
   '<p>先做 <a class="wiki" href="#'+fibre+'">'+pages[fibre].title+'</a> '+units+' 次，再做 <a class="wiki" href="#'+binding+'">'+pages[binding].title+'</a> '+batches+' 次。共用去纤维 '+cost[fibre]+' 份、绑件 '+n+' 个。</p>'+
   '<p class="balance">余量　纤维 '+(fCount*units-cost[fibre])+'　·　绑件 '+(bCount*batches-n)+'</p>'
  req.dataset.ingots=cost[layer+'_ingot']
  req.dataset.bindings=n
  req.dataset.fibres=cost[fibre]
  populate(by('tailor'))
}
function weigh(){
  const sum=$$('[data-weight][aria-pressed="true"]').reduce((v,b)=>v+Number(b.dataset.weight),0)
  const goal=Number(by('weight-goal').value)
  by('weight-result').textContent='合计 '+sum+'　'+(sum===goal?'配平成功，可以去开宝匣。':sum<goal?'还差 '+(goal-sum)+'。':'多出 '+(sum-goal)+'。')
  by('scale-lab').classList.toggle('solved',sum===goal)
}
const readDigit=i=>Number(by('digit-'+i).textContent)
function orbit(hint=false){
  const goal=[0,1,2].map(i=>Number(by('ring-'+i).value))
  const i=goal.findIndex((v,k)=>v!==readDigit(k))
  const out=by('orbit-result')
  by('ring-lab').classList.toggle('solved',i<0)
  if(i<0)out.textContent='三环已对准，可以去开宝匣。'
  else if(hint){
    const n=(goal[i]+4-readDigit(i))%4
    out.textContent='第 '+roman[i]+' 环按 '+(n===3?'− 1 次':'＋ '+n+' 次')+'。'
  }else out.textContent='已对准 '+goal.filter((v,k)=>v===readDigit(k)).length+' / 3 环'
}
function spin(i,step){
  for(let k=i;k<=Math.min(i+1,2);k++)by('digit-'+k).textContent=String((readDigit(k)+step+4)%4)
  orbit()
}
function locate(){
   const input=by('height'), y=input.valueAsNumber
   const i=Math.floor((287-y)/96)
   const ok=Number.isInteger(y)&&i>=0&&i<7
   by('at-height').innerHTML=ok?'<a class="wiki" href="#'+layers[i]+'">'+roman[i]+' '+pages[layers[i]].title+'　'+svg('arrow',16)+'</a>':'请输入 −384 至 287 的整数'
   const walk=by('walk-at-height')
   if(walk){
     walk.hidden=!ok
     if(ok){walk.href='#trip-'+layers[i];walk.textContent='本层怎么走 →'}
   }
   for(const sel of ['.plates a','[data-depth]','[data-zone]'])$$(sel).forEach((n,k)=>{
      n.classList.toggle('selected',ok&&i===k)
      if(ok&&i===k)n.setAttribute('aria-current','location')
      else n.removeAttribute('aria-current')
   })
}
function identify(){
  const i=+by('dig-layer').value
  const invert=by('invert').checked, key=layers[i]
  const target=relics[i*2+(invert?1-face:face)]
  $$('[data-face]').forEach(n=>n.setAttribute('aria-pressed',String(+n.dataset.face===face)))
  by('yield').innerHTML='<div class="artrow">'+pic(key+(face?'_moon2':'_sun2'),44)+(invert?' ＋ '+pic('echo_flake',34):'')+svg('arrow',22)+pic(target,46)+'<a class="wiki" href="#'+target+'">'+pages[target].title+'</a></div><p>'+(invert?'消耗一枚鸣纹碎片，反转为'+(face?'日':'月')+'纹。':'副手留空，保留原纹路。')+pages[target].summary+'</p>'
  populate(by('yield'))
}
function simulate(){
  const x=+by('power').value,y=+by('other').value
  const move=Math.min(x,+by('anchor-mode').value)
  const multiplier=by('with-crown').checked?.25:1
  const set=(id,v)=>by(id).textContent=v
  set('power-num',x.toFixed(2));set('other-num',y.toFixed(2))
  set('lab-shift','转移 '+move.toFixed(2));set('well-val',(x-move).toFixed(2));set('dump-val',(y+move).toFixed(2))
  function risk(v){return v<1e-6?'在这段覆盖内不新增负荷。':'从零负荷爬约 '+(3.5+6/(v*multiplier)).toFixed(2)+' 格触发第一次诅咒。'}
  set('lab-rise','回程梯　'+risk(x-move));set('lab-spill','废洞　　'+risk(y+move))
}
function switchCover(d){
    const count=layers.length+1
    slide=(slide+count+d)%count
    const im=by('cover-photo'),link=by('slide-link'),k=layers[slide-1]
    im.closest('.cover').classList.toggle('painted',slide===0)
    if(!slide){
        delete im.dataset.shot
        im.src=DB.art.rim
        im.alt='井口插画。阳光照亮山城，瀑布沿着峭壁落入深渊'
        link.href='#atlas'
        link.textContent='井口插画'
        return
    }
    im.dataset.shot='layer-'+slide
    im.src=shots[im.dataset.shot]
    im.alt=pages[k].title+'的游戏画面'
    link.href='#'+k
    link.textContent='实机 · '+roman[slide-1]+' '+pages[k].title
}
function bindCutaway(){
    const chart=$('.cutaway')
    if(!chart)return
    const zones=$$('[data-zone]'),rows=$$('[data-depth]')
    function focusIndex(i){
        for(const group of [rows,zones])
            group.forEach((node,n)=>node.classList.toggle('tracking',n===i))
    }
    for(const group of [rows,zones])group.forEach((node,i)=>{
        node.addEventListener('pointerenter',()=>focusIndex(i))
        node.addEventListener('focusin',()=>focusIndex(i))
    })
    chart.addEventListener('pointerleave',()=>focusIndex(-1))
    chart.addEventListener('focusout',()=>focusIndex(-1))
}
const finder=by('finder'),query=by('query'),viewer=by('viewer')
function lookup(q){
  const words=q.trim().toLowerCase().split(/\s+/)
  function score(p){
     let s=0
     const name=p.title.toLowerCase(),tags=p.tags.toLowerCase(),desc=p.text.toLowerCase()
     for(const w of words){
       if(w===name||w===p.key||w==='deepwell:'+p.key)s+=1000
       else if(name.includes(w))s+=500-name.length
       else if(p.key.includes(w)||tags.includes(w))s+=200
       else if(p.summary.toLowerCase().includes(w))s+=100
       else if(desc.includes(w))s+=40
       else return 0
     }
     return s
  }
  return Object.values(pages).map(p=>[p.key,score(p)]).filter(x=>x[1]>0).sort((a,b)=>b[1]-a[1]).map(x=>x[0])
}
let resumeLesson=''
let searchQueue=[]
function moreHits(){
  by('more-hits')?.remove()
  const keys=searchQueue.splice(0,48)
  const items=document.createElement('div')
  items.className='hit-group'
  items.innerHTML=keys.map(k=>'<a href="#'+k+'">'+pic(pages[k].icon,33)+'<span><b>'+pages[k].title+'</b><small>'+pages[k].label+'</small></span>'+svg('right',17)+'</a>').join('')
  by('hits').append(items)
  populate(items)
  if(searchQueue.length)by('hits').insertAdjacentHTML('beforeend','<button id="more-hits">查看更多　·　还剩 '+searchQueue.length+' 条</button>')
}
function paintSearch(){
  const q=query.value.trim()
  searchQueue=q?lookup(q):['start','ruins','atlas','bestiary','equipment','dig','divert','white_whistle','recipes','abyss_emperor']
  by('hits').innerHTML='<div class="results-stats">'+(q?'找到 '+searchQueue.length+' 个相关页面':'常用词条')+'</div>'+(searchQueue.length?'':'<p class="blank">换一个词试试，例如「绒毛」「第六层」「回程」。</p>')
  moreHits()
  picked=0;highlight();by('hits').scrollTop=0
}
function highlight(){
  const nodes=$$('#hits a')
  nodes.forEach((a,i)=>a.classList.toggle('chosen',i===picked))
  nodes[picked]?.scrollIntoView({block:'nearest'})
}
function openSearch(s=''){
  menu(false)
  query.value=s
  if(!finder.open)finder.showModal()
  paintSearch();query.focus()
}
function menu(flag){
  by('veil').hidden=!flag
  by('nav').classList.toggle('open',flag)
  by('menu').setAttribute('aria-expanded',String(flag))
  document.body.classList.toggle('hasmenu',flag)
  if(flag)by('menu-close').focus()
}
query.addEventListener('input',paintSearch)
query.addEventListener('keydown',e=>{
  if(e.isComposing||e.keyCode===229)return
  if(e.key==='ArrowDown'&&picked===$$('#hits a').length-1&&searchQueue.length)moreHits()
  const count=$$('#hits a').length
  if(!count)return
  if(e.key==='ArrowDown'||e.key==='ArrowUp'){
    e.preventDefault();picked=(picked+(e.key==='ArrowDown'?1:-1)+count)%count;highlight()
  }else if(e.key==='Enter'){
    e.preventDefault();$$('#hits a')[picked].click()
  }
})
document.addEventListener('keydown',e=>{
  if(e.isComposing||e.keyCode===229)return
  if(e.key==='Escape'&&!by('veil').hidden){menu(false);by('menu').focus()}
  if(finder.open||viewer.open)return
  if(!e.target.closest('input,textarea,select,[contenteditable]')&&((e.key==='/'&&!e.ctrlKey)||((e.metaKey||e.ctrlKey)&&e.key==='k'))){
    e.preventDefault();openSearch()
  }
})
// Reuse the relevant watercolor band in the margin of each field note.
// The two images stay in one stylesheet entry, including in the offline book.
for(const name of ['rim','descent']){
    document.documentElement.style.setProperty('--journal-'+name,'url("'+DB.art[name]+'")')
}
function pageArt(key){
    let i=layers.indexOf(key.replace(/^(guide|trip)-/,''))
    if(i<0)i=DB.regions[key]??-1
    if(i<0||i>=layers.length)return '<span aria-hidden="true" class="journal-edge"></span>'
    const centers=[0,10,23,40,54,69,96]
    return '<span aria-hidden="true" class="journal-edge journal-depth" data-depth="'+i+'" style="--depth:'+centers[i]+'%"></span>'
}
function render(key,scroll=true){
    pageKey=Object.hasOwn(pages,key)?key:'home'
    const p=pages[pageKey],home=pageKey==='home'
    category='all';shelf=-1;listPage=0;face=0
    document.title=home?'来自深渊 · 模组 Wiki':p.title+' · 来自深渊 Wiki'
    document.body.dataset.current=pageKey
    menu(false)
    $$('[data-nav]').forEach(a=>{
      const active=a.dataset.nav===p.main
      a.classList.toggle('active',active)
      if(active)a.setAttribute('aria-current','page')
      else a.removeAttribute('aria-current')
    })
    let header=''
    if(!home){
       const crumb='<div class="crumbs"><a href="#home">百科首页</a>'+svg('right',14)+(p.main===p.key?'':'<a href="#'+p.main+'">'+pages[p.main].title+'</a>'+svg('right',14))+'<span>'+p.title+'</span></div>'
       header=crumb+'<div class="article-title">'+pageArt(pageKey)+pic(p.icon,62)+'<div><span>'+p.label+'</span><h1>'+p.title+'</h1></div>'+(p.key==='saved'?'':'<button id="bookmark"></button>')+'</div><div class="lede">'+p.summary+'</div>'
    }
    root.innerHTML=home?p.body:'<article>'+header+p.body+'</article>'
    if(by('build-chooser'))mountBuildChooser()
    if(home){
      switchCover(0)
      $('.cover .actions').insertAdjacentHTML('beforeend',
        '<a class="release" href="https://github.com/powchan/Made-in-Abyss/releases/latest" title="前往 GitHub 最新发布页">'+
        '<svg class="si" width="18" height="18" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3v12m-5-5 5 5 5-5M4 15v5h16v-5"/></svg>下载最新版</a>')
    }
    if(home||pageKey==='atlas')bindCutaway()
    if(pageKey==='atlas')locate()
    if(pageKey==='journey')suggestTrip()
    if(pageKey==='divert')simulate()
    if(pageKey==='dig')identify()
    if(pageKey==='inventory'||pageKey==='recipes'){
      const st=history.state
      if(st&&st.id===pageKey&&current()===pageKey){
        by('filter').value=st.query||''
        category=st.category;shelf=st.shelf;listPage=st.listPage
      }
      runFilter(false)
    }
    if(by('weight-goal'))weigh()
    if(by('tailor'))planGear()
    if(by('ring-lab'))orbit()
    if(pageKey==='saved')notes()
    if(Object.hasOwn(DB.course,pageKey))updateLessonTools()
    mark();populate()
    if(scroll){window.scrollTo(0,0);root.focus({preventScroll:true})}
    if(resumeLesson===pageKey){
      const next=$('.gd-steps input:not(:checked)')
      if(next){
        next.closest('li').scrollIntoView({block:'start'})
        next.focus({preventScroll:true})
      }
    }
    if(!resumeLesson)restoreGuidePosition()
    resumeLesson=''
}
document.addEventListener('click',ev=>{
  const a=ev.target.closest('a')
  if(a){
    if(a.getAttribute('href')==='#maincontent'){ev.preventDefault();root.focus();return}
    if(a.getAttribute('href')?.startsWith('#')&&a.hash!==location.hash&&!ev.ctrlKey&&!ev.metaKey&&!ev.shiftKey&&!ev.altKey&&ev.button===0)saveGuidePosition()
    if(a.hasAttribute('data-resume')&&a.dataset.partial==='true'&&!ev.ctrlKey&&!ev.metaKey&&!ev.shiftKey&&!ev.altKey&&ev.button===0)
      resumeLesson=a.hash.slice(1)
    if(finder.open)finder.close()
    menu(false)
    if(a.hash&&a.getAttribute('href')===location.hash){ev.preventDefault();window.scrollTo(0,0)}
    return
  }
  if(ev.target===finder||ev.target===viewer){ev.target.close();return}
  const b=ev.target.closest('button')
  if(!b)return
  const d=b.dataset
  if(d.courseFilter)filterLessons(d.courseFilter)
  if(d.buyPreset)setSupplies(d.buyPreset)
  if(d.attempt!==undefined)answerLesson(b)
  if(b.id==='jr-clear'){by('jr-search').value='';by('jr-category').value='';matchActions();by('jr-search').focus()}
  if(b.id==='search-open')openSearch()
  if(b.id==='menu')menu(true)
  if(b.id==='veil'||b.id==='menu-close')menu(false)
  if(b.id==='go-top')window.scrollTo(0,0)
  if(b.id==='bookmark')favorite(pageKey)
  if(b.id==='export')exportNotes()
  if(b.id==='wider')openSearch(by('filter').value)
  if(d.close)by(d.close).close()
  if(d.zoom){
    const title=b.querySelector('img').alt
    by('photo-zoom').src=shots[d.zoom];by('photo-zoom').alt=title
    by('photo-cap').textContent=title;viewer.showModal()
  }
  if(d.slide)switchCover(+d.slide)
  if(d.face!==undefined){face=+d.face;identify()}
  if(d.clear==='pack'){
    memory.pack=[];writeMemory();mark()
  }
  if(d.filter||d.reset||d.shelf!==undefined){
    if(d.reset){by('filter').value='';category='all';shelf=-1}
    if(d.filter)category=d.filter
    if(d.shelf!==undefined)shelf=+d.shelf
    runFilter()
  }
  if(d.turn)changePage(listPage+Number(d.turn))
  if(d.gear||d.outfit){
    if(d.gear)b.setAttribute('aria-pressed',String(b.getAttribute('aria-pressed')!=='true'))
    else $$('[data-gear]').forEach((item,i)=>item.setAttribute('aria-pressed',String(d.outfit==='all'||(d.outfit==='armor'&&i<4)||(d.outfit==='tools'&&i>=4))))
    planGear()
  }
  if(d.weight){
    b.setAttribute('aria-pressed',String(b.getAttribute('aria-pressed')!=='true'))
    weigh()
  }
  if(d.spin!==undefined)spin(Number(d.spin),Number(d.step))
  if(b.id==='restart-rings'){
    for(let i=0;i<3;i++)by('digit-'+i).textContent='0'
    orbit()
  }
  if(b.id==='next-ring')orbit(true)
  if(b.id==='more-hits')moreHits()
})
root.addEventListener('input',ev=>{
  const e=ev.target
  if(e.id.startsWith('gd-')||e.hasAttribute('data-buy'))updateLessonTools()
  if(e.id==='filter')runFilter()
  if(e.id==='jr-search')matchActions()
  if(e.id==='height')locate()
  if(['power','other','anchor-mode','with-crown'].includes(e.id))simulate()
  if(e.id==='invert'||e.id==='dig-layer')identify()
  if(e.id==='personal'){
    memory.note=e.value;writeMemory()
    by('mem-status').textContent=persist?'已保存到此浏览器':'仅本次阅读有效，请导出'
  }
})
root.addEventListener('change',ev=>{
  const e=ev.target,list=e.dataset.list
  if(e.classList.contains('go-page'))changePage(Number(e.value))
  if(e.id==='weight-goal')weigh()
  if(e.id==='jr-where')suggestTrip()
  if(e.id==='jr-category')matchActions()
  if(e.id.startsWith('plan-'))planGear()
  if(e.id.startsWith('ring-'))orbit()
  if(list){
    memory[list]=memory[list].filter(v=>v!==e.value)
    if(e.checked)memory[list].push(e.value)
    writeMemory();mark()
  }
})
function current(){return location.hash.slice(1)||'home'}
window.addEventListener('hashchange',()=>{if(finder.open)finder.close();if(viewer.open)viewer.close();render(current())})
window.addEventListener('resize',()=>{if(window.innerWidth>930&&!by('veil').hidden)menu(false)})
if('scrollRestoration' in history)history.scrollRestoration='manual'
render(current(),false)

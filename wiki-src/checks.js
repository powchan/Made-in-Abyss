(async()=>{
  let checks=0,errors=[]
  const complete=(pending=false)=>{
    by('test-summary')?.remove()
    document.body.insertAdjacentHTML('beforeend','<output id="test-summary" style="overflow-wrap:anywhere;display:block;position:fixed;inset:0;z-index:5000;background:'+(errors.length?'#81411a':'#13453f')+';color:white;font:16px/1.5 Consolas,sans-serif;padding:10px;overflow:auto"><b>'+innerWidth+' px · '+checks+' checks '+(errors.length?'FAIL':'PASS')+(pending?' · decoding images':' · incl images')+'</b><p>'+safe(errors.slice(0,32).join(' | '))+'</p></output>')
    if(window.parent!==window)window.parent.postMessage({checks,errors},'*')
  }
  const t=(ok,name)=>{checks++;if(!ok){errors.push(name);console.error(name)}}
  const change=(id,value)=>{let e=by(id);e.value=value;e.dispatchEvent(new Event('input',{bubbles:true}))}
  const cb=(id)=>by(id).click()
  window.addEventListener('unhandledrejection',e=>errors.push(String(e.reason)))
  window.addEventListener('error',e=>errors.push(String(e.message)+' at '+e.lineno+':'+e.colno))
  try{
    memory.book=[];memory.pack=[];memory.fav=[];memory.note=''
    const keys=new Set()
    const full=window===window.parent||innerWidth===1350
    const selection = Object.keys(pages).filter((k,i)=>full||!DB.regions.hasOwnProperty(k)||k.startsWith('hall-')||k.startsWith('sea_')||i%26===0)
    t(Object.keys(pages).length===921,'catalog size')
    t(DB.creatures.length===67,'creatures')
    t(pages['rim_ward'].title==='祈风警示灯'&&pages['entity-rim_ward'].title==='鸣角鹿','different registries')
    for(const k of selection){
        render(k,false)
        t($$('main h1').length===1,k+' title count')
        t($('#maincontent h1').textContent===(k==='home'?'来自深渊':pages[k].title),k+' label')
        t(!root.textContent.includes('undefined')&&!root.textContent.includes('[['),k+' template')
        t(document.documentElement.scrollWidth<=window.innerWidth+1,k+' width '+document.documentElement.scrollWidth)
        t(root.scrollWidth<=root.clientWidth+1,k+' body overflow '+root.scrollWidth+'/'+root.clientWidth)
        t(new Set($$('[id]').map(el=>el.id)).size===$$('[id]').length,k+' duplicate ID')
        t($$('main a').every(el=>Object.hasOwn(pages,el.hash.slice(1))),k+' links')
        for(let e of $$('main img[data-pix]'))keys.add(e.dataset.pix)
        for(let e of $$('main .recipe'))t(e.querySelectorAll('.slot').length===(e.classList.contains('proc')?2:9),k+' recipe width')
    }
    render('atlas')
    for(let h=-384;h<=287;h++){
       change('height',h)
       t($('#at-height a').hash==='#'+layers[Math.floor((287-h)/96)],'height '+h)
    }
    for(const h of [288,-385,10.5,'']){change('height',h);t(!$('#at-height a'),'out of bounds')}
    render('dig')
    for(let i=0;i<7;i++){
       change('dig-layer',i)
       for(let m=0;m<2;m++){
         $$('[data-face]')[m].click()
         for(let r=0;r<2;r++){
           if(by('invert').checked!==!!r)cb('invert')
           t($('#yield a').hash==='#'+relics[i*2+(m^r)],'dig '+i+' '+m+' '+r)
         }
       }
    }
    render('divert')
    for (const v of [0,1.55,3.1,4,5.55,8]){
       change('anchor-mode',v)
       for(const w of [0,1,3.2,4,5.55,7]){
         change('power',w)
         const a=+by('well-val').textContent,b=+by('dump-val').textContent
         t(Math.abs(a+b-w-3.3)<1e-5&&Math.abs(a-Math.max(0,w-v))<1e-5,'transfer '+w+' '+v)
       }
    }
    change('power',1);change('anchor-mode','0')
    t(by('lab-rise').textContent.includes('9.50'),'normal calc')
    cb('with-crown')
    t(by('lab-rise').textContent.includes('27.50'),'crown calc')
    const count=()=>parseInt(by('counter').textContent,10)
    const sample=(selector)=>$$(selector).map(e=>e.dataset.rid||e.hash)
    for(const [page,total,limit,selector] of [['inventory',819,36,'#items a'],['recipes',869,12,'#craft-list section']]){
      render(page)
      t(count()===total&&sample(selector).length===limit,page+' first page')
      for(const attr of ['filter','shelf']){
        let sum=0
        for(const el of $$('[data-'+attr+']').slice(1)){
          el.click();sum+=count()
          t(count()>0,page+' empty '+attr+' '+el.textContent)
        }
        t(sum===total,page+' '+attr+' groups '+sum)
        $$('[data-'+attr+']')[0].click()
      }
      const ids=new Set(sample(selector))
      for(let j=1;j<Math.ceil(total/limit);j++){
        $('#turner [data-turn="1"]').click()
        for(const key of sample(selector))ids.add(key)
        t(listPage===j&&$('#turner select').value===String(j),page+' turn '+j)
      }
      t(ids.size===total,page+' distinct records '+ids.size)
      $('#page-tail [data-turn="-1"]').click()
      t(listPage===Math.ceil(total/limit)-2,page+' previous')
      $('[data-shelf="2"]').click()
      t(listPage===0,page+' shelf reset')
      if(page==='inventory'){
        $('[data-filter="gear"]').click()
        t(count()===10,'third layer gear '+count())
      }else{
        $('[data-filter="stonecutting"]').click()
        t(count()===40,'stonecutting '+count())
        t($$('#craft-list .proc').length===12,'processor layout')
      }
      change('filter','nothing found')
      t(!!by('wider'),'blank')
      $('[data-reset]').click()
      t(count()===total&&shelf===-1&&category==='all'&&!listPage,page+' reset')
    }
    change('filter','探窟绳')
    t(count()>=2,'rope choices')
    change('filter','铜锭')
    t(count()>=4,'by copper')
    render('equipment')
    t(by('requirements').dataset.ingots==='25','initial suit')
    for(const layer of layers){
      for(const [key,value] of [['plan-layer',layer],['plan-source','hunt'],['plan-count','3']]){
        by(key).value=value
        by(key).dispatchEvent(new Event('change',{bubbles:true}))
      }
      $('[data-outfit="armor"]').click()
      const g=by('requirements').dataset
      t(g.bindings==='15'&&g.fibres==='8'&&g.ingots==='73'&&!!$('#requirements [href="#'+layer+'_wild_fang"]'),'3 suits '+layer)
      $('[data-outfit="all"]').click()
      t(g.bindings==='30'&&g.fibres==='15'&&g.ingots==='105','full kit '+layer)
      $('[data-outfit="none"]').click()
      t(!g.bindings&&!!by('requirements').textContent,'reset outfit '+layer)
    }
    render('hall-city')
    for(const goal of [5,7,8]){
      const select=by('weight-goal')
      select.value=goal
      select.dispatchEvent(new Event('change',{bubbles:true}))
      for(let n=0;n<8;n++){
        const weights=[2,3,5]
        let sum=0
        for(let j=0;j<3;j++){
          const b=$('[data-weight="'+weights[j]+'"]'),on=!!(n&(1<<j))
          if(on!==(b.getAttribute('aria-pressed')==='true'))b.click()
          if(on)sum+=weights[j]
        }
        t(by('scale-lab').classList.contains('solved')===(sum===goal),'weights '+goal+' '+n)
      }
    }
    render('hall-vortex')
    for(let k=0;k<27;k++){
      cb('restart-rings')
      for(let i=0;i<3;i++){
        const s=by('ring-'+i)
        s.value=1+Math.floor(k/3**i)%3
        s.dispatchEvent(new Event('change',{bubbles:true}))
      }
      for(let i=0;i<3;i++){
        const needed=(+by('ring-'+i).value-readDigit(i)+4)%4
        for(let n=0;n<(needed===3?1:needed);n++)$('[data-spin="'+i+'"][data-step="'+(needed===3?-1:1)+'"]').click()
        t(readDigit(i)===+by('ring-'+i).value,'ring '+k+' '+i)
      }
      t(by('ring-lab').classList.contains('solved'),'rings solved '+k)
    }
    cb('restart-rings')
    cb('next-ring')
    t(by('orbit-result').textContent.includes('Ⅰ'),'star hint')
    for(let k of inventory.concat(layers,DB.creatures).filter((k,i)=>full||i%17===0)){
       t(pages[lookup(pages[k].title)[0]].title===pages[k].title,'search '+k)
    }
    for(let [s,want] of [['第六层','city'],['深界一层','rim'],['雷达','field_meter'],['white whistle','white_whistle'],['deepwell:cliff_hook','cliff_hook']]){
        t(lookup(s).includes(want),'keyword '+s)
    }
    render('home')
    for(let i=0;i<7;i++){$('[data-slide="1"]').click();t(by('slide-link').hash==='#'+layers[(i+2)%7],'cover switch')}
    cb('search-open')
    t(finder.open,'dialog')
    change('query','白笛')
    t($('#hits a').hash==='#white_whistle','results')
    query.dispatchEvent(new KeyboardEvent('keydown',{key:'ArrowDown',bubbles:true}))
    t(picked===1,'results navigation')
    change('query','深渊')
    t(!!by('more-hits'),'long search')
    cb('more-hits')
    t($$('#hits a').length>48,'search expanded')
    finder.close()
    render('start')
    cb('bookmark')
    $('.tasks input').click()
    t(memory.fav.includes('start')&&memory.pack.length===1,'start lists')
    for(let input of $$('.tasks input').slice(1))input.click()
    t(memory.pack.length===9&&$$('.tasks b').every(v=>notesText().includes(v.textContent)),'export uses actual packing names')
    $('[data-clear]').click()
    t(!memory.pack.length,'clear pack')
    render('relics')
    for(const v of $$('[data-list="book"]'))v.click()
    t(memory.book.length===15,'relic all')
    render('soul_lamp')
    t($('[data-list="book"]').checked,'shared check')
    $('[data-list="book"]').click()
    t(memory.book.length===14,'remove one')
    render('saved')
    t($$('#book-review a.mini').length===14&&$$('#favorites a').length===1,'notes')
    change('personal','个人笔记 ✓')
    render('rim');render('saved')
    t(by('personal').value==='个人笔记 ✓','notes saved')
    render('dig')
    $('[data-zoom]').click()
    t(viewer.open,'preview')
    viewer.close()
    complete(true)
    if(full)for(const k of inventory)keys.add(k)
    const imgs=await Promise.all([...keys].map(bake))
    const allImgs=await Promise.all([...imgs,...Object.values(shots)].map(async url=>{const im=new Image();await new Promise((resolve,reject)=>{im.onload=resolve;im.onerror=()=>reject(Error("image decode"));im.src=url});return im}))
    t(allImgs.every(im=>im.naturalWidth>0),'decoded')
  }catch(e){errors.push('exception '+String(e)+' '+String(e.stack).slice(0,160))}
  complete()
})()

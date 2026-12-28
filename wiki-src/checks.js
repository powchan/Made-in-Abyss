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
    memory.book=[];memory.pack=[];memory.fav=[];memory.study=[];memory.trail=[];memory.note=''
    const keys=new Set()
    const full=window===window.parent||innerWidth===1350
    const selection = Object.keys(pages).filter((k,i)=>full||!DB.regions.hasOwnProperty(k)||k.startsWith('hall-')||k.startsWith('sea_')||i%26===0)
    t(Object.keys(pages).length===956&&Object.keys(DB.course).length===22,'catalog size')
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
        const region=layers.indexOf(k.replace(/^guide-/,''))
        if(region>=0)t($('.journal-depth')?.dataset.depth===String(region),k+' plate')
        if(k==='brush'){
          const grid=$$('[data-rid="field_brush"] .slot').map(x=>x.textContent.trim())
          t(grid.join('|')==='|羽毛|||铜锭|||木棍|','vertical feather brush')
          t($('[data-rid="brush_kit"]')&&$('.reg').textContent.includes('deepwell:brush'),'legacy brush')
        }
        const release=$('.cover .actions a.release')
        if(k==='home'){
          t($$('main .release').length===1&&release?.href==='https://github.com/powchan/Made-in-Abyss/releases/latest','latest release URL')
          // Observe the click after the document router, then stop navigation in the test only.
          let allowed=false
          window.addEventListener('click',e=>{allowed=!e.defaultPrevented;e.preventDefault()},{once:true})
          release.click()
          t(allowed,'release navigation')
        }
        if(k==='home'||k==='settings'){
          const pick=(id,value)=>{by(id).value=value;by(id).dispatchEvent(new Event('change'))}
          const version=DB.downloads[0].version
          const stem='https://github.com/powchan/Made-in-Abyss/releases/download/v'+version+'/Made-in-Abyss-'+version+'-'
          t(by('build-guide').getAttribute('href')===(DB.web?stem+'Guide.pdf':'来自深渊-探窟入门.pdf'),'guide link')
          t(by('build-wiki').href===(DB.web?stem+'Wiki.zip':'https://powchan.github.io/made-in-abyss/wiki/'),'Wiki link')
          const original=[by('build-minecraft').value,by('build-loader').value]
          for(const x of DB.downloads){
            pick('build-minecraft',x.game)
            pick('build-loader',x.loader)
            const forge=x.loader==='forge'
            t(by('build-jar').href==='https://github.com/powchan/Made-in-Abyss/releases/download/v'+x.version+'/'+x.filename,'JAR '+x.filename)
            t(by('build-file').textContent===x.filename&&by('build-sha').textContent===x.sha256,'digest '+x.filename)
            t(by('build-java').textContent==='Java '+x.java,'Java '+x.game)
            t(by('build-loader').disabled===(DB.downloads.filter(y=>y.game===x.game).length===1),'available platforms')
            t(by('build-api').hidden===forge&&(!forge||!by('build-api').hasAttribute('href')),'no stale API link')
            const specific=by('build-specific')
            const expected=forge&&({'1.19':'数据包','1.19.1':'数据包','1.19.2':'数据包','1.21':'51.0.33','1.21.3':'forge:bucket_milk'})[x.game]
            t(expected?(!specific.hidden&&specific.textContent.includes(expected)):(specific.hidden&&!specific.textContent),'build warning '+x.filename)
            t(by('build-legacy').hidden===!x.game.startsWith('1.19'),'brush availability '+x.filename)
            t(by('build-loader-link').href===(forge?'https://files.minecraftforge.net/net/minecraftforge/forge/index_'+x.game+'.html':'https://fabricmc.net/use/installer/'),'loader URL')
            if(!forge)t(by('build-api').href==='https://modrinth.com/mod/fabric-api/version/'+x.api_id,'API URL')
            t(root.scrollWidth<=root.clientWidth+1,'file display width '+x.filename)
          }
          pick('build-minecraft',original[0]);pick('build-loader',original[1])
        }
        t($$('main a').every(el=>(k==='home'&&el===release)||['build-jar','build-api','build-loader-link','build-guide','build-wiki'].includes(el.id)||(el.getAttribute('href').startsWith('#')&&Object.hasOwn(pages,el.hash.slice(1)))),k+' links')
        for(let e of $$('main img[data-pix]'))keys.add(e.dataset.pix)
        for(let e of $$('main .recipe'))t(e.querySelectorAll('.slot').length===(e.classList.contains('proc')?2:9),k+' recipe width')
    }
    t(tripIds.size===30&&Object.keys(DB.journey).length===10,'route markers')
    render('home')
    t($('.cover .solid').hash==='#journey','start from the cover')
    const trailOrder=['start',...layers,'crown','home'].map(k=>'trip-'+k)
    const legacy=JSON.stringify([memory.study,memory.fav,memory.note,memory.book,memory.pack])
    render('journey')
    t($$('[data-trip]').map(a=>a.hash).join()===trailOrder.map(k=>'#'+k).join(),'all ten stops')
    t($('[data-continue]').hash==='#trip-start','fresh route')
    t(lookup('目标是什么')[0]==='journey','why to play')
    t(lookup('主副手速查')[0]==='hands','find interaction list')
    DB.arrivals.forEach(({go,text},i)=>{
      by('jr-where').value=i;by('jr-where').dispatchEvent(new Event('change',{bubbles:true}))
      t(by('jr-go').hash==='#'+go&&by('jr-advice').textContent===text&&!!pages[go],'resume by situation '+go)
      t(root.scrollWidth<=root.clientWidth+1,'quick links width '+i)
    })
    for(const [i,k] of trailOrder.entries()){
      render(k)
      t($$('.jr-adj a').map(a=>a.hash).join()==='#'+(trailOrder[i-1]||'journey')+',#'+(trailOrder[i+1]||'journey'),k+' connected route')
      t($('.jr-side a[href="#hands"]')&&document.querySelectorAll('[data-list=trail]').length===3,'route bar '+k)
      for(const d of $$('main details'))d.open=true
      t(root.scrollWidth<=root.clientWidth+1&&document.documentElement.scrollWidth<=innerWidth+1,'route expanded '+k)
      for(const a of $$('.jr-story .recipe'))t(a.scrollWidth<=a.clientWidth+1,'recipe: '+a.dataset.rid+' '+k)
      const first=$('[data-list=trail]');first.click()
      t(notesText().includes('☑ '+DB.journey[k].checks[0]),'note includes milestone '+k)
      render('journey')
      t($('[data-continue]').hash==='#'+k,'partial route points back '+k)
      render(k)
      t($('[data-list=trail]').checked,'checked route '+k)
      $$('[data-list=trail]:not(:checked)').forEach(x=>x.click())
      render('journey')
      t($('[data-continue]').hash==='#'+(trailOrder[i+1]||'journey'),'next destination '+k)
    }
    t(memory.trail.length===30&&$$('.jr-path .is-done').length===10,'entire route')
    render('saved')
    t($$('#jr-review a.mini').length===10&&by('jr-review').textContent.includes('30 / 30'),'notes show full trail')
    t(legacy===JSON.stringify([memory.study,memory.fav,memory.note,memory.book,memory.pack]),'legacy lists isolated')
    memory.trail=[];writeMemory()
    render('hands')
    const acts=()=>$$('.jr-action:not([hidden])')
    t(acts().length===55,'all quick reference rows')
    for(const [name,n] of Object.entries({'开井与认路':11,'找土与鉴定':11,'遗迹与机关':11,'七层工坊':7,'营地与寄件':9,'首领与返程':6})){
      by('jr-category').value=name;by('jr-category').dispatchEvent(new Event('change',{bubbles:true}))
      t(acts().length===n&&$$('.jr-group:not([hidden])').length===1,'filter '+name)
    }
    cb('jr-clear')
    for(const [q,name] of [['白笛 黑笛','刻名白笛'],['甲皇 渊底星','召唤鸣渊甲皇'],['架桥','架桥机'],['寄货 传报船','寄货'],['水下 气阀','五层开阀'],['绳子','接长探窟绳'],['甲皇在哪','召唤鸣渊甲皇'],['回主世界','下井或回家'],['做饭','煮永恒香露汤'],['寄东西','寄货'],['卖遗物','取得价值珠']]){
      change('jr-search',q)
      t(acts().some(el=>el.querySelector('h3').textContent.includes(name)),'hand lookup '+q)
    }
    change('jr-search','---NO-SUCH-ACTION---')
    t(acts().length===0&&by('jr-result').textContent.includes('没有匹配'),'lookup empty')
    cb('jr-clear');t(acts().length===55,'clear both filters')
    render('guides')
    t(studyIds.size===100,'unique guide steps')
    for(const [q,k] of [['怎么进深渊','gate'],['怎么回主世界','rescue'],['水下怎么呼吸','sea'],['星环怎么转','vortex'],['怎么做白笛','whistle'],['怎么寄东西','mail']]){
      t(lookup(q)[0]==='guide-'+k,'guide search '+q)
    }
    for(const [group,n] of [['初次探窟',7],['七层实战',7],['专项技巧',8],['全部',22]]){
      $('[data-course-filter="'+group+'"]').click()
      t($$('[data-unit]:not([hidden])').length===n,'guide filter '+group)
    }
    for(const [key,info] of Object.entries(DB.course)){
      render(key)
      t(lookup(pages[key].title)[0]===key,'indexing '+key)
      const fields=$$('[data-list="study"]')
      t(fields.length===info.steps.length&&fields.every((b,i)=>b.value===key+'.'+i),'guide checklist '+key)
      t($$('.gd-adj a').length===2&&$$('main details').length>=2,'lesson navigation '+key)
      if(info.group==='七层实战'){
        const quiz=$('.gd-practice')
        const right=['guide-rim','guide-forest','guide-fault','guide-goblets','guide-sea','guide-city','guide-vortex'].indexOf(key)
        t(Number(quiz.dataset.answer)===[1,0,2,1,0,2,1][right],'lesson solution '+key)
        for(const b of $$('[data-attempt]')){
          b.click()
          const win=b.dataset.attempt===quiz.dataset.answer
          t(quiz.dataset.solved===String(win)&&quiz.querySelector('output').textContent.includes(b.dataset.tip),'quiz response '+key)
        }
        const s=$('.gd-spoiler')
        t(!s.open,'example hidden '+key)
        s.querySelector('summary').click()
        t(s.open&&s.textContent.includes('实测'),'example opens '+key)
      }
      t(root.scrollWidth<=root.clientWidth+1,'lesson interaction width '+key)
    }
    render('guide-pack')
    const bill=()=>by('gd-bill').textContent
    t(bill().includes('铜锭 × 7')&&bill().includes('钻石 × 1')&&bill().includes('红石粉 × 3'),'starter supplies')
    $('[data-buy-preset="none"]').click()
    t(!$$('[data-buy]:checked').length&&!bill().includes('铜锭'),'empty supplies')
    $('[data-buy-preset="next"]').click()
    t(bill().includes('鸣纹碎片 × 3')&&bill().includes('祈祷陶片 × 2'),'advanced supplies')
    $('[data-buy][value="relay"]').click()
    t(bill().includes('鸣纹碎片 × 1'),'remove relay')
    render('guide-climb')
    for(const [power,height,hits] of [[1,9,0],[1,9.5,1],[0,30,0],[2,9.5,2],[6,3.5,0]]){
      change('gd-force',power);change('gd-rise',height)
      t(by('gd-ascent-result').textContent.includes('触发 '+hits+' 次'),'strain '+power+' '+height)
    }
    render('guide-mail')
    for(const [qty,n] of [[1,1],[16,1],[17,2],[35,3],[64,4]]){
      change('gd-floor',7);change('gd-qty',qty)
      t(by('gd-parcels').textContent.includes('需要 '+n+' 艘')&&by('gd-parcels').textContent.includes('70 秒'),'postage '+qty)
    }
    const untouched=JSON.stringify([memory.fav,memory.pack,memory.book,memory.note])
    const checkFirst=()=>$('[data-list="study"]').click()
    render('guide-pack')
    checkFirst()
    render('home')
    t($('[data-resume]').hash==='#guide-pack'&&$('[data-resume]').dataset.partial==='true','resume from home')
    render('guide-pack')
    t($('[data-list="study"]').checked&&notesText().includes('☑ '+DB.course['guide-pack'].steps[0]),'progress export')
    $$('.gd-steps input:not(:checked)').forEach(box=>box.click())
    render('guides')
    t($('.gd-next').hash==='#guide-gate','continue with next lesson')
    $('[data-course-filter="未完成"]').click()
    t($$('[data-unit]:not([hidden])').length===21&&$('[data-unit="guide-pack"]').hidden,'hide complete lessons')
    render('saved')
    t($('#gd-review a.mini').hash==='#guide-pack','completed chapter in notes')
    t(untouched===JSON.stringify([memory.fav,memory.pack,memory.book,memory.note]),'older notebook unchanged')
    memory.study=[...studyIds];render('guides')
    $('[data-course-filter="未完成"]').click()
    t(!by('course-done').hidden&&$('.gd-dashboard progress').value===100,'all guides completed')
    memory.study=[];writeMemory()
    render('atlas')
    for(let h=-384;h<=287;h++){
       change('height',h)
       t(!by('walk-at-height').hidden&&by('walk-at-height').hash==='#trip-'+layers[Math.floor((287-h)/96)],'walk at height '+h)
       t($('#at-height a').hash==='#'+layers[Math.floor((287-h)/96)],'height '+h)
       t($('.cut-strip.selected').hash===$('#at-height a').hash&&$('.cut-row.selected a').hash===$('#at-height a').hash,'height marking '+h)
    }
    for(const h of [288,-385,10.5,'']){change('height',h);t(by('walk-at-height').hidden&&!$('#at-height a')&&!$('.cut-band .selected'),'out of bounds')}
    for(const [i,k] of layers.entries()){
       const area=$('[data-zone="'+i+'"]'),row=$('[data-depth="'+i+'"]')
       const u=area.getBoundingClientRect(),v=row.getBoundingClientRect()
       t(Math.abs(u.top-v.top)<1&&Math.abs(u.bottom-v.bottom)<1,'vertical alignment '+k)
       t(row.querySelector('.cut-lesson').hash==='#guide-'+k,'guide from map '+k)
    }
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
    t(by('cover-photo').getAttribute('src')===DB.art.rim,'illustrated opening')
    for(let i=0;i<7;i++){$('[data-slide="1"]').click();t(by('slide-link').hash==='#'+layers[i]&&by('cover-photo').getAttribute('src')===shots['layer-'+(i+1)],'seven photos '+i)}
    $('[data-slide="1"]').click()
    t(by('slide-link').hash==='#atlas'&&by('cover-photo').getAttribute('src')===DB.art.rim,'return to illustrated opening')
    for(const [i,k] of layers.entries()){
       const band=$('[data-zone="'+i+'"]')
       t(band.hash==='#'+k&&$('[data-depth="'+i+'"] a').hash===band.hash,'cross-section '+k)
       band.dispatchEvent(new Event('pointerenter'))
       t($('.cut-row.tracking').dataset.depth===String(i),'pointer on '+k)
    }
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
    const allImgs=await Promise.all([...imgs,...Object.values(shots),...Object.values(DB.art)].map(async url=>{const im=new Image();await new Promise((resolve,reject)=>{im.onload=resolve;im.onerror=()=>reject(Error("image decode"));im.src=url});return im}))
    t(allImgs.every(im=>im.naturalWidth>0),'decoded')
  }catch(e){errors.push('exception '+String(e)+' '+String(e.stack).slice(0,160))}
  complete()
})()

/* Run only in a disposable copy, in an isolated browser profile. */
window.addEventListener('load', () => {
  const stats = {width:innerWidth,checks:0,errors:[]};
  const q = selector => document.querySelector(selector);
  const a = selector => Array.from(document.querySelectorAll(selector));
  function test(ok,msg) {
    stats.checks++;
    if (!ok) stats.errors.push(String(msg).slice(0,168));
  }
  function change(id,v,signal='input') {
    const field = q('#'+id);
    field.value = String(v);
    field.dispatchEvent(new Event(signal, {bubbles:true}));
  }
  function show(id) {
    history.replaceState(null,'','#'+id);
    window.dispatchEvent(new Event('hashchange'));
    test(!q('#'+id.split('/')[0]).hidden && a('[data-page]:not([hidden])').length === 1,id+' navigation');
  }
  function width(id) {
    const max = document.documentElement.clientWidth;
    if (document.body.scrollWidth>max) {
      const bad = a('body *').find(n => n.getBoundingClientRect().right > max+1);
      test(false,id+' width '+max+' / '+document.body.scrollWidth+' '+bad?.className+' '+bad?.id);
    } else test(true,id);
  }
  function checkStops(){
    const detours=a('.detours a'), stops=a('h3[data-stop]');
    test(stops.length===(stats.short?27:117) && detours.length===stops.length,'detour count');
    for(const stop of stops) {
      const address=stop.id;
      test(detours.some(n=>n.hash==='#'+address) && stop.querySelector('a')?.hash==='#'+address,'link '+address);
      show(address);
      const rect=stop.getBoundingClientRect();
      test(document.activeElement===stop && rect.top>=q('.bar').offsetHeight-1 && rect.bottom<innerHeight,
           'stop focus or position '+address+' '+rect.top);
      test(document.title.startsWith(stop.textContent.trim()),'stop title '+address);
      test(rect.top<=q('.bar').offsetHeight+34 || Math.ceil(scrollY+innerHeight)>=document.documentElement.scrollHeight,'previous section exposed '+address+' '+rect.top);
      if (innerWidth<=940) {
        const b=q('#openMenu');
        const before=window.scrollY;
        test(!b.hidden && b.getBoundingClientRect().top>=0 && b.getBoundingClientRect().bottom<=q('.bar').offsetHeight,
             'menu available at '+address);
        b.click();
        const selected=q('.toc [aria-current]');
        const section=selected.getBoundingClientRect(), list=q('.toc').getBoundingClientRect();
        test(document.activeElement===selected && section.top>=list.top-1 && section.bottom<=list.bottom+1,
             'visible chapter on open '+address);
        document.dispatchEvent(new KeyboardEvent('keydown',{key:'Escape'}));
        test(window.scrollY===before && document.activeElement===b && b.getAttribute('aria-expanded')==='false',
             'resume same place '+address+' '+before+'->'+window.scrollY+' focus '+document.activeElement.id+' / '+b.getAttribute('aria-expanded'));
      }
      q('.searchBtn').click();
      change('query',stop.dataset.terms.split(' ')[0]);
      const link=q('#results a[href="#'+address+'"]');
      test(!!link,'search '+address);
      link?.click();
      test(!q('#search').open && location.hash==='#'+address && document.activeElement===stop,'search jump '+address);
      window.scrollTo(0,0);
      stop.querySelector('a').click();
      test(stop.getBoundingClientRect().top<innerHeight,'same link '+address);
      width(address);
    }
    stats.detours=stops.length;
  }
  function finish(){
    const report=document.createElement('pre');
    report.id='qa-report';
    report.textContent=JSON.stringify(stats).replace(/[<>&]/g,'?');
    document.body.replaceChildren(report);
    if (parent!==window) parent.postMessage(report.textContent,'*');
  }
  try {
    const data = JSON.parse(q('#directory').textContent);
    stats.short=data.short;
    stats.offline=data.url.startsWith('安装包');
    if(q('#sections-fixture')) {
      checkStops();
      return finish();
    }
    const download=q('.head .get');
    const latest='https://github.com/powchan/Made-in-Abyss/releases/latest';
    test(download && download.getAttribute('href')===(stats.offline?'#install':latest),'header download');
    if(!stats.offline) {
      let forwarded=false;
      // Observe the default navigation only after the app's click handlers ran.
      // Keep the disposable test page open instead of contacting GitHub.
      window.addEventListener('click',e=>{
        forwarded=!e.defaultPrevented && e.target.closest('a')?.href===latest;
        e.preventDefault();
      },{once:true});
      download.click();
      test(forwarded,'latest release click');
    }
    const allIds = a('[id]').map(n=>n.id);
    test(allIds.length === new Set(allIds).size,'duplicate id');
    for (const el of a('.animal,.find')) allIds.push(el.closest('article').id+'/'+el.id.slice(6));
    for (const [key,row] of Object.entries(data.register || {})) allIds.push(row[0]+'/'+key);
    for (const el of a('a[href^="#"]')) test(allIds.includes(el.hash.slice(1)),'missing local '+el.hash);
    for (const id of ['home',...data.chapters]) {
      show(id);
      width(id);
      if (id !== 'home') {
        test(q('.toc [aria-current]')?.dataset.nav===id,'nav '+id);
        test(q('.crumbs').getBoundingClientRect().top>=q('.bar').offsetHeight,'crumbs '+id);
      }
    }
    const historyItems=a('#changelog h3[data-release]');
    const dates=historyItems.map(h=>h.querySelector('time').dateTime);
    const versions=historyItems.map(h=>h.dataset.release);
    const active=versions[0];
    test(active===data.version && q('.latestNote')?.parentElement===historyItems[0] &&
         a('.latestNote').length===1 && new Set(versions).size===versions.length,'current release');
    test(dates.every((s,i)=>!Number.isNaN(Date.parse(s)) && (!i || s<=dates[i-1])),'release dates');
    test(q('.edition a').hash==='#changelog/'+active && q('.notices a').hash==='#changelog/'+active && q('.tabs a[href="#changelog"]') &&
         q('#install a[href="#changelog"]') && q('.toc [data-nav="changelog"]'),'release links');
    test(a('.revisionMap tbody tr').length===versions.length && a('.notices li').length===versions.length,'release index');
    for (const heading of historyItems) {
      const id=heading.id, version=heading.dataset.release;
      const nav=q('.revisionMap a[href="#'+id+'"]');
      test(id==='changelog/'+version && nav && heading.querySelector('a').hash==='#'+id,'release anchor '+id);
      const notes=heading.nextElementSibling;
      test(notes.matches('.changes') && notes.querySelector('li') && notes.querySelector('.migration') &&
           notes.querySelector('.backList')?.hash==='#changelog','release notes '+id);
      show(id);
      const pos=heading.getBoundingClientRect();
      test(document.activeElement===heading && document.title.includes(version) &&
           pos.top>=q('.bar').offsetHeight-1 && pos.bottom<innerHeight,'history jump '+id);
      width(id);
      for (const alias of [version,nav.textContent]) {
        q('.searchBtn').click();
        change('query',alias);
        const result=q('#results a[href="#'+id+'"]');
        test(!!result,'release search '+alias);
        result?.click();
        test(!q('#search').open && location.hash==='#'+id && document.activeElement===heading,'release result '+id);
      }
    }
    stats.releases=versions.length;
    stats.chapters = data.chapters.length;
    test(a('.icons a').length===(stats.short?6:18),'portal entries');
    test(a('.features img').length===2 && q('.lessons a[href="#rim/kitchen"]'),'linked articles and tutorials');
    test(a('.depth').length===(stats.short?0:7),'layer shortcuts');
    test(a('.shortcuts a').length===4,'new player shortcuts');
    if (!stats.short) {
      test(a('.infobox').length===7,'seven layer boxes');
      test(a('#atlas .wikitable')[1].tBodies[0].rows.length===7,'rubbing chart');
      const charts=a('#excavation .wikitable');
      test(charts.length===2 && charts[0].tBodies[0].rows.length===7 && charts[0].textContent.includes('日纹'),'appraisal chart');
      test(charts[1]?.tBodies[0].rows.length===7 && charts[1].textContent.includes('盘根间'),'excavation chart');
      test(a('#climb .wikitable')[0].tBodies[0].rows.length===7,'eligible relics');
      for (const [chapter, expected, key] of [['items',227,'star_compass'],['blocks',481,'appraisal_bench']]) {
        show(chapter);
        const field=q('#'+chapter+' [data-term]');
        const layer=q('#'+chapter+' [data-inlayer]');
        const boxes=()=>a('#'+chapter+' .registerList a');
        test(boxes().length===48,'first batch '+chapter);
        const more=q('#'+chapter+' [data-nextset]');
        for (let i=0; i<11 && !more.hidden;i++) more.click();
        test(boxes().length===expected && more.hidden,'all '+chapter);
        width('long list '+chapter);
        layer.value='7'; layer.dispatchEvent(new Event('change'));
        for (const el of boxes()) test(/[7*]/.test(data.register[el.hash.split('/')[1]][4]),'layer '+el.hash);
        q('#'+chapter+' [data-reset]').click();
        for (const keyword of [data.register[key][1],data.register[key][2],'deepwell:'+key]) {
          field.value=keyword; field.dispatchEvent(new Event('input'));
          test(boxes().some(el=>el.hash==='#'+chapter+'/'+key),'find '+keyword);
        }
        show(chapter+'/'+key);
        test(q('#'+chapter+' .focusItem code').textContent==='deepwell:'+key &&
             q('#'+chapter+' .focusItem [data-recipe="'+key+'"]'),'direct article '+key);
        width('grid '+chapter);
      }
      show('items/echo_flake');
      test(q('#items .focusItem a[href="#blocks/echo_ore"]'),'ore source');
      test(q('#items .focusItem a[href$="#items/echo_flake"]').getAttribute('href')===document.body.dataset.canon+'#items/echo_flake',
           'item to evidence');
      test(q('#items .focusItem a[href="#excavation/bench"]'),'method');
      show('blocks/gate');
      test(q('#blocks .focusItem a[href="#climb/meter"]'),'gate');
      show('items/brush');
      test(q('#items .focusItem .itemMeta').textContent.includes('仅1.19系列'),'version-specific brush');
      q('.searchBtn').click();
      change('query','deepwell:prism');
      test(q('#results a[href="#items/prism"]'),'global ID lookup');
      q('#results a[href="#items/prism"]').click();
      test(!q('#search').open && location.hash==='#items/prism','go to item');
      test(q('#items .focusItem [data-recipe="black_whistle"] a[href="#items/black_whistle"]'),'ingredient to result');
      test(q('#sea [data-recipe="black_whistle"] a[href="#items/prism"]'),'recipe to ingredient');
    }
    if(stats.short) checkStops();
    if(!stats.short && q('#progress-fixture')) {
      const check=name=>q('input[data-check="'+name+'"]');
      const carry=['life-city_turbinid','finds-sun_sphere'];
      for(const id of carry) {
        const box=check(id);
        test(box.checked,'keep named observation '+id);
        if(box.checked) box.click();
        test(localStorage.getItem('abyss-book/'+data.version+'/'+id)==='0','persist cleared '+id);
      }
      test(!check('life-city_mist').checked && !check('kit-1').checked,'skip previous clears and numbered steps');
      test(localStorage.getItem('abyss-book/2.2.0-beta.5/life-city_turbinid')==='1','old observation preserved');
    }
    show('kit');
    if (innerWidth<=940) {
      q('#openMenu').click();
      test(q('.toc').classList.contains('open'),'menu not open');
      document.dispatchEvent(new KeyboardEvent('keydown',{key:'Escape'}));
      test(!q('.toc').classList.contains('open'),'menu not closed');
    }
    q('#provisions').open=true;
    const stockFor=(kind)=>Object.fromEntries(a(kind+' li').map(row=>[
      row.querySelector('span').textContent, Number(row.querySelector('b').textContent.slice(2))
    ]));
    for(let i=0;i<3;i++) {
      for(let mask=0;mask<8;mask++) {
        for(const [bit,k] of ['ownBrush','ownBench','makeCompasses'].entries())q('#'+k).checked=Boolean((1<<bit)&mask);
        change('tripTarget',i,'change');
        const stock=stockFor('#rawPack'), underground=stockFor('#localPack');
        const compasses=i?3:2;
        test(stock['铜锭']===9-Number(Boolean(mask&1))-2*Number(Boolean(mask&2)),'copper bill');
        test(stock['红石粉']===3+(mask&4?compasses:0) && (stock['铁锭']||0)===(mask&4?4*compasses:0),'compass split');
        test(stock['玻璃']===(mask&2?1:2) && (stock['任意木板']||0)===(mask&2?0:6),'bench bill');
        test(stock['钻石']===1 && stock['线']===1 && (stock['木棍']||0)===(mask&1?0:1),'brush');
        test((stock['指南针']||0)===(mask&4?0:compasses) && (stock['纸']||0)===Number(i>0),'chart bill');
        test((underground['鸣纹碎片']||0)===i && (underground['月纹出土物']||0)===Number(i!==1),'dig bill');
        if(i===2) {
          test(underground['骸海盐']===1 && underground['日轮棱晶']===1 && underground['软绒']===1 &&
               underground['断崖丝']===1 && stock['紫水晶碎片']===1 && !stock['赤笛'],'upgrade chain');
        }
        width('packing '+i+' '+mask);
      }
    }
    q('#provisions').open=false;
    const box=q('#kit input[data-check]');
    if (box.checked) box.click();
    box.click();
    test(q('#saveNote').textContent.includes('1 / 3'),'checkbox');
    const key='abyss-book/'+data.version+'/'+box.dataset.check;
    test(localStorage.getItem(key)==='1','progress');
    box.click();
    show('rim');
    q('#rim .zoom').click();
    test(q('#picture').open && q('#number').textContent.startsWith('1 /'),'photo');
    const prev=q('#large').src;
    q('#next').click();
    test(q('#large').src!==prev,'next photo');
    q('#last').click();
    test(q('#large').src===prev,'previous photo');
    q('#large').click();
    test(q('#stage').classList.contains('magnify'),'photo zoom');
    q('#picture .close').click();
    show('climb');
    const need=part=>test(q('#need').textContent.includes(part),'estimate '+part+' / '+q('#need').textContent);
    need('全队还需 2 件');
    change('people',3);
    change('paid',1);
    need('缺少 3 件');
    change('from',6);
    need('正好满足需求');
    change('from',5);
    need('正好满足需求');
    change('paid',4);
    need('不能超过');
    change('paid',-1);
    need('整数');
    change('paid',0);
    change('supply',0);
    need('缺少 3 件');
    change('people',1.25);
    need('整数');
    change('people',1);
    change('from',0);
    need('无需消耗');
    show('install');
    const info=data.catalog;
    const got=new Set();
    for (const [game,loaders] of Object.entries(info)) {
      change('game',game,'change');
      test(q('#loader').options.length === Object.keys(loaders).length+1,game+' loaders');
      if (['1.20.5','1.21.2'].includes(game)) {
        test(q('#loader').value==='Fabric' && Object.keys(loaders).length===1,game+' unsupported');
      }
      for (const [kind,record] of Object.entries(loaders)) {
        change('loader',kind,'change');
        const url=data.url+'Made-in-Abyss-'+game+'-'+kind+'-'+data.version+'.jar';
        got.add(url);
        test(q('#jar').getAttribute('href')===url && q('#jar').download===record.file, 'link '+game+' '+kind);
        test(q('#digest').value===record.sha && /^[a-f0-9]{64}$/.test(record.sha),'hash '+game);
        test(!q('#artifact').hidden && q('#depends').textContent.includes(record.java) &&
             q('#depends').textContent.includes(record.loader) && q('#depends').textContent.includes(record.api), 'metadata '+game);
        width('jar '+game);
      }
    }
    test(got.size===32,'32 package links');
    stats.jars=got.size;
    change('game','','change');
    test(q('#artifact').hidden && !q('#jar').hasAttribute('href'),'clear stale');
    document.body.dispatchEvent(new KeyboardEvent('keydown',{key:'/',bubbles:true}));
    test(q('#search').open,'search');
    change('query','人性');
    test(q('#results a[href="#climb/hollow"]'),'search hollow');
    q('#results a[href="#climb/hollow"]').click();
    test(!q('#search').open && !q('#climb').hidden,'click result');
    if (!data.short) {
      show('city/map');
      const streetData = data.streets;
      const selectors = a('.streetTop button');
      test(getComputedStyle(q('#lanes path')).stroke==='none' && getComputedStyle(q('#pins text')).stroke==='none','street colors');
      test(streetData.stops.length===18 && q('#streetStop').options.length===18,'both sides of village sketch');
      test(q('#streetStop').value==='8' && q('#streetName').textContent.includes('清算'),'open at the eye');
      selectors[1].click();
      test(q('#streetName').textContent==='半页的书架' && q('#streetSteps').textContent==='57 格','route to journal');
      for(const [i,spot] of streetData.stops.entries()){
        selectors[Math.floor(i/9)].click();
        const pin=q('[data-pin="'+i+'"]');
        test(pin && pin.querySelector('title').textContent===spot.name,'key on plan '+spot.key);
        pin?.dispatchEvent(new MouseEvent('click',{bubbles:true}));
        test(q('#streetStop').value===String(i) && q('#streetName').textContent===spot.name &&
          q('#streetTip').textContent===spot.tip && q('#streetHow').textContent.length>=12,'village direction '+spot.key);
        test(q('#streetSteps').textContent===(spot.path.length-1)+' 格' &&
          Math.abs(Number(q('#streetDot').getAttribute('cy'))-(28+(1-spot.path.at(-1)[1])*2.65))<.01,'elevation '+spot.key);
        test(a('#turns polyline').length===(i>=8?4:2) && q('#streetPlan').getBoundingClientRect().width>=214,'floors '+spot.key);
        test(allIds.includes(q('#streetMore').hash.slice(1)) && q('#streetMore').textContent.length>=4,'next reading '+spot.key);
        width('village map '+spot.key);
      }
      change('streetStop',8,'change');
      test(selectors[0].getAttribute('aria-pressed')==='true' && q('#streetSteps').textContent==='76 格' &&
        q('#streetLevel').textContent.includes('下降 16'),'walk past last houses');
      selectors[1].click();
      test(q('#streetStop').value==='17','remember lower stop');
      change('streetStop',12,'change');
      q('#streetMore').click();
      window.dispatchEvent(new Event('hashchange'));
      test(document.activeElement.id==='market/first','open diary exchange from stall');
      stats.villageRoutes=streetData.stops.length;
      show('home');
      for (let y=-384;y<=287;y++) {
        change('height',y);
        const i=Math.floor((287-y)/96);
        test(q('#where').hash==='#'+data.ids[i] && q('.depth.on')?.dataset.layer===String(i),'Y '+y);
      }
      for (const y of [-385,288,0.3,'',100000]) {
        change('height',y);
        test(!q('#where').hasAttribute('href') && !q('.depth.on'),'invalid Y '+y);
      }
      test(q('#sampleCode').textContent==='deepwell:bell_hatch','initial view of the hatch');
      change('height',-154);
      q('#seeCuts').dispatchEvent(new MouseEvent('click',{cancelable:true}));
      show('cutaway');
      const scaleRows=a('#cutaway .wikitable tbody tr');
      test(scaleRows.length===7 && scaleRows[6].textContent.includes('深度未知'),'depths');
      test(scaleRows.map(r=>r.cells[4].textContent).join(',')==='96,112,288,320,64,160,112','trial heights');
      test(scaleRows.every(r=>r.cells[3].textContent==='96'),'release heights');
      const trialShots=a('#cutaway .scaleTrial .zoom img');
      test(trialShots.length===4 && new Set(trialShots.map(im=>im.src)).size===4,'four distinct field views');
      for(const range of [10,5,10]){
        q('label[for="trial'+range+'"]').click();
        const gallery=q('#trialPhotos'+range);
        const seen=a('#cutaway .scaleTrial .zoom img').filter(im=>im.getBoundingClientRect().width>0);
        test(q('#trial'+range).checked && gallery.offsetWidth>0 && seen.length===2,'bridge pair '+range);
        test(seen[0].alt.includes('96格') && seen[1].alt.includes('288格'),'depth labels '+range);
        test(seen.every(im=>im.closest('button').dataset.credit.includes('视距'+range+'区块')),'trial labels '+range);
      }
      const atlas=q('#profileMap'), target=q('#sampleCode');
      const level=n=>q('#cutHeight').valueAsNumber===n;
      const column=n=>q('#cutCoord').valueAsNumber===n;
      test(level(-154) && q('#sectionRoute').hash==='#sea','jump to sample at selected Y');
      for(const [i,b] of a('#probeBands button').entries()) {
        b.click();
        const [direction,h,y,block]=data.cutaway.pins[i];
        test(q('#cutAxis').textContent==='XZ'[direction] && column(h) && level(y),'survey coordinate '+i);
        test(q('#sectionRoute').hash==='#'+data.ids[i] && b.getAttribute('aria-pressed')==='true','survey jump '+i);
        test(target.textContent==='deepwell:'+block && q('#sampleName').textContent,'survey block '+i);
        width('survey '+i);
      }
      for(const [i,b] of a('[data-cut]').entries()) {
        b.click();
        test(q('#cutAxis').textContent==='XZ'[i] && b.getAttribute('aria-pressed')==='true','plane '+i);
        for(const [k,c] of a('[data-offset]').entries()) {
          c.click();
          const [top,total]=data.cutaway.columns[i][k];
          const text=q('#columnReading').textContent;
          test(text.includes('连续 '+top+' 格') && text.includes('共有 '+total+' 格'),'open space '+i+' '+k+' '+text);
          test(c.getAttribute('aria-pressed')==='true' && column(data.cutaway.axis[i]+(k-1)*176),'column '+i+' '+k);
          width('compare '+i+' '+k);
        }
      }
      const right=(key,shiftKey=false)=>atlas.dispatchEvent(new KeyboardEvent('keydown',{key,shiftKey,bubbles:true}));
      change('cutCoord',-9,'change');
      change('cutHeight',-377,'change');
      test(target.textContent==='minecraft:air','central shaft');
      right('ArrowDown');
      test(target.textContent!=='minecraft:air' && level(-378),'shaft floor');
      right('ArrowDown',true);
      right('ArrowLeft',true);
      test(level(-384) && column(-25),'clamp height');
      right('ArrowUp',true);
      right('ArrowRight');
      test(level(-368) && column(-24),'step');
      for(const v of [-385,288,1.5,'']) {
        change('cutHeight',v,'change');
        test(level(-368),'reject invalid height '+v);
      }
      for(const v of [-193,192,.5,'']) {
        change('cutCoord',v,'change');
        test(column(-24),'reject invalid horizontal '+v);
      }
      const rect=atlas.getBoundingClientRect();
      atlas.dispatchEvent(new MouseEvent('click',{clientX:Math.floor(rect.left)+2,clientY:Math.floor(rect.top)+2}));
      test(q('#cutHeight').valueAsNumber>=280 && q('#cutCoord').valueAsNumber<=-185,'map tap');
      test(atlas.getContext('2d').getImageData(1,1,1,1).data[3]===255,'survey paint');
      test(q('#sampleGrid').getContext('2d').getImageData(24,11,1,1).data[3]===255,'detail paint');
      show('life');
      test(a('.animal').length===30,'animals');
      const tileFor = card => q('.plateTile[href="#life/'+card.id.slice(6)+'"]');
      test(a('.plateTile').length===30 && a('.plateTile:not([hidden])').length===30,'visual index');
      for (const card of a('.animal')) {
        const tile=tileFor(card);
        test(tile && tile.querySelector('img').src===card.querySelector('.specimen img').src &&
             card.querySelector('h3').textContent.startsWith(tile.textContent),'portrait links to correct page');
      }
      test(q('#life .detours a[href="#life/journal"]'),'linked journal instructions');
      test(q('#life [data-recipe="field_journal"]').getBoundingClientRect().height>95,'how to observe');
      width('record recipe');

      width('30 images');
      for (const img of a('.plateTile img,.specimen img')) {
        const clip = img.parentElement.getBoundingClientRect();
        const full = img.getBoundingClientRect();
        // The specimen occupies [584,774) by [220,378) in the actual client frame.
        const centre = full.left + full.width*679/1280;
        const middle = full.top + full.height*299/720;
        test(Math.abs(full.width / full.height - 16/9)<0.002 &&
             Math.abs(centre - clip.left - clip.width/2)<2 &&
             Math.abs(middle - clip.top - clip.height/2)<2,
             'journal alignment '+img.parentElement.parentElement.getAttribute('href'));
      }
      const pages = a('.animal .zoom.specimen img');
      test(pages.length===30 && new Set(pages.map(p=>p.src)).size===30,'all 30 original journal pages');
      for (const [n,shot] of pages.entries()) {
        const card = shot.closest('.animal');
        const frame = shot.parentElement;
        const rect=frame.getBoundingClientRect();
        test(shot.naturalWidth===1280 && shot.naturalHeight===720 &&
             rect.width>=94 && rect.width<=192 && rect.height>75 && rect.height<=162,'tile size '+n);
        test(card.querySelector('h3').textContent.startsWith(shot.alt),'plate title '+n);
        frame.click();
        test(q('#picture').open && q('#caption').textContent.includes('游戏内生物志实拍') &&
             q('#large').src===shot.src && q('#number').textContent===(n+1)+' / 30','zoom original '+n);
        q('#picture .close').click();
      }
      stats.gamePages=pages.length;
      q('[data-zone="7"]').click();
      q('#entry-vortex_abductor button.zoom').click();
      test(q('#number').textContent==='1 / 2' && !q('#next').disabled,'filtered photo set');
      q('#picture .close').click();
      q('[data-zone=""]').click();
      const logEntries = a('.animal .mark input,.find .mark input');
      test(logEntries.length===44 && a('.animal .onTrail a').length===30 && q('#entry-goblets_kuongatari a[href="#city/towers"]'),'directions and checkboxes');
      test(new Set(logEntries.map(item => item.dataset.check)).size===44,'duplicate record key');
      for (const el of a('.animal')) {
        const routes=el.querySelectorAll('.onTrail a');
        test(routes.length>0,'missing field directions '+el.id);
        for(const link of routes) {
          const address=link.hash.slice(1),route=address.split('/')[0];
          test(data.ids.includes(route) && el.dataset.layers.includes(String(1+data.ids.indexOf(route))) &&
               document.getElementById(address),'wrong field guide layer '+el.id+' '+address);
        }
      }
      for (const [key, stop] of Object.entries({
        rim_hammerbeak: 'rim/nest',
        rim_gankimasu: 'rim/water',
        forest_inbyo: 'forest/lens',
        fault_neritantan: 'fault/roots',
        goblets_springfish: 'goblets/spring',
        sea_hamashirama: 'sea/fish',
        city_local: 'city/map',
        city_cook: 'city/market',
        city_weaver: 'city/market',
        city_yadone: 'city/recorder',
        vortex_tidebird: 'vortex/current'
      })) {
        test(q('#entry-'+key+' .onTrail a').hash==='#'+stop,'no direct trail to '+stop);
      }
      for (const box of logEntries) if (box.checked) box.click();
      const pending = id => q('#'+id+' [data-pending]');
      const count = id => q('#'+id+' [role="status"]').textContent;
      const checked = id => q('#entry-'+id+' .mark input');
      const cards = '.animal:not([hidden])';
      q('[data-zone="7"]').click();
      test(a(cards).length===2 && count('life').includes('0 / 2'),'two encounters in seventh');
      pending('life').click();
      const last = checked('vortex_abductor');
      last.focus();
      last.click();
      test(a(cards).length===1 && count('life').includes('1 / 2'),'first of two in seventh');
      test(q('#entry-goblets_kuongatari')?.dataset.layers==='46','Kuongatari in both flower fields');
      test(q('#entry-goblets_kuongatari a[href="#city/towers"]'),'route to meadow');
      const flock=checked('vortex_tidebird');
      flock.focus();
      flock.click();
      test(a('.plateTile:not([hidden])').length===0 && a('.plateTile.noted').length===2,'last card and tile hidden');
      test(a(cards).length===0 && !q('#life-complete').hidden && count('life').includes('2 / 2') &&
           document.activeElement===pending('life'),'observation complete');
      test(q('#saveNote').textContent.includes('2 / 30'),'global observation count');
      q('[data-zone="6"]').click();
      const dragon = checked('city_turbinid');
      dragon.click();
      test(q('#entry-city_turbinid').hidden && q('#life-complete').hidden &&
           count('life').includes('1 / 10'),'sixth layer, recorded');
      const swarm=checked('goblets_kuongatari');
      test(!q('#entry-goblets_kuongatari').hidden,'insects found in the meadow');
      swarm.click();
      test(count('life').includes('2 / 10'),'sixth-layer swarm recorded');
      q('[data-zone="4"]').click();
      test(q('#entry-goblets_kuongatari').hidden && count('life').includes('1 / '),'same insect seen in the garden');
      pending('life').click();
      test(!q('#entry-goblets_kuongatari').hidden && swarm.checked,'same encounter in both layers');
      swarm.click();
      pending('life').click();
      q('[data-zone="6"]').click();
      test(localStorage.getItem('abyss-book/'+data.version+'/'+dragon.dataset.check)==='1','stored observation');
      show('life/city_turbinid');
      test(!pending('life').checked && a(cards).length===30 && dragon.checked && last.checked,'reveal checked animal');
      dragon.click();last.click();flock.click();
      show('finds');
      const links=a('#finds .wikitable a[href^="#finds/"]');
      test(links.length===7*4*2 && new Set(links.map(n=>n.hash)).size===14,'four excavation sites per layer');
      const finds=a('#finds .wikitable tbody tr');
      test(finds.length===7 && finds.every(row=>row.querySelectorAll('a').length===8),'two outcomes per site');
      test([...finds[4].querySelectorAll('a')].every((a,i)=>i%2===0 || a.hash==='#finds/life_stone'),'stable whistle route');
      for (const page of ['market/dealers','vow/bodies','successor/again','stations/ido']) {
        show(page);
        test(document.getElementById(page)?.getBoundingClientRect().width>0,'resident tutorial '+page);
        width(page);
      }
      test(a('#market .wikitable tbody tr').length===6,'six resident trades');
      show('market/whistle');
      const priceButton=what=>q('#whistleCase [data-deal="'+what+'"]');
      // Expected bids use the same order as the dedicated survival probe.
      for(const [trip,duo] of [['six',[[0,0],[0,9]]],['seven',[[0,0],[0,12]]],['sang',[[18,0],[20,12]]]]) {
        for(const [i,via] of ['own','given'].entries()) {
          change('fluteOrigin',via,'change');
          change('fluteJourney',trip,'change');
          test(!q('#whistleCase [aria-pressed=true]'),'other history resets preview');
          const seen=duo[i];
          for(const [k,stall] of ['pipe','bowl'].entries()){
            const money=priceButton(stall+'Money'), relic=priceButton(stall+'Item');
            const terms=via+' '+trip+' '+stall;
            test(money.hidden===!seen[k] && relic.hidden===!seen[k],'offer visible '+terms);
            if (!seen[k]) continue;
            test(money.textContent.trim()===seen[k]+' 颗','price '+terms);
            const rect=money.getBoundingClientRect(), other=relic.getBoundingClientRect();
            test(rect.width>76 && rect.height>=32 && rect.right<=other.left,'two usable offers '+terms);
            for(const [button,match] of [[money,seen[k]+'颗'],[relic,k?'生水杯':'断铁剪']]) {
              button.click();
              test(button.getAttribute('aria-pressed')==='true' &&
                   q('#fluteEnd').textContent.includes(match),'trade preview '+terms);
            }
          }
          test(priceButton('gift').hidden===(trip!=='sang'),'gift needs a call');
          if(trip==='sang') {
            priceButton('gift').click();
            test(q('#fluteEnd').textContent.includes('没拿到珠子'),'no pay for gift');
          }
          priceButton('keep').click();
          test(q('#fluteEnd').textContent.includes('背包') && a('#whistleCase [aria-pressed=true]').length===1,
               'can keep the whistle');
          width('flute '+via+' '+trip);
        }
      }
      test(a('#vow .wikitable tbody tr').length===17,'five prices, six forms and six professions');
      test(a('#stations .wikitable tbody tr').length===3,'three lab routes');
      show('finds');
      pending('finds').click();
      const sun=checked('sun_sphere'), compass=checked('star_compass');
      sun.click();
      test(a('#finds [data-relic-pair]:not([hidden])').length===7,'only one relic hidden');
      compass.click();
      test(count('finds').includes('2 / 14') && a('#finds [data-relic-pair]:not([hidden])').length===6,'pair complete');
      show('finds/sun_sphere');
      test(!pending('finds').checked && a('.find[hidden]').length===0 && sun.checked,'reveal hidden relic');
      sun.click();compass.click();
      test(!q('.mark input:checked') && count('finds').includes('0 / 14'),'can clear record');
      stats.fieldMarks=logEntries.length;
      show('life');
      for (const z of a('[data-zone]')) {
        z.click();
        for (const animal of a('.animal')) test(animal.hidden!==animal.dataset.layers.includes(z.dataset.zone) && tileFor(animal).hidden===animal.hidden,'zone '+z.dataset.zone);
      }
      q('.searchBtn').click();
      const link = key => '#results a[href="#life/'+key+'"]';
      for(const [alias,key] of [['大云霞','city_mist'],['オオガスミ','city_mist'],
          ['クオンガタリ','goblets_kuongatari'],['永偽蟲','goblets_kuongatari'],
          ['イードゥーサン','sea_edusan'],['ネリタンタン','fault_neritantan'],['龍娑彩','city_turbinid'],
          ['リュウサザイ','city_turbinid'],['龙鬃螺鸩','city_turbinid']]) {
        change('query',alias);
        test(q(link(key)),'animal alias '+alias);
      }
      q(link('city_turbinid')).click();
      test(!q('#life').hidden && a('.animal[hidden]').length===0,'jump from filter');
      test(location.hash==='#life/city_turbinid','search did not preserve exact species');
      q('.searchBtn').click();
      change('query','星の羅針盤');
      test(q('#results a[href="#finds/star_compass"]'),'Japanese relic name');
      q('#results a[href="#finds/star_compass"]').click();
      test(!q('#finds').hidden && location.hash==='#finds/star_compass','relic deep link');
      const anchors=a('.noteLink a');
      test(anchors.length===44,'animal and relic references');
      for(const source of anchors) {
        const card=source.closest('.animal,.find');
        const id=card.id.slice(6), section=card.matches('.animal')?'life':'finds';
        const fragment='#'+section+'/'+id;
        test(source.getAttribute('href')===(stats.offline?'设定对照.html':'canon.html')+fragment,'wrong index reference '+id);
        if (section==='life') q('[data-zone="7"]').click();
        history.replaceState(null,'',fragment);
        window.dispatchEvent(new Event('hashchange'));
        const title=card.querySelector('h3,h4');
        test(document.activeElement===title && !card.hidden && !q('#'+section).hidden,'back to '+id);
        const rect=title.getBoundingClientRect();
        test(rect.top>=q('.bar').offsetHeight-1 && rect.top<innerHeight,'scrolled behind header '+id+' '+rect.top);
        test(card.getBoundingClientRect().top>=q('.bar').offsetHeight-1,'habitat below header '+id);
        width('reference '+id);
      }
      stats.sourceLinks=anchors.length;
      show('recipes');
      test(a('#formulae .recipe').length===12,'initial recipe page');
      q('#more').click();
      test(a('#formulae .recipe').length===24,'more');
      change('formula','DEEPWELL:cave_rope');
      test(q('#formulae .recipe')?.dataset.recipe==='cave_rope','recipe id');
      change('formula','没这种物品');
      test(!q('#formulae .recipe') && q('#more').hidden,'zero recipes');
      q('.searchBtn').click();
      change('query','软绒');
      q('#results a[href="#recipes"]').click();
      test(a('#formulae .recipe').length===3 && q('#formulae').textContent.includes('苍笛') &&
           q('#formulae').textContent.includes('传报船'),'ingredient query');
      q('[data-q=""]').click();
      for (let i=0; i<70 && !q('#more').hidden;i++) q('#more').click();
      stats.recipes=a('#formulae .recipe').length;
      test(stats.recipes===846 && q('#more').hidden,'all recipes');
      for (const r of a('#formulae .recipe')) {
        const [name,station,num,cells]=data.recipes[r.dataset.recipe];
        test(qFrom(r,'h4').textContent===name+' × '+num && qFrom(r,'span').textContent===station &&
             JSON.stringify(Array.from(r.lastElementChild.children,e=>e.textContent))===JSON.stringify(cells),
             'recipe '+r.dataset.recipe);
      }
      function qFrom(root,sel) { return root.querySelector(sel); }
      width('all recipes');
      show('finds');
      test(a('.find').length===14,'14 finds');
    }
    show('home');
    test(!q('.toc').classList.contains('open') && q('#openMenu').getAttribute('aria-expanded')==='false','navigation closed on home');
    const photos = a('img[src]:not(.register img)');
    stats.images=photos.length;
    for (const im of photos) im.loading='eager';
    photos.forEach((im,i)=>test(im.complete && im.naturalWidth>0,'image '+i+' '+im.alt));
  } catch (error) {
    stats.errors.push(String(error).slice(0,174)+' '+String(error.stack).split('\n')[1]?.split('/').pop());
  }
  finish();
});

window.addEventListener('load', () => {
  const result={width:innerWidth,checks:0,errors:[],layers:[]};
  const test=(ok,msg)=>{ result.checks++; if(!ok)result.errors.push(String(msg).slice(0,120)); };
  const layout=msg=>test(document.documentElement.scrollWidth<=document.documentElement.clientWidth,msg);
  try {
    test(rows.length===3990 && notes.length>=68 && levels.length===7,'missing records');
    test(el('list').children.length===20 && el('prev').disabled,'initial');
    layout('resource list');
    let seen=0, active=0;
    for (let n=0;n<200;n++) {
      const group=Array.from(el('list').querySelectorAll('details'));
      seen+=group.length;
      for (const row of group) {
        test(row.querySelectorAll('dd').length===7,'fields');
        const links=Array.from(row.querySelectorAll('dd a'));
        test(links.every(a=>a.href.startsWith('https://')&&a.hostname.length>2),'links');
        active+=links.length;
      }
      if(el('next').disabled) break;
      el('next').click();
    }
    test(seen===3990 && active===rows.reduce((n,r)=>n+r[9].split('https://').length-1,0),'paging '+seen+' links '+active);
    result.records=seen;
    result.references=active;
    el('prev').click();
    test(!el('next').disabled,'previous');
    el('clear').click();
    let i=0;
    for(const btn of el('choose').children) {
      i++;
      btn.click();
      test(el('zone').value===String(i) && btn.getAttribute('aria-pressed')==='true','select '+i);
      test(el('summary').textContent.includes(levels[i-1][0]),'summary '+i);
      test(matches.every(n=>rows[n][13].includes(String(i))),'wrong layer '+i);
      test(matches.length>20,'empty layer '+i);
      result.layers.push(matches.length);
      el('list').querySelector('details').open=true;
      layout('layer '+i);
      btn.click();
      test(matches.length===seen && el('zone').value==='','toggle '+i);
    }
    el('zone').value='6';
    el('kind').value='生物';
    el('term').value='龙鬃螺鸩';
    el('term').dispatchEvent(new Event('input'));
    test(matches.length>0 && rows[matches[0]][2]==='龙鬃螺鸩','turbinid');
    el('list').firstElementChild.open=true;
    layout('animal');
    el('clear').click();
    for (const o of el('state').options) {
      if(!o.value)continue;
      el('state').value=o.value;
      el('state').dispatchEvent(new Event('change'));
      test(matches.length>0 && matches.every(n=>o.value==='rare'?rows[n][5]==='限制取得':rows[n][14]===o.value),o.value);
    }
    el('clear').click();
    el('term').value='city_mist';
    el('term').dispatchEvent(new Event('input'));
    test(el('list').textContent.includes('大霞'),'mist');
    el('clear').click();
    el('refs').open=true;
    layout('notes');
  const scopedNote=(zone,term,proof,visible=true)=>{
    el('zone').value=zone;
    el('term').value=term;
    el('term').dispatchEvent(new Event('input'));
    test(el('notes').textContent.includes(proof)===visible,'scope '+zone+' / '+term);
  };
  scopedNote('6','交接','永久交接');
    scopedNote('6','左眼','特定交换对象');
    test(el('notes').querySelector('a[href*="/story/story06.html"]'),'confirmed exchange vs in-game price');
    scopedNote('6','村语','ハディマエ');
    test(el('notes').querySelector('a[href*="/article_214.html"]'),'official invitation');
    scopedNote('6','清算','失主');
    scopedNote('6','托付','前人的记忆');
    scopedNote('5','左眼','特定交换对象',false);
  scopedNote('6','狩猎','猎物引进来');
  scopedNote('6','愿望','身体');
  scopedNote('6','村庄人口','190 个');
  test(el('notes').querySelector('a[href*="animatetimes.com"]') &&
       el('notes').querySelector('a[href*="/85917"]'),'village interviews');
  scopedNote('5','村庄人口','190 个',false);
  scopedNote('2','栈铃','训练为期十天');
  scopedNote('5','潜尺','装具挑战');
  for(const z of ['1','4','5']) scopedNote(z,'泥草鲳','岸木鳟');
  scopedNote('2','ロオハナ','光从哪里发出来还待核');
  scopedNote('1','ロオハナ','光从哪里发出来还待核',false);
  scopedNote('2','インビョウ','游戏座谈');
  scopedNote('3','アマカガメ','果香');
  scopedNote('4','タケグマ','没写鱼名');
  scopedNote('5','カッショウガシラ','信件原页仍待核');
  scopedNote('6','ミゾウジャク','联名活动菜单');
  scopedNote('3','连续下落','桥梁视距');
  test(el('notes').querySelector('a')?.getAttribute('href')===homeURL+'#cutaway/bridge','height photo route');
  test(notes.every(n=>/^[0-7*]+$/.test(n[2]) && !n[1].includes('<!--')),'layer tags');
  el('clear').click();
    for (const [key,names] of Object.entries(terms)) {
      for(const word of names) {
        el('term').value=word;
        el('term').dispatchEvent(new Event('input'));
        test(matches.some(i=>rows[i][1]==='deepwell:'+key),'lookup '+word);
      }
    }
    for (const text of ['星之罗盘','Star Compass']) {
      const [ids]=collect(text,'','物品','');
      test(rows[ids[0]][1]==='deepwell:star_compass' && ids.some(i=>rows[i][1]==='deepwell:bedrock_drill'),'old drill '+text);
    }
    test(rows[collect('bedrock_drill','','物品','')[0][0]][1]==='deepwell:bedrock_drill','legacy lookup');
    const subjects=rows.filter(r=>(r[0]==='生物'&&r[5]==='否')||
      (r[0]==='物品'&&r[5]==='否'&&relics.includes(r[1].split(':')[1])));
    test(relics.length===14 && subjects.length===44,'subject count');
    test(Object.hasOwn(terms,'recollection') && !openEntry('#finds/recollection'),'search-only entry');
    for(const r of subjects) {
      const fragment=(r[0]==='生物'?'#life/':'#finds/')+r[1].split(':')[1];
      test(openEntry(fragment),'cannot open '+fragment);
      test(rows[matches[0]]===r && el('list').firstElementChild.open,'wrong record '+fragment);
      test(el('return').getAttribute('href')===homeURL+fragment,'wrong return '+fragment);
      const link=el('backToEntry');
      test(!link.hidden && link.getAttribute('href')===homeURL+fragment && link.getBoundingClientRect().top>=0 &&
          link.getBoundingClientRect().bottom<innerHeight,'visible link '+fragment);
      test(el('list').firstElementChild.querySelector('dd a'),'no provenance '+fragment);
      layout(fragment);
    }
    for(const fragment of ['#items/echo_flake','#items/brush','#items/star_compass','#blocks/sea_landmark',
                           '#blocks/appraisal_bench','#blocks/rim_ward','#blocks/gate','#blocks/last_dive']) {
      test(openEntry(fragment) && el('return').getAttribute('href')===homeURL+fragment,'item link '+fragment);
      test(el('list').firstElementChild.querySelector('code')?.textContent==='deepwell:'+fragment.split('/')[1],
           'matches ID '+fragment);
      layout(fragment);
    }
    test(!openEntry('#items/appraisal_bench') && !openEntry('#blocks/brush'),'wrong category');
    test(!openEntry('#life/not_in_the_book')&&!openEntry('#finds/city_mist'),'unknown ID');
    result.sourceLinks=subjects.length;
  } catch(e) {
    result.errors.push(String(e));
  }
  const report=document.createElement('pre');
  report.id='qa-report';
  report.textContent=JSON.stringify(result).replace(/[<>&]/g,'?');
  document.body.replaceChildren(report);
  if (parent!==window) parent.postMessage(report.textContent,'*');
});

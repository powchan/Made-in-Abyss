window.addEventListener('load', () => {
  const result={width:innerWidth,checks:0,errors:[],layers:[]};
  const test=(ok,msg)=>{ result.checks++; if(!ok)result.errors.push(String(msg).slice(0,120)); };
  const layout=msg=>test(document.documentElement.scrollWidth<=document.documentElement.clientWidth,msg);
  try {
    test(rows.length===3989 && notes.length>=68 && levels.length===7,'missing records');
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
    test(seen===3989 && active===rows.reduce((n,r)=>n+r[9].split('https://').length-1,0),'paging '+seen+' links '+active);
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

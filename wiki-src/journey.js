
function matchActions(){
  const category=by('jr-category').value
  const query=by('jr-search').value.trim().toLowerCase().split(/\s+/)
  let count=0
  for(const panel of $$('.jr-group')){
    let matched=0
    for(const action of panel.querySelectorAll('.jr-action')){
      const haystack=(panel.dataset.title+' '+action.dataset.keywords+' '+action.textContent).toLowerCase()
      action.hidden=!!(category&&category!==panel.dataset.title)||!query.every(piece=>haystack.includes(piece))
      if(!action.hidden)matched++
    }
    panel.hidden=!matched
    count+=matched
  }
  by('jr-result').textContent=count?'共 '+count+' 种操作':'没有匹配。试试去掉筛选，只搜材料名或动作名。'
}
// A player might check a recipe mid-paragraph. Restore the fold and location on Back.
function saveGuidePosition(){
  if(!['journey','hands','guides','start'].includes(pages[pageKey]?.main)||current()!==pageKey)return
  const opened=$$('main details').map((x,i)=>x.open?i:-1).filter(i=>i>=0)
  const selection=[by('jr-search')?.value,by('jr-category')?.value,by('jr-where')?.value]
  const filter=$('[data-course-filter][aria-pressed=true]')?.dataset.courseFilter
  try{history.replaceState({reading:pageKey,pos:scrollY,opened,selection,filter},'')}catch{}
}
function restoreGuidePosition(){
  const state=history.state
  if(!state||state.reading!==pageKey||current()!==pageKey)return
  if(state.selection&&pageKey==='hands'){
    by('jr-search').value=state.selection[0]||''
    by('jr-category').value=state.selection[1]||''
    matchActions()
  }
  if(state.selection&&pageKey==='journey'){
    by('jr-where').value=state.selection[2]||'0';suggestTrip()
  }
  if(pageKey==='guides'&&state.filter)filterLessons(state.filter)
  if(Array.isArray(state.opened))$$('main details').forEach((x,i)=>x.open=state.opened.includes(i))
  if(Number.isFinite(state.pos))window.scrollTo(0,state.pos)
}

// Manual campaign markers are independent of individual reference lessons.
function journeyNotes(){
  const visited=Object.entries(DB.journey).filter(([key])=>memory.trail.some(id=>id.startsWith(key+'.')))
  return visited.map(([k,part])=>part.name+' · '+pages[k].title+'\n'+
    part.checks.map((label,i)=>(memory.trail.includes(k+'.'+i)?'☑ ':'☐ ')+label).join('\n')).join('\n\n')||'暂无'
}
function suggestTrip(){
  const state=by('jr-where')
  if(!state)return
  const hint=DB.arrivals[Number(state.value)]||DB.arrivals[0]
  by('jr-advice').textContent=hint.text
  by('jr-go').textContent=pages[hint.go].title+' →'
  by('jr-go').href='#'+hint.go
}
function markJourney(){
  const order=Object.keys(DB.journey)
  const tally=k=>DB.journey[k].checks.filter((_,i)=>memory.trail.includes(k+'.'+i)).length
  const finished=k=>tally(k)===DB.journey[k].checks.length
  const last=memory.trail.at(-1)?.split('.')[0]
  const next=order.slice(Math.max(0,order.indexOf(last))).find(k=>!finished(k))
  const all=order.every(finished)
  const target=next||'journey'
  const resume=!last?'从开井读起':next?'继续读 · '+DB.journey[next].name:'回看路线'
  const amount='已记下 '+memory.trail.length+' / '+tripIds.size+' 个路标'
  if(by('jr-review')){
    by('jr-review').innerHTML='<p>'+amount+'　<a class="wiki" href="#journey">打开全程攻略 →</a></p><div class="mini-list">'+order.filter(k=>tally(k)>0).map(k=>one(k,DB.journey[k].name+' · '+tally(k)+' / '+DB.journey[k].checks.length)).join('')+'</div>'
  }
  for(const n of $$('[data-continue]')){
    n.href='#'+target
    n.textContent=resume
    n.title=pages[target].title
    n.setAttribute('aria-label',resume+'，'+n.title)
  }
  for(const n of $$('[data-jr-count]')){
    const k=n.dataset.jrCount
    n.textContent=finished(k)?'✓ 已走完':tally(k)+' / '+DB.journey[k].checks.length
    n.classList.toggle('is-done',finished(k))
  }
  for(const n of $$('[data-jr-total]')){
    n.textContent=amount
    n.previousElementSibling.textContent=all?'七层走完了':!last?'第一次出发':next?pages[next].title:'已经回家，再逛逛别处'
  }
  for(const n of $$('[data-trip]'))n.classList.toggle('is-next',n.dataset.trip===target)
  for(const n of $$('[data-volatile]'))n.textContent=persist?'':'当前浏览器只保留本次进度，请及时导出笔记。'
}

// Lesson checkmarks share the existing local notebook. Do not load game data.
function lessonState(){
  const checked=new Set(memory.study)
  return Object.entries(DB.course).map(([key,course])=>{
    const done=course.steps.filter((_,i)=>checked.has(key+'.'+i)).length
    const total=course.steps.length
    return {key,done,total,complete:done===total}
  })
}
function lessonNotes(){
  return lessonState().filter(v=>v.done).map(v=>{
    const steps=DB.course[v.key].steps.map((s,i)=>(memory.study.includes(v.key+'.'+i)?'☑ ':'☐ ')+s)
    return pages[v.key].title+'（'+v.done+'/'+v.total+'）\n'+steps.join('\n')
  }).join('\n\n')||'暂无'
}
function markLessons(){
  const rows=lessonState(),finished=rows.filter(v=>v.complete).length
  const last=memory.study.at(-1)?.split('.')[0]
  const index=Math.max(0,rows.findIndex(v=>v.key===last))
  const next=rows.slice(index).concat(rows.slice(0,index)).find(v=>!v.complete)
  const caption='已完成 '+finished+' / '+rows.length+' 篇 · '+memory.study.length+' / '+studyIds.size+' 步'
  for(const elt of $$('[data-resume]')){
    elt.href=next?'#'+next.key:'#guides'
    elt.textContent=next?(!last?'开始第一篇':next.done?'继续第 '+(rows.indexOf(next)+1)+' 篇':'接着读第 '+(rows.indexOf(next)+1)+' 篇'):'回看教程'
    elt.dataset.partial=String(!!next?.done)
    elt.title=next?pages[next.key].title:'所有教程均已完成'
    elt.setAttribute('aria-label',elt.textContent+'，'+elt.title)
  }
  const total=$('[data-total]')
  if(total)total.textContent=caption
  const meter=$('.gd-dashboard progress')
  if(meter)meter.value=100*memory.study.length/studyIds.size
  for(const el of $$('[data-course]')){
    const row=rows.find(v=>v.key===el.dataset.course)
    el.textContent=row.complete?'✓ 已完成':row.done?'完成 '+row.done+' / '+row.total+' 步':row.total+' 步'
    el.classList.toggle('gd-finished',row.complete)
  }
  for(const el of $$('[data-volatile]'))el.textContent=persist?'':' 当前浏览器只保留本次进度，请及时导出。'
  const review=by('gd-review')
  if(review){
    review.innerHTML='<p>'+caption+'　<a class="wiki" href="#guides">查看教程目录 →</a></p><div class="mini-list">'+
      rows.filter(v=>v.done).map(v=>one(v.key,v.done+' / '+v.total+' 步')).join('')+'</div>'
  }
}
function filterLessons(option){
  const status=lessonState()
  for(const b of $$('[data-course-filter]'))b.setAttribute('aria-pressed',String(b.dataset.courseFilter===option))
  for(const item of $$('[data-unit]')){
    const key=item.dataset.unit
    item.hidden=option==='未完成'?status.find(v=>v.key===key).complete:
      option!=='全部'&&DB.course[key].group!==option
  }
  for(const section of $$('[data-course-group]')){
    const count=section.querySelectorAll('[data-unit]:not([hidden])').length
    section.hidden=!count
    section.querySelector('h2 small').textContent=count+' 篇'
  }
  by('course-done').hidden=!!$('[data-unit]:not([hidden])')
}
function answerLesson(button){
  const box=button.closest('.gd-practice')
  const right=button.dataset.attempt===box.dataset.answer
  for(const b of box.querySelectorAll('button'))b.setAttribute('aria-pressed',String(b===button))
  box.dataset.solved=String(right)
  box.querySelector('output').textContent=(right?'答对了。':'再想一想。')+button.dataset.tip
}
function setSupplies(preset){
  const selected=preset==='basic'?['bedrock_drill','field_meter','red_whistle','brush']:
    preset==='next'?['appraisal_bench','relay','ruin_chart']:[]
  for(const e of $$('[data-buy]'))e.checked=selected.includes(e.value)
  updateLessonTools()
}
function updateLessonTools(){
  if(by('gd-shop')){
    const totals=new Map()
    for(const c of $$('[data-buy]:checked')){
      const row=DB.shopping.find(v=>v.key===c.value)
      for(const [name,count] of Object.entries(row.cost))totals.set(name,(totals.get(name)||0)+count)
    }
    by('gd-bill').innerHTML=totals.size?
      '<b>需要准备</b><div>'+[...totals].map(([k,n])=>'<span>'+safe(k)+' × '+n+'</span>').join('')+'</div>':
      '勾选上方工具，查看合计用料。'
  }
  if(by('gd-ascent')){
    const strength=Number(by('gd-force').value),rise=Number(by('gd-rise').value)
    const strain=Math.max(0,rise-3.5)*strength,hits=Math.floor((strain+1e-9)/6)
    by('gd-force-value').textContent=strength.toFixed(2)
    by('gd-rise-value').textContent=rise+' 格'
    const first=strength>0?'首次触发约在爬升 '+(3.5+6/strength).toFixed(2)+' 格处。':'实际力场为零时不会增加负荷。'
    by('gd-ascent-result').textContent='累计新增 '+strain.toFixed(2)+' 点，预计触发 '+hits+' 次。'+first+'  '+(hits?'可以在中途增加休息平台。':'全程仍要留意实际读数。')
  }
  if(by('gd-mail')){
    const n=Number(by('gd-qty').value),floor=Number(by('gd-floor').value),ships=Math.ceil(n/16)
    by('gd-qty-value').textContent=n+' 件'
    const parts=Array.from({length:ships},(_,i)=>Math.min(n-i*16,16))
    by('gd-parcels').textContent='需要 '+ships+' 艘船，分装 '+parts.join(' + ')+' 件。每艘从放飞起约 '+floor*10+' 秒到达，收件人要领取 '+ships+' 次。'
  }
}

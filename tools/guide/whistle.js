(() => {
  const page=document.getElementById('whistleCase');
  if (!page) return;
  const journey=page.querySelector('#fluteJourney');
  const origin=page.querySelector('#fluteOrigin');
  const result=page.querySelector('#fluteEnd');
  const choices=page.querySelectorAll('[data-deal]');
  const original=result.textContent;
  function select(id, text) {
    for (const button of choices) button.setAttribute('aria-pressed', String(button.dataset.deal===id));
    result.textContent=text;
  }
  function offer(stall, accepts, yes, no, price) {
    const row=page.querySelector('[data-stall="'+stall+'"]');
    row.classList.toggle('unavailable',!accepts);
    row.querySelector('[data-why]').textContent=accepts ? yes : no;
    const name=row.querySelector('b').textContent;
    for (const button of row.querySelectorAll('button')) {
      button.hidden=!accepts;
      if (button.dataset.deal.endsWith('Money')) {
        button.querySelector('span').textContent=price+' 颗';
        button.setAttribute('aria-label','交给'+name+'，收下'+price+'颗价值珠');
      } else if (button.dataset.deal.endsWith('Item')) {
        button.setAttribute('aria-label','向'+name+'换取'+button.textContent.trim());
      }
    }
  }
  function update() {
    const passed=origin.value==='given', sang=journey.value==='sang';
    const deep=journey.value!=='six';
    const pipe=18+(passed?2:0), bowl=9+(deep?3:0);
    offer('pipe',sang,'惦记着井底的笛声',deep?'带下去过，没吹响，空管不收。':'空管要一支在七层吹响过的笛。',pipe);
    offer('bowl',passed,'想听上一位主人的事','没有转赠的刻记，豁碗不收。',bowl);
    offer('former',sang,'还在等那支响过的笛','和他想要的那一支还差一声笛响。');
    const ends={
      pipeMoney:'空管把笛子穿上线，挂在风里。你收下'+pipe+'颗价值珠。这一代不能再找他换断铁剪了。',
      pipeItem:'你拿走了断铁剪。笛子归空管，今后再有探窟者上门，他手里已经没有这把剪子了。',
      bowlMoney:'豁碗把笛子摆在锅边，付了'+bowl+'颗价值珠。他还留着生水杯，这一代你换不到了。',
      bowlItem:'生水杯到了你手里，笛子留在豁碗的锅边。他只有这一只杯子。',
      gift:'他收下了。下次进村，翻开他的陈列架，还能看见这支苍笛。你没拿到珠子，他也不再收第二件礼物。',
      keep:'苍笛还在你的背包里。两位摊主那里都没成交，前代的愿望也还留着。'
    };
    for (const button of choices) button.onclick=()=>select(button.dataset.deal,ends[button.dataset.deal]);
    select('',original);
  }
  for (const field of [origin,journey]) field.addEventListener('change',update);
  update();
})();

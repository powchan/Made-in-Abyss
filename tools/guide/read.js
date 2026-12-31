(() => {
  'use strict';
  const byId = id => document.getElementById(id);
  const all = (selector, root = document) => Array.from(root.querySelectorAll(selector));
  const make = (tag, text, cls) => {
    const node = document.createElement(tag);
    if (text != null) node.textContent = text;
    if (cls) node.className = cls;
    return node;
  };
  const data = JSON.parse(byId('directory').textContent);
  const title = document.title;
  const reader = document.querySelector('.reader');
  const menu = document.querySelector('.toc');
  const pages = ['home', ...data.chapters];
  const nav = all('[data-nav]');
  const tocButton = byId('openMenu');
  const storageKey = 'abyss-book/' + data.version;
  let current = 'home';
  const search = byId('search'), viewer = byId('picture');
  const closeDialogs = () => [search, viewer].forEach(d => { if (d.open) d.close(); });
  function showMenu(open) {
    menu.classList.toggle('open', open);
    tocButton.setAttribute('aria-expanded', String(open));
  }
  function route(first = false) {
    const fragment = location.hash.slice(1);
    if (fragment === 'main' && !first) return;
    const step = byId(fragment)?.matches('h3[data-stop],h3[data-release]') ? byId(fragment) : null;
    const path = /^(life|finds|items|blocks)\/([a-z0-9_]+)$/.exec(fragment);
    const target = step ? step.closest('[data-page]').id : path ? path[1] : fragment;
    current = pages.includes(target) ? target : 'home';
    closeDialogs();
    showMenu(false);
    reader.hidden = current === 'home';
    for (const id of pages) byId(id).hidden = id !== current;
    const article = byId(current);
    for (const a of nav.concat(all('.tabs a'))) {
      const part = a.getAttribute('href').slice(1);
      if (part === current || (a.closest('.tabs') && part === 'tutorial' && article.dataset.group === '教程')) {
        a.setAttribute('aria-current', 'page');
      } else a.removeAttribute('aria-current');
    }
    const caption = article.querySelector('h1,h2').textContent;
    byId('here').textContent = caption;
    let entry = path && byId('entry-' + path[2]);
    if (entry?.parentElement !== article) entry = null;
    const subject = path && data.register?.[path[2]];
    const item = subject?.[0] === current ? subject : null;
    const prefix = step?.querySelector('a').textContent.trim() || item?.[1] ||
                   entry?.querySelector('h3 a,h4 a').textContent.trim();
    document.title = current === 'home' ? title : [prefix,caption,title].filter(Boolean).join(' · ');
    if (current === 'recipes') formulas();
    if (current === 'life' && path && !step) {
      const tab=byId('zones')?.querySelector('[data-zone=""]');
      if (tab?.getAttribute('aria-pressed')!=='true') tab?.click();
    }
    if (current === 'life') ledgers.find(row => row.chapter === 'life')?.showPlates();
    if (current === 'cutaway') document.dispatchEvent(new Event('showCutaway'));
    const card = registers[current]?.display(item && path[2]);
    progress();
    let focus = step || card;
    if (entry) {
      ledgers.find(row => row.chapter === current)?.reveal(entry);
      focus = entry.querySelector('h3,h4');
      focus.tabIndex = -1;
    }
    if (focus) {
      focus.focus({preventScroll:true});
      (entry || focus).scrollIntoView({block:'start'});
    } else {
      if (!first) article.focus({preventScroll:true});
      window.scrollTo(0,0);
    }
    fitTables();
  }
  function fitTables() {
    for (const node of all('.tableWrap',byId(current))) {
      node.toggleAttribute('data-overflow',node.scrollWidth > node.clientWidth + 1);
    }
  }
  window.addEventListener('resize', () => {
    if (innerWidth > 981) showMenu(false);
    fitTables();
  });
  tocButton.onclick = () => {
    const on = !menu.classList.contains('open');
    showMenu(on);
    if (on) {
      if (innerWidth <= 981 && scrollY < document.querySelector('.banner').offsetHeight)
        window.scrollTo(0, document.querySelector('.banner').offsetHeight);
      const link = menu.querySelector('[aria-current]');
      link?.focus({preventScroll:true});
      if (link) menu.scrollTop = link.offsetTop - (menu.clientHeight - link.offsetHeight) / 2;
    }
  };
  document.addEventListener('click', event => {
    if (!menu.contains(event.target) && !tocButton.contains(event.target)) showMenu(false);
    const link = event.target.closest('a[href^="#"]');
    if (link && link.hash === location.hash && link.hash !== '#main' && !event.ctrlKey && !event.metaKey) {
      event.preventDefault();
      route();
    }
  });
  window.addEventListener('hashchange', () => route());
  const goal=byId('tripTarget');
  const options=['ownBrush','ownBench','makeCompasses'].map(byId);
  function stock() {
    const end=Number(goal.value);
    const flags=options.reduce((value,b,i)=>value+(b.checked?1<<i:0),0);
    const plan=data.packing[8*end+flags];
    function line([name,n,zone]) {
      const li=make('li');
      if(zone) li.append(make('small',data.roman[zone-1]));
      li.append(make('span',name),make('b','× '+n));
      return li;
    }
    byId('rawPack').replaceChildren(...plan.home.map(line));
    const local=plan.finds.map(line);
    if(end===0) local.push(line(['月纹出土物',1,1]));
    if(end===2) local.push(line(['月纹出土物',1,5]));
    byId('localPack').replaceChildren(...local);
    byId('tableBill').textContent=options[1].checked ?
      '已扣除制作遗物鉴定台的材料。' : '6块木板中，4块用于合成配方中央的工作台，另外2块放在它的左右两侧。';
    byId('whyPack').textContent=[
      '在第一层对同一块月纹遗物土使用刷子3次。主手持出土物，副手留空，右键鉴定台可取得太阳玉。',
      '每块第一层遗物土出产2片祈祷陶片。用铁镐开采鸣纹矿取得鸣纹碎片。两种材料与纸、指南针可合成测线盘。',
      '升级顺序为赤笛、苍笛、月笛、黑笛。第五层月纹遗物土可同时产出骸海盐和月纹出土物。用自己鉴定的命响之石和黑笛在鉴定台上刻制白笛。返程遗物另计。'
    ][end];
  }
  for(const field of [goal,...options])field.addEventListener('change',stock);
  stock();

  // Progress stays on this device. File URLs or private browsing can disable storage.
  const checks = all('[data-check]');
  let stored = true;
  function progress() {
    const marks = checks.filter(n => n.closest('[data-page]').id === current);
    const count = marks.filter(n => n.checked).length;
    byId('saveNote').textContent = !marks.length ? '' :
      (current === 'life' ? '已观察 ' : current === 'finds' ? '已鉴定 ' : '行前清单 ') + count + ' / ' + marks.length + (stored ? '　保存在本机' : '　仅本次打开有效');
    for (const mark of all('[data-done]')) {
      const section = byId(mark.dataset.done);
      const complete = section.querySelector('[data-check]') && !section.querySelector('[data-check]:not(:checked)');
      mark.textContent = complete ? '✓' : '';
      mark.title = complete ? '清单已完成' : '';
    }
  }
  for (const box of checks) {
    const key = storageKey + '/' + box.dataset.check;
    try {
      let saved = localStorage.getItem(key);
      // Only species and relics have stable, named IDs. Numbered trip
      // checklists may change from one guide edition to the next.
      if (saved === null && /^(life|finds)-/.test(box.dataset.check)) {
        saved = localStorage.getItem('abyss-book/2.2.0-beta.5/' + box.dataset.check);
      }
      box.checked = saved === '1';
    } catch { stored = false; }
    box.addEventListener('change', () => {
      try { localStorage.setItem(key, box.checked ? '1' : '0'); } catch { stored = false; }
      progress();
    });
  }
  // Integer Y coordinates are compared with the player's feet, including negative boundaries.
  const whole = el => el.value !== '' && el.validity.valid && Number.isSafeInteger(el.valueAsNumber)
                      ? el.valueAsNumber : null;
  if (byId('height')) {
    const height = byId('height'), go = byId('where');
    const update = () => {
      const y = whole(height);
      const i = y === null ? -1 : Math.floor((287 - y) / 96);
      all('.depth').forEach((el,index) => el.classList.toggle('on', i === index));
      if (i >= 0 && i < data.ids.length) {
        go.href = '#' + data.ids[i];
        go.textContent = data.roman[i] + ' ' + data.names[i] + ' →';
      } else {
        go.removeAttribute('href');
        go.textContent = height.value === '' && !height.validity.badInput ? '按高度查层数' : '有效范围为−384至287';
      }
    };
    height.oninput = update;
    height.onkeydown = e => { if (e.key === 'Enter' && go.hasAttribute('href')) go.click(); };
    update();
  }
  if (byId('people')) {
    const output = byId('need');
    const update = () => {
      const per = {7:2,6:1,5:1,0:0}[byId('from').value];
      byId('paid').disabled = per === 0;
      const total = whole(byId('people')), paid = per === 0 ? 0 : whole(byId('paid')), supply = whole(byId('supply'));
      output.classList.add('shortage');
      if (total === null || paid === null || supply === null || !Number.isSafeInteger(total * per)) {
        output.textContent = '请填写整数。至少一人同行，遗物和已保护的人数不能少于零。'; return;
      }
      if (paid > total) { output.textContent = '已有保护的人数不能超过同行人数。'; return; }
      const need = per * total - paid;
      output.classList.toggle('shortage', need > supply);
      output.textContent = per === 0 ? '本段无需消耗返程遗物，仍会积累上升负荷。' :
        '全队还需 ' + need + ' 件。' + (need > supply ? '缺少 ' + (need - supply) + ' 件。'
          : (supply === need ? '现有数量正好满足需求。' : '另余 ' + (supply - need) + ' 件备用。')) +
          (per === 2 ? '进入第六层后，每人须再使用1件，已计入总数。' : '每人须在上升前自行使用遗物。');
    };
    for (const n of all('.estimate input,.estimate select')) {
      n.addEventListener('input', update);
      n.addEventListener('change', update);
    }
    update();
  }
  // A reader may follow any subject link, even after hiding completed pages.
  // These notes live only in this browser, never in the Minecraft save.
  const ledgers = all('[data-ledger]').map(bar => {
    const chapter = bar.dataset.ledger;
    const page = byId(chapter);
    const cards = all('.animal,.find', page);
    const pending = bar.querySelector('[data-pending]');
    const count = bar.querySelector('[role="status"]');
    const empty = byId(chapter + '-complete');
    const records = cards.map(card => ({card, box:card.querySelector('[data-check]')}));
    const pairs = all('[data-relic-pair]',page);
    const buttons = all('[data-zone]',page);
    let zone = '';
    // Build the visual index only when the reader visits the life chapter.
    // Keep a single set of checkboxes, shared by the index and detail cards.
    const grid = page.querySelector('[data-portraits]');
    function showPlates() {
      if (!grid || grid.childElementCount) return;
      for (const row of records) {
        const {card,box}=row;
        const image=card.querySelector('.specimen img');
        const tile=make('a',null,'plateTile');
        tile.href = '#life/'+card.id.slice(6);
        const frame=make('span',null,'sampleWindow');
        const duplicate=image.cloneNode(false);
        duplicate.alt='';
        frame.append(duplicate);
        tile.append(frame,make('b',image.alt));
        tile.hidden=card.hidden;
        tile.classList.toggle('noted',box.checked);
        grid.append(tile);
        row.tile=tile;
      }
    }
    function filter() {
      let n = 0, done = 0;
      for (const {card,box,tile} of records) {
        const within = !zone || card.dataset.layers.includes(zone);
        card.hidden = !within || (pending.checked && box.checked);
        if (tile) { tile.hidden=card.hidden; tile.classList.toggle('noted',box.checked); }
        if (within) { n++; if (box.checked) done++; }
      }
      for (const heading of pairs) {
        const first = heading.nextElementSibling;
        heading.hidden = first.hidden && first.nextElementSibling.hidden;
      }
      const label = (zone ? data.names[Number(zone)-1] + '　' : '') + (chapter==='life'?'已观察 ':'已鉴定 ');
      count.textContent = label + done + ' / ' + n;
      empty.hidden = !pending.checked || n!==done;
    }
    function select(value) {
      zone = value;
      for (const b of buttons) b.setAttribute('aria-pressed',String(b.dataset.zone === zone));
      filter();
    }
    pending.addEventListener('change',filter);
    for (const button of buttons) button.onclick = () => select(button.dataset.zone);
    for (const [i,{box}] of records.entries()) box.addEventListener('change',() => {
      const hidden = pending.checked && box.checked;
      const focused = document.activeElement===box;
      filter();
      if (hidden && focused) {
        const rest = records.slice(i+1).concat(records.slice(0,i));
        const next = rest.find(({card}) => !card.hidden);
        (next ? next.box : pending).focus();
      }
    });
    filter();
    return {chapter, showPlates, reveal(card) {
      if (!card.hidden) return;
      pending.checked = false;
      select('');
    }};
  });
  function normalize(text) {
    return text.normalize('NFKC').trim().replace(/\s+/g, '').toLowerCase().replace(/^deepwell:/, '');
  }
  const recipeIndex = Object.entries(data.recipes).map(([key,[label, method, count, cells, code]]) => ({
    key, label, method, count, cells, code,
    corpus:normalize([label,method,code,key,...cells].join('|'))
  }));
  function formulaNode(rec) {
    const row = make('div', null, 'recipe');
    row.dataset.recipe = rec.key;
    const heading = make('h4');
    if (byKey.has(rec.code)) heading.append(anchor(byKey.get(rec.code).path,rec.label),' ');
    else heading.append(rec.label+' ');
    heading.append(make('small','× ' + rec.count));
    row.append(heading,make('span',rec.method));
    const grid = make('div',null,rec.method === '工作台' ? 'squares' : 'ingredients');
    if (rec.method === '工作台') {
      grid.setAttribute('role','group');
      grid.setAttribute('aria-label','工作台摆法');
    }
    for (const cell of rec.cells) {
      const part=make('span');
      if (cell) appendName(part,cell);
      grid.append(part);
    }
    row.append(grid);
    return row;
  }
  const formula = byId('formula'), formulae = byId('formulae');
  let matches = [], shown = 0;
  function formulas(more = false) {
    const query = normalize(formula.value);
    if (!more) {
      shown = 0;
      matches = recipeIndex.filter(r => r.corpus.includes(query));
      if (query) {
        const rank = r => [r.code, r.key, normalize(r.label)].includes(query) ? 0 :
                          (normalize(r.label).includes(query) ? 1 : 2);
        matches.sort((a,b) => rank(a) - rank(b));
      }
      formulae.replaceChildren();
    }
    for (const rec of matches.slice(shown,shown+12)) formulae.append(formulaNode(rec));
    shown = Math.min(shown + 12,matches.length);
    byId('more').hidden = shown >= matches.length;
    byId('recipeCount').textContent = matches.length ?
      '共 ' + matches.length + ' 条，已显示 ' + shown + ' 条。' :
      '没有匹配的配方。发掘、交易和鉴定所得物品可用页顶的搜索查询。';
    for (const el of all('[data-q]')) el.setAttribute('aria-pressed',String(normalize(el.dataset.q) === query));
  }
  if (formula) {
    formula.addEventListener('input', () => formulas());
    byId('more').onclick = () => formulas(true);
    for (const el of all('[data-q]')) el.onclick = () => {
      formula.value = el.dataset.q;
      formulas();
    };
  }
  // A block and its inventory form share an article and a single search result.
  const records = Object.entries(data.register || {}).map(([key,[chapter,label,en,area,layers,limit,links,note,icon]]) => ({
    key,chapter,label,en,area,layers,limit,links,note,icon,
    terms:normalize([label,en,key].join('|')),
    path:chapter+'/'+key
  }));
  const byKey = new Map(records.map(row => [row.key, row]));
  const byName = new Map();
  for (const row of records) byName.set(row.label,byName.has(row.label) ? null : row.path);
  function anchor(path, label) {
    const a=make('a',label);
    a.href='#'+path;
    return a;
  }
  function appendName(container, text) {
    if (byName.get(text)) container.append(anchor(byName.get(text),text));
    else container.append(text);
  }
  function stamp(row) {
    const img=make('img',null,'pixel');
    if (row.icon) {
      img.src=row.icon;
      img.alt='';
      return img;
    }
    return make('span','');
  }
  function ref(path) {
    const [group,key]=path.split('/');
    if (!key) return anchor(group,byId(group).querySelector('h2').textContent);
    if (['items','blocks'].includes(group)) return anchor(path,byKey.get(key).label);
    const h=byId(path)?.querySelector('a') || byId('entry-'+key)?.querySelector('h3 a,h4 a');
    const page=byId(group).querySelector('h2').textContent;
    return anchor(path,group==='life'||group==='finds' ? page+' · '+h.textContent : h.textContent);
  }
  function listLinks(card,title,paths) {
    if (!paths.length) return;
    const ul=make('div',null,'uses');
    ul.append(...paths.map(ref));
    card.append(make('h4',title),ul);
  }
  function referenceCard(card,row) {
    card.replaceChildren();
    const head=make('h3');
    head.append(stamp(row),row.label,anchor(row.chapter,'返回列表'));
    const meta=make('div',null,'itemMeta');
    meta.append(make('code','deepwell:'+row.key),make('span',row.en),make('span',row.area));
    if (row.limit) meta.append(make('b',row.limit));
    const comparison=make('a','设定对照');
    comparison.href=document.body.dataset.canon+'#'+row.path;
    meta.append(comparison);
    card.append(head,meta);
    if (row.note) card.append(make('p',row.note));
    const paths=row.links.slice();
    if (!paths.length && row.layers.length===1 && Number(row.layers)>0) paths.push(data.ids[Number(row.layers)-1]);
    listLinks(card,'相关条目',paths);
    const drops=data.loot[row.key] || [];
    listLinks(card,'可能的掉落来源',drops);
    if (drops.length) card.append(make('p','据战利品表列出。结果受工具、方块状态或随机掉落影响。','muted'));
    const inputs=recipeIndex.filter(recipe=>recipe.code===row.key);
    const outputs=recipeIndex.filter(recipe=>recipe.cells.includes(row.label));
    for (const [heading,recipes] of [['获取配方',inputs],['用作原料',outputs]]) {
      if (!recipes.length) continue;
      const grids=make('div',null,'formulae');
      grids.append(...recipes.map(formulaNode));
      card.append(make('h4',heading+'（'+recipes.length+'）'),grids);
    }
    if (!inputs.length && !outputs.length)
      card.append(make('p','暂无合成、切石或烧炼配方。可在设定对照中查阅用途和获取条件。','muted'));
  }
  const registers={};
  for (const panel of all('[data-register]')) {
    const chapter=panel.dataset.register;
    const term=panel.querySelector('[data-term]'),layer=panel.querySelector('[data-inlayer]');
    const more=panel.querySelector('[data-nextset]'),list=panel.querySelector('.registerList');
    const card=panel.querySelector('.focusItem'),count=panel.querySelector('.tally');
    const entries=records.filter(row=>row.chapter===chapter);
    const collate=new Intl.Collator('zh-CN',{numeric:true});
    entries.sort((a,b)=>collate.compare(a.label,b.label));
    let found=[],size=0;
    function render(append=false) {
      if (!append) {
        const query=normalize(term.value);
        found=entries.filter(row=>(!layer.value || row.layers.includes('*') || row.layers.includes(layer.value)) &&
                                      row.terms.includes(query));
        size=0;
        list.replaceChildren();
      }
      for (const row of found.slice(size,size+48)) {
        const a=anchor(row.path);
        const name=make('span',row.label);
        name.append(make('small',row.limit || row.area));
        a.append(stamp(row),name);
        list.append(a);
      }
      size=Math.min(size+48,found.length);
      count.textContent=found.length ? '共 '+found.length+' 项，已显示 '+size+' 项。' : '没有符合条件的条目。';
      more.hidden=size>=found.length;
    }
    function filter() {
      if (!card.hidden) {
        card.hidden=true;
        history.replaceState(null,'','#'+chapter);
        document.title=byId(chapter).querySelector('h2').textContent+' · '+title;
      }
      render();
    }
    panel.querySelector('[data-reset]').onclick=()=>{
      term.value=''; layer.value=''; filter(); term.focus();
    };
    term.oninput=filter;
    term.onkeydown=event=>{
      if(event.key==='Enter' && !event.isComposing) list.querySelector('a')?.click();
    };
    layer.onchange=filter;
    more.onclick=()=>render(true);
    registers[chapter]={display(key) {
      if (!size) render();
      card.hidden=!key;
      if (!key) return;
      referenceCard(card,byKey.get(key));
      return card;
    }};
  }
  // Link the names printed on static 3x3 grids to articles as well.
  for (const el of all('[data-recipe] .squares span,[data-recipe] .ingredients span')) {
    const name=el.textContent;
    if (byName.get(name)) el.replaceChildren(anchor(byName.get(name),name));
  }
  for (const h of all('[data-recipe] h4')) {
    const node=h.firstChild;
    const name=node.textContent.trim();
    if (byName.get(name)) node.replaceWith(anchor(byName.get(name),name),' ');
  }
  // The list contains only inspected files for this release, never a guessed URL.
  const game = byId('game'), loader = byId('loader');
  if (game) {
    const artifact = byId('artifact');
    function pick() {
      const value = data.catalog[game.value]?.[loader.value];
      artifact.hidden = !value;
      byId('copied').textContent = '';
      byId('jar').removeAttribute('href');
      if (!value) return;
      byId('selection').textContent = 'Minecraft ' + game.value + ' · ' + loader.value;
      byId('depends').textContent = 'Java ' + value.java + '　/　' + loader.value + ' ' + value.loader
        + (value.api ? '　/　Fabric API ' + value.api : '　/　无需 Fabric API');
      byId('jar').href = data.url + value.file;
      byId('jar').download = value.file;
      byId('filename').textContent = value.file + '　' + (value.bytes / 1048576).toFixed(2) + ' MiB';
      byId('digest').value = value.sha;
    }
    function offer() {
      const previous = loader.value;
      const available = Object.keys(data.catalog[game.value] || {});
      loader.disabled = !available.length;
      loader.replaceChildren(new Option(available.length ? '请选择加载器' : '请选择游戏版本',''));
      for (const k of available) loader.add(new Option(k,k));
      if (available.includes(previous)) loader.value = previous;
      if (available.length === 1) loader.value = available[0];
      pick();
    }
    for (const gameId of Object.keys(data.catalog)) game.add(new Option(gameId,gameId));
    game.onchange = offer;
    loader.onchange = pick;
    offer();
    byId('copy').onclick = async () => {
      const value = byId('digest');
      try {
        await navigator.clipboard.writeText(value.value);
        byId('copied').textContent = '已复制';
      } catch {
        value.focus();
        value.select();
        byId('copied').textContent = '已选中，请用系统复制命令。';
      }
    };
  }
  // Search the article text and aliases together with ID and recipe indexes.
  // All links carry the actual fragment so opening in a new tab also works.
  const searchBox=byId('query'), results=byId('results');
  const index=[];
  for (const chapter of data.chapters) {
    const page=byId(chapter);
    const label=page.querySelector('h2').textContent;
    let section;
    for (const child of page.children) {
      if (child.matches('h2,h3[data-stop],h3[data-release],.animal,.find')) {
        const entry=child.matches('.animal,.find');
        const heading=entry ? child.querySelector('h3 a,h4 a') : child.querySelector('a') || child;
        const path=entry ? chapter+'/'+child.id.slice(6) : child.id || chapter;
        const terms=(child.dataset.terms||'').split(' ').map(normalize);
        if (chapter==='changelog') terms.push('更新日志','版本记录');
        section={chapter,label,path,heading:heading.textContent.trim(),terms,content:''};
        index.push(section);
      }
      if (section && !child.matches('h2,h3,.pager,.tools,.recordBar,.allMarked,.filter,.formulae,.photos,.detours,.revisionMap,.infobox,.register')) {
        section.content+=child.textContent.trim().replace(/\s+/g,' ')+' ';
      }
    }
  }
  for (const it of index) {
    it.body=normalize(it.content);
    it.name=normalize(it.heading);
    it.alias=it.terms.join('|');
    it.category=normalize(it.label);
  }
  const score=(it,q)=>it.name===q ? 0 : it.terms.includes(q) ? 1 :
    it.name.includes(q) || it.alias.includes(q) ? 2 : it.body.includes(q) ? 4 : it.category.includes(q) ? 5 : 6;
  const itemScore=(row,q)=>[row.key,normalize(row.label),normalize(row.en)].includes(q) ? 1 : 3;
  let matchesIndex=[],cursor=0;
  function appendResults() {
    const batch=document.createDocumentFragment();
    for (const it of matchesIndex.slice(cursor,cursor+60)) {
      const a=anchor(it.path);
      a.append(make('b',it.name),make('span',it.text));
      a.addEventListener('click',event=>{
        if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        event.stopPropagation();
        if (it.recipe) formula.value=it.recipe;
        if (location.hash !== a.hash) history.pushState(null,'',a.hash);
        route();
      });
      batch.append(a);
    }
    cursor+=60;
    results.append(batch);
    byId('moreHits').hidden=cursor>=matchesIndex.length;
  }
  byId('moreHits').onclick=()=>{
    const next=results.childElementCount;
    appendResults();
    results.children[next]?.focus();
  };
  results.addEventListener('keydown',e=>{
    if (e.key==='ArrowDown' || e.key==='ArrowUp') {
      e.preventDefault();
      if(e.key==='ArrowUp') (e.target.previousElementSibling || searchBox).focus();
      else (e.target.nextElementSibling || byId('moreHits')).focus();
    }
  });
  function lookup() {
    const raw=searchBox.value.trim();
    const query=normalize(raw);
    results.replaceChildren();
    results.scrollTop=0;
    matchesIndex=[];
    cursor=0;
    if (!query) {
      byId('hits').textContent=data.short ? '入门手册目录' : '常用条目';
      for (const id of (data.short ? data.chapters : ['kit','progress','climb','whistles','recipes','changelog'])) {
        const it=index.find(it => it.chapter===id);
        matchesIndex.push({path:id,name:it.heading,text:it.content.slice(0,57)});
      }
    } else {
      for (const it of index) {
        const rank=score(it,query);
        if (rank>=6) continue;
        const pos=Math.max(0,it.content.toLowerCase().indexOf(raw.toLowerCase())-21);
        const excerpt=it.content.slice(pos,pos+76).trim();
        const text=(pos ? '…' : '') + excerpt + (it.content.length > pos+76 ? '…' : '');
        const name=it.path===it.chapter ? it.heading : it.label+' › '+it.heading;
        matchesIndex.push({rank,path:it.path,name,text});
      }
      for (const row of records) if (row.terms.includes(query)) {
        matchesIndex.push({rank:itemScore(row,query),path:row.path,
          name:(row.chapter==='items'?'物品':'方块')+' › '+row.label,
          text:row.en+' · deepwell:'+row.key+(row.limit ? ' · '+row.limit : '')});
      }
      const n=recipeIndex.filter(rec=>rec.corpus.includes(query)).length;
      const count=matchesIndex.length;
      if (n) matchesIndex.push({rank:2,path:'recipes',name:'配方查询 › '+raw,text:'以此为成品或原料的配方有'+n+'条。',recipe:raw});
      matchesIndex.sort((a,b)=>a.rank-b.rank);
      byId('hits').textContent=matchesIndex.length ? '相关条目 '+count+' 项'+(n?'，配方 '+n+' 条':'') :
        (data.short ? '入门手册中没有匹配结果。可打开完整 Wiki 搜索。' : '未找到匹配的名称、关键词或配方。');
    }
    appendResults();
  }
  function openSearch() {
    searchBox.value = '';
    lookup();
    search.showModal();
    searchBox.focus();
  }
  document.querySelector('.searchBtn').onclick = openSearch;
  searchBox.oninput = lookup;
  searchBox.onkeydown = e => {
    if (e.key === 'Enter' && !e.isComposing) { e.preventDefault(); results.querySelector('a')?.click(); }
    if (e.key === 'ArrowDown') results.querySelector('a')?.focus();
  };
  let series = [], picture = 0;
  const stage = byId('stage'), large = byId('large');
  function view(step) {
    picture = (picture + step + series.length) % series.length;
    const small = series[picture];
    large.src = small.src;
    large.alt = small.alt;
    stage.classList.remove('magnify');
    stage.scrollTo(0,0);
    byId('caption').textContent = small.alt + '　·　' + small.parentNode.dataset.credit;
    byId('number').textContent = (picture + 1) + ' / ' + series.length;
    byId('last').disabled = byId('next').disabled = series.length === 1;
  }
  for (const button of all('.zoom')) button.onclick = () => {
    series = all('.zoom img',button.closest('.leaf')).filter(im => !im.closest('[hidden]'));
    picture = series.indexOf(button.querySelector('img'));
    view(0);
    viewer.showModal();
  };
  byId('last').onclick = () => view(-1);
  byId('next').onclick = () => view(1);
  large.onclick = () => {
    if (stage.classList.toggle('magnify')) {
      stage.scrollTo((stage.scrollWidth - stage.clientWidth)/2,(stage.scrollHeight - stage.clientHeight)/2);
    }
  };
  for (const d of [search,viewer]) {
    d.querySelector('.close').onclick = () => d.close();
    d.addEventListener('click', e => {
      if (e.target !== d) return;
      const box = d.getBoundingClientRect();
      if (e.clientX < box.left || e.clientX > box.right || e.clientY < box.top || e.clientY > box.bottom) d.close();
    });
  }
  document.addEventListener('keydown', e => {
    if (e.altKey || e.ctrlKey || e.metaKey || e.isComposing) return;
    if (viewer.open) {
      if (['ArrowLeft','ArrowRight'].includes(e.key)) {
        e.preventDefault();
        view(e.key === 'ArrowLeft' ? -1 : 1);
      }
    } else if (!search.open) {
      if (e.key === '/' && !e.target.closest?.('input,select,textarea')) { e.preventDefault(); openSearch(); }
      if (e.key === 'Escape' && menu.classList.contains('open')) { showMenu(false); tocButton.focus({preventScroll:true}); }
    }
  });
  route(true);
})();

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
    const path = /^#(life|finds)\/([a-z0-9_]+)$/.exec(location.hash);
    const fragment = location.hash.slice(1);
    const step = byId(fragment)?.matches('h3[data-stop],h3[data-release]') ? byId(fragment) : null;
    const target = step ? step.closest('[data-page]').id : path ? path[1] : fragment;
    if (!first && target === 'main') return;
    current = pages.includes(target) ? target : 'home';
    closeDialogs();
    showMenu(false);
    reader.hidden = current === 'home';
    tocButton.hidden = reader.hidden;
    for (const id of pages) byId(id).hidden = id !== current;
    for (const a of nav.concat(all('.tabs a'))) {
      const part = a.getAttribute('href').slice(1);
      if (part === current || (a.closest('.tabs') && part === 'rim' && data.ids.includes(current))) {
        a.setAttribute('aria-current', 'page');
      } else a.removeAttribute('aria-current');
    }
    const here = nav.find(a => a.dataset.nav === current);
    const caption = data.names[data.ids.indexOf(current)] || here.textContent;
    byId('here').textContent = caption;
    const prefix = step ? step.querySelector('a').textContent.trim() + ' · ' : '';
    document.title = current === 'home' ? title : prefix + caption + ' · ' + title;
    if (current === 'recipes') formulas();
    if (current === 'life') ledgers.find(item => item.chapter === 'life')?.showPlates();
    if (current === 'cutaway') document.dispatchEvent(new Event('showCutaway'));
    progress();
    if (!first && current !== 'home') byId(current).focus({preventScroll:true});
    const entry = path && byId('entry-' + path[2]);
    if (step) {
      step.focus({preventScroll:true});
      step.scrollIntoView({block:'start'});
    } else if (entry && entry.parentElement === byId(current)) {
      ledgers.find(item => item.chapter === current)?.reveal(entry);
      const name = entry.querySelector('h3,h4');
      name.tabIndex = -1;
      name.focus({preventScroll:true});
      entry.scrollIntoView({block:'start'});
    } else window.scrollTo(0,0);
  }
  tocButton.onclick = () => {
    const on = !menu.classList.contains('open');
    showMenu(on);
    if (on) {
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
      '家里的鉴定台可以接着用。' : '六块木板里，四块另做一张工作台，剩下两块放它左右。家里原来的那张照常用。';
    byId('whyPack').textContent=[
      '只拿太阳玉，找月纹，刷同一块土三次。回家拿出土物点鉴定台，副手别放东西。',
      '刷一块月纹土，拿到出土物和两片陶片。再用铁镐开一块鸣纹矿。陶片、碎片、纸和第三只指南针拿来做测线盘。',
      '一路把赤笛升到黑笛。五层先刷月纹土，盐和出土物一次就能拿齐。亲手鉴定出命响之石，主手拿石头，副手拿黑笛，再点一次鉴定台。要去七层，另从四层带两件一级遗物。'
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
        go.textContent = height.value === '' && !height.validity.badInput ? '输入高度找路线' : '请填 −384 到 287 的整数';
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
      output.textContent = per === 0 ? '这段回程不用献遗物，继续留意上升负荷。' :
        '还要用 ' + need + ' 件。' + (need > supply ? '还差 ' + (need - supply) + ' 件，先别往上走。'
          : (supply === need ? '刚好够。' : '够用，另有 ' + (supply - need) + ' 件备用。')) +
          (per === 2 ? '到六层记得停下，每人再用一件。' : '动身前确认每个人都已得到保护。');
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
    const heading = make('h4', rec.label + ' ');
    heading.append(make('small','× ' + rec.count));
    row.append(heading,make('span',rec.method));
    const grid = make('div',null,rec.method === '工作台' ? 'squares' : 'ingredients');
    if (rec.method === '工作台') {
      grid.setAttribute('role','group');
      grid.setAttribute('aria-label','工作台摆法');
    }
    for (const cell of rec.cells) grid.append(make('span',cell));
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
      '找不到这条配方。试着换个材料名，或者用页顶的搜索查刷土、鉴定和交互方法。';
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
      loader.replaceChildren(new Option(available.length ? '请选择加载器' : '先选游戏版本',''));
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
  // Build an index of chapter sections. Results land on the paragraph, including from another chapter.
  const searchBox = byId('query'), results = byId('results');
  const index = [];
  for (const chapter of data.chapters) {
    const page = byId(chapter);
    const label = data.names[data.ids.indexOf(chapter)] || nav.find(a => a.dataset.nav === chapter).textContent;
    let section;
    for (const child of page.children) {
      if (child.matches('h2,h3,.animal,.find')) {
        const heading = child.matches('.animal,.find') ? child.querySelector('h3,h4') :
                        child.hasAttribute('data-release') ? child.querySelector('a') : child;
        section = {chapter, label, heading:heading.textContent, terms:(child.dataset.terms || '').split(' ').map(normalize).join('|'), content:'', node:child};
        index.push(section);
      }
      if (section && !child.matches('h2,h3,.pager,.tools,.recordBar,.allMarked,.filter,.formulae,.eyebrow,.detours,.revisionMap,.dateNote')) {
        section.content += child.textContent.trim().replace(/\s+/g,' ') + ' ';
      }
    }
  }
  function lookup() {
    const raw = searchBox.value.trim();
    const query = normalize(raw);
    results.replaceChildren();
    results.scrollTop = 0;
    function hit(id,name,context,target,recipe = false) {
      const link = make('a');
      const part = (target?.dataset.stop || target?.dataset.release) ? target.id : target?.id.startsWith('entry-') ? id + '/' + target.id.slice(6) : id;
      link.setAttribute('href','#' + part);
      link.append(make('b', name),make('span',context));
      link.addEventListener('click', e => {
        if (e.ctrlKey || e.metaKey || e.shiftKey) return;
        e.preventDefault();
        e.stopPropagation();
        if (recipe) formula.value = raw;
        if (id === 'life') document.querySelector('[data-zone=""]')?.click();
        closeDialogs();
        if (location.hash !== '#' + part) history.pushState(null,'','#' + part);
        route();
        if (target) {
          const box = target.matches('.animal,.find') ? target.querySelector('h3,h4') : target;
          if (!box.hasAttribute('tabindex')) box.setAttribute('tabindex','-1');
          box.focus({preventScroll:true});
          target.scrollIntoView({block:'start'});
        }
      });
      results.append(link);
    }
    if (!query) {
      byId('hits').textContent = data.short ? '这本手册收录了第一次往返。' : '常用条目';
      for (const id of (data.short ? data.chapters : ['rim','climb','sea','city','post','recipes'])) {
        const item = index.find(it => it.chapter === id);
        hit(id,item.label,item.heading,item.node);
      }
      return;
    }
    const score = it => {
      if (normalize(it.heading).includes(query) || it.terms.includes(query)) return 0;
      if (normalize(it.content).includes(query)) return 1;
      if (normalize(it.label).includes(query)) return 2;
      return 3;
    };
    const found = index.filter(it => score(it)<3).sort((a,b) => score(a)-score(b));
    const n = recipeIndex.filter(rec => rec.corpus.includes(query)).length;
    byId('hits').textContent = found.length || n ? '找到 ' + found.length + ' 段文字与 ' + n + ' 条配方。'
      : (data.short ? '这里没找到。试试目录里的七层完整 Wiki。' : '这里没找到。试试换成游戏里显示的名字。');
    if (n) hit('recipes', '配方查询 · ' + raw, n + ' 条，以成品或材料名查找。', formula, true);
    for (const it of found) {
      const pos = Math.max(0, it.content.toLowerCase().indexOf(raw.toLowerCase()) - 21);
      const body = it.content.slice(pos,pos+74).trim();
      const text = (pos > 0 ? '…' : '') + body + (it.content.length > pos+74 ? '…' : '');
      hit(it.chapter, it.label + '　/　' + it.heading, text, it.node);
    }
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
    if (e.key === 'Enter' && !e.isComposing) results.querySelector('a')?.click();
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

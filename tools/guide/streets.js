/* The saved profiles and the sketch share (u,h,v). Look into the village
   from its door, with the hostel on your right, regardless of world axes. */
(() => {
  'use strict';
  const el = id => document.getElementById(id);
  if(!el('streets')) return;
  const {stops,floors} = JSON.parse(el('directory').textContent).streets;
  const select=el('streetStop');
  const tabs=[...document.querySelectorAll('.streetTop button')];
  const pages=['上街','下街'];
  const index=[8,12];
  const svg=(root,name,attr,content) => {
    const e=document.createElementNS('http://www.w3.org/2000/svg',name);
    for(const [k,v] of Object.entries(attr)) e.setAttribute(k,v);
    if(content!=null) e.textContent=content;
    root.append(e);
    return e;
  };
  const coord=([u,h,v])=>[224-u*7,221-v*7];
  const shade=['#a0c1ca','#a8c0c9','#e1b798'];
  const directions={
    gate:'进门后看右侧。号角靠近门槛，别一路走到市集。',
    inn:'越过两侧下街的楼梯口。到第一条横街，往右走到卧茧旁。',
    kitchen:'到第一条横街往左走。旅舍在对面，食堂这一侧能看到锅和炉石。',
    cook:'沿中路走到市场，找左手边有天平的摊位。',
    stall:'沿中路走到市场，右手边的木摊就在天平对面。',
    square:'穿过两排摊位，从右侧绕过街心的柱子。第一段台阶前就是工房。',
    lap:'还没走到两排摊位时，往左拐。沿摊位外侧一路上台阶，到第一条横街往左。',
    loom:'在市场前往右拐，沿右侧上第一段台阶，再往右进织坊。',
    eye:'绕过街心工房，直走到最后一对屋子后面。沿窄梯向下，左转，再往村门方向折回。',
    stepsNear:'进门走约十格，看右手。沿地灯下去能先到窗砂的展台。',
    stepsFar:'进门走约十格，看左手。下到街底能先到空管的展台。',
    windows:'走右阶到底，进第一条横廊。右边靠近楼梯的展台能看回想器。',
    pages:'沿右阶下楼，在靠近楼梯口的那排展台之间找书架，就在正中间。',
    pipes:'走左阶到底。进第一条横廊，找左端靠楼梯的笛架。',
    bowls:'从右阶下楼，走过窗砂的灯，再去同一侧的第二排展台。',
    seeds:'从右阶下楼。过第一排灯，再往街心走到第二排中间。',
    balance:'从左阶下楼，经过笛架，去同一侧的第二排展台。',
    yard:'从右阶走到底，沿着街的右侧穿过两排展台。拐进尽头的小院。'
  };
  for(const [page,name] of pages.entries()){
    const group=document.createElement('optgroup');
    group.label=name;
    for(let j=0;j<9;j++){
      const n=page*9+j, stop=stops[n];
      group.append(new Option(name+' '+(j+1)+'　'+stop.name, String(n)));
    }
    select.append(group);
    tabs[page].onclick=()=>paint(index[page]);
  }
  const lanes=floors.map((runs,i)=>{
    const d=runs.map(([a,b,w])=>'M'+(24.5+7*a)+' '+(21.5+7*b)+'h'+7*w+'v7h-'+7*w+'z').join('');
    return svg(el('lanes'),'path',{d,fill:shade[i]});
  });
  function paint(n){
    const page=Math.floor(n/9), spot=stops[n], {key,path}=spot;
    index[page]=n;
    select.value=String(n);
    tabs.forEach((btn,p)=>btn.setAttribute('aria-pressed',String(p===page)));
    const layer=key==='eye'?2:page;
    const display=pages[page]+' · '+(1+n%9)+' 号';
    el('streetPage').textContent=display;
    el('streetName').textContent=spot.name;
    el('streetMore').setAttribute('href','#'+spot.more[0]);
    el('streetMore').textContent=spot.more[1];
    el('streetTip').textContent=spot.tip;
    el('streetHow').textContent=directions[key];
    el('streetTitle').textContent=display+'　'+spot.name;
    el('streetDesc').textContent=directions[key];
    el('streetSteps').textContent=(path.length-1)+' 格';
    lanes.forEach((shape,i)=>shape.setAttribute('opacity',i===layer ? .95 : i===0 ? .22 : 0));
    const trail=el('turns');
    trail.replaceChildren();
    const turn=path.findIndex(([,h,v])=>page ? h<1 : key==='eye' && v>20);
    const trace=(points,ink)=>{
      if(points.length<2) return;
      for(const [color,width] of [['#fffdf8',8],[ink,4.5]]){
        svg(trail,'polyline',{points:points.map(coord).join(' '),stroke:color,'stroke-width':width});
      }
    };
    trace(turn>0 ? path.slice(0,turn) : path,'#1a5072');
    if(turn>0) trace(path.slice(turn-1),'#a9332d');
    const [sx,sy]=coord(path[0]);
    svg(trail,'circle',{cx:sx,cy:sy,r:6,fill:'#1a5072',stroke:'#fff','stroke-width':2});
    const pins=el('pins');
    pins.replaceChildren();
    for(let j=0;j<9;j++){
      const id=page*9+j, [x,y]=coord(stops[id].point), active=id===n;
      const pin=svg(pins,'g',{transform:'translate('+x+' '+y+')','data-pin':id});
      svg(pin,'title',{},stops[id].name);
      svg(pin,'circle',{r:active?17:14, fill:active?'#a9342e':'#fffdf7',
           stroke:active?'#fffdf7':'#2b5367','stroke-width':active?3:2});
      svg(pin,'text',{y:6,'text-anchor':'middle',fill:active?'white':'#203e51'},j+1);
      pin.onclick=()=>paint(id);
    }
    // Height is always measured at the player's feet, not the target block.
    const y=h=>28+(1-h)*2.65;
    let chart='M6 28';
    path.slice(1).forEach(([,h],i)=>{
      chart+='H'+(6+282*(i+1)/(path.length-1)).toFixed(1)+'V'+y(h).toFixed(1);
    });
    el('streetLine').setAttribute('d',chart);
    el('streetHill').setAttribute('d',chart+'V77H6Z');
    el('streetDot').setAttribute('cy',y(path.at(-1)[1]));
    let up=0,down=0;
    for(let i=1;i<path.length;i++){
      const delta=path[i][1]-path[i-1][1];
      if(delta>0) up+=delta; else down-=delta;
    }
    el('streetLevel').textContent=up || down ? '上行 '+up+' 格，下降 '+down+' 格。':'和村门一样高，一路平地。';
  }
  select.onchange=()=>paint(Number(select.value));
  paint(index[0]);
})();

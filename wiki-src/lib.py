from data import *
from html import escape,unescape

titles=names | dict(home='百科首页',start='第一次下潜',atlas='七层地图',field='上升负荷与诅咒',divert='导流锚布置',dig='发掘与鉴定',
    inventory='方块与物品',recipes='合成与加工',whistles='五阶探窟笛',relics='遗物图鉴',bestiary='生物图鉴',
    camp='扎营与料理',mail='传报船与寄货',exchange='价值交易',settings='安装与配置',faq='常见问题',saved='我的笔记',
    brush='刷子',spectral_arrow='光灵箭')
sections=[('探窟指南',[('home','home'),('start','compass'),('atlas','layers'),('field','wave'),('divert','route')]),
    ('图鉴与配方',[('dig','brush'),('relics','gem'),('whistles','whistle'),('bestiary','paw'),('inventory','box'),('recipes','grid')]),
    ('营地与补给',[('camp','fire'),('mail','mail'),('exchange','scale')]),
    ('实用资料',[('settings','settings'),('faq','help'),('saved','mark')])]
pages={}
def el(name,size=18):return f'<svg width="{size}" height="{size}" aria-hidden="true" class="si"><use href="#g-{name}"></use></svg>'
def img(k,size=32):return f'<img data-pix="{k}" class="pix" width="{size}" height="{size}" alt="">'
def link(key,label='',ic=False):
    return f'<a class="wiki" href="#{key}">'+(img(key,22) if ic else '')+(label or titles[key])+'</a>'
def rich(s):
    s=re.sub(r'\[\[([\w-]+)(?:\|([^\]]+))?\]\]',lambda m:link(m[1],m[2]),str(s))
    return re.sub(r'\*\*([^*]+)\*\*',r'<strong>\1</strong>',s)
def p(*lines):return ''.join('<p>'+rich(s)+'</p>' for s in lines)
def h(s,tag=''):return '<h2>'+escape(s)+(f'<small>{tag}</small>' if tag else '')+'</h2>'
def note(title,s,mode='tip'):return '<aside class="note '+mode+'">'+el('warn' if mode=='warn' else 'compass',21)+'<div><b>'+title+'</b>'+rich(s)+'</div></aside>'
def photo(id,caption,cls=''):
    assert id in shots,id
    return f'<figure class="shot {cls}"><button data-zoom="{id}" aria-label="放大图片，{escape(caption)}"><img data-shot="{id}" alt="{escape(caption)}" loading="lazy">'+el('expand')+'</button><figcaption>'+caption+'</figcaption></figure>'
def duo(l,r):return '<div class="duo">'+l+r+'</div>'
def steps(*rows):return '<ol class="steps">'+''.join('<li><div><strong>'+rich(title)+'</strong>'+p(detail)+'</div></li>' for title,detail in rows)+'</ol>'
def table(head,rows):
    return '<div class="scroll" tabindex="0"><table><thead><tr>'+''.join('<th scope="col">'+escape(k)+'</th>' for k in head.split('/'))+'</tr></thead><tbody>'+''.join('<tr>'+''.join('<td>'+rich(c)+'</td>' for c in row)+'</tr>' for row in rows)+'</tbody></table></div>'
def facts(*pairs):
    return '<dl class="facts">'+''.join('<div><dt>'+k+'</dt><dd>'+rich(v)+'</dd></div>' for k,v in pairs)+'</dl>'
def mini(k,label=None,small=''):
    return f'<a class="mini" href="#{k}">'+img(k,32)+f'<span>{label or titles[k]}'+(f'<small>{small}</small>' if small else '')+'</span>'+el('right',15)+'</a>'
def related(keys):
    return '<div class="mini-list">'+''.join(mini(k) for k in keys)+'</div>'
def cards(rows):
    return '<div class="cards">'+''.join(f'<a href="#{k}" class="card">'+img(ico,43)+'<div><h3>'+titles[k]+'</h3><span>'+s+'</span></div>'+el('right',19)+'</a>' for k,ico,s in rows)+'</div>'
def heading(n,txt):return f'<h3 class="minor"><span>{n}</span>{txt}</h3>'
def chapter(key,summary,body,icon='',related_ids='',keywords='',parent='',label='',title=''):
    assert key not in pages
    if title: titles[key]=title
    assert key in titles
    if related_ids:body+=h('接着查')+related(related_ids.split())
    summary=rich(summary)
    text=re.sub(r'\s+',' ',unescape(re.sub(r'<[^>]*>',' ',summary+' '+body))).strip()
    pages[key]=dict(key=key,title=titles[key],summary=summary,body=body,icon=icon,main=parent or key,label=label or ('探窟指南' if not parent else titles[parent]),tags=keywords+' '+english.get(key,''),text=text)
def entry(key,group,use,source,detail,links='',facts_list=(),words='',title=''):
    if title:titles[key]=title
    assert key in allids or key in special+['brush','spectral_arrow']
    reg=('deepwell:' if key not in vanilla else 'minecraft:')+key
    body=facts(*facts_list) if facts_list else ''
    body+=h('怎样获得')+p(source)
    own=[k for k,r in recipes.items() if r['out']==key]
    if key=='brush':
        body+='<div class="recipes">'+feather_brush()+''.join(cook(k) for k in own)+'</div>'
    elif own:body+=cookcards(own)
    if detail:body+=h('怎么用')+(detail if detail.startswith('<') else p(detail))
    used=[k for k,r in recipes.items() if key in r['cost']]
    if used:body+=h('用它可以合成')+'<div class="mini-list">'+''.join(mini(recipes[k]['out'],small='用量 × '+str(recipes[k]['cost'][key])) for k in used)+'</div>'
    if key=='brush':
        body+='<div class="reg">1.19 系列　<code>deepwell:brush</code><br>1.20 起　<code>minecraft:brush</code></div>'
    else:body+=f'<div class="reg">注册名 <code>{reg}</code></div>'
    chapter(key,use,body,key,links,reg+' '+words,parent='inventory',label=group)
def ingredient(key,qty=0,slot=False):
    if key is None:return '<span class="slot empty" aria-hidden="true"></span>'
    is_mod=key not in vanilla
    unit=(img(key,33 if slot else 20) if is_mod else '')+'<span>'+titles[key]+(f' × {qty}' if qty else '')+'</span>'
    cls='slot' if slot else 'mat'
    if is_mod:return f'<a class="{cls} local" href="#{key}">{unit}</a>'
    return f'<span class="{cls}">{unit}</span>'
def feather_brush():
    # The same pattern makes the backported item or the game's own brush.
    return cook('field_brush',dict(out='brush',free=False,count=1,
        slots=[None,'feather',None,None,'copper_ingot',None,None,'stick',None],
        cost={'feather':1,'copper_ingot':1,'stick':1}))
def cook(k,r=None):
    if r is None:r=recipes[k]
    key=r['out']
    name=titles[key]
    mode=r.get('mode','crafting_shapeless' if r['free'] else 'crafting_shaped')
    if not mode.startswith('crafting'):
        method={'stonecutting':'切石机','smelting':'熔炉','blasting':'高炉','campfire_cooking':'营火','smoking':'烟熏炉'}[mode]
        src=next(iter(r['cost']))
        process='无需燃料' if mode=='stonecutting' else str(r['seconds'])+' 秒'
        cost='放入原料，选择目标形状。' if mode=='stonecutting' else '放到点燃的营火上，烤熟后拾取。' if mode=='campfire_cooking' else '原料放在上格，下格放燃料。'
        return f'<section class="recipe proc" data-rid="{k}"><div class="rec-out">'+img(key,41)+f'<div>{link(key)}<b> × {r["count"]}</b><small>{method}　/　{process}</small></div></div><div class="machine"><div>{ingredient(src,1,True)}</div>'+el('arrow',17)+f'<div>{ingredient(key,r["count"],True)}</div></div><p>'+cost+'</p></section>'
    tip='无序合成' if r['free'] else '有序合成'
    return f'<section class="recipe" data-rid="{k}"><div class="rec-out">'+img(key,41)+f'<div>{link(key)}<b> × {r["count"]}</b><small>工作台　/　{tip}</small></div></div><div class="craft-grid" aria-label="{name}合成表">'+''.join(ingredient(o,slot=True) for o in r['slots'])+'</div><div class="mats">'+''.join(ingredient(o,n) for o,n in r['cost'].items())+'</div></section>'
def cookcards(keys):return '<div class="recipes">'+''.join(cook(k) for k in keys)+'</div>'
def filtrate():
    return '<div class="geobars" aria-label="按地层筛选"><button data-shelf="-1" aria-pressed="true">所有层</button>'+''.join('<button data-shelf="'+str(i)+'" aria-pressed="false" title="'+titles[k]+'">'+roman[i]+'</button>' for i,k in enumerate(layer_ids))+'<button data-shelf="-2" aria-pressed="false">通用</button></div>'
def filtered(kind,placeholder,buttons):
    return f'<div class="filters"><label>{el("search")}<input type="search" autocomplete="off" id="filter" aria-label="{placeholder}" placeholder="{placeholder}"></label><div class="choices">'+''.join(f'<button data-filter="{n}" aria-pressed="{str(i==0).lower()}">{word}</button>' for i,(n,word) in enumerate(buttons))+'</div>'+filtrate()+'</div><div class="browsebar"><div id="counter" aria-live="polite"></div><div id="turner"></div></div><div id="'+kind+'"></div><div id="page-tail"></div>'
def level(n):return link(layer_ids[n],roman[n]+' '+titles[layer_ids[n]])
def ys(i):return f'Y {287-96*i} 至 {192-96*i}'.replace('-','−')
def trail(mark,s):return '<div class="trail"><b>'+mark+'</b><span>'+rich(s)+'</span></div>'
def collapsible(question,answer,opened=False):
    return '<details'+(' open' if opened else '')+'><summary>'+rich(question)+el('down',16)+'</summary>'+p(answer)+'</details>'
def group(key,head,desc):
    return '<a class="route" href="#'+key+'"><b>'+head+'</b><span>'+desc+'</span>'+el('right',17)+'</a>'

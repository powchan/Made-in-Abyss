"""Generate the 2.0 data pack and resource mappings from the same stable catalog the mod reads.
No client jar, external art, or network access is needed.
"""
from pathlib import Path
from itertools import product
from collections import defaultdict
import json
import bands as B
ROOT=Path(__file__).resolve().parents[2]
R=ROOT/'src/main/resources'
A=R/'assets/deepwell'
D=R/'data/deepwell'
def j(p):return json.loads(p.read_text('utf8')) if p.is_file() else {}
def put(p,r,pretty=False):
    p.parent.mkdir(exist_ok=True,parents=True)
    body=json.dumps(r,ensure_ascii=False,indent=2 if pretty else None,separators=None if pretty else (',',':'))+'\n'
    if not p.is_file() or p.read_text('utf8')!=body:p.write_text(body,encoding='utf8',newline='\n')
def asset(path,obj):put(A/(path+'.json'),obj)
def data(path,obj):put(D/(path+'.json'),obj)
def dw(k):return 'deepwell:'+k
def full(k):return k if ':' in k else dw(k)
def vanilla(k):return 'minecraft:'+k
def bm(k):return dw('block/'+k)
def tex(k):return k if ':' in k else bm(k)
def model(k,p,**textures):
    obj=dict(parent=vanilla('block/'+p),textures={slot:tex(t) for slot,t in textures.items()})
    asset('models/block/'+k,obj)
    return k
def asitem(k,p=None):asset('models/item/'+k,dict(parent=bm(p or k)))
def flatitem(k,hand=False,t=None):
    asset('models/item/'+k,dict(parent=vanilla('item/'+('handheld' if hand else 'generated')),textures={'layer0':t or dw('item/'+k)}))
def apply(k,x=0,y=0,lock=False):
    d=dict(model=bm(k))
    if x%360:d['x']=x%360
    if y%360:d['y']=y%360
    if lock and (x or y):d['uvlock']=True
    return d
def variants(k,states):asset('blockstates/'+k,dict(variants=states))
def simple(k,skin=None):
    variants(k,{'':apply(model(k,'cube_all',all=skin or k))})
    asitem(k)
def multipart(k,states):asset('blockstates/'+k,dict(multipart=states))
def axis(k,side,end):
    model(k,'cube_column',side=side,end=end)
    model(k+'_across','cube_column_horizontal',side=side,end=end)
    variants(k,{'axis=y':apply(k),'axis=z':apply(k+'_across',90),'axis=x':apply(k+'_across',90,90)})
    asitem(k)
def cross(k,t,ripe=False):
    model(k,'cross',cross=t)
    if ripe:
        model(k+'_bud','cross',cross=t+'_bud')
        variants(k,{'ripe=false':apply(k+'_bud'),'ripe=true':apply(k)})
    else:variants(k,{'':apply(k)})
    flatitem(k,t=bm(t))
def prism(k,t,form):
    args=dict(side=t,top=t,bottom=t)
    if form=='slab':
        model(k,'slab',**args)
        model(k+'_upper','slab_top',**args)
        variants(k,{'type=bottom':apply(k),'type=top':apply(k+'_upper'),'type=double':apply(t)})
    if form=='stairs':
        for v in ['','inner_','outer_']:model(k+v.rstrip('_'),v+'stairs',**args)
        choices={}
        for (rot,d),half,shape in product(enumerate(['east','south','west','north']),['top','bottom'],['straight','inner_left','inner_right','outer_left','outer_right']):
            modelname=k+('' if shape=='straight' else shape.split('_')[0])
            top=half=='top'
            yaw=90*rot-(90 if 'left' in shape else 0)+(90 if top and shape!='straight' else 0)
            choices[f'facing={d},half={half},shape={shape}']=apply(modelname,180 if top else 0,yaw,True)
        variants(k,choices)
    if form in ['wall','fence','pane']:
        pane=form=='pane'
        w=form=='wall'
        args=({'wall':t} if w else dict(pane=t,edge=t) if pane else dict(texture=t))
        p='template_wall_' if w else 'template_glass_pane_' if pane else 'fence_'
        for s in ['post','side']+(['side_tall'] if w else ['side_alt','noside','noside_alt'] if pane else []):
            model(k+'_'+s,p+s,**args)
        states=[{'apply':apply(k+'_post')}]
        if w:states[0]['when']={'up':'true'}
        for r,d in enumerate(dirs):
            if pane:
                for v,neg,rot in [('true','side',90*(r%2)),('false','noside',90*(r//2)*2)]:
                    s=neg+('_alt' if (r>=2 if v=='true' else r%2==1) else '')
                    states.append(dict(when={d:v},apply=apply(k+'_'+s,0,rot)))
            else:
                for val,end in ([('low',''),('tall','_tall')] if w else [('true','')]):
                    states.append(dict(when={d:val},apply=apply(k+'_side'+end,0,r*90,True)))
        multipart(k,states)
        if pane:flatitem(k,t=bm(t));return
        model(k,form+'_inventory',**args)
    asitem(k)
dirs=['north','east','south','west']
def door(k):
    states={}
    for (r,d),half,hinge,op in product(enumerate(dirs),['upper','lower'],['left','right'],[False,True]):
        kind=('top' if half=='upper' else 'bottom')+'_'+hinge+('_open' if op else '')
        name=k+'_'+kind
        model(name,'door_'+kind,top=k+'_top',bottom=k+'_bottom')
        yaw=r*90-90+((90 if hinge=='left' else -90) if op else 0)
        states[f'facing={d},half={half},hinge={hinge},open={str(op).lower()}']=apply(name,0,yaw)
    variants(k,states)
    flatitem(k)
def hatch(k):
    states={}
    for suffix in ['top','bottom','open']:model(k+'_'+suffix,'template_orientable_trapdoor_'+suffix,texture=k)
    for (r,d),half,op in product(enumerate(dirs),['top','bottom'],[False,True]):
        upside=op and half=='top'
        states[f'facing={d},half={half},open={str(op).lower()}']=apply(k+'_'+('open' if op else half),180 if upside else 0,90*r+(180 if upside else 0))
    variants(k,states);asitem(k,k+'_bottom')
def fgate(k,t):
    states={}
    for (r,d),wall,op in product(enumerate(dirs),[False,True],[False,True]):
        suffix=('_wall' if wall else '')+('_open' if op else '')
        model(k+suffix,'template_fence_gate'+suffix,texture=t)
        states[f'facing={d},in_wall={str(wall).lower()},open={str(op).lower()}']=apply(k+suffix,0,180+r*90,True)
    variants(k,states);asitem(k)
def redstone(k,t,plate):
    states={}
    if plate:
        for v,s in [('false','_up'),('true','_down')]:states['powered='+v]=apply(model(k+s,'pressure_plate'+s,texture=t))
        asitem(k,k+'_up')
    else:
        for v,s in [('false',''),('true','_pressed')]:
            model(k+s,'button'+s,texture=t)
            for (r,d),(face,x) in product(enumerate(dirs),[('ceiling',180),('floor',0),('wall',90)]):
                states[f'face={face},facing={d},powered={v}']=apply(k+s,x,r*90+(180 if x==180 else 0),x==90)
        asitem(k,model(k+'_inventory','button_inventory',texture=t))
    variants(k,states)
def ladder(k):
    ts={side:dict(texture='#t') for side in dirs+['up','down']}
    def box(x,y,z,a,b,c):return {'from':[x,y,z],'to':[a,b,c],'faces':ts}
    asset('models/block/'+k,dict(parent='minecraft:block/block',textures=dict(particle=bm(k),t=bm(k)),elements=[box(x,0,14,x+2,16,16) for x in [1,13]]+[box(3,y,14,13,y+2,15.5) for y in range(1,16,4)]))
    variants(k,{'facing='+d:apply(k,0,90*r) for r,d in enumerate(dirs)})
    flatitem(k,t=bm(k))
def generated(k,zh,en,tip=None,hand=False):
    record('item',k,zh,en)
    if tip:lang('item.deepwell.'+k+'.tip',*tip)
    flatitem(k,hand)
zh=j(A/'lang/zh_cn.json');en=j(A/'lang/en_us.json')
def lang(k,a,b):zh[k]=a;en[k]=b
def record(ty,k,a,b):lang(ty+'.deepwell.'+k,a,b)
def lbl(pair,zh='',en=''):return pair[0]+zh,(pair[1]+' '+en).strip()
tags=defaultdict(list)
def tag(k,*names,what='blocks'):
    for name in names:tags[(what,name)].append(dw(k))
def both(k,*names):
    tag(k,*names);tag(k,*names,what='items')
def loot(k,out=None,typ='',n=1):
    # Extra checks keep double slabs and two-part doors from losing or duplicating drops.
    block=dw(k)
    def rule(**kw):return dict(condition='minecraft:block_state_property',block=block,properties=kw)
    f=[]
    if typ=='slab':f.append(dict(function='minecraft:set_count',count=2,conditions=[rule(type='double')]))
    if n>1:f.append(dict(function='minecraft:set_count',count=n))
    f.append(dict(function='minecraft:explosion_decay'))
    cond=[rule(half='lower')] if typ=='door' else []
    data('loot_tables/blocks/'+k,dict(type='minecraft:block',pools=[dict(rolls=1,conditions=cond,entries=[dict(type='minecraft:item',name=full(out or k),functions=f)])]))
new_recipes={}
def recipe(path,result,count,src,pattern=None,kind='crafting',group=None):
    unlock=src[0]
    def ing(k):
        if k.startswith('#'):return dict(tag=k[1:])
        return dict(item=full(k))
    out=dict(item=full(result),count=count)
    if kind=='crafting':
        info=dict(type='minecraft:crafting_shaped' if pattern else 'minecraft:crafting_shapeless',result=out)
        if pattern:
            info.update(pattern=pattern,key={chr(65+i):ing(v) for i,v in enumerate(src)})
            assert set(info['key'])==set(''.join(pattern).replace(' ',''))
        else:info['ingredients']=[ing(k) for k in src]
    elif kind=='stonecutting':
        info=dict(type=vanilla(kind),ingredient=ing(src[0]),result=out['item'],count=count)
    else:info=dict(type=vanilla(kind),ingredient=ing(src[0]),result=out['item'],experience=.5,cookingtime={'blasting':100,'smoking':100,'campfire_cooking':600}.get(kind,200))
    if group:info['group']='deepwell:'+group
    assert path not in new_recipes,path
    new_recipes[path]=info
    data('recipes/'+path,info)
    prereq=ing(unlock)
    if 'item' in prereq:prereq={'items':[prereq['item']]}
    data('advancements/recipes/'+path,dict(parent='minecraft:recipes/root',criteria=dict(have=dict(trigger='minecraft:inventory_changed',conditions=dict(items=[prereq])),known=dict(trigger='minecraft:recipe_unlocked',conditions=dict(recipe=dw(path)))),requirements=[['have','known']],rewards=dict(recipes=[dw(path)])))
def finish(catalog):
    for (what,n),values in tags.items():
        path=R/f'data/minecraft/tags/{what}/{n}.json'
        old=j(path).get('values',[])
        put(path,{'replace':False,'values':list(dict.fromkeys(old+values))},True)
    put(A/'lang/zh_cn.json',zh,True);put(A/'lang/en_us.json',en,True)
    put(R/'deepwell-depths.json',catalog,True)
    print(len(new_recipes),'expansion recipes,',len(zh),'translations')

from makers import *

decor=[
 ('log','原木','Log'),('wood','木','Wood'),('stripped_log','原木','Log'),('stripped_wood','木','Wood'),
 ('planks','木板','Planks'),('wood_slab','木台阶','Slab'),('wood_stairs','木楼梯','Stairs'),('fence','栅栏','Fence'),
 ('fence_gate','栅栏门','Fence Gate'),('door','门','Door'),('trapdoor','活板门','Trapdoor'),('button','按钮','Button'),
 ('pressure_plate','压力板','Pressure Plate'),('ladder','梯子','Ladder'),('leaves','树叶','Leaves'),('sapling','树苗','Sapling')]
rocks=[('crag','',''),('ashlar','磨制','Polished'),('bricks','砖','Bricks'),('tiles','瓦','Tiles'),('rubble','碎块','Cobbles'),('mosaic','拼花砖','Mosaic')]
details=[('pillar','石柱','Pillar'),('glyph','浮雕','Relief'),('lamp','灯','Lamp'),('glass','玻璃','Glass'),('pane','玻璃板','Glass Pane'),('grate','花格','Grate'),('weave','锦缎','Brocade'),('carpet','地毯','Rug'),('ore','矿','Ore'),('metal','块','Block')]
crops=['berry','herb','cap']
tips=[
('贴着地面弹起，潜行可以踩稳。','Launches you. Sneak to stay put.'),
('踩上后获得缓降。','Grants Slow Falling.'),
('气流沿你的朝向把你向前送。潜行停用。','Launches you forward. Sneak to stay put.'),
('站上去稍等，获得再生。','Stand on it for Regeneration.'),
('潜水时在孔上补充氧气。','Restores air underwater.'),
('踏过时获得急迫。','Grants Haste when crossed.'),
('短暂漂浮。往上飘仍会增加负荷。','Brief levitation. Ascent still causes strain.')]
medic=[
('瞬间恢复 4 点生命','Recover 4 health'),('隐身 25 秒','Invisibility for 25 seconds'),
('缓降 20 秒','Slow Falling for 20 seconds'),('清除中毒和凋零','Cures poison and wither'),
('水下呼吸 40 秒','Water Breathing for 40 seconds'),('幸运 60 秒','Luck for 60 seconds'),
('夜视 60 秒','Night Vision for 60 seconds')]
def natural(i,band):
    prefix=B.keys[i]+'_'
    w,st,m,ep,plants=B.wood[i],B.stone[i],B.metal[i],B.epithet[i],B.plants[i]
    def key(form):return prefix+form
    def block(form,n,shape=None,tool='pickaxe',drop=None,tip=None):
        k=key(form)
        record('block',k,*n)
        if tip:lang('block.deepwell.'+k+'.tip',*tip)
        if tool:tag(k,'mineable/'+tool)
        loot(k,drop,shape or form)
        band['blocks'][form]=shape or form
        return k
    def item(form,n,tip=None,kind='base'):
        k=key(form)
        generated(k,*n,tip)
        band['items'][form]=kind
        return k
    def make(form,qty,materials,pattern=None,suffix='',kind='crafting'):
        src=[key(m) if ':' not in m else m for m in materials.split()]
        recipe(key(form)+suffix,key(form),qty,src,pattern,kind)
    boards=key('planks')
    for form,cn,enname in decor:
        nm=lbl(w,cn,enname)
        if form.startswith('stripped'):nm=('去皮'+nm[0],'Stripped '+nm[1])
        k=block(form,nm,tool='axe' if form not in ('leaves','sapling') else None)
        if form in ['wood','log','stripped_log','stripped_wood']:
            both(k,'logs_that_burn')
            bark=key('stripped_log' if form.startswith('stripped') else 'log')
            axis(k,bark,bark+'_end' if form.endswith('log') else bark)
            make('planks',4,form,suffix='_from_'+form)
            if form.endswith('wood'):make(form,3,form.replace('wood','log'),['AA','AA'])
        elif form=='planks':both(k,'planks');simple(k)
        elif form in ['wood_slab','wood_stairs']:
            kind=form[5:]
            both(k,'wooden_slabs' if kind=='slab' else 'wooden_stairs')
            prism(k,boards,kind)
            make(form,6 if kind=='slab' else 4,'planks',['AAA'] if kind=='slab' else ['A  ','AA ','AAA'])
        elif form=='leaves':
            simple(k);both(k,'leaves');tag(k,'mineable/hoe')
            data('loot_tables/blocks/'+k,{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:alternatives','children':[
              {'type':'minecraft:item','name':dw(k),'conditions':[{'condition':'minecraft:any_of','terms':[
              {'condition':'minecraft:match_tool','predicate':{'items':['minecraft:shears']}},
              {'condition':'minecraft:match_tool','predicate':{'enchantments':[{'enchantment':'minecraft:silk_touch','levels':{'min':1}}]}}]}]},
              {'type':'minecraft:item','name':dw(key('sapling')),'conditions':[{'condition':'minecraft:random_chance','chance':.12}]}
            ]}]}]})
        elif form=='sapling':cross(k,k);both(k,'saplings')
        elif form=='ladder':
            ladder(k);tag(k,'climbable')
            make(form,8,'planks minecraft:stick',['A A','ABA','A A'])
        elif form=='fence':prism(k,boards,'fence');both(k,'wooden_fences');make(form,3,'planks minecraft:stick',['ABA','ABA'])
        elif form=='fence_gate':fgate(k,boards);both(k,'fence_gates');make(form,1,'planks minecraft:stick',['BAB','BAB'])
        elif form=='door':door(k);both(k,'wooden_doors');make(form,3,'planks',['AA','AA','AA'])
        elif form=='trapdoor':hatch(k);both(k,'wooden_trapdoors');make(form,2,'planks',['AAA','AAA'])
        else:
            plate=form=='pressure_plate'
            redstone(k,boards,plate);both(k,'wooden_'+form+'s')
            make(form,1,'planks',['AA'] if plate else None)
    for base,c,e in rocks:
        stone=('磨制'+st[0],'Polished '+st[1]) if base=='ashlar' else lbl(st,c,e)
        for kind,a,b in [('', '', ''),('stairs','楼梯','Stairs'),('slab','台阶','Slab'),('wall','墙','Wall')]:
            form=base+('_'+kind if kind else '')
            k=block(form,lbl(stone,a,b),kind or 'stone')
            if kind:
                prism(k,key(base),kind);both(k,kind+'s' if kind!='stairs' else kind)
                make(form,4 if kind=='stairs' else 6,base,{'stairs':['A  ','AA ','AAA'],'slab':['AAA'],'wall':['AAA','AAA']}[kind])
            else:simple(k)
            if form!='crag':
                make(form,2 if kind=='slab' else 1,'crag',suffix='_cut',kind='stonecutting')
                if kind and base!='crag':make(form,2 if kind=='slab' else 1,base,suffix='_trim',kind='stonecutting')
    for out,src in [('ashlar','crag'),('bricks','ashlar'),('tiles','bricks'),('mosaic','tiles')]:
        make(out,4,src,['AA','AA'])
    make('rubble',2,'crag',['AA'])
    for form,c,e in details:
        nm=lbl(st if form in ['pillar','glyph'] else m if form in ['ore','metal'] else ep,c,e)
        k=block(form,nm,tool='hoe' if form in ['weave','carpet'] else 'pickaxe',drop=key('raw') if form=='ore' else None)
        if form in ['ore','metal']:tag(k,'needs_stone_tool' if i<2 else 'needs_iron_tool' if i<6 else 'needs_diamond_tool')
        if form=='pillar':axis(k,k,k+'_end')
        elif form=='pane':prism(k,key('glass'),'pane')
        elif form=='grate':prism(k,k,'pane')
        elif form=='carpet':
            model(k,'carpet',wool=key('weave'));variants(k,{'':apply(k)});asitem(k)
        else:simple(k)
    for k in ['pillar','glyph']:make(k,1,'crag',suffix='_cut',kind='stonecutting')
    make('pillar',2,'ashlar',['A','A'])
    make('glyph',2,'tiles',['A','A'])
    make('glass',8,'crag minecraft:glass',['BBB','BAB','BBB'])
    make('pane',16,'glass',['AAA','AAA'])
    make('grate',16,'ingot',['AAA','AAA'])
    make('lamp',4,'glass minecraft:torch',[' A ','ABA',' A '])
    make('weave',4,'fiber minecraft:string',['AB','BA'])
    make('carpet',3,'weave',['AA'])
    make('metal',1,'ingot',['AAA','AAA','AAA'])
    make('ingot',9,'metal',suffix='_unpack')
    for process in ['smelting','blasting']:
        for material in ['raw','ore']:make('ingot',1,material,suffix='_'+process+'_'+material,kind=process)
    item('ingot',lbl(m,'锭','Ingot'))
    item('raw',('粗'+m[0],'Raw '+m[1]))
    item('fiber',lbl(ep,'纤维','Fibre'))
    item('fruit',plants[2:4],kind='fruit')
    item('leaf',lbl(plants[4:6],'叶','Leaf'))
    item('mushroom',lbl(plants[6:8],'片','Slice'),kind='mushroom')
    item('tea',lbl(ep,'药饮','Infusion'),medic[i],kind='tea')
    make('tea',1,'leaf fruit minecraft:glass_bottle')
    make('fiber',3,'leaf mushroom')
    for ix,(form,slot) in enumerate(zip(crops,[0,4,6])):
        k=block(form,plants[slot:slot+2],shape='crop',tool=None,tip=('右键成熟植株收获，骨粉可以催熟。','Use to harvest. Bone meal speeds up regrowth.'))
        cross(k,k,True)
    q=B.wonders[i]
    simple(block('jet',q[2:4],tip=tips[i]))
    simple(block('thorn',q[0:2],tip=('潜行避开，普通靴子不能保护你。','Sneak to avoid the trap. Boots alone will not help.')))
    simple(block('nest',lbl(ep,'兽巢','Nest'),tool='axe',tip=('在原产层拿当地鲜果引来巢主。','Offer a local fruit on its own layer to lure wildlife.')))
    make('jet',2,'ingot crag leaf',[' B ','ACA',' B '])
    make('thorn',2,'mushroom rubble',['A','B'])
    make('nest',1,'planks fiber fruit',['ABA','ACA','AAA'])

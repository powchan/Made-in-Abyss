from strata import *
uses=[
('朝空气右键，白色粒子指向本地井心，同时显示井心的 X、Z 和水平距离。','井心和锚门可能离得很远。找门用[[field_meter]]，找竖井用罗盘。','field_meter gate'),
('看向 22 格内的岩壁右键，在命中面外的空气格放置一枚亮度 14 的光孢。90 秒后光孢消失。','先照亮石桥的另一头，确认有地方站再架桥。光孢只作照明，不能拿来垫脚。','glow_spore beacon_lamp'),
('沿视线的水平方向前跃，清除本次已积累的坠落距离，获得 11 秒缓降。','准备越过树冠时先看好终点。缓降结束后仍会继续下落，长距离下降要备好水桶或下一处平台。','cliff_hook star_chime'),
('把线放在背包里，右键立即取走一根线，做出 8 节探窟绳。','携带一组线比带许多绳子更省空间。如果已有断崖丝，单份直接合成可以得到 12 节。','cliff_silk cave_rope'),
('对准 2 至 24 格内的岩壁右键，获得指向命中点的牵引力和 3.25 秒缓降。','拉向上方时仍积累上升负荷。先选一处与自己差不多高的落点，别瞄准没有平台的光滑峭壁。','wind_mantle field'),
('右键寻找 8 格球形范围内最近的一块鸣纹矿、日轮晶矿或渊星晶矿，显示名称、坐标并以粒子指路。只检查已加载的区块。','它只负责定位。挖日轮晶矿记得带铁镐，挖渊星晶矿要准备钻石镐或更好的镐。','echo_ore prism_ore star_ore'),
('立即清除中毒和凋零，恢复 7 点生命，再获得 5 秒再生。','被毒棘命中后先找掩体再用，避免下一轮又中毒。要清除成骸化需要返照镜。','spineback fate_mirror'),
('击退不足 6 格的敌对生物，并让其缓慢Ⅲ 2.5 秒。自己获得抗性提升Ⅱ 6 秒。','踏上狭窄的石桥前开护壳可以腾出空间。抗性有限，别在悬崖边硬吃震地。','lantern_claw shell_chowder'),
('补满氧气，获得 45 秒水下呼吸与夜视，前 15 秒还有海豚的恩惠。','冷却 42 秒，比水下呼吸短 3 秒。需要长时间潜水时，可在第一次效果结束前再次使用。','sea sea_salt'),
('瞄准 26 格内可直接命中的敌对生物，造成 7 点基础伤害，施加缓慢Ⅴ 6 秒并增加冻结时间。墙壁会挡住射线。','被棘背兽盯上时先横移，利用减速拉开距离。这个效果不会替代黑笛的打断。','spineback black_whistle'),
('解除成骸化、感官剥夺、反胃、黑暗、失明、虚弱、缓慢和挖掘疲劳。','镜子不重置正在累积的负荷，也无法撤销已经结算的死亡。严格绝界行下，先停在平台上再解除成骸化。','hollowing deprivation field'),
('右键让自己与 8 格内的非旁观玩家获得再生Ⅱ，持续 9 秒。也能用于给黑笛刻名。','副手持黑笛时用它点鉴定台会消耗石头与黑笛。想保留治疗能力，可以另用 8 颗价值珠换一枚。','white_whistle exchange'),
('瞄准 40 格内的敌对生物右键，命中造成 24 点基础伤害，额外产生 4 点饥饿消耗值并向后推开自己。射线遇墙停止。','先确认背后有地面。甲皇蓄力时吹笛打断，等软壳暴露再射击，伤害更高。','abyss_emperor black_whistle'),
('在深渊内主手或副手拿着它。遇到普通致死伤害时自动消耗一盏，生命设为 6 点，灭火并清除坠落距离。另获 10 秒抗火、5 秒抗性提升Ⅳ 和 8 秒再生Ⅱ。','放在背包里不会发动。虚空、强制死亡和严格绝界行造成的死亡都能绕过它。','field fate_mirror'),
('在深渊使用后，自己和 12 格内的非旁观玩家获得 30 秒深渊的祝福，每格新增负荷减至原来的四分之一。','先集合再发动。祝福不会清除现有负荷，也不会改变沿路测到的实际力场强度。','blessing abyss_emperor divert')]
def collection():
    body=h('先选纹路，再选结果')+p('每处遗址的两块遗物土是固定的一对。每次完成刷取都能拿到一件未鉴定的遗物，物品提示会写明层级和纹路。带回主世界鉴定也可以。')
    body+=duo(photo('01-echo','赤笛的光点给出方向，屏幕提示给出实际坐标。'),photo('02-brush','日纹遗物土已刷两次，再刷一次即可取出。'))
    body+=steps(('同一层里吹笛','朝空气右键。只会定位已加载区块内、笛声范围内、仍未挖完的本层遗物土。距离按三维计算，隔着崖壁也能找到。'),('主手拿刷子','对着土右键三次，每次间隔至少 7 个游戏刻，约 0.35 秒。进度保存在方块上，换人或重新进游戏可以接着刷。第三次完成后消耗刷子 1 点耐久，原处变成沙砾。'),('选好副手再鉴定','主手拿出土遗物，右键[[appraisal_bench]]。副手留空时按原纹路出货，拿[[echo_flake]]会消耗一枚并翻转日月。'))
    body+=note('特别小心','直接用镐打碎遗物土只会得到一枚祈祷陶片。即使已经刷过两次，也要用刷子完成最后一下。','warn')
    body+=h('先试一次鉴定')+'<div class="identify"><div class="choices"><label for="dig-layer">出土地层</label><select id="dig-layer">'+''.join(f'<option value="{i}">{roman[i]}　{names[k]}</option>' for i,k in enumerate(layer_ids))+'</select></div><div class="choices"><button data-face="0" aria-pressed="true">日纹</button><button data-face="1" aria-pressed="false">月纹</button></div><label class="ck"><input type="checkbox" id="invert">副手拿一枚鸣纹碎片</label><div id="yield" aria-live="polite"></div></div>'
    body+=h('收进个人图鉴')+p('主手拿测绘仪，潜行右键空气。手册第 14、15 页显示遗物和足迹，绿色表示已收录。登记后就算用掉或卖掉遗物，也保留记录。','从别人手里拿到成品时，通常可以在鉴定台补登记。命响之石的操作会转入白笛刻名。想登记它，亲自鉴定第六层月纹遗物，或到价值天平购买。')
    chapter('dig','先用探窟笛找目标，再用原版刷子发掘。提前选好日纹或月纹，就能决定自己要带回哪一件。',body,'sealed_relic','relics red_whistle brush appraisal_bench','考古 遗物土 鉴定 反转 刷取 发掘 保留 纹路 日纹 月纹')
    body=photo('05-collection','十五件图鉴遗物在测试展示场中的摆放效果。','panorama')
    body+=h('我的收藏清单')+p('前七层各有一对遗物，另有一件深渊冠冕。勾选下面的方框可以记录进度，点击遗物名称查看用法。清单不会读取或修改你的存档。')
    body+='<div class="taskhead"><span data-progress="book"></span><a href="#saved">查看笔记 →</a></div><div class="bar"><i id="coverage"></i></div>'
    for i in range(8):
        body+=f'<h3 class="minor">{level(i) if i<7 else "额外挑战　·　唤钟台"}</h3><div class="pairloot">'
        for r in relics[i*2:i*2+2]:
            k=r['key']
            phase='挑战奖励' if i==7 else '月纹' if r['moon'] else '日纹'
            body+=f'<div class="find set"><input type="checkbox" data-list="book" aria-label="已取得{names[k]}" value="{k}"><a href="#{k}"><div>'+img(k,42)+f'<span><b>{names[k]}</b><small>{phase}　·　{r["rank"]}</small></span></div><p>'+r['use']+'</p></a></div>'
        body+='</div>'
    body+=note('还有三件常用装备','[[relay]]、[[deep_relay]]与[[star_chime]]也被称作遗物，但不占用这 15 个图鉴位置。')
    chapter('relics','收集日月两套遗物，比较能力、冷却、价值和使用场景。所有图鉴遗物的能力都在深渊内生效，留魂灯由致死伤害自动触发。',body,'ember_lens','dig relic_stand exchange','遗物等级 个人图鉴 探窟手册 图鉴收录 收集 藏品')
    for r,(detail,tip,more) in zip(relics,uses):
        k=r['key']; i=r['level']; cd=r['cd']; worth=5-r['grade']
        source='第七层挑战' if i==7 else ('月纹' if r['moon'] else '日纹')+' · '+places[i]
        body=facts(('稀有度',r['rank']),('来源',source),('冷却',f'{cd} 秒' if cd else '被动消耗'),('天平售价',str(worth)+' 颗价值珠'))
        body+=h('怎样获得')
        if i==7:
            body+=p('第七层主手拿[[wellstar]]右键[[calling_bell]]，击败[[abyss_emperor]]取得[[primal_heart]]。主手拿心、副手再放一颗渊底星，右键[[appraisal_bench]]。生存模式会消耗这两件材料。')
        else:
            kind='月纹' if r['moon'] else '日纹'
            other='日纹' if r['moon'] else '月纹'
            rk=relic_ids[relic_ids.index(k)^1]
            body+=p('到'+level(i)+'的'+places[i]+'刷取**'+kind+'**遗物。主手持未鉴定的遗物，副手留空，右键[[appraisal_bench]]。如果只有'+other+'，副手加一枚[[echo_flake]]也能得到它。','同层另一件为'+link(rk,ic=True)+'。')
            if k=='life_stone':body+=p('另一个来源是第六层[[value_scale]]。主手拿 8 颗价值珠，副手拿日轮棱晶，右键兑换。')
        body+=h('使用和限制')+p(detail)
        if cd:body+=p('本人副手持有刻名[[white_whistle]]时，冷却缩短为 **'+f'{cd*.65:g} 秒**。')
        body+=note('实战建议',tip)+p('放在[[relic_stand]]上时，比较器输出 **'+str(worth*3)+'**。')
        body+='<div class="reg">注册名 <code>deepwell:'+k+'</code></div><label class="ck pen"><input type="checkbox" data-list="book" value="'+k+'">我已收集这件遗物</label>'
        chapter(k,r['use'],body,k,more,'deepwell:'+k+' '+source+' '+r['rank'],parent='relics',label=r['rank'])

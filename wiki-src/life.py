from lib import *

ranks=['在本层寻找一块尚未发掘完的遗物土。','潜行吹笛时向同伴发送自己的坐标。','让周围的深渊原生生物发光 6 秒。','打断近处可见的甲兽和正在蓄力的猎手。','只回应刻名者。延长失衡时间，副手持有时缩短图鉴主动遗物冷却。']
ingredients=['线、铜锭 × 2、红石粉','赤笛、叶耳绒、鸣纹碎片','苍笛、断崖丝、紫水晶碎片','月笛、日轮棱晶、骸海盐','黑笛、命响之石，在鉴定台刻名']
tips=['初次下潜带一支。吹笛没反应时先看看是否还在主世界，或附近遗物土是否已被同伴挖完。',
      '第二层发掘或喂叶耳兽取得绒毛。报坐标时不会同时搜索遗物土，想找遗址要松开潜行再吹。',
      '第三层发掘或击败棘背兽取得断崖丝。发光标记能帮你提前看清拐角后的生物，持续约 6 秒。',
      '第四层起采日轮棱晶，第五层取盐。普通甲兽可直接打断，甲皇、猎手和七座大遗迹的首领要等到蓄力时再吹。距离要小于 16 格，并确保视线无遮挡。',
      '白笛按玩家 UUID 认主。别人的刻名白笛不会回应。将本人的白笛放在副手、主动遗物放在主手，冷却缩短 35%。该加成只作用于个人图鉴中的主动遗物。']

def whistles_and_fauna():
    body='<div class="sequence">'+''.join(f'<a href="#{k}">'+img(k,50)+'<b>'+names[k]+'</b><small>'+str(48+i*16)+' 格</small></a>' for i,k in enumerate(whistles))+'</div>'
    body+=table('等级/探测半径/获得方法/新增能力',[(link(k,ic=True),f'{48+i*16} 格',ingredients[i],ranks[i]) for i,k in enumerate(whistles)])
    body+=h('什么时候潜行？')+p('想找遗址时，站直，朝空气右键吹笛。想把位置发给同伴时，持苍笛或更高阶的笛子潜行吹奏。消息范围是同一深渊内 128 格，可以跨越层界。有记分板队伍时只发给附近同队队员，没有队伍时附近玩家都能看到。')
    body+=h('白笛的最后一步')+steps(('先留一支黑笛','第一层前做好赤笛，第二层取叶耳绒、第三层取断崖丝、第四层采日轮棱晶、第五层取骸海盐。别忘了鸣纹碎片和紫水晶碎片。'),('取得命响之石','刷第六层月纹土，或拿日纹遗物配一枚鸣纹碎片反转。也能用八颗价值珠在第六层的天平兑换。'),('为自己刻名','把命响之石放主手、黑笛放副手，右键遗物鉴定台。两件材料都会消耗。做成的白笛只认你自己。'))
    body+=note('队伍里的吹笛时机','五支笛子共享 5 秒冷却。同一目标成功被打断后的 6 秒内不会再次失衡。要挑战甲皇，接近它前先别把笛子用来找遗址。')
    chapter('whistles','五个等级逐级保留前面的能力。探测半径从 48 格增至 112 格，升级笛子并非进入下一层的条件。',body,'white_whistle','dig life_stone abyss_emperor','吹笛 探窟家 等级 晋升 组队 信号 白笛制作')
    for i,k in enumerate(whistles):
        body=facts(('等级',str(i+1)+' / 5'),('回声半径',str(48+i*16)+' 格'),('共享冷却','5 秒'),('获得途径','鉴定台刻名' if i==4 else '工作台'))
        body+=h('如何制作')
        if i<4:body+=cookcards([k])
        else:body+=p('主手持[[life_stone]]、副手持[[black_whistle]]，右键[[appraisal_bench]]。两件材料都会消耗。命响之石可以在第六层发掘，或从天平换取。')
        body+=h('使用方法')+p('在深渊中朝空气右键。定位当前层、探测范围内、已经加载且仍有遗物土的地点。坐标可能在玩家的上方或下方。',tips[i])
        if i>0:body+=p('潜行使用时改为向附近玩家报坐标。有记分板队伍时只发给队员，范围为 128 格。')
        if i>1:body+=p('吹笛会标记周围的模组原生生物，持续 6 秒。')
        if i>=3:body+=p('距离不足 16 格且视线畅通时可打断目标，每次打断后有 6 秒的保护期。普通甲兽可直接打断。甲皇、猎手和大遗迹首领要等到蓄力时再吹。黑笛让猎手失衡约 1.8 秒，白笛约 3 秒。')
        body+='<div class="reg">注册名 <code>deepwell:'+k+'</code></div>'
        chapter(k,ranks[i],body,k,' '.join(whistles[max(0,i-1):i]+whistles[i+1:i+2]+['whistles','dig']),'deepwell:'+k+' 探窟笛 刻名 '+ingredients[i],parent='whistles',label='探窟笛　·　'+str(i+1)+' 阶')
    body=photo('04-fauna','展示场合影，从左至右为叶耳兽、棘背兽、灯冠螯。')
    stats=[(12,0,0,'可喂食','不主动攻击'),(30,3,5,'敌对','预判走位，射出三枚毒棘'),(44,8,7,'敌对','在 4.5 格内发动震地'),(180,10,9,'可选首领','近身震地，远处五枚毒棘')]
    body+=table('名称/出没层/生命值/护甲/行为',[(link(k),'第七层唤钟' if i==3 else '、'.join(roman[x] for x in habitats[k]),stats[i][0],stats[i][1],stats[i][4]) for i,k in enumerate(creatures)])
    body+=h('识别两种预警')+p('**紫色粒子**预告毒棘落点。它会预判目标的移动方向，看到预警后改变方向横移，比一直直跑更有效。','**地面火圈**预告震地。可以尽快退到圈外，或在震地命中时保持离地。听到蓄力声立刻起跳，可能会落地过早。')
    body+=note('趁软壳暴露进攻','灯冠螯与甲皇受生物攻击时，硬壳状态按 0.72 倍计算，失衡时按 1.45 倍计算，之后再算其余减伤。棘背兽没有这一层外壳减伤。')
    body+=duo(photo('06-bell','第七层的一座天然唤钟台。'),photo('07-emperor','测试角色在创造模式唤醒鸣渊甲皇。'))
    chapter('bestiary','模组加入了三种自然生成的生物和一位可选首领。表中生命值以点计，2 点是一颗心。深渊各层也会出现原版生物。',body,'lantern_berry','leafear spineback lantern_claw abyss_emperor','生物 怪物 甲兽 首领 怪物掉落 BOSS')
    text=[
        ('手里拿着提灯果可以引它靠近。喂它一颗果子，既能取得叶耳绒，也能让它恢复 5 点生命。','在第一、二、四层寻找。第二层采摘成熟的提灯果丛时，还有机会引来一只。需要开启生物生成，周围有落脚空间。','每次成功喂食给 1 至 2 份叶耳绒。每只个体要等 1,200 个游戏刻才能再喂一次，正常约 60 秒。它没有击杀掉落。','lantern_berry soft_fluff forest'),
        ('它会预判目标的移动方向，锁定之后射出扇形的三枚毒棘。','潜行且离它至少五格时，可以降低被主动发现的机会。已经被盯上时别指望靠潜行立刻甩掉它。','最远 22 格，蓄力约 0.85 秒。看见紫色预警点后换方向横移，或躲到岩壁后。毒棘命中造成 4 点基础伤害，造成伤害后附加 4 秒中毒。','thorn_salve venom_spine cliff_silk'),
        ('它举起双钳时，留意脚边的火圈。可以用黑笛让它暴露软壳。','在第五至七层的暗处寻找。硬壳会削弱来自生物的攻击，失衡后受到的伤害提高。','蓄力约 1.1 秒，震地半径 4.5 格，基础伤害 6 点。退到圈外、找掩体或在震地时跳起。黑笛和白笛都能打断它。','black_whistle lantern_shell shell_chowder'),
        ('它守在第七层的唤钟挑战里。下到渊底并不会自动开战。','在第七层预留约 3 × 3 × 3 格净空，主手拿一颗渊底星右键唤钟台。和平难度、空间不足或附近已有甲皇时均无法唤醒。天然台和自己制作的台都可用。','距离不超过 9 格时准备震地，9 格外至 22 格改用五枚毒棘。前摇约 1.6 秒，震地基础伤害 11 点。生命低于一半后，特殊攻击的冷却从 69 刻缩至 47 刻。等它蓄力，再在不足 16 格且视线畅通时吹黑笛或白笛。','calling_bell sun_cannon primal_heart abyss_crown')]
    for i,k in enumerate(creatures):
        hp,armor,dmg,kind,_=stats[i]
        intro,find,fight,more=text[i]
        where='第七层主动召唤' if i==3 else '、'.join(level(x) for x in habitats[k])
        body=facts(('生命',str(hp)+' 点'),('护甲',str(armor)+' 点'),('近战基础伤害',str(dmg)+' 点' if i else '无'),('类型',kind))
        if i==3:body+=duo(photo('06-bell','敲钟前。'),photo('07-emperor','鸣渊甲皇现身。'))
        else:body+=photo('04-fauna','展示场中'+['左侧的叶耳兽','中间的棘背兽','右侧的灯冠螯'][i]+'。','panorama')
        body+=h('在哪里遇到')+p(where+'。'+find)+h('交互方法' if i==0 else '应对方法')+p(fight)
        if loot[k]:body+=h('击败后掉落')+'<div class="mats">'+''.join(ingredient(v,amount) for v,amount in loot[k])+'</div>'
        if i==3:body+=note('为冠冕留一颗星','主手渊鸣之心，副手再拿一颗渊底星，右键[[appraisal_bench]]制成深渊冠冕。')
        body+='<div class="reg">实体名 <code>deepwell:'+k+'</code></div>'
        chapter(k,intro,body,['lantern_berry','venom_spine','lantern_shell','primal_heart'][i],more,'deepwell:'+k+' '+kind+(' BOSS 甲皇 怎么打 首领' if i==3 else ''),parent='bestiary',label=kind)

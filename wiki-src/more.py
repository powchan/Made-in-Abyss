from stations import *
from strata import places

def more():
    for i,key in enumerate(layer_ids):
        k='relic_bed_'+key
        strip='<div class="pairloot">'
        for phase,label,ridx in [('sun','日纹',2*i),('moon','月纹',2*i+1)]:
            strip+='<div class="find"><b>'+label+'　·　'+link(relic_ids[ridx])+'</b><div class="artrow">'+(el('right',15).join(img(key+'_'+phase+str(k),48) for k in range(3)))+'</div></div>'
        strip+='</div>'
        entry(k,'遗物土',places[i]+'中的发掘方块，有日、月两种纹路。',level(i)+'的'+places[i]+'，'+ys(i)+'。每处遗址各有一块日纹土和月纹土。',p('三张纹理分别对应未刷、已刷一次和已刷两次。主手拿原版刷子，间隔约 0.35 秒连刷三次。')+strip+p('完成后获得 1 件未鉴定的遗物和 '+('1' if i==6 else '2')+' 份'+link(supplies[i])+'。直接敲掉土块只能获得 1 枚祈祷陶片。'),key+' dig '+supplies[i],words=places[i]+' 纹路 日纹 月纹')
    for k,source,use,extra in [
        ('prayer_stone','第一层祈祷墓地的石柱。','蓝色纹饰的建筑石材，可以在基地标记纪念墙。','pottery_shard rim'),
        ('engraved_stone','可在多层遗址边缘找到。','自带亮度 2 的装饰方块，纹路适合用来勾勒道路边线。','prayer_stone sun_tile'),
        ('sun_tile','第六层市集地面。','亮度 3，可继续加工成嵌金砖，或制作价值天平。','city value_scale'),
        ('gold_inlay','黄金市集的柱子和第七层钟台的金色十字。','亮度 6 的嵌饰方块，也是唤钟台的材料。','calling_bell city'),
        ('shell_bricks','第五层的盐晶码头。','可作拱门和墙体。每次合成有八块。','sea lantern_shell'),
        ('beacon_lamp','多个遗址的高处可见。','亮度 15 的照明方块，可以用来标记回城路上的平台。','lantern_berry glow_spore'),
        ('salt_rock','第五层码头的台柱旁。','用镐开采可获得 2 至 4 份骸海盐，掉落表中没有精准采集保留盐岩的分支。','sea sea_salt'),
        ('inverted_log','第二层倒悬树的树干和哨所木柱。','用斧头更方便。每块可加工成四块倒悬木板，也能参与原木类合成。','forest inverted_planks'),
        ('inverted_planks','第二层哨所的地板、屋顶和第三层的支架。','可作为木板材料使用，例如制作鉴定台。','inverted_log appraisal_bench')]:
        entry(k,'建材与矿物',use,source,'在生存中可用斧头采集。' if k.startswith('inverted') else '用镐采集。'+('想带回原方块，可以从创造物品栏取用。' if k=='salt_rock' else '可从遗址采回，也能在工作台制作。'),extra)
    for k,place,crop,desc in [
        ('eternal_flower','第一层祈祷墓地和第四层巨杯花圃','一朵永恒香','主手拿花、副手放巨杯露，可以做汤。'),
        ('lantern_bush','第二层倒悬林哨所','两颗提灯果','第二层采摘时有机会引来叶耳兽。'),
        ('cup_bulb','第四层巨杯花圃','一份巨杯露','采露不必带玻璃瓶。')]:
        entry(k,'可种植物','成熟后右键采集，得到'+crop+'。',place+'。打掉植株可带回家移栽。','<div class="artrow">'+img(k+'_bud',56)+'生长中'+el('right')+img(k,56)+'已成熟</div>'+p(desc+'放在有实心顶面的方块上，等待随机刻重新成熟。'),'camp lantern_berry cup_dew')
    entry('lantern_berry','食材','能吃，也可以拿来引诱和喂养叶耳兽。','每次收获成熟提灯果丛可取得 2 颗。','吃下补充 3 点饥饿值。副手拿提灯果，主手拿灯冠甲壳可以烹调灯冠甲壳锅。','leafear lantern_bush shell_chowder')
    for main,off,out,bonus in meals:
        entry(out,'料理','补充 8 点饥饿值，同时提供'+bonus+'。','主手拿'+link(main)+'，副手拿'+(link(off) if off not in vanilla else names[off])+'。用点燃的营火给探窟锅加热，右键放入材料，约 8 秒后主手用空碗盛出。','可在饥饿值已满时食用，适合需要效果时使用。','camp expedition_pot')
    entry('cave_rope','营地设备','可从上往下接长的攀爬绳。','第二层哨所、第三层支架可以找到。也可用线或断崖丝合成。','先在实心方块的底面放第一节。拿着绳子右键任意已有绳段，向下延伸一格。按跳跃上爬、潜行悬停。拆掉顶部支撑时下方绳段会陆续脱落。','camp silk_spindle field')
    entry('glow_spore','特殊方块','临时照明，亮度 14。','用余烬透镜瞄准 22 格内的岩壁右键，在命中面外的空气格产生。','正常约 90 秒后消失，没有物品掉落。需要永久标记时可用引路灯。','ember_lens beacon_lamp')
    entry('appraisal_bench','工作站','鉴定出土遗物，也能制作刻名白笛与深渊冠冕。','工作台可做，第二层的倒悬林哨所中也有一台。',p('主手拿主要材料、副手按表选择，右键鉴定台。鉴定时别误把鸣纹碎片留在副手。')+atbench(),'dig relics white_whistle')
    entry('expedition_pot','工作站','在燃烧的营火正上方烹调三类料理。','用铜锭和铁锭合成。第四层花圃也能找到。',p('主手和副手分别拿下面两种食材，右键放入，正常约 8 秒后用空碗盛取。')+atpot(),'camp')
    entry('value_scale','工作站','第六层用来交易重复遗物与材料的天平。','在第六层黄金市集遗址寻找，也可以带材料合成。',p('站在第六层，主手拿成品遗物，副手空着可出售。主手拿珠，副手指定商品。指定用的物品会保留。')+atscale(),'city exchange')
    entry('mail_box','工作站','在主世界领取寄给本人的包裹。','用纸、铜锭与箱子合成。','主手留空，右键任一收报匣。每次领取一件按抵达时间排序的包裹。收件权跟随收件人，任何人都不能代领。','mail mail_balloon')
    entry('mail_balloon','运输工具','将深渊中的物品送回主世界，最多运 16 件同类货物。','第二层获得叶耳绒后，用纸、线和箱子合成。','主手拿船，副手拿货，头顶留出六格空气，站直右键。对正在潜行的同伴使用可指定收件人，潜行右键空气可重设为自己。一人最多 8 个待收包裹。','mail mail_box')
    entry('calling_bell','工作站','在第七层唤醒鸣渊甲皇的钟台。','可使用天然唤钟台，也可自己制作。','非和平难度下，在第七层主手拿一颗渊底星右键台面。上方留约 3 × 3 × 3 格空间。附近已有活着的甲皇时不能再次召唤。','abyss_emperor vortex wellstar')
    entry('relic_stand','工作站','展示一件图鉴遗物，还能让比较器读出品级。','在第一层取得祈祷陶片和鸣纹碎片后，制作祈祷石再合成。',p('主手拿图鉴遗物右键放入，主手空着右键取回。拆掉展台时里面的遗物会掉落。空台读数为 0，四级、三级、二级、一级、特级依次输出 3、6、9、12、15。')+photo('05-collection','测试用的阶梯式遗物陈列。'),'relics exchange')
    for k in creatures[:3]:
        entry(k+'_spawn_egg','刷怪蛋','生成一只'+names[k]+'。','可在创造模式的来自深渊物品栏找到，生存没有工作台配方。','在合适的地点对方块使用。想在生存中寻找这种生物，请查看'+link(k)+'。',k+' bestiary')
    for k,src,desc,tip,moreids in [
        ('deprivation','第五层上升诅咒触发时出现，持续 7 秒。','测绘仪暂时失去读数。','先站稳休息，等待效果结束。也能使用返照镜。','sea fate_mirror'),
        ('hollowing','第六层触发上升诅咒后持续 30 秒，可叠至三级。','每级使移动速度降低 8%。','严格绝界行下，状态尚在时再次于第六层触发会直接死亡。可以使用返照镜解除。','city field fate_mirror'),
        ('blessing','深渊冠冕施放时，使用者和 12 格内的非旁观玩家均可获得。','持续 30 秒，新增负荷减少 75%。','只影响新增的负荷。效果不会清空此前已经累积的部分。','abyss_crown divert')]:
        entry(k,'状态效果',desc,src,tip,moreids)
    body=filtered('items','筛选名称、掉落或用途',[('all','全部'),('tools','工具'),('materials','材料'),('station','设备'),('gear','装备'),('ruins','遗迹'),('wood','木作'),('stone','建材与矿石'),('food','植物与料理'),('field','遗物土与效果'),('eggs','刷怪蛋')])
    chapter('inventory','服务端有 488 种方块、805 个物品。物品含 479 个方块物品、59 个刷怪蛋和 267 个其他物品。下表合并同名方块与物品，加上 9 种没有独立物品的方块、3 种状态效果和 2 件有模组配方的原版物品，共 819 条。',body,'prayer_stone',keywords='物品一览 方块大全 材料 装备 矿物 状态效果')

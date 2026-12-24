from lib import *

meals=[('eternal_flower','cup_dew','herb_soup','再生 8 秒'),('sea_salt','beef','salt_stew','急迫 90 秒'),('lantern_shell','lantern_berry','shell_chowder','抗性提升 60 秒')]
offers=[('empty','echo_flake',1),('string','cliff_silk',1),('glass_bottle','cup_dew',1),('bone','lantern_shell',2),('prism','life_stone',8)]
def atpot():
    return table('主手/副手/成品/附加效果',[(ingredient(main),ingredient(off),ingredient(result),tip) for main,off,result,tip in meals])
def atbench():
    return table('主手/副手/结果',[(ingredient('sealed_relic'),'空手','与原纹路对应的遗物'),(ingredient('sealed_relic'),ingredient('echo_flake'),'同层另一件遗物'),(ingredient('life_stone'),ingredient('black_whistle'),ingredient('white_whistle')),(ingredient('primal_heart'),ingredient('wellstar'),ingredient('abyss_crown'))])
def atscale():
    return table('主手支付/副手指定/获得物品',[(ingredient('value_pearl',price),ingredient(off),ingredient(result)) for off,result,price in offers])
def stations():
    body=h('探窟绳怎么挂')+p('把第一节放在实心方块的底面。手拿更多[[cave_rope]]右键任意一段，绳索会从最下方接长。贴着绳按跳跃上爬，按住潜行悬停。拆掉顶端支撑，下方绳段会依次脱落。')
    body+=cookcards(['cave_rope','silk_rope'])+h('采集和移栽')+p('下面从左到右分别是生长中、成熟和可收获的物品。对成熟植株右键可以收获并保留植株。想移栽就挖起整株，放在有实心顶面的方块上。重新成熟依靠随机刻，等待时间不固定。')
    body+='<div class="plants">'
    for k,harvest,amount,where in [('eternal_flower','eternal_flower',1,'祈祷墓地、巨杯花圃'),('lantern_bush','lantern_berry',2,'倒悬林哨所'),('cup_bulb','cup_dew',1,'巨杯花圃')]:
        body+=f'<a href="#{k}"><b>'+names[k]+'</b><small>'+where+'</small><div>'+img(k+'_bud',43)+el('right',13)+img(k,43)+el('right',13)+img(harvest,43)+'</div><span>'+names[harvest]+' × '+str(amount)+'</span></a>'
    body+='</div>'+h('把锅架在点燃的营火正上方')+p('双手按表放好材料后，右键[[expedition_pot]]。正常约 8 秒后，主手用空碗盛出。每碗补充 8 点饥饿值，吃饱也能喝。')+atpot()
    body+=note('用红石做一个开饭提示','比较器读取空锅输出 0，炖煮时输出 4，完成后输出 15。若锅里有材料却不冒热气，先检查它正下方的营火是否还亮着。')
    chapter('camp','在安全平台上架锅，留几块地种花，再从崖沿放一根绳。深渊不能用床设重生点，扎营的用处是补给和整理回程。',body,'expedition_pot','expedition_pot leafear mail','做饭 烹饪 营火 食谱 农业 移栽 探窟绳 发光植物')
    body=h('准备两端的设备')+p('在主世界放一只[[mail_box]]，随身带走[[mail_balloon]]。收报匣不需要配对，在主世界换一只也能领取。')+cookcards(['mail_balloon','mail_box'])
    body+=h('寄给自己，或者寄给同伴')+steps(('选收件人','默认寄给自己。想送给同伴，先请对方潜行，再用主手的传报船右键他。整叠船都会记住收件人。要改回自己，潜行右键空气。'),('放飞','在深渊找头顶连续六格是空气的地方。主手拿船、副手放货，站直后右键空气。生存模式每次消耗一艘船，最多带走 16 件同类物品。剩余的留在副手。'),('等待','第一层约 10 秒，每多一层增加 10 秒。寄出后就能离开区块。时间按主世界的游戏刻推进，单人世界关闭期间不会推进。'),('领取','收件人回到主世界，主手留空右键任一收报匣。每次领取最早到达的一件。未到或已领完都会收到提示。'))
    body+=duo(photo('02-together','同伴与门主共用一口井。测试中的第二名玩家使用模拟连接。'),photo('08-mail','重载后，在主世界收报匣领回两枚祈祷陶片。'))
    body+=note('包裹寄不出去时','收件人最多保留 8 个待收包裹。禁止潜影盒、收纳袋、另一艘船、带方块实体数据的物品和过大的物品数据。检查自己是否仍在潜行，以及头顶有没有树叶、绳子或水。','warn')
    chapter('mail','在上行前把最珍贵的东西送走。传报船只运物品，探窟者仍需自己找到返程门。',body,'mail_balloon','mail_box mail_balloon gate','寄件 寄信 物流 包裹 送货 邮箱 收件 多人 联机 队友 收报箱')
    body=photo('layer-6','第六层的黄金市集遗址有价值天平。','panorama')+h('卖掉重复的成品')+p('站在第六层，主手拿一件已鉴定的图鉴遗物，**副手清空**，右键[[value_scale]]。天平会收走该物品，图鉴登记仍在。未鉴定的遗物不能直接换珠。')
    body+=table('品级/换得价值珠/展台比较器/代表遗物',[(cn['deepwell.grade.'+str(g)],5-g,(5-g)*3,link(next(r['key'] for r in relics if r['grade']==g),ic=True)) for g in range(4,-1,-1)])
    body+=h('用副手选购')+p('主手拿价值珠，副手按下表指定商品。每次交易买一件，指定物品不会被消耗。')+atscale()
    body+=note('凑齐八颗珠的办法','第六层的两块遗物土都刷完会拿到 4 颗价值珠。再卖一件重复的一级遗物就有 8 颗。副手拿日轮棱晶，可以换一枚[[life_stone]]。')
    chapter('exchange','价值天平让重复遗物有了新用途。探索第六层时既能卖藏品，也能买材料。站到其他层交易会失败。',body,'value_scale','city life_stone white_whistle relic_stand','买卖 兑换 价格 卖钱 天平商店 价值珠 副手 交易表')
    body=note('怎么读配方','有序合成按格子摆放，可以在能放下的范围内整体平移。无序合成只看材料和数量。点击带颜色的模组材料可以查它的来源。原版物品用文字表示。')
    body+=p('这里收录 869 条通用配方。1.19 系列另有探窟刷配方，工作台同一列从上到下放羽毛、铜锭、木棍。详见[[brush]]。')
    body+=h('合成与加工','869 条通用配方')+filtered('craft-list','查成品或材料，例如铜锭、探窟绳',[('all','全部'),('start','出发'),('supply','营地'),('upgrade','进阶'),('build','建材'),('gear','装备'),('ruins','遗迹'),('cook','烹饪'),('stonecutting','切石'),('ore','烧炼')])
    body+=h('鉴定台')+p('主手拿主材料，副手选用途。生存模式会消耗参与制作的两件材料。')+atbench()
    body+=h('探窟锅')+p('锅下放点燃的营火，双手取料右键，约 8 秒后用空碗盛出。')+atpot()+h('价值天平')+p('在第六层用价值珠交易。副手只负责指定，保留原物品。')+atscale()
    chapter('recipes','查工作台配方、鉴定台刻名、营火料理和价值天平兑换。白笛与深渊冠冕都要在鉴定台制作。',body,'appraisal_bench','dig camp exchange','合成表 配方 工作台 烹饪 鉴定台 天平 交易 怎么做')

from strata import *
def field():
    body=h('站在原地也会受伤吗？')+p('不会触发新的诅咒。系统只记录这段上升中突破旧最高点的那部分高度。来回跳上同一块台阶不会反复计数。原版摔落、溺水、中毒和怪物攻击仍会伤人。')
    body+=steps(('先爬 3.5 格','默认前 3.5 格不累积负荷。继续上升，每多升一格，就按当地的实际力场强度增加负荷。'),('留意 6 点阈值','每满 6 点触发一次，按触发瞬间所在层结算。跨层不会自动清空。比如整段强度稳定在 1.00 时，第一次触发大约在累计上升 9.5 格处。'),('在平台上休息','连续 30 个游戏刻不再刷新最高点，或从最高点下降至少 1.75 格，负荷就会重置。正常速度下约需 1.5 秒，实战可以停两秒再走。'))
    body+=note('清负荷和解状态是两回事','停下来可以清空这段上升的负荷。已经出现的失明、虚弱、成骸化等效果仍要等待结束，或用[[fate_mirror]]解除。')
    body+=h('七层上升惩罚','按默认配置')+table('地层/基础伤害/附带效果',[(level(i),str(damage[i])+' 点',effects[i]) for i in range(7)])
    body+=p('2 点生命值相当于一颗心。表中是单次基础伤害，最终扣血还受原版减伤和受伤间隔影响。创造和旁观模式免疫。')
    body+=h('严格绝界行')+note('默认关闭','若服务器开启 <code>strictLastDive</code>，在第六层成骸化期间再次于第六层触发诅咒，或在第七层触发一次诅咒，角色会直接死亡。普通伤害调为零仍会触发，留魂灯也无法阻止。','warn')
    body+=p('单纯进入第六、七层不会因此死亡。把回程梯的力场导走，分段休息，或者使用[[abyss_crown]]减少负荷，仍然能够沿原路返回。')
    body+=h('分清三种状态')+cards([('deprivation','deprivation','第五层的感官剥夺会暂时遮住仪表'),('hollowing','hollowing','第六层的成骸化可叠加'),('blessing','blessing','冠冕提供的祝福只减缓新增负荷'),('divert','deep_relay','试算自己的回程梯能爬多高')])
    chapter('field','下行没有上升诅咒。回程时，连续爬升的高度与经过的力场共同决定什么时候受罚。',body,'field_meter','settings fate_mirror soul_lamp','上升负荷 上升诅咒 绝界行 即死 死亡 伤害 休息 反胃 虚弱 失明 成骸化 扣血')
    body=h('用两条梯井看懂导流')+p('先选一条常走的竖井，再在旁边挑一个没人用的废洞。把导流锚放在竖梯附近，箭头朝向废洞。青色圈内的原场减弱，红色圈内的力场增强。')
    body+=duo(photo('09-relay-placed','导流锚放在试验平台，箭头指向排放区。'),photo('10-redirect','青圈保护脚下，红圈落在箭头方向 12 格外。'))
    body+=h('试算一段回程梯')
    body+="""
    <div class="lab">
      <div class="lab-controls"><div class="rowloc"><label for="power">保护区原场 <output id="power-num"></output></label><input type="range" id="power" min="0" max="7" step=".05" value="3.2"></div>
      <div class="rowloc"><label for="other">排放区原场 <output id="other-num"></output></label><input type="range" id="other" min="0" max="7" step=".05" value="3.3"></div>
      <label class="selectlab">布置方式<select id="anchor-mode"><option value="0">停用 ／ 红石供能</option><option value="1.55">普通锚 × 1</option><option value="3.1">普通锚 × 2</option><option value="4" selected>深压锚 × 1</option><option value="5.55">深压锚和普通锚各一枚</option><option value="8">深压锚 × 2</option></select></label>
      <label class="ck"><input type="checkbox" id="with-crown">使用深渊冠冕的祝福</label></div>
      <div class="lab-result" aria-live="polite"><div class="transfer"><div class="well"><span>回程梯</span><b id="well-val"></b><small>实际强度</small></div>
        <div class="arr"><span id="lab-shift"></span><div>⟶</div><small>平移 12 格</small></div>
        <div class="well hot"><span>废洞</span><b id="dump-val"></b><small>实际强度</small></div></div>
        <p id="lab-rise"></p><p id="lab-spill"></p></div>
    </div>"""
    body+=p('估算按默认 3.5 格余量和 6 点阈值，从零负荷开始，假定整段读数、覆盖和祝福不变，所有锚朝同一个方向，且没有其他排放流入。首次触发高度约为 **3.5 ＋ 6 ÷ 每格新增负荷**。只要离开覆盖区、跨过强流或祝福到期，就要按实际测绘结果重新判断。')
    body+=h('照着搭一段')+steps(('在竖梯旁挖墙龛','假设竖梯在 X=10、Z=20，锚放在 X=12、Y=220、Z=20，箭头朝东。普通锚覆盖梯子的 Y=210 至 230。梯子所在列的原场会排到 X=22、Z=20。'),('转向并测量','主手空着右键锚，每下顺时针转 90°。主手拿[[field_meter]]右键锚可看边界，右键空气可看力场快照。调整后记得重测。'),('接长保护区','第二枚普通锚放在同列 Y=240，保护区就能接到 Y=250。强流段可以缩短间距，让两枚锚重叠。锚附近有红石信号时会停用，断电才会工作。'))
    body+=table('导流锚/水平半径/上下覆盖/单枚容量/排放距离',[(link('relay',ic=True),'4 格','上下各 10 格','1.55','12 格'),(link('deep_relay',ic=True),'4 格','上下各 15 格','4.00','12 格')])
    body+=note('不能把废洞的危险继续倒走','实际强度等于原场减移出量，再加引入量。锚只移动原场。重叠时容量相加，移出量最多等于原场，按各锚容量分配。两枚锚相互对射仍会收到对方排来的力场。','warn')
    body+=h('实测中的两条梯子')+p('在同一组生存测试中，受保护的梯子爬升 15.05 格后仍有 20 点生命。排放区的梯子爬升约 4.55 格后生命降至 14 点，下降和停留时保持 14 点。具体数值随位置与层级变化。')
    body+=duo(photo('06-clear','保护区 · 爬升后满血。'),photo('07-spill','排放区 · 触发了一次诅咒。'))
    chapter('divert','导流锚能把一部分力场从一条路挪到另一条路。修好梯井后，用测绘仪检查整条路线，尤其是保护区相接的位置。',body,'relay','field field_meter relay deep_relay','力场试算 计算器 排放区 保护区 竖井 回程 梯子 红石 方向 危险 分流')

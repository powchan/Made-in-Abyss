"""Reader-facing page for the portable verification archive. No external assets."""
from bundle import MOD_VERSION

TITLES={
    'migration':'从 2.0.0 读档','upgrade':'在原版世界加装模组','pair':'双人共用旧版锚门','expedition':'探窟与寄送',
    'atlas':'七层图鉴','sites':'遗迹和工坊','loadout':'装备与下落','route':'七处机关与奖励'
}

def album(depths):
    """Every Wiki capture has an explicit label and an ordinary offline PNG link."""
    def strip(label,pairs):
        links=''.join(f'<a href="screenshots/{path}.png" data-frame="{label} · {caption}">{caption}</a>'
                      for path,caption in pairs)
        return f'<div class="roll"><b>{label}</b><div>{links}</div></div>'
    parts=[strip('下潜与回程',[
        ('base/00-compass','主世界使用星之罗盘'),('base/01-arrival','第一层落点'),('pair/02-together','两人在旧版锚门会合'),
        ('base/09-meter','查看测量仪'),('base/11-survey','测绘力场'),('base/10-climb','沿梯子攀爬'),
        ('base/06-strain','上升时受伤'),('base/07-rest','回到梯底休息')])]
    parts.append(strip('发掘与寄送',[
        ('expedition/01-echo','赤笛定位'),('expedition/02-brush','遗物土'),('expedition/03-appraisal','鉴定'),
        ('expedition/05-collection','遗物展台'),('expedition/08-mail','重载后收报')]))
    parts.append(strip('图鉴与装备',[
        ('atlas/journal-0','翻阅生物志'),('atlas/journal-62','查看模型'),('expedition/04-fauna','跨层生物'),
        ('expedition/06-vortex','第七层遗迹'),('expedition/07-vortex-echo','黑笛探测'),('atlas/seven-sets','七层装备')]))
    parts.append(strip('生物志增补',[
        ('atlas/site-fauna-1','二、四、五层的猎食者'),('atlas/site-fauna-2','生骸村商贩'),
        ('atlas/site-fauna-3','龙鬃螺鸩'),('atlas/journal-72','龙鬃螺鸩图鉴'),
        ('atlas/site-fauna-4','赤红裂口蛇'),('atlas/journal-73','赤红裂口蛇图鉴'),
        ('atlas/site-fauna-5','大霞'),('atlas/journal-74','大霞图鉴')]))
    for i,label in enumerate(depths,1):
        parts.append(strip(label,[
            (f'base/layer-{i}','地形'),(f'atlas/hall-{i}','遗迹'),(f'atlas/node-{i}','机关台'),
            (f'atlas/post-{i}','工坊'),(f'atlas/fauna-{i}-1','生物 Ⅰ'),(f'atlas/fauna-{i}-2','生物 Ⅱ'),
            (f'atlas/fauna-{i}-3','生物 Ⅲ'),(f'route/reward-{i}','领取奖励')]))
    parts.append(strip('保存与重开',[
        ('migration/before','2.0.0 升级前'),('migration/after',f'{MOD_VERSION} 升级后'),('migration/return','从旧门返程'),
        ('migration/sealed','用星之罗盘封闭旧门'),
        ('route/backup-prompt','重开提示'),('route/reward-inventory','奖励汇总')]))
    return ''.join(parts)

def page(matrix,checks,micro,paired):
    def row(r):
        prefix='evidence/matrix/'+r['game']+'-'+r['loader']
        api='Fabric API '+r['api'] if r['api'] else '无需 Fabric API'
        return f"""<tr data-platform="{r['loader']}"><td><strong>{r['game']}</strong><small>Java {r['java']}</small></td>
        <td>{r['loader'].capitalize()} {r['loader_version']}<small>{api}</small></td>
        <td><a href="{prefix}-client.json">返程通过</a><small>{r['client_shots']} 张截图</small></td>
        <td><a href="{prefix}-server.json">两次通过</a><small>两份玩家记录</small></td>
        <td><a href="{r['return_image']}">查看返程图</a><small><code>{r['sha256'][:12]}</code></small></td></tr>"""
    def reading(label,ver):
        return f"{paired['medians'][ver][label]/1e6:.3f}"
    def bench(i):
        m=i['scenario']
        label={'stationary':'固定位置','moving':'移动采样','grid_and_vertical':'平面与垂向测绘'}[m]
        b,a=i['before'],i['after']
        return f"""<tr><td>{i['anchors']:,}</td><td>{label}</td><td>{b['median_ns']/1000:.2f} → {a['median_ns']/1000:.2f}</td>
        <td>{b['p95_ns']/1000:.2f} → {a['p95_ns']/1000:.2f}</td><td>{b['median_allocated_bytes']:,.0f} → {a['median_allocated_bytes']:,.0f}</td></tr>"""
    stats=''.join(f'<tr><td>{text}</td><td>{reading(key,"2.0.0")}</td><td>{reading(key,MOD_VERSION)}</td></tr>'
        for key,text in [('firstScanNs','布置或重载后的首次建表'),('query50ns','查询耗时中位数'),('query95ns','查询耗时 P95'),
        ('idle50ns','空闲刻中位数'),('active50ns','查询刻中位数'),('active95ns','查询刻 P95')])
    depth_names=['深渊边缘','诱惑之森','大断层','巨人之杯','亡骸之海','还来之都','最终之涡']
    shots=['base/00-compass','pair/02-together','base/11-survey','base/06-strain','base/07-rest','atlas/seven-sets']
    captions=['手持星之罗盘准备下潜','共用旧版锚门，第二人使用模拟连接','力场测绘','沿梯子上升时受伤','回到梯底休息','七层装备']
    photos=''.join(f'<a href="screenshots/{key}.png"><img loading="lazy" src="screenshots/{key}.png" alt="{label}">{label}</a>' for key,label in zip(shots,captions))
    levels=''.join(f'<a href="screenshots/base/layer-{i+1}.png">{t}</a>' for i,t in enumerate(depth_names))
    scenarios=''.join(f'<li><a href="evidence/{k}/result.json">{TITLES[k]}</a><small>{int(v["screenshots"])} 张截图记录</small></li>' for k,v in checks.items())
    title=f'Made in Abyss · 来自深渊 {MOD_VERSION}'
    shots_n=sum(r['client_shots'] for r in matrix)
    return f"""<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>{title} 实测记录</title>
<style>
*{{box-sizing:border-box}}body{{background:#f7f0de;color:#243934;margin:0;font:16px/1.77 "Microsoft YaHei",sans-serif}}
header{{background:#173933;color:#fff6dd;border-bottom:4px double #b48d4b}}
main,.intro{{width:min(1070px,92%);margin:auto;padding:30px 0}}h1,h2,h3{{font-family:Georgia,"Songti SC",SimSun,serif;line-height:1.35}}
h1{{font-size:clamp(25px,4vw,39px);margin:14px 0}}h2{{margin:36px 0 13px;border-bottom:1px solid #c7ad79;padding-bottom:8px}}header b{{color:#eccd8d;letter-spacing:.14em}}
a{{color:#076355;text-underline-offset:4px}}nav{{display:flex;gap:9px 20px;flex-wrap:wrap}}nav a{{font-weight:600}}.intro p{{margin:4px 0}}
.grid{{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:15px;margin:20px auto}}img{{max-width:100%;display:block;aspect-ratio:16/9;object-fit:contain;background:#152c28;margin-bottom:6px;border:1px solid #b39059}}
.box{{overflow-x:auto;border:1px solid #c9b38d;margin:10px auto}}table{{background:#fffdf6;border-collapse:collapse;width:100%;font-size:14px;text-align:left;font-variant-numeric:tabular-nums}}
th,td{{padding:10px 14px;white-space:nowrap;border-bottom:1px solid #e4d8c0}}th{{background:#dfceab}}tr:nth-child(even){{background:#f9f3e6}}
small{{display:block;color:#65624d;font-size:13px}}ul{{display:grid;grid-template-columns:repeat(auto-fit,minmax(164px,1fr));list-style:none;margin:0;padding:0;gap:14px}}
li{{padding:10px 14px;background:#fffaf0;border-left:3px solid #bb8c46}}button{{font:inherit;padding:5px 15px;background:#fff9eb;color:#28524a;border:1px solid #798674;cursor:pointer}}button[aria-pressed="true"]{{background:#23594e;color:#fff}}footer{{border-top:1px solid #c9b38d;padding-top:17px;margin-top:31px}}
@media(max-width:650px){{body{{font-size:15px}}.grid{{grid-template-columns:repeat(2,minmax(0,1fr))}}td,th{{padding:8px 10px}}}}
details.folio{{margin:16px 0;border:1px solid #c7b48e;background:#fffbf0}}
.folio summary{{padding:12px 16px;color:#195446;cursor:pointer;font-weight:bold}}
.folio p{{margin:3px 16px 15px;font-size:14px}}
.roll{{padding:10px 16px;border-top:1px dashed #cfbe98;display:flex;align-items:baseline;gap:0 16px;flex-wrap:wrap}}
.roll>b{{min-width:105px;color:#503d24;font:700 17px/1.8 "Songti SC",SimSun,serif}}
.roll>div{{display:flex;align-items:center;flex-wrap:wrap;gap:0 20px;max-width:100%}}
.roll a{{white-space:nowrap;padding:4px 0;font-size:15px}}
.roll:focus-within,.roll:hover{{background:#f5eedc}}
dialog{{max-width:min(1340px,97vw);max-height:97vh;padding:0;border:2px solid #cbae73;background:#173933;color:#fff9e8}}
dialog::backdrop{{background:#071613e0}}
dialog .bar{{padding:8px 12px;display:flex;justify-content:space-between;gap:6px 12px;align-items:center;flex-wrap:wrap}}
dialog .bar b{{font-size:16px}}dialog .bar a{{color:#f6d993;font-size:14px}}
dialog .bar button{{font-size:15px;padding:5px 10px;line-height:1.65}}
dialog img{{margin:auto;width:100%;max-height:calc(96vh - 145px);min-height:90px;border:0;background:#0a1c1c}}
@media(max-width:540px){{.roll{{display:block}}.roll>div{{gap:2px 15px}}.roll a{{padding:6px 0}}.bar button{{font-size:14px}}dialog .bar{{padding:6px 8px}}dialog .bar b{{font-size:14px}}}}
.intro h1 span,.intro p span{{white-space:nowrap}}
@media(max-width:540px){{
  .intro h1 span{{display:block}}.intro h1 i,.intro p i:first-of-type{{display:none}}
  .intro p span:first-child{{display:block}}
  .intro p{{margin:12px 0 0}}
}}
</style></head>
<body><header><div class="intro"><b>探窟记录　／　实测报告</b><h1>Made in Abyss<i aria-hidden="true"> · </i><span>来自深渊 {MOD_VERSION}</span></h1>
<p><span>{len(set(r['game'] for r in matrix))} 个 Minecraft Java 版本</span><i aria-hidden="true">　·　</i><span>{len(matrix)} 个成品 JAR</span><i aria-hidden="true">　·　</i><span>{2*len(matrix)} 次独立服启动</span></p></div></header>
<main><nav><a href="#packages">逐包记录</a><a href="#tests">专项回归</a><a href="#load">独立服负载</a><a href="#micro">单次查询</a><a href="matrix.json">完整 SHA-256</a></nav>
<h2>从星之罗盘下潜到原地返程</h2>
<p>玩家在主世界地表使用星之罗盘，抵达深渊第一层。测试程序提供工具，搭好梯子和接水池。玩家在第四层沿梯子持续上升，受到诅咒伤害，松开前进键滑回梯底，休息期间没有继续掉血。随后测试程序恢复玩家生命值，从第一层开始，在生存模式下连续落过六道层界。拍摄各层全景时切换至创造模式，回到第一层后恢复生存模式。最后重启内置服务器，确认玩家能从落点回到自己的出发位置。</p>
<div class="grid">{photos}</div><nav>{levels}</nav>
<details class="folio" id="album"><summary>按地层和项目翻看原图　·　81 张</summary>
<p>收录 Wiki 所用的 68 张实机图和 13 张领奖、读档与升级记录。生物合影和装备展示由测试程序布置。机关例题可对照<a href="evidence/route/puzzles.txt">七次解谜记录</a>。打开图片后可用方向键翻页，按 Esc 关闭。</p>
{album(depth_names)}</details>
<dialog id="reader" aria-labelledby="caption">
<div class="bar"><b id="caption" aria-live="polite"></b><button type="button" id="close" aria-label="关闭原图">关闭</button></div>
<div id="view"></div>
<div class="bar"><button type="button" id="previous">上一张</button><a id="raw" target="_blank" rel="noopener">查看原图</a><button type="button" id="next">下一张</button></div>
</dialog>
<h2 id="packages">逐包记录</h2>
<p>每行对应一份实测文件。点击结果可打开事件记录。每个客户端保留一张返程图，另有专项截图。完整测试共记录 {shots_n} 张常规客户端截图。表格末列显示 SHA-256 前 12 位。</p>
<p>独立服仅监听本机。两次启动使用同一份隔离存档，复查上下两处旧锚的兼容状态，确认它们不再改变力场。罗盘测试为两个玩家 ID 写入同一落点和不同的出发位置，重启后逐一清除返程记录，检查另一人的坐标和公共落点是否仍在。另用两个 ID 检查旧门、图鉴、试炼和邮件。核对 67 个普通图鉴条目、67 种刷怪蛋和 8 个旧存档记录位，并复查新增三种生物的观察与研究记录。离线身份触发的账号服务提示单独计数，未测试在线认证。</p>
<p><a href="evidence/content.json">配方和资源核对</a>覆盖 32 个成品包。按不同游戏版本的格式读取材料、摆法、产物、数量和解锁条件，与 1.20.4 Fabric 的 832 条通用配方逐条比对。同时核对每包 569 张战利品表、48 个原版命名空间下的标签文件、装备修理标签、模型贴图引用和中英文翻译。1.19 系列另有探窟刷的羽毛配方，独立服在实际工作台容器里检查了三列摆法、横排反例和断崖丝配方。</p>
<p>每组测试结束后再读取关服存档。记录中的 <code>closed_world</code> 列出实际保存的维度与七层群系。客户端还核对深渊的罗盘落点和玩家返程位置。独立服复查旧锚保存的朝向和供电标记、探窟记录及遗迹机关进度。原始存档和玩家标识不在报告内。</p>
<p>1.19.2 Forge 测试先等模组数据包载入，再确认创建世界。1.21.3 Forge 53.1.16 提示 <code>forge:bucket_milk</code> 缺少三张贴图。仅保留一个不含资源的标题画面退出工具时也出现了相同提示。<a href="evidence/matrix/1.21.3-forge-client.json">该组合的记录</a>单列这条提示和对照包校验值。</p>
<div id="buttons"><button aria-pressed="true" data-for="all">全部</button> <button aria-pressed="false" data-for="forge">Forge</button> <button aria-pressed="false" data-for="fabric">Fabric</button></div>
<div class="box"><table><thead><tr><th>游戏</th><th>加载器与依赖</th><th>客户端</th><th>独立服</th><th>截图与文件</th></tr></thead><tbody>{''.join(row(r) for r in matrix)}</tbody></table></div>
<h2 id="tests">专项回归 · 1.20.4 Fabric</h2>
<p>以下测试只针对 1.20.4 Fabric。双人测试在隔离世界放置一座旧版锚门。一个真实客户端和一个模拟连接的服务端玩家共用它下潜，分别保存并重进游戏，检查离线保护和同时进门、封门的处理顺序。升级测试另用 2.0.0 从零创建世界，检查旧门返程、旧工具转为星之罗盘和封闭旧门。未测试玩家已有存档、跨游戏版本迁移或大型整合包。</p>
<ul>{scenarios}</ul>
<p><a href="test-names.json">33 项单元测试与 38 项 GameTest</a>　<a href="evidence/route/puzzles.txt">遗迹机关交互</a>　<a href="evidence/loadout/falls.csv">下落对照</a>　<a href="evidence/photos.json">Wiki 实机图校验值</a></p>
<h2 id="load">4,096 枚锚 · 独立服负载</h2><p>四个相邻区块，先放置再关服重载。每轮在 169 个位置与直接计算核对。预热后交替测量 160 个空闲刻和 160 个查询刻。每个查询刻采样 8 个移动点位，每 10 个查询刻附加一次测绘。这里没有接入 8 名玩家。</p>
<p>使用 1.20.4 Fabric 的两个版本按旧、新、新、旧排序，每组两轮。表中是各版本四轮统计值的中位数，单位为毫秒。刻内时间取自服务端事件之间的区间，受负载和 JVM 预热影响。</p>
<div class="box"><table><thead><tr><th>测量项</th><th>2.0.0</th><th>{MOD_VERSION}</th></tr></thead><tbody>{stats}</tbody></table></div>
<nav><a href="performance/dedicated.json">成品包对照数据</a><a href="performance/forge-load.json">Forge 负载</a><a href="performance/fabric-load.json">Fabric 负载</a><a href="performance/forge-clean.json">Forge 无驱动</a><a href="performance/fabric-clean.json">Fabric 无驱动</a></nav>
<h2 id="micro">单次查询 · 基础代码对照</h2>
<p>1.20.4 Fabric GameTest，固定位置、移动采样每轮各 720 次，测绘每轮 240 次，另做一半次数的预热。两个版本各运行两轮，表中按轮次取中位数，箭头左边为 2.0.0，右边为 {MOD_VERSION}。12 组输出均与基线一致。无锚时几项耗时略升，密集区域改善更明显。数据仅描述这台机器的查询，不能直接推算帧率或整服 TPS。</p>
<div class="box"><table><thead><tr><th>锚数</th><th>操作</th><th>中位数 μs</th><th>P95 μs</th><th>分配中位数 B</th></tr></thead><tbody>{''.join(bench(i) for i in micro['measurements'])}</tbody></table></div>
<p><a href="performance/queries.json">查看全部查询数据</a>　<a href="SHA256SUMS.txt">验证报告附件</a></p>
<footer>本报告仅收录隔离测试中的事件摘要及截图。复测命令见仓库的 ports/README.md。请先完整备份存档。</footer></main>
<script>
document.getElementById('buttons').addEventListener('click',event=>{{
  const button=event.target.closest('button')
  if(!button)return
  for(const other of document.querySelectorAll('button[data-for]'))other.setAttribute('aria-pressed',String(other===button))
  for(const row of document.querySelectorAll('[data-platform]'))row.hidden=button.dataset.for!=='all'&&button.dataset.for!==row.dataset.platform
}})
const reader=document.getElementById('reader')
if(typeof reader.showModal==='function'){{
  const photos=Array.from(document.querySelectorAll('#album [data-frame]'))
  const frame=document.createElement('img')
  const raw=document.getElementById('raw')
  let current=0
  function openFrame(index){{
    current=(index+photos.length)%photos.length
    const a=photos[current]
    frame.alt=a.dataset.frame
    frame.src=raw.href=a.href
    document.getElementById('caption').textContent=(current+1)+' / '+photos.length+'　'+frame.alt
    document.getElementById('view').replaceChildren(frame)
    if(!reader.open)reader.showModal()
  }}
  photos.forEach((anchor,i)=>{{
    anchor.setAttribute('aria-haspopup','dialog')
    anchor.addEventListener('click',e=>{{
      if(e.button!==0||e.ctrlKey||e.metaKey||e.shiftKey||e.altKey)return
      e.preventDefault()
      openFrame(i)
    }})
  }})
  document.getElementById('previous').onclick=()=>openFrame(current-1)
  document.getElementById('next').onclick=()=>openFrame(current+1)
  document.getElementById('close').onclick=()=>reader.close()
  reader.onkeydown=e=>{{
    if(e.key==='ArrowLeft'||e.key==='ArrowRight'){{
      e.preventDefault()
      openFrame(current+(e.key==='ArrowLeft'?-1:1))
    }}
  }}
}}
</script></body></html>""".encode('utf8')

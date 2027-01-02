"""Generate a self-contained Chinese field index. Use --check for a read-only comparison."""
import argparse
import base64
import csv
from html import escape
import json
from pathlib import Path
import re

from guide.names import RELICS, TERMS

ROOT = Path(__file__).resolve().parents[1]
TABLE = ROOT / "docs/registry-audit.tsv"
REVIEW = ROOT / "docs/canon-review.md"
OUT = ROOT / "review/探窟纪行/设定对照.html"
FIELDS = "分类 ID 中文名 英文名 适用层或来源层 是否停用 机制与取得条件 来源类别 原作对应置信度 原作依据或核对范围 原作差距与后续建议 项目证据 版本范围".split()
DIGITS = "一二三四五六七"
ROMAN = ("Ⅰ","Ⅱ","Ⅲ","Ⅳ","Ⅴ","Ⅵ","Ⅶ")


def layers(area):
    """Index by provenance, without mistaking 深渊七层 (all) for the seventh layer."""
    if area in ("深渊七层","主世界及七层","深渊至主世界"):
        return "1234567*" + ("0" if "主世界" in area else "")
    groups = set()
    if "主世界" in area:
        groups.add("0")
    for i, num in enumerate(DIGITS, 1):
        if num in area:
            groups.add(str(i))
            if num + "层起" in area or num + "至七层" in area:
                groups.update(str(j) for j in range(i, 8))
    # Include the inner levels as well as both ends of spans like 一至四层.
    for lo,hi in re.findall(r"([一二三四五六七])(?:层)?至([一二三四五六七])层",area):
        groups.update(str(j+1) for j in range(DIGITS.index(lo),DIGITS.index(hi)+1))
    if not groups or "通用" in area or "跨维度" in area:
        groups.add("*")
    return "".join(sorted(groups))


def verdict(row):
    status, source, certainty, gap = row[5], row[7], row[8], row[10]
    if status in ("是","旧用途停用") or "旧版兼容" in source:
        return "old"
    if re.search(r"待核|待查|尚待确认|待正文|仍需核对", source + certainty + gap):
        return "todo"
    if "题材对应" in source or "有依据" in source or "原作对应" in source:
        return "basis"
    return "game"


def inline(text):
    def link(m):
        title, url = m.groups()
        if url.startswith("https://"):
            return f'<a href="{url}" target="_blank" rel="noopener noreferrer">{title}↗</a>'
        if url == "scale/README.md":
            return f'<a href="七层探窟手记.html#cutaway/bridge">{title}</a>'
        if url == "registry-audit.tsv":
            return f'<a href="#index">{title}</a>'
        raise ValueError(f"Missing offline route for {url}")
    s = re.sub(r"\[([^\]]+)\]\(([^)]+)\)", link, escape(text))
    s = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", s)
    return re.sub(r"\x60([^\x60]+)\x60", r"<code>\1</code>", s)


# Notes, unlike registered blocks, may cover more than one layer. Tag the
# passages that do not start with a layer number (interviews, tables and
# book notes) by subject. Never infer a layer just from a chapter number.
NOTE_SECTIONS = {
    "第一话能直接看见什么": "1", "从卷一的小图找回游戏里对应的东西": "1",
    "在一层听声音、看路标": "1", "第九话那锅汤，为什么最后才放香草": "1",
    "出了村，往哪边走": "6", "为什么在村里得先问对方想要什么": "6",
    "仍能离村的人和留在村里的人": "6", "一层还会不会打不过": "1",
    "铜线会不会走到一半被岩壁挡住": "6", "高度试验和正式存档": "1234567*",
    "地标会不会压住遗物土": "1234567*", "井心会不会随着人移动": "1234567*",
    "为什么罗盘指着井心，绳子却会停": "1234567*", "鉴定台上的十四件遗物": "1234567*",
}
BOOK_SECTIONS = {
    1:"01", 2:"12", 3:"234", 4:"456", 5:"5", 6:"56", 7:"6", 8:"6", 9:"6",
    10:"6", 11:"6", 12:"6", 13:"7", 14:"7", 15:"67",
}


def note_scope(heading, label, text):
    if heading == "逐卷查阅记录":
        book = re.match(r"\[第 (\d+) 卷", text)
        return BOOK_SECTIONS.get(int(book[1]), "*") if book else "*"
    if heading == "规则与冲突":
        return {"价值与村落":"6", "叙事与时间":"6", "世界与入口":"01234567*"}.get(label, "1234567*")
    if text[:2] in (ch+"层" for ch in DIGITS):
        return str(DIGITS.index(text[0])+1)
    return NOTE_SECTIONS.get(heading, "*")


def read_notes():
    notes, levels, heading = [], [], "范围与来源"
    code = False
    columns = None
    for line in REVIEW.read_text(encoding="utf-8-sig").splitlines():
        line = line.strip()
        if line.startswith("```"):
            code = not code
            continue
        if not line.startswith("|"):
            columns = None
        if code or line.startswith("要重跑") or not line or line.startswith("# "):
            continue
        if line.startswith("## "):
            heading = line[3:]
            continue
        if line.startswith("### "):
            heading = line[4:]
            continue
        # Reviewers can mark multi-layer passages without putting metadata
        # into the visible text of the Markdown document or its search index.
        tag = re.search(r" <!-- layers=([0-7*]+) -->$", line)
        if tag:
            line = line[:tag.start()]
        elif "<!-- layers" in line:
            raise ValueError(f"Invalid note layer tag in {heading}")
        label, text, scope = heading, line.removeprefix("- "), tag[1] if tag else ""
        if line.startswith("|"):
            parts = [s.strip() for s in line.strip("|").split("|")]
            if columns is None:
                columns = parts
                continue
            if not parts[0].strip("-: "):
                continue
            if len(parts) != len(columns):
                raise ValueError(f"Column count in {heading}")
            if len(parts) == 3 and parts[0][0] in DIGITS:
                num, name, depth = re.split(r"\s*·\s*|，", parts[0], maxsplit=2)
                if num != DIGITS[len(levels)]:
                    raise ValueError("Check layer order in canon-review.md")
                levels.append([name,depth,inline(parts[1]),inline(parts[2])])
                scope = str(len(levels))
                label, text = name + " · " + depth, parts[1]+" "+parts[2]
            elif columns[0] == "对照":
                label = parts[0]
                text = f"每个种子查到 {parts[1]} 个井心。12,288 次外围查询中，{parts[2]} 次指向另一座井。中央缺井 {parts[3]} 次。"
            elif columns[0] == "装备":
                scope = "1"
                label = parts[0]
                text = f"生命值从 {parts[1]} 降到 {parts[2]}，一次反击损失 {parts[3]} 点。"
            elif columns[0] == "核对项":
                label, text = parts
            elif columns[0].startswith("2 × 2"):
                label = columns[0]
                text = "，".join(f"半径 {k} 格有 {v} 个世界" for k,v in zip(columns[1:],parts[1:]))+"。"
            else:
                label = (heading+" · "+parts[0]) if columns[0]!="试阅位置" else "首卷试阅第 "+parts[0]+" 处"
                text = "。".join(k+"　"+v for k,v in zip(columns[1:],parts[1:]))+"。"
        if not scope:
            scope = note_scope(heading,label,text)
        notes.append([label, inline(text), scope, text,
                      bool(re.search(r"待核|待查|未确认|需核|未给出|需要对照|还不能|不足以", text))])
    if len(levels)!=7:
        raise ValueError("Need one reference paragraph per layer")
    return levels,notes


def read_rows():
    with TABLE.open(encoding="utf-8-sig",newline="") as f:
        reader = csv.reader(f,delimiter="\t")
        if next(reader)!=FIELDS:
            raise ValueError("Unexpected audit columns")
        rows = []
        keys = set()
        for n,row in enumerate(reader,2):
            key = tuple(row[:2])
            if len(row)!=len(FIELDS) or not all(row) or key in keys:
                raise ValueError(f"Incomplete or duplicate record on line {n}")
            keys.add(key)
            rows.append(row+[layers(row[4]),verdict(row)])
    if not rows:
        raise ValueError("Empty registry ledger")
    return rows


PAGE = r"""<!doctype html>
<html lang="zh-CN"><head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="color-scheme" content="light">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data:; base-uri 'none'; form-action 'none'">
<title>设定对照 · 来自深渊</title>
<style>
:root{--ink:#243b48;--grey:#48606a;--mist:#d7e4e8;--red:#933f38;--paper:#fffefa;--edge:#c5d0d0;--serif:Georgia,"Songti SC",SimSun,serif}
*{box-sizing:border-box}
body{margin:0;background:#fdfcf9;color:var(--ink);font:16px/1.7 system-ui,"Microsoft YaHei",sans-serif}
main,header,footer{width:min(1100px,92%);margin:auto}
a{color:#1d568a;text-decoration:none}a:hover{color:#8a2e29;text-decoration:underline;text-underline-offset:3px}
button,select,input{font:inherit;color:inherit;background:var(--paper);border:1px solid #afbec1;border-radius:2px;min-height:44px;padding:7px 12px;max-width:100%;min-width:0}
button,select,summary{cursor:pointer;touch-action:manipulation}
button:hover,summary:hover{background:#e8efef}
button[aria-pressed=true]{background:var(--ink);color:white;border-color:var(--ink)}
button:disabled{opacity:.46;cursor:default}
:focus-visible{outline:3px solid #a74139;outline-offset:3px}
.morning{background:linear-gradient(90deg,#102839da,transparent 80%),url("data:image/jpeg;base64,__RIM__") center 45% / cover}
header{padding:26px 0}
.top,.tabs>div{display:flex;align-items:center}
.top{justify-content:space-between;gap:10px}
.top a{color:white;text-decoration:none}
.top a:hover{text-decoration:underline}
.wordmark{font:700 clamp(1.43rem,3vw,2rem) var(--serif);letter-spacing:.04em;text-shadow:0 1px 2px #213848}
#return{background:#ad3e38;font-size:.9rem;padding:.36rem .78rem;border:1px solid #913330}
.tabs{background:#ecf3f6;border-bottom:1px solid #a6b9c0}
.tabs>div{width:min(1100px,92%);margin:auto;flex-wrap:wrap}
.tabs a{font-size:.92rem;line-height:1.5;padding:.7rem .86rem;border-top:3px solid transparent}
.tabs a[aria-current]{color:var(--ink);border-color:#ad3e38;background:var(--paper)}
h1,h2,h3{font-family:var(--serif);line-height:1.33;margin:0}
h1,h2{border-bottom:1px solid #94acb8;padding-bottom:.24rem}
h1{margin:1.3rem 0 .8rem;font-size:clamp(1.65rem,2.4vw,2rem)}
p{margin:.51em 0}
small,.small,label{font-size:.89rem;color:var(--grey)}
h2{font-size:1.38rem;margin-bottom:14px}
section{margin:29px 0}
#choose{display:grid;grid-template-columns:repeat(7,1fr);gap:7px}
#choose button{display:flex;flex-direction:column;align-items:start;padding:10px 12px;font-weight:600}
#choose b{font:600 1rem var(--serif);color:var(--red)}
#choose button[aria-pressed=true] b{color:#ffcfb4}
#summary{margin-top:13px}
.note{background:#e7eff0;border-left:4px solid #6d8893;padding:14px 19px;border-radius:2px}
.pair{display:grid;grid-template-columns:1fr 1fr;gap:26px;margin-top:8px}
.note h3{font-size:1.13rem}.note strong{color:var(--red)}
#inputs{display:grid;gap:12px;grid-template-columns:minmax(220px,1.8fr) 1fr 1fr 1fr auto;align-items:end}
label{display:block}input,select{display:block;width:100%;font-size:1rem;color:var(--ink);margin-top:5px;height:47px}
#clear{background:var(--red);color:white;border-color:var(--red);height:47px}
#hits{scroll-margin-top:1rem}
#backToEntry{display:block;width:100%;padding:.4rem 0;line-height:1.6;font-weight:600;scroll-margin-top:1rem}
#backToEntry[hidden]{display:none}
dd a{display:inline-block;margin-right:.9em;line-height:1.9}
dd a:last-child{margin-right:0}
.bar,.pager{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:9px;margin:18px 0 9px}
.bar strong{font-size:1.08rem}
.pager{justify-content:center;gap:16px}
#list{background:var(--paper);border:1px solid var(--edge);border-radius:2px;overflow:hidden}
details+details{border-top:1px solid var(--edge)}
summary{list-style:none;display:grid;align-items:center;grid-template-columns:minmax(0,1.65fr) minmax(0,.85fr) minmax(0,.74fr) minmax(0,.64fr) 20px;gap:12px;padding:14px 17px}
summary::-webkit-details-marker{display:none}
summary:after{content:"＋";color:var(--red);font-size:1.25rem}
details[open] summary:after{content:"−"}
details[open] summary{background:#e5edef}
summary span,dd,code,.ref{overflow-wrap:anywhere;min-width:0}
summary strong{display:block;line-height:1.4}
code{font-size:.85rem;color:var(--grey)}
.badge{background:#edf0ec;color:#40565b;font-size:.84rem;font-weight:600;padding:3px 9px;border-radius:2px;width:fit-content}
.basis{background:#dcebf1;color:#234b60}
.todo{color:#843931;background:#f5e2d8}
.old{background:#e7e2df;color:#684c49}
dl{padding:15px 19px 20px;display:grid;grid-template-columns:9rem minmax(0,1fr);gap:8px;margin:0}
dd{margin:0}dt{color:var(--grey);font-size:.92rem}dt:last-of-type,dd:last-child{padding-bottom:2px}
.ref{border-left:3px solid #afbec1;padding:3px 17px;margin:18px 0}
.ref h3{font-size:1.05rem}.ref p{margin:.2em 0}
#refs{margin-top:18px}#refs summary{display:flex;justify-content:space-between;background:#dfe9eb;font-weight:bold;border-radius:2px}
footer{border-top:1px solid var(--edge);margin-top:36px;padding:21px 0 35px;display:flex;gap:16px;flex-wrap:wrap;justify-content:space-between}
[hidden]{display:none!important}
@media(max-width:900px){#inputs{grid-template-columns:1fr 1fr 1fr auto}#inputs label:first-child{grid-column:1/-1}
#choose{grid-template-columns:repeat(4,1fr)}#choose button{flex-direction:row;align-items:center;gap:8px}}
@media(max-width:620px){header{padding:17px 0}.tabs a{padding:.7rem .43rem;font-size:.82rem}#return{font-size:.84rem}
h1{margin-top:22px}h2{font-size:1.23rem}#choose{grid-template-columns:1fr 1fr}#choose button{padding:8px 10px}
#inputs{grid-template-columns:1fr 1fr;gap:8px}select{padding:5px}section{margin-top:23px}
.pair{display:block}.pair>div+div{margin-top:10px}
summary{grid-template-columns:minmax(0,1fr) auto auto;gap:5px 9px;padding:12px}
summary span:first-child{grid-column:1/3}summary:after{grid-column:3;grid-row:1}
summary .badge{grid-column:2/4}summary .area{grid-column:1/-1;grid-row:2}
dl{grid-template-columns:1fr;padding:12px;gap:0}dt{font-weight:600}dd{margin-bottom:9px}
.pager{gap:7px}.pager button{padding:6px 9px}}
</style></head>
<body id="top">
<div class="morning"><header><div class="top">
<a class="wordmark" href="七层探窟手记.html">来自深渊 Wiki</a>
<a id="return" href="七层探窟手记.html">返回 Wiki</a></div></header></div>
<nav class="tabs" aria-label="常用页面"><div><a href="七层探窟手记.html">首页</a>
<a href="七层探窟手记.html#tutorial">教程</a><a href="七层探窟手记.html#recipes">配方</a>
<a href="七层探窟手记.html#changelog">更新日志</a><a aria-current="page" href="#top">设定对照</a></div></nav>
<main>
<h1>设定对照</h1>
<p>本页按地层和名称对照《来自深渊》的原作资料与模组设定。引用范围包括出版方资料、动画官网、访谈及读者整理。未能直接核实的细节标为“细节待核”。</p>
<p class="small">涉及原作后续情节。资料摘要可离线查阅，访问外部来源需要联网。</p>
<section aria-labelledby="layerTitle"><h2 id="layerTitle">七层地理</h2>
<div id="choose"></div><div id="summary"></div></section>
<section id="index"><h2>查找条目</h2>
<div id="inputs">
<label>全文或 ID<input type="search" id="term" placeholder="如 大云霞、リュウサザイ" autocomplete="off"></label>
<label>适用层或来源层<select id="zone"><option value="">全部层级</option></select></label>
<label>资源种类<select id="kind"><option value="">全部种类</option></select></label>
<label>核对结论<select id="state"><option value="">全部结论</option><option value="basis">原作有据</option><option value="game">游戏设计</option><option value="todo">细节待核</option><option value="old">旧档兼容</option><option value="rare">取得受限</option></select></label>
<button id="clear">清空条件</button></div>
<p class="small">“原作有据”表示该题材有可查的出处。分布、数值与操作方法可能经过改编，详见各条目的“与原作的差别”。</p>
<div id="hits" class="bar"><a id="backToEntry" hidden href="七层探窟手记.html">返回条目</a><strong id="count" role="status"></strong><a id="jump" href="#refs">阅读核对笔记</a></div>
<div id="list"></div>
<div class="pager" id="pager"><button id="prev">上一页</button><span id="page"></span><button id="next">下一页</button></div>
<details id="refs"><summary id="refTitle">核对笔记与出处</summary><div id="notes"></div></details>
<p class="small" id="scope"></p>
<noscript>请在浏览器中允许本地脚本，以便查看随页面保存的资料。</noscript>
</section></main>
<footer><a href="七层探窟手记.html">Wiki 首页</a><small>来自深渊 · 非官方同人模组</small><a href="#top">回到页首 ↑</a></footer>
<script id="data" type="application/json">__PAYLOAD__</script>
<script>
'use strict';
const el = id => document.getElementById(id);
const {rows,notes,levels,roman,terms,relics,volumes} = JSON.parse(el('data').textContent);
const labels = {basis:'原作有据',game:'游戏设计',todo:'细节待核',old:'旧档兼容'};
const stateText = {'是':'已停用','否':'现役','限制取得':'取得受限','旧用途停用':'仅旧用途停用'};
const norm = v => v.normalize('NFKC').toLowerCase();
const esc = s => String(s).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;');
const byName = r => (r[0]==='生物'||r[0]==='物品') ? (terms[r[1].split(':')[1]] || []) : [];
const corpus = rows.map(r=>norm([...r.slice(0,13),...byName(r),labels[r[14]],stateText[r[5]]].join(' ')));
const referenceCorpus = notes.map(n=>norm(n[0]+' '+n[3]));
const limit = 20;
let page = 0, matches = [], matchesNotes = [];
function collect(q,z,k,s){
  const words = norm(q.trim()).split(/\s+/).filter(Boolean);
  const full = norm(q.trim());
  const docMatches = [], exact = [], others = [], named = [];
  const accepts = text => words.every(w=>text.includes(w));
  rows.forEach((r,i)=>{
    if(z && !r[13].includes(z))return;
    if(k && r[0]!==k)return;
    if(s && (s==='rare' ? r[5]!=='限制取得' : s!==r[14]))return;
    if(!accepts(corpus[i]))return;
    if(full && [r[1],r[1].split(':').pop(),r[2],r[3],...byName(r)].some(v=>norm(v)===full))exact.push(i);
    else if(full && accepts(norm(r[1]+' '+r[2]+' '+r[3])))named.push(i);
    else others.push(i);
  });
  notes.forEach((r,i)=>{
    if(z && !r[2].includes(z))return;
    if(s==='todo'&&!r[4])return;
    if(s==='old'&&!/旧|存档|兼容/.test(referenceCorpus[i]))return;
    if(s==='basis'&&!r[1].includes('https://'))return;
    if(s==='game'&&!/游戏|模组|改编|简化/.test(referenceCorpus[i]))return;
    if(s==='rare'&&!/取得|材料|旧猎手/.test(referenceCorpus[i]))return;
    if(accepts(referenceCorpus[i]))docMatches.push(i);
  });
  // The legacy drill deliberately has the same localised names. Prefer active
  // entries for a name search and keep the original ID searchable on its own.
  exact.sort((a,b)=>Number(rows[a][14]==='old')-Number(rows[b][14]==='old'));
  return [exact.concat(named,others),docMatches];
}
function sourceText(raw){
  const urls = raw.match(/https:\/\/[a-zA-Z0-9./?_=&#%:-]+/g)||[];
  if(!urls.length)return '见本页核对笔记。项目资料未列出可直接对应的原作出处。';
  return urls.map(url=>{
    const u = new URL(url);
    const episode=/^\/(story\/)?story(\d+)\.html$/.exec(u.pathname);
    const names = {
      'www.ching-win.com.tw':u.pathname==='/reader/main.html'?'青文首卷试阅':'青文出版',
      'newsdig.tbs.co.jp':'山阴放送作者访谈',
      'hamivideo.hinet.net':'台版第二季简介','www.myvideo.net.tw':'台版电影简介',
      'www.time12345678.com':'遗物图鉴笔记','zundad.com':'遗物分级整理','anime-drama.jp':'分集回顾',
      'nika100th.com':'生物资料整理','asianboogie.com':'分层笔记','animedeeply.com':'对白整理',
      'nico25eigo.com':u.pathname.includes('abyss-06')?'书信整理':'剧场版观后笔记',
      'anicobin.ldblog.jp':'动画观后笔记','mouhitotunosekai77.blog.fc2.com':'埋葬遗迹整理',
      'www.youtube.com':'视频目录 3 分 53 秒'
    };
    let title=names[u.hostname]||u.hostname;
    if (u.hostname==='miabyss.com') {
      title=episode ? '动画第'+(episode[1]?'二':'一')+'季第 '+Number(episode[2])+' 话' :
        u.pathname.endsWith('/qa01.pdf') ? '作者答问第 '+u.hash.replace('#page=','')+' 页' :
        u.pathname.endsWith('/comics.html') ? '动画官网卷介' :
        u.pathname.endsWith('/event09.html') ? '动画官网活动页' :
        u.pathname.endsWith('/2nd_chara05.html') ? '动画第二季人物页' : '剧场版人物介绍';
    }
    if (u.hostname==='www.takeshobo.co.jp') {
      title=volumes[url] ? '竹书房第 '+volumes[url]+' 卷' : '竹书房七层指南';
    }
    return '<a target="_blank" rel="noopener noreferrer" href="'+esc(url)+'">'+
           esc(title)+' ↗</a>';
  }).join('');
}
function record(i){
  const r=rows[i];
  const [type,id,name,en,zone,disabled,rule,source,confidence,refs,delta,file,version,,verdict]=r;
  const label = labels[verdict];
  const findings = {
    '模组设计':'模组原创设定，尚未找到直接对应的原作记载。',
    '旧版兼容':'仅为兼容旧存档保留。',
    '题材对应，机制改编':'原作有相关记载。游戏里的操作和数值经过改编。',
    '二手资料，机制改编':'依据读者整理，尚待原文核对。',
    '仅有检索线索':'目前只找到一条检索线索，物种和栖息地还有待核实。'
  };
  const usage = version==='基础数据' ? stateText[disabled] : stateText[disabled]+' · '+version;
  const notes = [
    ['游戏中的作用',esc(rule.replace(/^按栖息地出现 · /,''))],['与原作的差别',esc(delta)],
    ['核对结论',esc(findings[source]||confidence)],
    ['依据',sourceText(refs)],['使用状态',esc(usage)],
    ['英文名和检索词',esc([en,...byName(r)].join(' · '))],['项目文件','<code>'+esc(file)+'</code>']
  ];
  const restriction = disabled==='限制取得' ? ' · 取得受限' : '';
  return '<details><summary><span><strong>'+esc(name)+'</strong><code>'+esc(id)+'</code></span>'+
         '<span class="area small">'+esc(zone)+'</span><span class="small">'+esc(type+restriction)+'</span>'+
         '<span class="badge '+verdict+'">'+label+'</span></summary><dl>'+
         notes.map(([key,v])=>'<dt>'+key+'</dt><dd>'+v+'</dd>').join('')+'</dl></details>';
}
function draw(){
  const pages = Math.ceil(matches.length/limit);
  const subset = matches.slice(page*limit,(page+1)*limit);
  el('count').textContent = '资源记录 '+matches.length.toLocaleString('zh-CN')+' 条';
  el('list').innerHTML = subset.length ? subset.map(record).join('') :
    '<div style="padding:16px">'+(matchesNotes.length ?
       '仅在下方的核对笔记中找到匹配内容。' :
       '未找到匹配项。可缩短检索词或清空筛选条件。')+'</div>';
  el('pager').hidden = pages<=1;
  el('prev').disabled = page===0;
  el('next').disabled = page+1>=pages;
  el('page').textContent = '第 '+(page+1)+' / '+pages+' 页';
}
function locationInfo(z){
  Array.from(el('choose').children).forEach((btn,i)=>{
    btn.setAttribute('aria-pressed',String(i+1===Number(z)));
  });
  const layer = levels[Number(z)-1];
  el('summary').innerHTML = layer ?
    '<div class="note"><h3>'+esc(layer[0])+' · '+esc(layer[1])+
    '</h3><div class="pair"><div><strong>原作资料</strong><p>'+layer[2]+
    '</p></div><div><strong>模组设定</strong><p>'+layer[3]+'</p></div></div></div>' :
    '<div class="small">选择一层可查看原作环境和游戏内的对应设定，再次选择则显示全部。原作深度以米计，游戏中每层高96格。</div>';
}
function refresh(pin=null){
  const z=el('zone').value;
  if(!Array.isArray(pin)) {
    el('backToEntry').hidden=true;
    el('return').textContent='返回 Wiki';
    el('return').setAttribute('href',homeURL);
  }
  [matches,matchesNotes] = collect(el('term').value,z,el('kind').value,el('state').value);
  if (Array.isArray(pin)) {
    const target = matches.indexOf(rows.indexOf(pin));
    if (target>0) matches.unshift(...matches.splice(target,1));
  }
  locationInfo(z);
  page=0;
  draw();
  const noteCount = matchesNotes.length;
  el('refTitle').textContent = '核对笔记与出处 · '+noteCount+' 条';
  el('notes').innerHTML = '<p class="small">笔记按关键词、层级和结论查找，不受资源种类限制。</p>'+
    matchesNotes.map(i=>'<article class="ref"><h3>'+esc(notes[i][0])+'</h3><p>'+notes[i][1]+'</p></article>').join('');
  el('jump').hidden = el('refs').hidden = !noteCount;
  el('jump').textContent = '核对笔记 '+noteCount+' 条 ↓';
  if(!matches.length && noteCount)el('refs').open=true;
}
function turn(delta){
  page=Math.max(0,Math.min(page+delta,Math.ceil(matches.length/limit)-1));
  draw();
  el('hits').scrollIntoView({block:'start'});
  el('count').focus({preventScroll:true});
}
levels.forEach(([name],i)=>{
  const n=String(i+1);
  const b=document.createElement('button');
  b.innerHTML='<b>'+roman[i]+'</b>'+esc(name);
  b.setAttribute('aria-controls','summary list');
  b.onclick=()=>{el('zone').value=el('zone').value===n?'':n; refresh();};
  el('choose').append(b);
  el('zone').add(new Option(roman[i]+' '+name,n));
});
el('zone').add(new Option('主世界','0'));
el('zone').add(new Option('通用或未分层','*'));
const categories=Array.from(new Set(rows.map(r=>r[0])));
for(const kind of categories)el('kind').add(new Option(kind,kind));
el('count').tabIndex=-1;
el('scope').textContent='本表共 '+rows.length.toLocaleString('zh-CN')+
  ' 条记录。方块、对应的物品、配方、解锁条件及掉落物分项统计。';
el('prev').onclick=()=>turn(-1);
el('next').onclick=()=>turn(1);
el('jump').onclick=()=>{el('refs').open=true;};
el('clear').onclick=()=>{
  for(const id of ['term','zone','kind','state'])el(id).value='';
  el('refs').open=false;
  refresh();
  el('term').focus();
};
for(const id of ['zone','kind','state'])el(id).onchange=refresh;
el('term').oninput=refresh;
// Each link has the same fragment on both sides. Avoid query strings so this
// works from the extracted offline pack as well as on GitHub Pages.
const homeURL = el('return').getAttribute('href');
function openEntry(fragment){
  const path = /^#(life|finds|blocks|items)\/([a-z0-9_]+)$/.exec(fragment);
  if(!path || (path[1]==='finds' && !relics.includes(path[2])))return false;
  const name={life:'生物', finds:'遗物', blocks:'方块', items:'物品'}[path[1]];
  const kind=path[1]==='finds'?'物品':path[1]==='items' && path[2]==='brush'?'旧版附加物品':name;
  const item=rows.find(r=>r[0]===kind && r[1]==='deepwell:'+path[2] &&
      (r[5]==='否' || (kind!=='生物' && r[5]==='限制取得')));
  if(!item || (path[1]==='items' && rows.some(r=>r[0]==='方块' && r[1]===item[1])))return false;
  el('term').value=item[2];
  el('kind').value=kind;
  el('state').value=el('zone').value='';
  el('return').setAttribute('href',homeURL+fragment);
  el('return').textContent='返回 Wiki';
  el('backToEntry').setAttribute('href',homeURL+fragment);
  el('backToEntry').textContent='← '+name+' · '+item[2];
  el('backToEntry').hidden=false;
  refresh(item);
  if(rows[matches[0]]!==item)return false;
  const row=el('list').firstElementChild;
  row.open=true;
  el('refs').open=matchesNotes.length>0;
  const title=row.querySelector('summary');
  title.focus({preventScroll:true});
  el('hits').scrollIntoView({block:'start'});
  return true;
}
window.addEventListener('hashchange',()=>openEntry(location.hash));
if(!openEntry(location.hash))refresh();
</script>
</body></html>
"""


def build():
    levels, notes = read_notes()
    rows = read_rows()
    volumes = {url:n for n,url in re.findall(
        r"\[第 (\d+) 卷\]\((https://www\.takeshobo\.co\.jp/book/[^)]+)\)",REVIEW.read_text("utf8"))}
    payload = json.dumps(dict(levels=levels,notes=notes,rows=rows,roman=ROMAN,terms=TERMS,relics=RELICS,volumes=volumes),
                         ensure_ascii=False,separators=(",",":")).replace("<",r"\u003c")
    cover = base64.b64encode((ROOT/"wiki-src/art/rim.jpg").read_bytes()).decode("ascii")
    page = PAGE.replace("__RIM__",cover).replace("__PAYLOAD__",payload)
    if page.count("</script>") != 2 or len(notes) < 7:
        raise ValueError("Malformed offline index")
    print(f"{len(levels)} layers, {len(notes)} notes, {len(rows)} resource records")
    return page.encode("utf-8")


if __name__=="__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check",action="store_true",help="compare existing HTML with current sources")
    opts = parser.parse_args()
    content = build()
    if opts.check:
        if not OUT.is_file() or OUT.read_bytes()!=content:
            raise SystemExit("Index is stale. Regenerate with python -X utf8 tools/canon_index.py")
    else:
        OUT.parent.mkdir(parents=True,exist_ok=True)
        OUT.write_bytes(content)

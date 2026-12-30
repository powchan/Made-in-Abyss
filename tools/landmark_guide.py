"""Generate the illustrated guide for file:// and GitHub Pages from the same notes.

python -X utf8 tools/landmark_guide.py --packages --web
The optional web copy has a separate, fingerprinted image directory. The
offline books embed their illustrations, formulae and route information.
"""
import argparse
import base64
import hashlib
import json
import re
import zipfile
from html import escape
from pathlib import Path

import canon_index
from guide import packing
from guide.sightings import LOOKOUTS
from guide.names import RELICS, TERMS
from guide.changes import history_for
from guide.routes import BOOK, LAYERS, NAMES, ROMAN, ICONS, STOPS

ROOT = Path(__file__).resolve().parents[1]
VERSION = re.search(r"(?m)^mod_version=(.+)$", (ROOT/"gradle.properties").read_text("utf8"))[1].strip()
DEST = ROOT/"review/探窟纪行"
WEB = DEST/"网页"
ART = ROOT/"src/main/resources/assets/deepwell"
SRC = ROOT/"tools/guide"
MEDIA = ROOT/"docs/field"
CAPTURES = json.loads((MEDIA/"manifest.json").read_bytes())
JOURNAL = json.loads((MEDIA/"journal/manifest.json").read_bytes())
LANG = json.loads((ART/"lang/zh_cn.json").read_bytes())
REPO = "https://github.com/powchan/Made-in-Abyss"
TAG = REPO + "/releases/latest"
DOWNLOAD = REPO + "/releases/download/v" + VERSION + "/"
GRADES = (4,4,4,3,2,2,1,1,1,2,1,1,0,0)
VANILLA = dict(amethyst_shard="紫水晶碎片", book="书", bowl="碗", brick="红砖", brush="刷子",
               carrot="胡萝卜", chest="箱子", compass="指南针", copper_ingot="铜锭", crafting_table="工作台",
               diamond="钻石", feather="羽毛", flint="燧石", glass="玻璃", glass_bottle="玻璃瓶",
               glowstone_dust="荧石粉", gold_ingot="金锭", gold_nugget="金粒", iron_ingot="铁锭", kelp="海带",
               mycelium="菌丝", oak_log="橡木原木", paper="纸", planks="任意木板", redstone="红石粉",
               spectral_arrow="光灵箭", stick="木棍", stone="石头", stone_bricks="石砖", string="线", sugar="糖",
               torch="火把", wheat="小麦", brown_mushroom="棕色蘑菇", calcite="方解石", dried_kelp="干海带",
               glass_pane="玻璃板", leather="皮革", wheat_seeds="小麦种子", white_wool="白色羊毛")
STATIONS = dict(crafting_shaped="工作台", crafting_shapeless="无序合成", campfire_cooking="营火",
                stonecutting="切石机", smoking="烟熏炉", smelting="熔炉", blasting="高炉")
SHORT = ("kit", "rim", "climb", "install", "changelog")
SUBJECT = {
    "rim":"奥斯、星见之丘、石之方舟、埋葬塔", "forest":"监视基地、倒悬林、破飞船",
    "fault":"悬壁船骸、弱者之道、圆雀", "goblets":"小屋、花园、平蔓和穿弹兽",
    "sea":"悬湖、伊多前线、白笛和下潜舱", "city":"热泉、生骸村、旧都、双钟塔和探窟队营地",
    "vortex":"光之潮流、救护、观测崖和感觉反相",
}


def read_asset(file):
    return (SRC / file).read_text("utf8")


def js_data(data):
    return json.dumps(data,ensure_ascii=False,separators=(",",":")).replace("<",r"\u003c")


def label(key):
    scope, key = key.split(":",1)
    if scope=="minecraft":
        return VANILLA[key]
    if scope!="deepwell":
        raise KeyError(scope)
    name = LANG.get("item.deepwell."+key) or LANG.get("block.deepwell."+key)
    if not name:
        raise KeyError(key)
    return name


def recipe_data():
    """Keep the placement of empty squares as well as the quantity and device."""
    result={}
    for file in sorted((ROOT/"src/main/resources/data/deepwell/recipes").glob("*.json")):
        item=json.loads(file.read_bytes())
        kind=item["type"].split(":")[1]
        out=item["result"]
        product=out["item"] if isinstance(out,dict) else out
        count=out.get("count",1) if isinstance(out,dict) else item.get("count",1)
        def material(d):
            return label(d.get("item") or d["tag"])
        if kind=="crafting_shaped":
            grid=[""]*9
            for y,line in enumerate(item["pattern"]):
                for x,c in enumerate(line):
                    if c!=" ":
                        grid[3*y+x]=material(item["key"][c])
        elif kind=="crafting_shapeless":
            grid=list(map(material,item["ingredients"]))
        else:
            grid=[material(item["ingredient"])]
        result[file.stem]=[label(product), STATIONS[kind], count, grid, product.split(":")[1]]
    if len(result)!=845:
        raise ValueError("Check recipe count and guide")
    # The old branch has a backport of the normal crafting pattern. A second
    # shapeless brush recipe uses cliff silk in all releases.
    result["field_brush"]=["刷子 / 探窟刷","工作台",1,["羽毛","","","铜锭","","","木棍","",""],"brush"]
    return result


def proof_type(key):
    if key.startswith("lamp-"):
        return "隔离存档自建暗室，实测客户端照明"
    if key.startswith("flock-"):
        return "隔离存档模拟受伤后观察鸟群"
    if key.startswith(("beak-","bath-","lens-","fishing-")):
        return "隔离测试中布置生物后实机操作"
    if key.startswith(("quay-","bank-","pot-","pan-","tide-","sketch-","root-")):
        return "隔离存档中的实际操作"
    if key.startswith("altar-"):
        return "祭祀场实拍，采收后加速随机刻观测再生"
    if key.startswith(("rival-","shell-","swoop-")):
        return "隔离测试中布置的生物"
    if key in {"falling","changed","restored","white-box","stir-36","spy","ride-up","blocked","letter","received",
               "grove-down","grove-branch","back-gate","span","enter-village","crown","basket","sun","chart-recipe",
               "side-path","last-brush","outcrop","ore","echo","aboard"} or key.startswith(
                   ("offering-","dive-","sample-","memory-","burial-before","burial-after")) or key=="under-ice":
        return "隔离存档中的实际操作"
    return "生成地形实拍，固定机位"


def installers(folder, *, partial=False):
    """Read actual JAR metadata. The selector never links to another release."""
    import hashlib
    import io
    import tomllib
    import zipfile
    versions = json.loads((ROOT / "ports/versions.json").read_text(encoding="utf8"))
    matrix = {}
    missing = []
    for game, cfg in reversed(versions.items()):
        for loader in ("Fabric", "Forge"):
            fabric = loader == "Fabric"
            number = cfg["loader" if fabric else "forge"]
            if not number:
                continue
            path = folder / f"Made-in-Abyss-{game}-{loader}-{VERSION}.jar"
            if not path.is_file() or path.stat().st_size == 0:
                missing.append(path.name)
                continue
            data = path.read_bytes()
            try:
                with zipfile.ZipFile(io.BytesIO(data)) as jar:
                    if not jar.read("dev/deepwell/Deepwell.class").startswith(bytes.fromhex("CAFEBABE")):
                        raise ValueError(f"Incomplete JAR: {path}")
                    if fabric:
                        meta = json.loads(jar.read("fabric.mod.json"))
                        ok = ("META-INF/mods.toml" not in jar.namelist()
                              and meta["id"] == "deepwell" and meta["version"] == VERSION
                              and meta["depends"]["minecraft"] == f"={game}"
                              and meta["depends"]["java"] == ">=" + str(cfg["java"]))
                    else:
                        meta = tomllib.loads(jar.read("META-INF/mods.toml").decode("utf8"))
                        mod = meta["mods"][0]
                        deps = {v["modId"]: v["versionRange"] for v in meta["dependencies"]["deepwell"]}
                        ok = ("fabric.mod.json" not in jar.namelist()
                              and mod["modId"] == "deepwell" and mod["version"] == VERSION
                              and deps["minecraft"] == f"[{game}]" and number in deps["forge"])
                    if not ok:
                        raise ValueError(f"Unexpected version or loader in {path}")
            except zipfile.BadZipFile:
                if not partial:
                    raise
                missing.append(path.name)
                continue
            matrix.setdefault(game, {})[loader] = {
                "file": path.name, "java": cfg["java"], "loader": number,
                "api": cfg["api"] if fabric else "", "bytes": len(data),
                "sha": hashlib.sha256(data).hexdigest(),
            }
    if missing and not partial:
        raise SystemExit(f"Missing {len(missing)} JAR(s) under {folder}: " + ", ".join(missing))
    count = sum(map(len, matrix.values()))
    if not count or (not partial and count != 32):
        raise SystemExit(f"Unexpected package count: {count}")
    print(f"Inspected {count} JARs / {len(matrix)} Minecraft versions, {len(missing)} not yet built")
    return matrix


def cutaway_data(matrix):
    """Only labels and samples from the checked tour go in the HTML."""
    data=json.loads(read_asset("cutaway.json"))
    if (data["version"], data["width"], data["height"], data["axis"],data["top"]) != (VERSION,384,672,[-24,-9],287):
        raise ValueError("Re-export the matching cutaway")
    if matrix:
        for game,loader in (("1.20.4","Fabric"),("1.20.1","Forge")):
            entry=matrix.get(game,{}).get(loader)
            if entry and entry["sha"]!=data[loader.lower()]:
                raise ValueError("The sample profile is for another build: "+game)
    names=dict(s.split() for s in read_asset("cutaway.txt").splitlines() if s)
    data["names"]=[names[key[10:]] if key.startswith("minecraft:") else
                   LANG["block."+key.replace(":",".")] for key in data["palette"]]
    data["pins"]=[
        (1,-65,229,"fossil_wood"), (1,41,163,"inverted_log"), (1,54,46,"baracocha_root"),
        (0,-64,-62,"dairakazura"), (0,-88,-153,"bell_hatch"),
        (1,42,-224,"expedition_cache"), (1,54,-334,"spiracle"),
    ]
    for plane,content in enumerate(data["sections"]):
        decoded=bytearray()
        code=base64.b64decode(content,validate=True)
        for j in range(0,len(code),2):
            decoded.extend([code[j+1]]*(code[j]+1))
        if len(decoded)!=384*672 or max(decoded)>=len(data["palette"]):
            raise ValueError("Incomplete cutaway")
        for tier,(direction,h,y,block) in enumerate(data["pins"]):
            if direction!=plane:
                continue
            idx=(287-y)*384+h-data["left"][plane]
            if (287-y)//96!=tier or data["palette"][decoded[idx]]!="deepwell:"+block:
                raise ValueError("The survey point moved: "+block)
    return data


class Book:
    def __init__(self, matrix, web, short):
        self.web, self.short = web, short
        self.matrix = matrix or {}
        self.recipes = recipe_data()
        self.photos = set()
        self.assets = set()
        self.sections = SHORT if short else tuple(BOOK)
        self.home = "index.html" if web else "七层探窟手记.html"
        self.primer = "primer.html" if web else "入门手册.html"
        self.canon = "canon.html" if web else "设定对照.html"
        self.printable = (DOWNLOAD+f"Made-in-Abyss-{VERSION}-Guide.pdf"
                          if web or not (DEST/"入门手册.pdf").is_file() else "入门手册.pdf")

    def source_link(self, chapter, key, label):
        anchor = chapter + "/" + key
        names = TERMS.get(key, ())
        # Show only the main Japanese term and any localised TV name.
        display = names[:2] if key in ("city_turbinid","city_mist") else names[:1]
        if key in ("rim_crimsonjaw", "goblets_orbpiercer", "star_thread", "unheard_bell", "scale_umbrella"):
            display = (*display, names[1 if key in ("rim_crimsonjaw","scale_umbrella") else 2])
        hint = " · ".join(display)
        hint = f'<span>{escape(hint)}</span>' if hint and hint != label else ""
        return (f'<div class="noteLink">{hint}<a href="{self.canon}#{anchor}" '
                f'aria-label="查看{escape(label)}的出处与改编">出处与改编 →</a></div>')

    @staticmethod
    def aliases(key):
        return escape(" ".join((key, *TERMS.get(key, ()))))

    def url(self, key):
        if key=="canon":
            return self.canon
        if key=="handbook":
            return self.home if self.short else self.primer
        parent=key.split("/",1)[0]
        if parent not in (*BOOK,"home"):
            raise KeyError(key)
        return (self.home if self.short and parent not in (*self.sections,"home") else "")+"#"+key

    def asset(self, file):
        data=file.read_bytes()
        if self.web and (file.suffix==".jpg" or file.parent==MEDIA/"journal"):
            name="assets/"+file.stem+"."+hashlib.sha256(data).hexdigest()[:12]+file.suffix
            out=WEB/name
            out.parent.mkdir(exist_ok=True,parents=True)
            if not out.is_file() or out.read_bytes()!=data:
                out.write_bytes(data)
            self.assets.add(name)
            return name
        kind="jpeg" if file.suffix==".jpg" else "png"
        return "data:image/"+kind+";base64,"+base64.b64encode(data).decode("ascii")

    def icon(self,key):
        return '<img class="pixel" alt="" aria-hidden="true" src="'+self.asset(ART/"textures/item"/(key+".png"))+'">'

    def inline(self,text):
        body=re.sub(r"\*\*(.+?)\*\*",r"<strong>\1</strong>",escape(text))
        return re.sub(r"\[\[(\w+(?:/\w+)?)\|(.+?)\]\]",lambda m:f'<a href="{self.url(m[1])}">{m[2]}</a>',body)

    def strip(self,text):
        photos=[]
        for part in text.split("|"):
            key,caption=part.split(" ",1)
            self.photos.add(key)
            caption=escape(caption)
            shot=CAPTURES["captures"][key]
            image=MEDIA/(key+".jpg")
            if hashlib.sha256(image.read_bytes()).hexdigest()!=shot["jpeg"]:
                raise ValueError("Unmatched client capture: "+key)
            credit=f'{proof_type(key)} · Minecraft {shot["game"]} {shot["loader"]} · v{CAPTURES["version"]}'
            asset=self.asset(image)
            photos.append(f"""<figure><button class="zoom" type="button" aria-label="放大图片，{caption}"
 data-credit="{escape(credit)}"><img width="1280" height="720" loading="lazy" alt="{caption}" src="{asset}"></button>
<figcaption>{caption}</figcaption></figure>""")
        return '<div class="photos">'+"".join(photos)+'</div>'

    def recipe(self,key):
        name,place,count,cells,_=self.recipes[key]
        heading=f'<h4>{escape(name)} <small>× {count}</small></h4><span>{place}</span>'
        if place=="工作台":
            formula='<div class="squares" role="group" aria-label="工作台摆法">'+"".join(
                '<span>'+escape(cell)+'</span>' for cell in cells)+'</div>'
        else:
            formula='<div class="ingredients">'+"".join('<span>'+escape(x)+'</span>' for x in cells)+'</div>'
        return '<div class="recipe" data-recipe="'+key+'">'+heading+formula+'</div>'

    @staticmethod
    def record_bar(chapter, label):
        return f"""<div class="recordBar" data-ledger="{chapter}">
<label><input type="checkbox" data-pending="{chapter}"> {label}</label>
<span role="status" aria-live="polite"></span></div>
<p class="allMarked" id="{chapter}-complete" hidden>这一页都记下了。取消上面的筛选，就能翻看之前的记录。</p>"""

    @staticmethod
    def mark(chapter, key, label, name):
        return (f'<label class="mark"><input type="checkbox" data-check="{chapter}-{key}" '
                f'aria-label="{escape(label)}，{escape(name)}">{escape(label)}</label>')

    def list_finds(self):
        # Fail if the guide drifts away from the order on the appraisal bench.
        code=(ROOT/"src/main/java/dev/deepwell/explore/Relic.java").read_text("utf8")
        sequence=code.split("JOURNAL=List.of(")[1].split(");")[0]
        if tuple(re.sub(r"\s+","",sequence).lower().split(","))!=RELICS:
            raise ValueError("Appraisal order changed")
        blocks=[self.record_bar('finds','只看还没鉴定的')]
        for i,key in enumerate(RELICS):
            grade=GRADES[i]
            if not re.search(r"\b"+key.upper()+r"\(\d+,\s*"+str(grade)+",",code):
                raise ValueError("Relic grade changed for "+key)
            if i%2==0:
                blocks.append('<h3 data-relic-pair><a href="#'+LAYERS[i//2]+'">'+ROMAN[i//2]+'　'+NAMES[i//2]+'</a></h3>')
            crest="日纹" if i%2==0 else "月纹"
            price=" · 可献" if grade<=1 else ""
            blocks.append(f"""<div class="find" id="entry-{key}" data-terms="{self.aliases(key)}">{self.icon(key)}<div><h4>{LANG['item.deepwell.'+key]}</h4>
<span>{crest} · {LANG['deepwell.grade.'+str(grade)]}{price}</span>
<p>{escape(LANG['item.deepwell.'+key+'.tip'])}</p><div class="recordLine">{self.source_link('finds',key,LANG['item.deepwell.'+key])}{self.mark('finds',key,'已鉴定',LANG['item.deepwell.'+key])}</div></div></div>""")
        return "".join(blocks)

    def specimen(self,key,label):
        shot=JOURNAL["pages"][key]
        source=MEDIA/"journal"/("journal-"+str(shot["page"])+".png")
        if hashlib.sha256(source.read_bytes()).hexdigest()!=shot["sha256"]:
            raise ValueError("Journal capture differs for "+key)
        if self.matrix and self.matrix[JOURNAL["game"]][JOURNAL["loader"]]["sha"]!=JOURNAL["sha256"]:
            raise ValueError("Journal photographed with another mod archive")
        credit=f'游戏内生物志实拍 · Minecraft {JOURNAL["game"]} {JOURNAL["loader"]} · v{JOURNAL["version"]}'
        return (f'<button type="button" class="zoom specimen" aria-label="打开生物志原图，{escape(label)}" '
                f'data-credit="{escape(credit)}"><img loading="lazy" width="1280" height="720" '
                f'src="{self.asset(source)}" alt="{escape(label)}"></button>')

    def list_life(self):
        rows=[r for r in canon_index.read_rows() if r[0]=="生物" and r[5]=="否"]
        if JOURNAL["version"]!=VERSION or set(JOURNAL["pages"])!=set(LOOKOUTS):
            raise ValueError("Check the journal portraits against their release")
        if len(rows)!=30 or {row[1].split(':')[1] for row in rows}!=set(LOOKOUTS):
            raise ValueError("Review active encounters")
        buttons='<button data-zone="" aria-pressed="true">全部</button>'+"".join(
            f'<button type="button" data-zone="{i+1}" aria-pressed="false">{x}</button>' for i,x in enumerate(ROMAN))
        out=['<div class="filter" id="zones" aria-label="按出没层筛选">'+buttons+'</div>']
        out.append(self.record_bar('life','只看还没见过的'))
        out.append('<nav class="plateGrid" aria-label="看外形找生物" data-portraits></nav>')
        for row in sorted(rows,key=lambda r:(r[-2],r[1])):
            key=row[1].split(":")[1]
            verified="资料待核" if row[-1]=="todo" else "题材有据"
            if key=="sea_edusan":
                verified="俗称有据，分布待核"
            if key=="fault_neritantan":
                verified="名字有据，习性待核"
            if key in ("sea_hamashirama","rim_gankimasu"):
                verified="吃法有据，分布待核"
            if key in ("goblets_springfish","vortex_tidebird"):
                verified="种名待核，外形改编"
            note=row[6].split(" · ")[-1]
            destination,place,how=LOOKOUTS[key]
            layer=destination.partition("/")[0]
            if str(LAYERS.index(layer)+1) not in row[-2]:
                raise ValueError("Observation route differs from habitat "+key)
            route=f'<a href="#{destination}" title="打开{NAMES[LAYERS.index(layer)]}的路线">{escape(place)} ↗</a>'
            if key=="goblets_kuongatari":
                route+='<span>　</span><a href="#city/towers">六层的尽头大草原 ↗</a>'
            out.append(f"""<section class="animal" id="entry-{key}" data-layers="{row[-2]}" data-terms="{self.aliases(key)}">
{self.specimen(key,row[2])}<span>{escape(row[4])}　·　{verified}</span>
<h3>{escape(row[2])}<small lang="en">{escape(row[3])}</small></h3>
<p class="onTrail">{route}　{escape(how)}</p>
<p>{escape(note)}</p><div class="recordLine">{self.source_link('life',key,row[2])}
{self.mark('life',key,'已观察',row[2])}</div></section>""")
        return "".join(out)+f'<p><a href="{self.canon}">对照原作出处和旧图鉴位 →</a></p>'

    def changelog(self):
        rows=history_for(VERSION)
        headings=[]
        updates=[]
        for i,row in enumerate(rows):
            version=row.version
            key="changelog/"+version
            number=version.partition("-beta.")[2]
            short="Beta "+number if number else version
            terms=escape(f"v{version} {short.replace(' ', '')} {row.topic} {row.title}")
            title=escape(row.title)
            headings.append(f'<a href="#{key}"><b>{short}</b><span>{escape(row.topic)}</span></a>')
            details="".join(f"<li>{self.inline(detail)}</li>" for detail in row.details)
            label='<span class="latestNote">本版</span>' if not i else ""
            updates.append(f"""<h3 class="revision" id="{key}" data-release="{version}" data-terms="{terms}" tabindex="-1">
<a href="#{key}"><span class="issue">v{version}</span> {title}</a>{label}
<time datetime="{row.day}">{row.day.replace("-", ".")}</time></h3>
<div class="changes"><p>{self.inline(row.opening)}</p>
<ul>{details}</ul>
<p class="migration"><strong>接着玩旧档</strong>　{self.inline(row.upgrade)}</p>
<a class="backList" href="#changelog">回到版本目录 ↑</a></div>""")
        return ('<nav class="revisionMap" aria-label="按版本查看更新">'+"".join(headings)+
                '</nav><p class="dateNote">按北京时间列出发布日期，玩法链接都通往当前版。</p>'+
                "".join(updates))

    def special(self,word):
        if word=="changes":
            return self.changelog()
        if word=="finds":
            return self.list_finds()
        if word=="life":
            return self.list_life()
        if word=="packages":
            return self.selector()
        if word=="flight":
            return """<table><caption>每次放飞前，看看头顶够不够高</caption>
<thead><tr><th>出发层</th><th>上方空气</th><th>最多寄出</th><th>约需</th></tr></thead>
<tbody>"""+''.join(f'<tr><th>{ROMAN[i]}</th><td>{h} 格</td><td>{c} 件</td><td>{10*(i+1)} 秒</td></tr>'
                for i,(h,c) in enumerate(zip([6,6,9,12,15,24,24],[16,16,8,4,2,1,1])))+'</tbody></table>'
        if word=="symptoms":
            return '<div class="strains">'+"".join(f'<a href="{self.url(layer)}"><b>{ROMAN[i]}　{NAMES[i]}</b>'
                f'<span>{LANG["deepwell.curse."+layer].split(" · ")[-1]}</span></a>' for i,layer in enumerate(LAYERS))+'</div>'
        if word in ("recipes","estimate","cutaway","packing"):
            return read_asset(word+".html")
        raise KeyError(word)

    def chapter(self,key):
        tag,title,words=BOOK[key]
        number=0
        body=[]
        listing=False
        stops=[]
        for line in words.strip().splitlines():
            lead=re.match(r"\d+[.] (.*)",line)
            if listing and not lead:
                body.append("</ol>")
                listing=False
            if lead:
                if not listing:
                    body.append("<ol>")
                    listing=True
                body.append("<li>"+self.inline(lead[1])+"</li>")
                continue
            mark=line[:2]
            text=line[2:]
            if mark=="# ":
                if text.startswith("["):
                    step,term,label=re.fullmatch(r"\[(\w+):([^\]]+)\] (.+)",text).groups()
                    dest=key+"/"+step
                    stops.append((dest,label))
                    body.append(f'<h3 tabindex="-1" data-stop="{step}" data-terms="{escape(term)}" id="{dest}">'
                                f'<a href="#{dest}">{self.inline(label)}</a></h3>')
                else:
                    body.append('<h3>'+self.inline(text)+'</h3>')
            elif mark=="@ ":
                body.append(self.strip(text))
            elif mark=="? ":
                body.append('<div class="formulae">'+"".join(self.recipe(x) for x in text.split())+'</div>')
            elif mark=="~ ":
                if text=="life":
                    intro=body[0]
                    how='<summary>怎么做生物志，在游戏里记一笔？</summary>'
                    body=[intro,'<details class="fieldSteps">'+how+''.join(body[1:])+'</details>']
                body.append(self.special(text))
            elif mark in ("> ","! "):
                body.append('<div class="'+('danger' if mark=="! " else 'aside')+'">'+self.inline(text)+'</div>')
            elif mark=="+ ":
                number+=1
                body.append(f'<label class="tick"><input type="checkbox" data-check="{key}-{number}">'
                            f'<span>{self.inline(text)}</span></label>')
            elif line:
                body.append("<p>"+self.inline(line)+"</p>")
        if listing:body.append("</ol>")
        intro=tag
        if key in LAYERS:
            i=LAYERS.index(key)
            intro=f'{ROMAN[i]}　{tag}　/　Y {287-96*i} 至 {192-96*i}'
            body.insert(1,f'<div class="pair" title="测线盘，副手留空"><span>站直用盘<b>{LANG["deepwell.land."+key]}</b></span>'
                          f'<span>潜行用盘<b>{LANG["deepwell.route."+key]}</b></span></div>')
        if stops:
            body.insert(2,'<nav class="detours" aria-label="本层可以做的事">' + "".join(
                f'<a href="#{dest}">{escape(label)} <span>↓</span></a>' for dest,label in stops)+'</nav>')
        after={"kit":"rim","rim":"forest","forest":"fault","fault":"goblets","goblets":"sea","sea":"city","city":"vortex",
               "vortex":"climb","cutaway":"rim","finds":"climb","post":"city","climb":"post","life":"finds","recipes":"finds","install":"kit","changelog":"install"}[key]
        if self.short and key=="rim":after="climb"
        if self.short and key=="climb":after="forest"
        following=BOOK[after][0]
        return f"""<article class="leaf" id="{key}" data-page="{key}" tabindex="-1">
<div class="eyebrow">{intro}</div><h2>{title}</h2>{''.join(body)}
<div class="pager"><a href="#home">↑ 回到目录</a><a href="{self.url(after)}">接着看 · {following} →</a></div>
</article>"""

    def selector(self):
        if not self.matrix:
            return f'<p><a href="{TAG}">下载最新版</a></p>'
        note=('这里的链接直接下载本次发布的 JAR。' if self.web else
              '请先完整解压。按钮会打开同一目录下「安装包」里的本地文件。')
        extra=(f'<a href="{DOWNLOAD}Made-in-Abyss-{VERSION}-Guide.zip">下载完整离线包 ↗</a>' if self.web else
               f'<a href="{TAG}">到发布页核对版本 ↗</a>')
        return f"""<div class="tools" id="picker"><div class="line">
<label>游戏小版本<select id="game"><option value="">选 Minecraft Java 版</option></select></label>
<label>加载器<select id="loader" disabled><option>先选游戏版本</option></select></label>
</div><p class="muted" id="note" aria-live="polite">{note}</p>
<div id="artifact" hidden><h3 id="selection"></h3><p id="depends"></p>
<a class="action" id="jar">下载这一个 JAR</a><p><code id="filename"></code></p>
<label>SHA-256 <input id="digest" readonly spellcheck="false"></label>
<button class="low" type="button" id="copy">复制校验值</button><span role="status" id="copied"></span></div>
<noscript>按文件名选与你的游戏小版本和加载器相同的 JAR。</noscript></div>
<p>同一实例只选一个 JAR。比如 1.21 和 1.21.1 要分开选。1.20.5 和 1.21.2 只提供 Fabric 包。{extra}</p>
<p>想边玩边翻，可以把<a href="{self.printable}">32 页图解手册（PDF）</a>存到手机上。</p>
<p class="muted">本页对应 v{VERSION}。升级前可以先看<a href="#changelog">更新日志</a>，校验表在<a href="{TAG}">最新发布页 ↗</a>。</p>"""

    def menu(self):
        def entry(key):
            return f'<a href="#{key}" data-nav="{key}">'+BOOK[key][0]+'</a>'
        tools=['climb','post','finds','life','recipes']
        lead=entry("install")+entry("changelog")+entry("kit")+(entry("cutaway") if not self.short else "")
        return (f'<a class="cap" href="#home" data-nav="home">探窟目录</a>{lead}<span>下潜</span>'+
                "".join(f'<a href="#{k}" data-nav="{k}"><i>{ROMAN[i]}</i>{NAMES[i]}<b data-done="{k}"></b></a>'
                        for i,k in enumerate(LAYERS) if k in self.sections)+
                '<span>随手查</span>'+"".join(entry(k) for k in tools if k in self.sections)+
                f'<a href="{self.canon}">设定对照 ↗</a><a href="{self.url("handbook")}">'+
                ('七层完整 Wiki' if self.short else '入门手册')+' ↗</a>')

    def pick_walk(self):
        trips = [
            ("rim/wind","stone_lamp_hat","去风车下坐缆车","从星纹门出发"),
            ("rim/nest","hammerbeak_quill","跟锤嘴鸟找巢","带一粒金子"),
            ("rim/kitchen","riko_soup","亲手煮莉可汤","瀑布边有口锅"),
            ("sea/fish","kelp_bait","冰钓泥草鲳","拿好钓竿和饵"),
            ("city/map","village_map","画出生骸村","把纸递给村民"),
            ("vortex/care","field_dressing","去岩棚接同伴","循着鸟影走"),
        ]
        links="".join(f'<a href="{self.url(step)}">{self.icon(icon)}<span><b>{name}</b><small>{tip}</small></span></a>'
                      for step,icon,name,tip in trips[:3 if self.short else 6])
        return '<nav class="daybook wrap" aria-label="选一趟短途探窟"><h2>今天想做什么？</h2><div>'+links+'</div></nav>'

    def home_links(self):
        cards = []
        for i,key in enumerate(LAYERS):
            if self.short and i>0:
                break
            cards.append(f"""<a class="depth" data-layer="{i}" href="{self.url(key)}">
<b>{ROMAN[i]}</b><div><strong>{NAMES[i]}</strong><small>{SUBJECT[key]}</small></div>
<span>Y {287-96*i} ～ {192-96*i}</span><em>↗</em></a>""")
        if self.short:
            cards.append(f'<a class="all" href="{self.url("forest")}">下一趟去倒悬林，打开七层完整 Wiki →</a>')
        return "".join(cards)

    def build(self):
        directory=WEB if self.web else DEST
        directory.mkdir(exist_ok=True,parents=True)
        target=directory/(self.primer if self.short else self.home)
        shell=read_asset("journal.html")
        modes={"version":VERSION,"short":self.short,"chapters":self.sections,
               "catalog":self.matrix,"url":DOWNLOAD if self.web else "安装包/",
               "recipes":{} if self.short else self.recipes,"stops":STOPS,
               "names":NAMES,"ids":LAYERS,"roman":ROMAN,"packing":packing.build(self.recipes)}
        if not self.short:
            modes["cutaway"]=cutaway_data(self.matrix)
        tab=("入门手册" if self.short else "探窟 Wiki")
        values={
          "title":tab, "version":VERSION, "tag":TAG,
          "caption":"探窟入门手册" if self.short else "七层探窟手记",
          "subtitle":"先走到吊篮底，带一颗太阳玉回家。" if self.short else "从奥斯的第一根绳，到尽头之漩的回程路。",
          "cover":self.asset(ROOT/"wiki-src/art/rim.jpg"),
          "map":self.asset(ROOT/"wiki-src/art/descent.jpg"),
          "brand":self.icon("red_whistle"),"compass":self.icon("star_compass"),
          "note":self.icon("field_journal"),"recorder":self.icon("ghost_seek"),
          "other":self.url("handbook"),"pdf":self.printable,"canon":self.canon,
          "othername":"七层完整 Wiki" if self.short else "入门手册",
          "download":TAG if self.web else "#install",
          "button":"下载<span>最新版</span>" if self.web else "选包<span>与安装</span>",
          "quick":self.url("recipes"),"life":self.url("life"),
          "daybook":self.pick_walk(),"steps":self.home_links(),"toc":self.menu(),
          "findroute":("从街道尽头的木桥下去，到了吊篮往左拐。另一头的水车和树洞，等手里有了太阳玉再慢慢逛。"
                       if self.short else "第一次下井，先从木桥尽头的绳子下去。有了测线盘，再把副手腾空，站直找主地标，潜行找另一条路。"),
          "form":"先下到吊篮" if self.short else "七层怎么走",
          "intro":"" if self.short else read_asset("depth.html"),
          "all":"".join(self.chapter(k) for k in self.sections),
          "data":js_data(modes),"styles":read_asset("journal.css"),"script":read_asset("read.js")+("" if self.short else "\n"+read_asset("cutaway.js")),
        }
        if not self.short and set(CAPTURES["captures"])!=self.photos:
            raise ValueError("Photo selection and guide have diverged")
        html=re.sub(r"@@([a-z]+)@@",lambda m:values[m[1]],shell)
        html=re.sub(r"(?m)^[ \t]+$", "", html)
        if "@@" in html or "F:/mod" in html or "F:\\mod" in html:
            raise ValueError("Unresolved or local reference")
        target.write_text(html,"utf8",newline="\n")
        print(target.name,target.stat().st_size,len(self.photos),"photos")
        return self.assets|{target.name}


def build(matrix=None,web=False):
    outputs=set()
    for short in (False,True):
        outputs.update(Book(matrix,web,short).build())
    path=WEB if web else DEST
    canon=canon_index.build().decode("utf8")
    name="canon.html" if web else "设定对照.html"
    (path/name).write_text(canon.replace("七层探窟手记.html","index.html") if web else canon,"utf8",newline="\n")
    outputs.add(name)
    if web:
        # Only files referenced by this revision are candidates for publishing.
        (DEST/"网页清单.json").write_text(json.dumps(sorted(outputs),ensure_ascii=False,indent=2)+"\n","utf8")


if __name__=="__main__":
    opts=argparse.ArgumentParser(description=__doc__)
    choose=opts.add_mutually_exclusive_group()
    choose.add_argument("--packages",action="store_true",help="Require all 32 JARs in the guide folder")
    choose.add_argument("--check-packages",action="store_true",help="Read the build outputs without writing")
    choose.add_argument("--guide-only",action="store_true",help="Build without the installer")
    opts.add_argument("--web",action="store_true",help="Also build the GitHub Pages version")
    opts.add_argument("--preview",action="store_true",help="Use the complete build/ports folder for a local preview")
    args=opts.parse_args()
    if args.check_packages:
        installers(ROOT/"build/ports",partial=True)
    else:
        folder=ROOT/"build/ports" if args.preview else DEST/"安装包"
        matrix=installers(folder) if not args.guide_only and (args.packages or args.preview or folder.is_dir()) else None
        build(matrix)
        if args.web:build(matrix,True)

"""A5 field booklet. Uses local art, in-game captures and actual release recipes."""
from pathlib import Path
import hashlib
import json
import re
import shutil
import sys

from reportlab.lib import colors
from reportlab.lib.pagesizes import A5
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.pdfgen.canvas import Canvas
from reportlab.lib.utils import ImageReader

ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'tools'))
from landmark_guide import (VERSION, LANG, RELICS, GRADES, LAYERS, NAMES, CAPTURES,
                            MEDIA, ART, DEST, TAG, recipe_data)

WEB='https://powchan.github.io/made-in-abyss/wiki/'
PDF=ROOT/'output/pdf'/f'Made-in-Abyss-{VERSION}-Guide.pdf'
FONTS=ROOT/'tmp/pdfs/fonts'
R,B,T='AbyssBody','AbyssBold','AbyssSerif'
for font,face in [(R,'body'),(B,'bold'),(T,'title')]:
    pdfmetrics.registerFont(TTFont(font,str(FONTS/(face+'.ttf'))))
W,H=A5
L=30.0
M=W-2*L
PAPER='#FBF9F2'
INK='#1D3643'
BLUE='#2D5F75'
MUTE='#526976'
LINE='#CBD6D8'
RED='#A43530'
MIST='#E6EFF1'
LIGHT='#FFFFFF'
CLAY='#F5E6DE'
LEVELS='一二三四五六七'
CLOSE='。，”’！：、？）》…'
START='“‘（《「【'
refs=set()
recipe=recipe_data()


def color(code):
    return colors.HexColor(code)


def width(s,f=R,z=11):
    return pdfmetrics.stringWidth(s,f,z)


def fit(s,limit,f,z):
    # Keep numbers and words together even near a line break.
    parts=re.findall(r'Y -?\d+|[A-Za-z0-9.+-]+|.',s)
    lines=[]
    current=''
    for cell in parts:
        if width(current+cell,f,z)>limit+.01:
            spare=''
            if cell in CLOSE or current[-1:] in START:
                spare=current[-1:]
                current=current[:-1]
            lines.append(current.rstrip())
            current=spare
        current=(current+cell).lstrip()
    if current:lines.append(current.rstrip())
    if len(lines)>1 and len(lines[-1])<=2 and len(lines[-2])>=8:
        before=lines[-2]
        at=len(before)-3
        while at>3 and (before[at] in CLOSE or before[at-1] in START or
                        (before[at].isascii() and before[at-1].isascii())):at-=1
        if at>3:lines[-2:]=[before[:at].rstrip(),(before[at:]+lines[-1]).strip()]
    return lines


class Press:
    def __init__(self):
        PDF.parent.mkdir(exist_ok=True,parents=True)
        self.c=Canvas(str(PDF),pagesize=A5,invariant=1,pageCompression=1,lang='zh-CN')
        self.c.setTitle('来自深渊 · 探窟入门手册  '+VERSION)
        self.c.setSubject('Minecraft Java 版非官方同人模组，含七层路线和回程操作')
        self.c.setAuthor('Made in Abyss · 模组手册')
        self.page=0
        self.broken=[]
        self.lengths=[]

    def rect(self,x,y,w,h,fill,r=0):
        self.c.setFillColor(color(fill))
        if r:self.c.roundRect(x,H-y-h,w,h,r,fill=1,stroke=0)
        else:self.c.rect(x,H-y-h,w,h,fill=1,stroke=0)

    def rule(self,x,y,w,col=LINE,thick=.55):
        self.rect(x,y,w,thick,col)

    def text(self,x,y,s,f=R,z=11,col=INK,align='left',limit=None):
        c=self.c
        c.setFont(f,z);c.setFillColor(color(col))
        missing=[ch for ch in s if ord(ch) not in pdfmetrics.getFont(f).face.charToGlyph]
        if missing:self.broken.append((self.page,'glyph',f,missing))
        m=width(s,f,z)
        if align=='right':x-=m
        if align=='center':x-=m/2
        if (limit and m>limit+.05) or x<-.05 or x+m>W+.05:
            self.broken.append((self.page,round(x),round(m),round(limit or W),s))
        c.drawString(x,H-y,s)

    def pic(self,file,x,y,w,h,fx=.5,fy=.5):
        # Preserve the input's aspect ratio. The paper frame clips concept art.
        path=Path(file)
        if path.suffix=='':
            path=MEDIA/(file+'.jpg')
            assert hashlib.sha256(path.read_bytes()).hexdigest()==CAPTURES['captures'][file]['jpeg']
            refs.add(file)
        iw,ih=ImageReader(str(path)).getSize()
        scale=max(w/iw,h/ih)
        ww,hh=iw*scale,ih*scale
        c=self.c;c.saveState()
        clip=c.beginPath()
        clip.rect(x,H-y-h,w,h);c.clipPath(clip,stroke=0,fill=0)
        c.drawImage(str(path),x-(ww-w)*fx,H-y-h-(hh-h)*(1-fy),ww,hh,mask='auto')
        c.restoreState()

    def link(self,x,y,w,h,target):
        area=(x,H-y-h,x+w,H-y)
        if isinstance(target,int):
            self.c.linkRect('',f'p{target}',area,relative=0,thickness=0)
        else:self.c.linkURL(target,area,relative=0,thickness=0)

    def start(self,title,section='',num=0,override=''):
        self.page+=1
        self.c.bookmarkPage(f'p{self.page}')
        self.c.addOutlineEntry(title,f'p{self.page}',0,False)
        self.rect(0,0,W,H,PAPER)
        if self.page==1:return
        top=override or (f'深界{LEVELS[num-1]}层   /   {NAMES[num-1]}' if num else section)
        right=(f'Y {287-96*(num-1)} 至 {192-96*(num-1)}' if num else 'MADE IN ABYSS')
        self.rect(L,24,4,9.2,RED)
        self.text(L+10,32,top,B,9,BLUE)
        if self.page==2:
            self.text(W-L,32,'安装与升级    40',B,9.2,RED,'right')
            self.link(W-L-96,15,96,25,40)
        else:self.text(W-L,32,right,B,8.4,MUTE,'right')
        self.rule(L,41,M)
        self.text(L,75,title,T,23,INK,limit=M)
        self.rule(L,H-39,M)
        self.text(L,H-21,'来自深渊    /    探窟入门手册',B,8,MUTE)
        self.text(W-L-38,H-21,'封面' if self.page==2 else '目录',B,8.5,BLUE,'right')
        self.text(W-L,H-20,f'{self.page:02}',B,11,RED,'right')
        self.link(W-L-85,H-36,68,29,1 if self.page==2 else 2)
        self.text(W/2,H-21,VERSION,R,7.8,MUTE,'center')
        if self.page!=20:
            self.text(W-L-103,H-21,'专题',B,8.55,BLUE,'right')
            self.link(W-L-135,H-36,38,29,20)

    def end(self):
        self.c.showPage()

    def para(self,y,s,*,x=L,w=M,z=10.7,lh=17.5,col=INK,font=R):
        for part in fit(s,w,font,z):
            self.text(x,y,part,font,z,col,limit=w)
            y+=lh
        return y

    def images(self,y,photos):
        span=10
        w=(M-span*(len(photos)-1))/len(photos)
        h=w*9/16
        for i,(picture,subtitle) in enumerate(photos):
            x=L+i*(span+w)
            self.pic(picture,x,y,w,h)
            self.text(x,y+h+13.5,subtitle,R,8.45,MUTE,limit=w)
        return y+h+13.5

    def note(self,s,target=None):
        lines=fit(s,M-25,B,9.85)
        assert len(lines)<=3,(self.page,lines)
        h=17+15*len(lines)
        base=H-51-h
        self.rect(L,base,M,h,MIST,4)
        self.rect(L,base,2.8,h,BLUE)
        for i,line in enumerate(lines):
            self.text(L+12,base+17.5+i*15,line,B,9.85,BLUE,limit=M-24)
        if target:self.link(L,base,M,h,target)
        return base

    def route(self,title,num,photos,paragraphs,foot,target=None,section=''):
        self.start(title,section,num)
        anchor=self.note(foot,target)
        first=self.images(93,photos)
        # Lay out the text only after the line count is known. Use the
        # extra space between paragraphs rather than compressing type.
        result=None
        for z,lh in [(11.2,18.4),(11.0,17.7),(10.65,17.1),(10.4,16.75),(10.2,16.1)]:
            blocks=[(t,fit(text,M,R,z)) for t,text in paragraphs]
            n=sum(len(lines) for _,lines in blocks)
            head=21
            space=(anchor-first-17-len(blocks)*head-(n-len(blocks))*lh)/len(blocks)
            if space>=23:
                result=z,lh,blocks,space,n
                break
        if result is None:
            self.broken.append((self.page,'overflow',round(space),n))
            result=z,lh,blocks,space,n
        z,lh,blocks,gap,n=result
        self.lengths.append((self.page,round(z,1),n,round(gap)))
        y=first
        for i,(heading,lines) in enumerate(blocks):
            y+=gap
            self.text(L,y,f'{i+1:02}',B,9.3,RED)
            self.text(L+22,y,heading,T,13.45,INK,limit=M-22)
            y+=head
            for j,part in enumerate(lines):
                if j:y+=lh
                self.text(L,y,part,R,z,INK,limit=M)
        assert abs(y-anchor+17)<.2
        self.end()

    def final(self):
        if self.page!=40:self.broken.append(('length',self.page))
        self.c.save()
        print('pages',self.page,'photos',len(refs),'bytes',PDF.stat().st_size)
        print('page, font, lines, gap',self.lengths)
        if self.broken:raise ValueError(self.broken)
        DEST.mkdir(exist_ok=True,parents=True)
        shutil.copyfile(PDF,DEST/'入门手册.pdf')


def cover(p):
    p.start('探窟入门手册')
    p.pic(ROOT/'wiki-src/art/rim.jpg',0,0,W,318,.724,.5)
    p.rect(0,318,W,3.3,RED)
    p.text(L,354,'M A D E   I N   A B Y S S',B,10,BLUE)
    p.text(W-L,354,'Minecraft Java 版',R,9,MUTE,'right')
    p.text(L-2,407,'来自深渊',T,44)
    p.text(L,445,'探 窟 入 门 手 册',T,21.5)
    p.pic(ART/'textures/item/red_whistle.png',W-L-54,374,54,54)
    p.rule(L,464,M)
    p.text(L,493,'从奥斯到观测崖',B,12,BLUE)
    p.text(L,515,'七层探窟、遗物鉴定、生骸村与下一代',R,11.5)
    p.text(L,564,'非官方同人模组   /   含后续情节',R,8.75,MUTE)
    p.text(W-L,564,'v'+VERSION+'    ·    探窟纪行',B,8.75,RED,'right')
    p.link(0,325,W,240,2)
    p.end()


def contents(p):
    p.start('七层探窟路线','目录')
    p.pic(ROOT/'wiki-src/art/descent.jpg',L,94,118,363,.49,.45)
    p.text(L,473,'大穴纵剖面示意',R,8.25,MUTE)
    stops=[
       (3,'工具与材料'), (4,'从奥斯到第一处发掘点'), (5,'发掘与鉴定太阳玉'),
       (6,'第一张拓片'), (7,'铺绳与分段攀爬'), (8,'监视基地与天上瀑布'),
       (9,'从悬壁船骸穿过大断层'), (10,'隐居小屋与返程遗物'), (11,'从黑笛到白笛'),
       (12,'乘下潜舱前往第六层'), (13,'旧都热泉与拟水'), (14,'生骸村的工房与市场'),
       (15,'从生骸村到探窟队营地'), (16,'观测崖与七层立体地图'),
       (17,'从第七层返回第五层'), (18,'出土遗物对照表'), (19,'使用传报船寄送物品'), (20,'专题教程目录')]
    for i,(page,title) in enumerate(stops):
        y=105.5+i*21.5
        ink=RED if page==17 else INK
        p.text(164,y,title,B if page in (3,4,8,9,10,11,13,16,17) else R,10.45,ink,limit=W-L-190)
        p.text(W-L,y,f'{page:02}',B,9.3,ink,'right')
        p.rule(164,y+6,W-L-164,LINE,.39)
        p.link(159,y-14,W-L-154,21.2,page)
    p.note('本路线以取得7张拓片、合成七层立体地图为例。深渊没有强制任务。单击目录可跳至相应页面。第六、七层的返程规则见第17页。',17)
    p.end()


def kit(p):
    p.start('工具与材料','首次探窟   /   工作台配方')
    p.para(101,'进入深渊只需星之罗盘。若要取得太阳玉，出发前可备齐前5件工具。探窟测线盘用到的祈祷陶片和鸣纹碎片均来自第一层。')
    for i,key in enumerate(['star_compass','field_meter','red_whistle','field_brush','appraisal_bench','ruin_chart']):
        name,kind,count,cells,code=recipe[key]
        assert kind=='工作台' and len(cells)==9 and count==1
        x=L+(i%2)*(M+12)/2
        y=148+(i//2)*114
        p.text(x,y,name,B,11.05)
        for j,material in enumerate(cells):
            w=((M-12)/2-4)/3
            xx=x+(j%3)*(w+2)
            yy=y+10+(j//3)*25.5
            p.rect(xx,yy,w,23.5,MIST if material else '#EEEBE2',1.6)
            p.text(xx+w/2,yy+15.2,material,R,8.75,INK,'center',w-2)
    p.note('另备铁镐、食物、火把和搭桥方块。鉴定台可放在主世界。Minecraft 1.19系列使用探窟刷，其他版本使用原版刷子。')
    p.end()

def routes(p):
    p.route('从奥斯到第一处发掘点', 1,
        [('echo', '从奥斯望向木桥的两盏灯'), ('side-path', '吊篮左侧通往草地的小桥')],
        [('进入深渊',
          '在主世界选一处方便往返的位置。主手拿星之罗盘，站立对空右键。到达奥斯后，记下地面带青色星纹的深渊锚门。这里就是返程入口。'),
         ('沿木桥下到吊篮',
          '背对街道，从两盏灯之间穿过。走到木桥尽头，贴住探窟绳并松开前进键。按住潜行键可悬停，松开后继续下滑。脚踩到吊篮的木板后，向来路退一步。'),
         ('寻找月纹遗物土',
          '在下坡路口向左下方看，两盏灯之间有座小桥。过桥来到草地，手持赤笛对空右键。沿着回声找遗物土。草地上这处原生矿层的月纹能开出太阳玉。')],
        '赤笛能找到本层48格内尚未挖完的遗物土，高差也计入距离。这里的土已变成砂砾时，可去树居化石群（第6页）。', 6)

    p.route('发掘与鉴定太阳玉', 1,
        [('outcrop', '草地上的月纹遗物土和鸣纹矿'), ('sun', '第一层月纹遗物的鉴定结果')],
        [('发掘',
          '手持刷子，对同一块月纹遗物土右键3次，每次间隔至少7个游戏刻。刷完后得到1件未鉴定的遗物和2片祈祷陶片。用镐直接挖遗物土得不到遗物。'),
         ('返回主世界',
          '用铁镐开采岩壁上的鸣纹矿，至少留2片鸣纹碎片。沿小桥返回吊篮，贴住绳子按跳跃键爬到桥面。沿桥回到奥斯，空手右键来时的锚门。'),
         ('鉴定',
          '先看出土地点。原生矿层的月纹，副手留空点鉴定台就能开出太阳玉，在深渊里用它能夜视22秒。日纹可在副手放1片鸣纹碎片反转。其他地点见第32页。')],
        '测线盘和苍笛各需1片鸣纹碎片。星之罗盘在深渊里指向井心，寻找返程门要用力场测绘仪。工具配方见第3页。', 3)

    p.route('第一张拓片', 1,
        [('grove-branch', '通往树居化石群的石阶'), ('burial-gallery', '祈祷骸骨墓坡下的埋葬塔')],
        [('树居化石群',
          '沿水车旁的石阶上到树冠，横倒的树干通往树洞。洞内还有一对遗物土。制作测线盘需要第一层的祈祷陶片和鸣纹碎片，配方见第3页。'),
         ('祈祷骸骨墓坡',
          '主手持探窟测线盘，副手留空，站立对空右键。按指示找到祈祷骸骨墓坡。换纸右键原址的献花石，即可取得跪祷拓片。沿灯旁的浅色台阶下行，转过墙角便是埋葬塔。'),
         ('七层立体地图',
          '七层各有一处主地标。在原址空手右键可核对拓印方块，换纸右键可取拓片。7种拓片各取1张，与1个指南针无序合成地图。要保留拓片，可在每处多印1张。')],
        '测线盘站立使用定位主地标，潜行使用定位另一处地点。若副手拿着纸，两种操作都会指向主地标。')

    p.route('铺绳与分段攀爬', 0,
        [('span', '从井沿向内延伸的圆石桥'), ('back-gate', '奥斯地面带星纹的深渊锚门')],
        [('接长探窟绳',
          '将3根线竖排合成8节探窟绳。右键完整方块的底面挂上第1节，再右键任意一节绳子就能往下接长。绳尾被水或方块挡住后，需要改换位置。'),
         ('控制上升负荷',
          '贴绳按跳跃键上爬，按潜行键悬停。默认净上升超过3.5格才开始积累负荷。每累积6点触发一次诅咒。力场越强，积累越快。测绘仪能比较脚下和上方6格、12格处的读数。'),
         ('在同一高度停留',
          '保持高度30个游戏刻（通常约1.5秒），或从最高点下降1.75格，可清空积累的负荷。已经出现的症状不会立即消失。回到第一层后，跟随测绘仪箭头找门，箭头变成方框时再核对高度。')],
        '第六、七层还有单独的越层判定，分段攀爬也无法免除代价。返回前先查第17页。', 17, '探窟绳与上升负荷')

    p.route('监视基地与天上瀑布', 2,
        [('ride-up', '通往监视基地上层的吊笼'), ('skyfall-top', '倒悬林中的天上瀑布')],
        [('逆树望台',
          '降到Y=191后，站立使用测线盘定位监视基地。站在铜环中央，松开潜行键，空手右键脚下。吊笼停稳后离开。用纸右键逆树望台，取得逆树拓片。'),
         ('捕风猴与泣尸鸟',
          '书、羽毛和鸣纹碎片可无序合成探窟生物志。拿生物志右键上层的望远镜可记录捕风猴。树冠传来的呼救声可能来自泣尸鸟，它的叫声还会引来同类。'),
         ('天上瀑布',
          '副手留空，潜行使用测线盘定位天上瀑布。水柱会把玩家卷向上方，按住潜行键可以下降。离开水柱后沿树干行走可到达破飞船。搭乘吊笼和随水流上行都会积累负荷。')],
        '第二层每块遗物土出产2份软绒。赤笛、软绒和鸣纹碎片无序合成苍笛。潜行吹响苍笛可以向附近的同伴报位。')

    p.route('从悬壁船骸穿过大断层', 3,
        [('approach-wreck', '悬壁船骸的甲板入口'), ('fault-window', '通向断崖的岩窗')],
        [('旧船绞盘',
          '站立使用测线盘定位悬壁船骸。用纸右键甲板上的旧船绞盘取得断桅拓片。第三层遗物土会产出断崖丝。用1份丝右键绞盘可换16节绳，在工作台合成只能得到12节。'),
         ('弱者之道',
          '潜行使用测线盘找到横穴入口。沿粗树根向下，遇到长着红果的树根可采集蔷子果。手持果实能引开毯毯鼠。被甘瓶兽黏住时可以用斧头挣脱。'),
         ('岩窗与幻觉',
          '岩窗外是断崖。圆雀展开翼膜时退到窗侧，用实墙挡住俯冲。回程若看见发光的传报船向下沉，那是上升负荷引发的幻觉，只有本人能看见。')],
        '预留1份断崖丝，与苍笛和紫水晶碎片无序合成月笛。沿主洞向下，脚下坐标降到Y=-1即进入第四层。')

    p.route('隐居小屋与返程遗物', 4,
        [('approach-refuge', '通向娜娜奇隐居小屋的栈道'), ('goblet-bank', '杯群边缘的水盆')],
        [('树屋诊疗台',
          '站立使用测线盘定位小屋。用纸右键树屋诊疗台取得巨杯拓片。空手采收附近成熟的净棘兰，拿1片叶子右键诊疗台可解毒、止反胃，恢复6点生命值并获得8秒生命恢复。'),
         ('不屈之花的花园',
          '潜行使用测线盘定位花园。水盆旁的穿弹兽会预判玩家去向，等毒刺落点固定再变向，退到岩壁后。爬升时出血属于上升负荷，解毒无效。'),
         ('留出两件一级遗物',
          '在本层刷两块遗物土。原生矿层的日纹能开出幽光眼镜，月纹是断铁剪。别处也能开出生水杯，三样都能用。单人从七层回到五层正好要两件。')],
        '开采日轮晶矿取得日轮棱晶，用于制作黑笛。另需的骸海盐可在第五层发掘。返程代价见第17页。', 17)

    p.route('从黑笛到白笛', 5,
        [('ice-surface', '悬湖冰面与回程落脚点'), ('approach-front', '伊多前线入口')],
        [('制作黑笛',
          '在冰面标出回程的落脚点。本层上升负荷会暂时剥夺感官，测绘仪也会失去读数。发掘一块月纹遗物土，取得骸海盐和未鉴定的遗物。将骸海盐、日轮棱晶与月笛无序合成黑笛。'),
         ('鉴定命响之石',
          '将第五层的月纹出土物拿在主手，副手留空，右键遗物鉴定台。若只有日纹，副手放1片鸣纹碎片即可反转。石头与鉴定者绑定，多人游戏时应先把未鉴定的遗物交给白笛的使用者。'),
         ('刻制白笛',
          '主手持自己的命响之石，副手持黑笛，再次右键鉴定台。命响之石被消耗，黑笛保留。用测线盘定位伊多前线，在原址用纸右键绝界行祭坛，取得吊舱拓片。')],
        '第五层日纹遗物是生水杯，可消耗它获得一次上升保护。命响之石为二级遗物，命响之石和白笛都不能提供保护。', 18)

    p.route('乘下潜舱前往第六层', 5,
        [('dive-start', '舱口祭坛正中的铜板'), ('under-ice', '下潜舱与水下通道')],
        [('下潜前的准备',
          '下潜舱只向下运行，返回时要另修通道。若到第六层就折返，每人至少准备1件一级或特级遗物。若继续到第七层，每人至少准备2件。进入第六层后爬坡也可能触发诅咒。'),
         ('启动祭坛',
          '在伊多前线用本人的白笛右键主地标，按坐标找到舱口。站上祭坛中央的铜板，用白笛右键脚下。同伴在6秒内站上玻璃舱盖，主手留空右键脚下即可登舱。每次连同启动者最多搭乘4人。'),
         ('离开下潜舱',
          '舱体连续下降44格后停在水中。朝有灯的出口游，沿水下地砖穿过石拱。拱门外的下坡路通往旧都热泉。沿途记录水道和拱门的位置，供返程时辨认。')],
        '自行铺设通道下到第六层不需要白笛。无论从哪里下潜，向上返回都要承担相同的代价，详见第17页。', 17)

    p.route('旧都热泉与拟水', 6,
        [('sample-pool', '热泉旁的取样处'), ('sample-lamp', '石廊内用于检验水样的石灯')],
        [('铁雨',
          '潜行使用测线盘定位旧都热泉。空中出现火星后，可进入有实顶的石廊避雨，也可在任一只手持鳞伞潜行。预报风向鸡能显示距下一场铁雨或本场雨结束还有多少秒。'),
         ('检验水样',
          '用玻璃瓶取样。拟水在瓶底有逆流的迹象，直接饮用会中毒。空手右键点亮石灯，再用样本右键灯身。若得到拟水凝珠和空瓶，说明样本里有拟水。取样本身不会中毒。'),
         ('饮水和食物',
          '主手持生水杯，副手放玻璃瓶或空桶，右键即可取清水。热泉边的巢里有空前蜥蛋，空手取蛋，对水下冒气的气孔使用，煮熟后再烤一次，可带到生骸村交易。')],
        '沿热泉旁的石道向低处走可到达村口。第六层即使没有越过层界，触发上升诅咒也会成骸，处理方法见第17页。', 17)

    p.route('生骸村的工房与市场', 6,
        [('enter-village', '从长廊进入生骸村'), ('village-market', '广场上的交易摊位')],
        [('拓印和打磨',
          '站立使用测线盘定位生骸村。上第一段台阶后向左走，用纸右键村中白笛工房的台面，取得价值拓片。主手持自己的白笛，副手放1颗价值珠，右键白笛磨轮可打磨白笛。'),
         ('换取价值珠',
          '织匠收4份软绒，汤贩收2份骸海盐或3颗蔷子果，每份交易换1颗价值珠。发掘第六层遗物土也能取得价值珠。受伤时用1颗珠右键蜂巢旅舍的卧茧可恢复6点生命值。'),
         ('清算',
          '伤害居民或破坏受保护的设施会欠债。可在广场的白笛工房或眼底的清算之瞳支付价值珠，也可交付能换珠的货物。允许分次偿还，多付的部分会折为价值珠退回。')],
        '村内只有部分街道和楼梯处在力场空隙中，范围以测绘仪读数为准。手绘图可用于村内导航，取得方法见第30页。', 30)

    p.route('从生骸村到探窟队营地', 6,
        [('rival-clash', '空中对峙的龙鬃螺鸩'), ('meadow-fork', '通往第一座钟塔的引道')],
        [('龙鬃螺鸩',
          '出现火线后，向与火线垂直的方向移动。两只龙鬃螺鸩相撞或猛击都会震落毒鳞，岩檐和潜行时手持的鳞伞可以遮挡。已经中毒时，撑伞不能解毒。'),
         ('两座钟塔',
          '出村到崖边左转，沿铜线下坡，依次经过绿顶的“最后的钟塔”和断顶的“最最后的钟塔”。尽头大草原的花丛中有永伪虫。沿石路边缘可以采集永恒香，听到尖鸣时退回石路。'),
         ('营地与回想器',
          '沿铜线走到帐篷，空手查看行囊，按坐标找破红布。布下的旧行囊里每人可领1件回想器。潜行右键记录一幅近景，站立右键回看。再次记录前需在副手放纸。')],
        '进入第七层前，检查每人是否还留有2件一级或特级遗物。回想器不能用于抵消上升诅咒。返程方法见第17页。', 17)

    p.route('观测崖与七层立体地图', 7,
        [('spiral-side', '旋涡骨脊旁的低路'), ('approach-seventh', '通往第七层的入口')],
        [('旋涡骨脊',
          '进入Y=-289以下的区域后，副手留空，潜行使用测线盘定位旋涡骨脊。出现感觉反相时，手持探窟绳潜行，沿发亮的骨脊找低洞。不明巨影张开长肢时，可借顶棚和实墙遮挡。'),
         ('取得观测崖拓片',
          '站立使用测线盘找到观测崖。用纸右键原址的测标可取得最后一张拓片，用测线盘右键测标可查第六层村口的坐标。也可将拓片先用传报船寄回主世界（第19页）。'),
         ('合成七层立体地图',
          '用7种拓片各1张和1个指南针无序合成。把地图放在深渊，双手留空右键列出七处主地标的入口。若副手拿着某层的拓片，只会显示那一层的主地标。')],
        '第七层的地形下限和探窟路线为模组设定。不明巨影与感觉反相的原作细节仍待核实。上升前请先看第17页。', 17)

    p.route('从第七层返回第五层', 0,
        [('offering-vii', '第七层使用第1件遗物'), ('offering-vi', '到第六层后再使用第2件')],
        [('第七层到第六层',
          '上升前主手持已鉴定的一级或特级遗物，潜行对空右键。确认遗物已消耗，并收到第七层的保护提示。只放在背包中无效。未受保护时，触发上升诅咒或向上越层都会死亡。'),
         ('第六层到第五层',
          '到达Y=-288时，按住潜行键停在绳上。确认已进入不归之都，再用第2件遗物。爬到Y=-192即进入第五层，此后按第7页的方法分段攀爬。第六层没有保护时，诅咒发作或向上越层都会成骸。'),
         ('成骸后恢复人性',
          '因上升成骸，移动会变慢。回到主世界，主手另持1件一级或特级遗物，潜行对空右键复原。主动把自己献给村庄的人不能离村，详见第37页。')],
        '每件遗物只保护本人所在的这一层。离开该层即失效，向下离开也一样。同层重复使用不能叠加。可用遗物见第18页。', 18, '绝界行与生存返程')

def finds(p):
    p.start('出土遗物对照表','遗物鉴定台   /   原生矿层')
    p.para(101,'下表只列原生矿层。副手放1片鸣纹碎片可反转纹样。其他地点出土的遗物，先试水、火和声音（第32页）。红色级别可用于返程。',z=10.55,lh=16.8)
    tips=('主世界进入深渊，深渊中定位井心','在深渊中使用可获得22秒夜视',
          '手持潜行可抵挡铁雨与毒鳞','显示周围力场较弱的位置',
          '处理副手的砂砾，随机获得产物','预报铁雨的开始或结束时间',
          '测量脚下及上方6格、12格的力场','把铁锭、锁链或铁栏杆剪成铁粒',
          '为副手的桶或玻璃瓶装水','与鉴定者绑定，配合黑笛刻制白笛',
          '获得16秒力量Ⅱ与急迫Ⅱ','消耗火药攻击5.5格内的敌对生物',
          '把使用者拉向2至24格外的方块','使12格内可见的部分生物停滞3秒')
    assert len(tips)==len(RELICS)==len(GRADES)==14
    p.rect(L,136,M,22,INK,2)
    for x,label in [(7,'层'),(30,'纹'),(75,'遗物'),(153,'级别'),(198,'用途')]:
        p.text(L+x,151,label,B,9.2,LIGHT)
    for i,key in enumerate(RELICS):
        y=158+23.45*i
        if i//2%2==0:p.rect(L,y,M,23.45,MIST)
        p.text(L+7,y+15.6,LEVELS[i//2],B,9.7,BLUE)
        p.text(L+30,y+15.6,'日月'[i%2],R,9.7)
        p.pic(ART/('textures/item/'+key+'.png'),L+51,y+3.4,16.5,16.5)
        p.text(L+75,y+15.6,LANG['item.deepwell.'+key],B,10.2,INK,limit=70)
        g=GRADES[i]
        p.text(L+153,y+15.6,'特一二三四'[g]+'级',B,9.7,RED if g<2 else MUTE)
        p.text(L+198,y+15.6,tips[i],R,9.25,INK,limit=M-201)
        if i%2:p.rule(L,y+23.1,M)
    p.note('从第六层返回第五层，每人需使用1件。从第七层返回第五层，每人分两次使用，共2件。两人同行共需4件。命响之石和白笛不能抵消诅咒。详见第17页。',17)
    p.end()


def post(p):
    p.route('使用传报船寄送物品', 0,
        [('blocked', '上方横梁挡住了放飞路线'), ('received', '在主世界用收报匣领取邮件')],
        [('制作与指定收件人',
          '工作台上排放3张纸，中排依次放线、软绒、线，下排正中放箱子，可制成2艘船。默认寄给自己。主手持船右键潜行的同伴可指定收件人，潜行对空右键可改回自己。'),
         ('放飞',
          '主手持船，副手放货物，站立对空右键。第一至七层上方所需的净空依次为6、6、9、12、15、24、24格。载量依次为16、16、8、4、2、1、1件。超出载量的物品留在副手。'),
         ('从第六、七层寄回拓片',
          '这两层要先将本人的白笛放在副手，站立使用传报船进行整备，再把副手换成拓片放飞。还可寄送纸、书与笔、成书、已绘制的地图和探窟测线盘。')],
        '收报匣的配方是箱子居中，左右各1个铜锭，上方1张纸。收件人在主世界空手右键收报匣即可取件。最多积压8封邮件。', None, '传报船与收报匣')

def side_trips(p):
    from side_trips import TRIPS
    from resident_trips import TRIPS as PEOPLE
    assert len(TRIPS)==11 and len(PEOPLE)==8 and p.page==19
    guides=(*TRIPS,*PEOPLE)
    p.start('专题教程目录','地点、人物与村庄')
    p.text(L,101,'单击页名打开教程。页脚的“专题”链接可返回本页。',R,10.9,BLUE)
    rows=[(num,name) for name,num,*_ in guides]+[(0,'安装与升级')]
    for i,(num,title) in enumerate(rows):
        y=115+i*19.6
        link=i+21
        p.rule(L,y,M)
        p.text(L+2,y+13.5,LEVELS[num-1]+'层' if num else ('遗物' if link==32 else '安装'),B,9.5,BLUE)
        p.text(L+48,y+13.5,title,B,10.35,INK if link<32 else BLUE,limit=M-82)
        p.text(W-L-3,y+13.5,f'{link:02}',B,10.15,RED,'right')
        p.link(L,y,M,19.6,link)
    p.note('第2页列有完整的七层路线。各层标题旁的Y值表示玩家所处的高度。',2)
    p.end()
    for trip in guides:
        p.route(*trip)


def last(p):
    p.start('安装与升级','Minecraft Java 版')
    y=102
    for head,desc in [
        ('安装模组',
         '退出游戏。在启动器中确认完整版本号和加载器，将对应的1个JAR文件放入该实例的mods文件夹。Fabric另需匹配的Fabric API。联机时客户端与服务器安装相同的游戏、加载器和模组版本。'),
        ('旧存档升级',
         '关闭游戏或服务器，完整备份存档与配置，在副本中测试升级。旧入口仍能用。旧村不补挖下街，仍可找摊主办委托。主动献身和交接都不可撤销，操作前先留一份存档。'),
        ('定位与紧急返程',
         '手持力场测绘仪潜行右键，按6打开七层路线。星之罗盘定位井心，测绘仪定位返程门，测线盘定位地标，探窟笛定位遗物土。原返程点受阻时，双手留空，潜行右键来时的门可尝试返回主世界出生点附近。')]:
        p.text(L,y,head,T,13.1,BLUE)
        y=p.para(y+20,desc,z=10.6,lh=16.7)+14
    p.rule(L,y-6,M)
    y=p.para(y+13,'本手册对应封面标注的模组版本。入口、越层代价、部分遗物和七层路线为游戏改编。沿途照片取自实机，部分拍摄使用了测试布景。封面及剖面为示意图。',z=9.9,lh=15.5,col=MUTE)
    if y>440:p.broken.append(('last',y))
    for i,(label,fill,url) in enumerate([('下载最新版模组',RED,TAG),('打开在线 Wiki',BLUE,WEB)]):
        x=L+i*(M+10)/2
        w=(M-10)/2
        p.rect(x,449,w,35,fill,4)
        p.text(x+w/2,471,label,B,11,LIGHT,'center')
        p.link(x,449,w,35,url)
    p.text(W/2,509,'powchan.github.io/made-in-abyss/wiki/',B,10,BLUE,'center')
    p.link(L,492,M,25,WEB)
    p.text(W/2,531,'Made in Abyss   /   非官方同人模组',R,8.7,MUTE,'center')
    p.end()


DRAW = (cover,contents,kit,routes,finds,post,side_trips,last)

if __name__=='__main__':
    book=Press()
    for draw in DRAW:
        draw(book)
    book.final()

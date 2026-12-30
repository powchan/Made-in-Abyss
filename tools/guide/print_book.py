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
            self.text(W-L,32,'选包与安装    32',B,9.2,RED,'right')
            self.link(W-L-96,15,96,25,32)
        else:self.text(W-L,32,right,B,8.4,MUTE,'right')
        self.rule(L,41,M)
        self.text(L,75,title,T,23,INK,limit=M)
        self.rule(L,H-39,M)
        self.text(L,H-21,'来自深渊    /    探窟入门手册',B,8,MUTE)
        self.text(W-L-38,H-21,'看封面' if self.page==2 else '回目录',B,8.5,BLUE,'right')
        self.text(W-L,H-20,f'{self.page:02}',B,11,RED,'right')
        self.link(W-L-85,H-36,68,29,1 if self.page==2 else 2)
        self.text(W/2,H-21,VERSION,R,7.8,MUTE,'center')
        if self.page!=20:
            self.text(W-L-103,H-21,'短途',B,8.55,BLUE,'right')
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
        if self.page!=32:self.broken.append(('length',self.page))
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
    p.text(L,493,'第一次，只去吊篮旁的草地。',B,12,BLUE)
    p.text(L,515,'下次带上太阳玉，看看更深的地方。',R,11.5)
    p.text(L,564,'非官方同人模组   /   含后续情节',R,8.75,MUTE)
    p.text(W-L,564,'v'+VERSION+'    ·    探窟纪行',B,8.75,RED,'right')
    p.link(0,325,W,240,2)
    p.end()


def contents(p):
    p.start('这一趟，走到哪儿？','路线与页码')
    p.pic(ROOT/'wiki-src/art/descent.jpg',L,94,118,363,.49,.45)
    p.text(L,473,'大穴纵剖面示意',R,8.25,MUTE)
    stops=[
       (3,'出发前，把东西带齐'),(4,'一层，吊篮旁的草地'),(5,'带着太阳玉回家'),
       (6,'树冠与埋葬塔'),(7,'绳子怎么挂，何时该停'),(8,'二层，倒悬林与监视基地'),
       (9,'三层，沿着横穴走'),(10,'四层，找小屋和回程遗物'),(11,'五层，刻出自己的白笛'),
       (12,'从伊多前线乘舱下潜'),(13,'六层，辨水和避雨'),(14,'进生骸村做第一笔买卖'),
       (15,'躲过龙鬃螺鸩，沿钟塔去营地'),(16,'七层，带回最后一张拓片'),
       (17,'七层怎么活着回来'),(18,'十四件遗物对照表'),(19,'寄信与扎营'),(20,'短途探窟和安装说明')]
    for i,(page,title) in enumerate(stops):
        y=105.5+i*21.5
        ink=RED if page==17 else INK
        p.text(164,y,title,B if page in (3,4,8,9,10,11,13,16,17) else R,10.45,ink,limit=W-L-190)
        p.text(W-L,y,f'{page:02}',B,9.3,ink,'right')
        p.rule(164,y+6,W-L-164,LINE,.39)
        p.link(159,y-14,W-L-154,21.2,page)
    p.note('点页名跳转。已经到六层或七层了？点这里看第 17 页的回程代价。',17)
    p.end()


def kit(p):
    p.start('出发前，把东西带齐','第一次下井   /   工作台')
    p.para(101,'一颗钻石留给星之罗盘。先做好前五样，第六样要等你从井里带回陶片和鸣纹碎片。每格放一件，空格留空。')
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
    p.note('铁镐、食物、火把和垫脚方块也带上。鉴定台摆在家里。1.19 系列使用模组补入的探窟刷。')
    p.end()

def routes(p):
    p.route('从吊篮下到小桥',1,
        [('echo','出发时认准绳子和桥两边的灯'),('side-path','从这根灯柱旁拐到左边的小桥')],
        [('把家门口的空地留出来',
          '在主世界挑块平地，主手拿星之罗盘，站直朝空气右键。主世界的地面会原样留着，人到奥斯的吊架边。先回头认一下地上的青色星纹，回来时就走这道门。'),
         ('下绳，别急着走山路',
          '背对街道，穿过两盏灯。走到木桥尽头，贴上绳子，松开前进键。按潜行可以停住，松开就往下滑。脚踩到木板，朝来路退一步。'),
         ('看出发时的左手边',
          '走到下坡的路口，先低头看。两盏灯之间有座小桥，桥那头就是草地。过桥，举起赤笛对空右键，顺着回声找地上的弯月纹。')],
        '联机时，大家可以各选各的出发点。进井会落在同一座吊架旁，回家时星纹门会记得每个人从哪儿来。')
    p.route('带着太阳玉回家',1,
        [('outcrop','墙上有矿，脚下有一对日月纹'),('sun','把月纹出土物拿到鉴定台前')],
        [('同一块土，刷三下',
          '手里拿刷子，瞄准月纹遗物土右键。等刷子抬起来再刷，看到 2/3 就再来一下。捡起未鉴定遗物和两片祈祷陶片。直接用镐挖会毁了遗物。'),
         ('再找日纹，顺手挖两块矿',
          '赤笛能找到本层 48 格内还没刷完的遗物土，高低也算距离。刷完这对，拿铁镐挖墙上的两块鸣纹矿。回到绳子上按住跳跃，爬回桥面。沿桥走，空手点星纹门。'),
         ('先把副手腾空',
          '主手拿月纹出土物，副手留空，点鉴定台拿太阳玉。回到深渊，手持右键能看清暗处约 22 秒。在家就把它放上遗物展台。日纹会开出另一只星之罗盘。')],
        '碎片会用掉。先留两片，一片做测线盘，一片做苍笛。点这里回第 3 页看测线盘的摆法。',3)
    p.route('这一趟，去树上看看',1,
        [('grove-branch','顺着水车边的石阶上树'),('burial-gallery','沿墙下到埋葬塔，再找下一段石阶')],
        [('从吊篮换个方向走',
          '走水车旁的石阶，一路爬到树冠。横倒的树干通进树洞，站稳吹笛，找树居化石群里的另一对遗物土。带够纸和火把再往墓坡走。'),
         ('在墓坡拓下第一张图',
          '副手留空，站直用探窟测线盘查主地标。找到祈祷骸骨墓坡，主手拿纸，右键原址的地标台面。每层都有这样一张拓片，七张凑齐就能合成立体地图。'),
         ('从台面往里看',
          '沿灯边的浅色台阶走下去，贴墙转弯进埋葬塔。别急着挖开壁龛，拿刷子拂去浮土，仔细看看露出来的手。回到崖边，挑块适合接绳的岩石。')],
        '测线盘站直用能查主地标，潜行用能查另一条路。光点只指方向，遇到断崖要自己铺路。')
    p.route('先练一次，爬回原处',0,
        [('span','从崖边垫几块圆石，留出挂绳的位置'),('back-gate','认准星纹门，回去时空手点它')],
        [('站在崖边，看看脚下',
          '三根线在工作台竖着摆，做八节探窟绳。对准完整方块的底面右键挂第一节。再拿绳点够得着的任意一节，新绳就会续在最下面。水和方块都会挡住绳尾。'),
         ('找个低处练停步',
          '松手下滑，跳跃上爬，按住潜行悬停。前五层默认净上升超过 3.5 格才开始积负荷，力场越强涨得越快。每满 6 点发作一次，别等看不清才停。'),
         ('让负荷清零，再爬下一段',
          '保持同一高度 30 个游戏刻，通常约一秒半，或从最高点下降 1.75 格。症状要等它自己退。主手用测绘仪看头顶六格和十二格的读数，选低的地方修平台。回一层找门，跟着仪表上的箭头，变成方框后再对高度。')],
        '以上停步法只用来分段爬绳。六、七层向上越界另有代价，先翻第 17 页。',17,'探窟绳与上升负荷')
    p.route('树上传来一声呼救',2,
        [('ride-up','放开潜行，站到铜环中间'),('skyfall-top','水往上流，先看好从哪根树枝上岸')],
        [('抬头找鸟，再过桥',
          '脚下低于 Y 192 就到了诱惑之森。听见呼救先看树冠，泣尸鸟会把同类也引来。站直用盘找监视基地，遇到逆风就蹲着过桥。'),
         ('上吊笼时要站直',
          '走到铜环正中，松开潜行，空手右键脚下。等吊笼停稳再出去。把书、羽毛和鸣纹碎片无序合成探窟生物志，拿着它点楼上的望远镜，看看枝上的捕风猴。'),
         ('从倒悬林找破飞船',
          '副手空着，潜行用盘找天上瀑布。在水柱里站直往上，潜行往下。出水沿着树干走，飞船就卡在枝间。上行时吊笼和瀑布都会涨负荷。')],
        '刷二层遗物土拿软绒。赤笛、软绒和一片鸣纹碎片无序合成苍笛。站直吹找土，蹲下吹给同伴报位置。')
    p.route('大断层里，沿着树根走',3,
        [('approach-wreck','两道护栏把路引向甲板'),('fault-window','侧洞尽头是断崖，别踩空')],
        [('先在船上补绳',
          '站直用测线盘找船骸。刷三层遗物土，把断崖丝分两份。一份放工作台能做十二节绳，拿到甲板上点旧船绞盘能换十六节。另一份留给月笛。'),
         ('回到上沿，找弱者之道',
          '副手留空，潜行用盘。顺粗树根走进横穴，摘几颗蔷子果，能把毯毯鼠引回石头上。被甘瓶兽黏住就用斧头砍。主洞一路往低处走，穿过 Y 0 就到了四层。'),
         ('听见风声，先靠墙',
          '明亮的岩窗直通断崖。圆雀一展开翼膜就退到侧面，让实墙挡在身前。回程若看见发光的传报船往下沉，先在绳上停一停。那是只有你看得见的幻象。')],
        '把苍笛、断崖丝、紫水晶碎片无序合成月笛。回去要拐弯的地方，在墙上插一支火把。')
    p.route('先找小屋，再去水边',4,
        [('approach-refuge','沿红边的桥找到娜娜奇的隐居小屋'),('goblet-bank','平蔓的水盆上会冒白汽')],
        [('用一片叶子解毒',
          '站直用盘找小屋，在里外各测一次力场。选读数低的地方接绳。空手点附近成熟的净棘兰，拿一片叶子点屋内诊疗台，能解毒、止反胃、回三颗心，还有八秒再生。'),
         ('看到白汽，给自己留条退路',
          '穿弹兽在水盆边守着。力场强的地方，它能预判你要往哪儿跑。等它认准落点再变向，绕到实墙后面。一路爬到出血就停，解毒治不了上升负荷。'),
         ('每人先留两件一级遗物',
          '在四层各刷一块日纹和月纹，副手留空，逐件鉴定。日纹是幽光眼镜，月纹是断铁剪。想把眼镜留着用，就再找一件。进村时别把最后两件拿去换珠子。')],
        '月笛收好，再采一份日轮棱晶。黑笛还缺的骸海盐，到五层再找。打算下到七层，先看第 17 页。',17)

    p.route('白笛得自己刻',5,
        [('ice-surface','冰沿留一个能摸到的出口'),('approach-front','沿灯走进伊多前线')],
        [('冰面下还有一座湖',
          '先回头看清从哪儿上岸。五层往上走会短暂失去感觉，连仪表也会看不清。吹笛找遗物土，刷一块月纹，带走骸海盐和出土物。'),
         ('先做黑笛，再鉴定石头',
          '月笛、日轮棱晶和骸海盐在工作台无序合成黑笛。将来谁要吹白笛，就让谁在鉴定台亲手鉴定五层月纹。只有日纹也行，鉴定时副手放一片鸣纹碎片。'),
         ('主手拿石头，副手拿黑笛',
          '看清命响之石上刻的是自己的名字，再右键鉴定台。收起刻好名字的白笛。站直用盘查伊多前线，拿这支白笛点基地台面，记下祭坛坐标。')],
        '五层日纹正常鉴定能拿到生水杯，可以保一次越层。白笛和命响之石都不能抵消回程代价。')
    p.route('舱门只等六秒',5,
        [('dive-start','站在铜板正中，低头用自己的白笛'),('under-ice','透过舱壁往外看，冰面已经在头顶')],
        [('先问一句，怎么回来？',
          '下潜舱只能往下走。回程要自己修绳路，每人还要备好能消耗的遗物。只去六层留一件，去七层至少留两件。多走一趟高低路，可能就得多备一件。'),
         ('等人到齐再开舱',
          '站到祭坛正中，用自己的白笛右键脚下。叫同伴踩上玻璃舱盖，空手点脚下，六秒内登舱。算上开舱的人，最多四人。黑笛只能得到提示。别人刻过名字的白笛，也开不了舱。'),
         ('从冰下游向亮处',
          '看着高度往下走，舱会连续下降 44 格。落到水里，朝有灯的出口游，沿水下的地砖往前。穿过石拱，通向热泉的路就在脚下。')],
        '从井口到底都在同一个维度。想自己搭路、挖到六层也行。自行下潜一样要付回程代价。点这里先看第 17 页。',17)
    p.route('别一口喝掉瓶里的水',6,
        [('sample-pool','先拿空玻璃瓶点池面'),('sample-lamp','空手点灯，再拿样本点它')],
        [('火星一落，进石廊',
          '潜行用盘找旧都热泉。看到火星，先找头顶有实心方块的地方避铁雨。二层的鳞伞握在任一只手里，潜行就能遮住头顶。三层的预报风向鸡能告诉你还要等多久。'),
         ('装一瓶，拿去照灯',
          '装瓶本身没事。看瓶底有没有东西逆着水流动。进石廊，空手右键点亮石灯，再用样本点它。拿到拟水凝珠和空瓶，就知道这瓶喝下去会中毒。'),
         ('临走时，去巢边看看',
          '想要清水，副手放空瓶或桶，主手用生水杯。泉边巢里还有空前蜥蛋。空手取一枚，拿蛋点水下冒白气的气孔，捞出来连壳烤一次，带去村里找汤贩。')],
        '从热泉往低处走去村口。打算往回翻墙或爬坡，先看第 17 页。六层的上升负荷发作也会成骸。',17)
    p.route('进生骸村做第一笔买卖',6,
        [('enter-village','长廊尽头就是街市'),('village-market','先空手问价，再拿货物交易')],
        [('沿泉边石道往下走',
          '站直用盘找生骸村。进门先空手跟街上的生骸说话，问旅舍和工房在哪。右手边蜂巢旅舍的卧茧，花一颗珠可以回三颗心，不能治成骸，也不设重生点。'),
         ('先挣一颗价值珠',
          '拿两份骸海盐或三颗蔷子果找汤贩，也可以拿四份软绒找织匠。换到一颗珠后，想喝汤就找汤贩。想磨笛，上第一段阶梯往左走，主手白笛、副手一颗珠，点工房台面。'),
         ('打坏东西，账记在谁头上？',
          '谁动手谁还。去广场，或沿后街下到眼底，拿价值珠或商贩肯收的货抵债。不够可以分几次，多付会找零。别拿最后两件保回程的遗物去换钱。')],
        '村里有庇护，可以走楼梯。离开街巷，别把庇护算进回程。磨好的白笛放副手，主手遗物的冷却时间缩短 35%。')
    p.route('看见火线，往侧面躲',6,
        [('rival-clash','两只龙鬃螺鸩在空中争地盘'),('meadow-fork','出了村门左转，看两座钟塔')],
        [('毒鳞会从头顶落下来',
          '龙鬃螺鸩亮出火线时横着躲，千万别沿桥直退。两只撞在一起或者猛击时，赶快找石檐。大王卵蜥忽然缩回壳里，先抬头看天。平时试试喂它水菇。'),
         ('过了第二座钟塔，别穿花田',
          '出村走到崖边左转，顺铜线下坡。经过绿顶钟塔，再绕过断顶的那座。留在石路上就能摘永恒香。草原深处藏着永伪虫，踩进花丛会惊动它们。沿铜线走到底就是帐篷。'),
         ('选一处最想带回家的景色',
          '空手翻帐篷间的行囊，按坐标找破红布。布下的回想器每人能领一件。潜行右键记一幅近景，站直右键回看，回主世界也行。重拍要把纸放副手。')],
        '准备去七层，先确认背包里还有两件可以消耗的一级或特级遗物。没备齐就先留在六层。',17)
    p.route('把最后一张拓片带回去',7,
        [('spiral-side','沿着明暗交错的骨脊往下'),('approach-seventh','观测崖在前方，记下来路')],
        [('脚下到了 Y -289',
          '走低路，别先往上跳着试。副手留空，潜行用盘找旋涡骨脊。脚步和回声对不上时，手里拿探窟绳潜行，沿亮骨找低洞。见灰尘打转，找实顶，借岩石挡住巨影的视线。'),
         ('站直用盘，查观测崖',
          '把纸放主手，点原址的测标，收好拓片。再用盘点测标，记下六层村口的坐标。怕在回程弄丢，可以用传报船先把拓片寄走，做法在第 19 页。'),
         ('回去以后，把七张图拼起来',
          '每层的拓片各一张，外加一只原版指南针，无序合成七层立体地图。把它放在深渊，空手点一下，看全部入口。副手拿一张拓片，就只看对应的那一层。')],
        '第七层的巨影与感觉反相仍有设定待核。这里的地形下限和探窟办法是模组改编。上行前先读下一页。',17)
    p.route('七层怎么活着回来',0,
        [('offering-vii','七层先用一件，等到保护提示'),('offering-vi','一到六层就停，再用第二件')],
        [('七层，先献第一件',
          '主手拿已鉴定的一级或特级遗物，潜行对空右键。看到七层到六层的保护提示再爬。只放在背包里没用。没保护时，负荷发作或向上越界都会死亡。'),
         ('停在 Y -288，换第二件',
          '一到六层就按住潜行，在绳上停稳。主手换另一件，对空右键确认保护，再爬到 Y -192。六层没保护，负荷发作或向上越界都会成骸。回到五层后照第 7 页分段爬。'),
         ('成骸以后，回家还能恢复',
          '走路会变慢，回主世界和重进游戏都不会自愈。回到主世界，主手另拿一件一级或特级遗物，潜行对空右键，看到人性恢复的提示才算成功。')],
        '每件只保本人当前一层，离层就失效，往下走也算。同层不能叠加。点这里查哪些遗物能用。',18,'绝界行   /   生存回程')


def finds(p):
    p.start('十四件遗物对照表','鉴定台   /   按出土层和纹样查')
    p.para(101,'副手空着，按原纹鉴定。副手拿一片鸣纹碎片，可以对调日月纹。红色等级表示成品可以用来保一次越层。',z=10.55,lh=16.8)
    tips=('主世界进井，井里看井心方向','右键在暗处看清一会儿',
          '握住潜行，遮住铁雨和毒鳞','右键看光指向哪片薄弱力场',
          '把砂砾放副手，主手摇壶','听六层铁雨还有多久来或停',
          '看脚下、上方六格和十二格的力场','把副手的锁链或铁锭剪成铁粒',
          '副手放桶或玻璃瓶，接清水','亲手鉴定，副手拿黑笛去刻名',
          '增强臂力，挖掘得更快','副手拿火药，击退近处的猎手',
          '勾住二十四格内的岩壁荡过去','让近处看得见的猎手停三秒')
    assert len(tips)==len(RELICS)==len(GRADES)==14
    p.rect(L,136,M,22,INK,2)
    for x,label in [(7,'层'),(30,'纹'),(75,'遗物'),(153,'级别'),(198,'拿来做什么')]:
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
    p.note('六层往上保一次，七层回五层至少两件。命响之石是二级，做成白笛也不能抵。点这里看第 17 页的操作。',17)
    p.end()


def post(p):
    p.route('把最怕丢的东西先寄走',0,
        [('blocked','气囊头顶空间不够，挪开几步'),('received','回主世界空手点收报匣')],
        [('备两艘船，试寄一件小东西',
          '工作台上排放三张纸，中排放线、软绒、线，下面正中放箱子。主手拿传报船，默认寄给自己。让朋友蹲下，拿船点他就能改收件人。潜行对空用一次，改回自己。'),
         ('留出气囊升空的地方',
          '一到五层，副手放物品，主手持船站直朝空处右键。六七层先把自己的白笛放副手，站直用船整备。再换成拓片、纸、书与笔、成书、填好的地图或测线盘，放飞。'),
         ('等信的时候，架锅煮汤',
          '把探窟锅放在点燃的营火上。主手拿骸海盐，副手放生牛肉，点锅。八秒后拿碗盛。回主世界，背包空一格，主手空着点收报匣，收件人本人才能取走。')],
        '工作台中间放箱子，左右各放一块铜锭，上方放一张纸，做收报匣。床和充能重生锚留在主世界，深渊里使用会爆炸。',None,'传报船与营地')


def side_trips(p):
    from side_trips import TRIPS
    assert len(TRIPS)==11 and p.page==19
    p.start('今天想去哪儿？','短途探窟   /   随手查')
    p.text(L,101,'点页名出发。想换一条路，点页脚的「短途」回来。',R,10.9,BLUE)
    rows=[(num,name) for name,num,*_ in TRIPS]+[(0,'选安装包、从旧版升级、下载最新版')]
    for i,(num,title) in enumerate(rows):
        y=122+i*31.7
        link=i+21
        p.rule(L,y,M)
        p.text(L+2,y+20,LEVELS[num-1]+'层' if num else '安装',B,9.9,BLUE)
        p.text(L+48,y+20,title,B,11,INK,limit=M-82)
        p.text(W-L-3,y+20,f'{link:02}',B,10.65,RED,'right')
        p.link(L,y,M,31,link)
    p.note('想接着上一次的进度往下走，点这里翻回七层路线目录。',2)
    p.end()
    for trip in TRIPS:
        p.route(*trip)


def last(p):
    p.start('装好以后，从一层走起','安装与随手查')
    y=102
    for head,desc in [
        ('启动器里看完整版本号',
         '先退出游戏，按游戏小版本和加载器选一个 JAR 放进对应实例的 mods 文件夹。Fabric 另装匹配的 Fabric API。联机时，双方的游戏、加载器和模组版本都要一致。'),
        ('从老版本过来',
         '先停服，完整备份存档和配置，拿副本试。旧门可以用，导流锚已经失效。旧地形会保留，错过的建筑不会自动补齐。想走完书里的路，建议开新世界。'),
        ('不知道下一步去哪儿',
         '拿力场测绘仪潜行右键，按 6 看七层路线。找门看测绘仪，找井心用星之罗盘，找地标用测线盘，找遗物土就吹笛。按生存模式来试。卡在门口时，双手腾空，潜行点门能尝试退到主世界出生点附近。')]:
        p.text(L,y,head,T,13.1,BLUE)
        y=p.para(y+20,desc,z=10.6,lh=16.7)+14
    p.rule(L,y-6,M)
    y=p.para(y+13,'本手册对应封面标注的模组版本。入口、越层代价、部分遗物和七层路线为游戏改编。沿途照片取自实机，部分拍摄使用了测试布景。封面及剖面为示意图。',z=9.9,lh=15.5,col=MUTE)
    if y>440:p.broken.append(('last',y))
    for i,(label,fill,url) in enumerate([('下载最新版模组',RED,TAG),('查在线图鉴与配方',BLUE,WEB)]):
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

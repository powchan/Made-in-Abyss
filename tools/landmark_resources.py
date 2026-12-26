"""Run after tools/depths/build.py and tools/site_fauna.py to populate the landmark resources."""
from pathlib import Path
import json, struct, zlib
ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
ART=RES/'assets/deepwell'
DATA=RES/'data/deepwell'
def get(p):return json.loads(p.read_text('utf8'))
def save(p,d,pretty=False):
    p.parent.mkdir(parents=True,exist_ok=True)
    text=json.dumps(d,ensure_ascii=False,indent=2 if pretty else None,separators=None if pretty else (',',':'))
    if p.is_file() and p.read_text('utf8').endswith('\n'):text+='\n'
    p.write_text(text,'utf8',newline='\n')
def tile(name,i,stamp=False):
    # Each device and rubbing shares a different ten-line, high-contrast seal.
    motifs=[
        '...0000.../..00..00../..0.00.0../...0000.../....00..../.00000000./.0..00..0./...0..0.../..000000../.0......0.',
        '....00..../.0..00..0./..000000../....00..../.00000000./..0.00.0../.0..00..0./...0000.../..0.00.0../....00....',
        '....0...../....00..../...0000.../..0.0.00../.0..0..00./....0...../0000000000/.00....00./..000000../.0..00..0.',
        '...0..0.../.0.0..0.0./.00000000./..00..00../...0000.../....00..../.00.00.00./..000000../....00..../..000000..',
        '...0000.../..00..00../.00.00.00./.0.0..0.0./.0.0..0.0./.0.0000.0./.00....00./..000000../....00..../...0000...',
        '....00..../...0000.../..0.00.0../.0..00..0./000.00.000/0.0.00.0.0/000.00.000/....00..../...0000.../..000000..',
        '....00..../....00..../...0000.../..0.00.0../00.0..0.00/00.0..0.00/..0.00.0../...0000.../....00..../....00....',
        '.00000000./.0..00..0./..000000../.0.0..0.0./..000000../...0..0.../..000000../....00..../...0000.../....00....']
    design=motifs[i].split('/')
    accent=['8ee2a0','6fdaba','f6b378','ff9ebf','82d7ff','ffcc75','cc9aff','f7d492'][i]
    def shade(c,d=0):return bytes(max(0,min(v+d,255))for v in bytes.fromhex(c))+b'\xff'
    def pixel(x,y):
        noise=((x*17+y*29+x*y*7+i)%17)-8
        if 3<=x<=12 and 3<=y<=12 and design[y-3][x-3]=='0':
            return shade('5a2931' if stamp else accent,noise+(14-y if not stamp else 0))
        if stamp:
            if x==0 or y==0 or x==15 or y==15 or (x in (1,14) and y in (1,14)):return bytes(4)
            if x in (1,14) or y in (1,14):return shade('643a2d',noise)
            if x==2 or y==13:return shade('ab7048',noise)
            return shade(accent,noise+6)
        if x in (0,15) or y in (0,15):return shade('192530',noise)
        if x in (1,14) or y in (1,14):return shade('d9aa62' if x<8 or y<8 else '99643d',noise)
        if x in (2,13) and y in (2,13):return shade('fff5ba')
        return shade('274054',noise)
    flat=b''.join(b'\0'+b''.join(pixel(x,y) for x in range(16))for y in range(16))
    def part(tag,b):return struct.pack('>I',len(b))+tag+b+struct.pack('>I',zlib.crc32(tag+b))
    raw=b'\x89PNG\r\n\x1a\n'+part(b'IHDR',struct.pack('>IIBBBBB',16,16,8,6,0,0,0))+part(b'IDAT',zlib.compress(flat))+part(b'IEND',b'')
    (ART/'textures'/('item' if stamp else 'block')/(name+'.png')).write_bytes(raw)
def block(k,i,layer):
    tile(k,i)
    save(ART/'models/block'/f'{k}.json',{'parent':'minecraft:block/cube_all','textures':{'all':'deepwell:block/'+k}})
    save(ART/'models/item'/f'{k}.json',{'parent':'deepwell:block/'+k})
    save(ART/'blockstates'/f'{k}.json',{'variants':{'':{'model':'deepwell:block/'+k}}})
    drop=k if k.endswith('_atlas') else layer+'_crag'
    save(DATA/'loot_tables/blocks'/f'{k}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'deepwell:'+drop,'functions':[{'function':'minecraft:explosion_decay'}]}]}]})
def main():
    bands=get(RES/'deepwell-depths.json')
    tags=RES/'data/minecraft/tags/blocks/mineable/pickaxe.json'
    picks=get(tags)
    locales=['zh_cn','en_us']
    lang=[get(ART/'lang'/(l+'.json')) for l in locales]
    for l,d in zip(locales,lang):
        d.update(get(ROOT/'.cache/site_fauna'/(l+'.json')))
    def name(key,zh,en):
        lang[0][key]=zh;lang[1][key]=en
    landmarks=[
        ('祈祷骸骨墓坡','Prayer Skeleton Terrace','献花石','Offering Stone','跪祷','Prayer','拿一根骨头来祭扫，带两朵永恒香回家。','Offer a bone for two eternal flowers.'),
        ('监视基地','Seeker Camp','逆树望台','Inverted Lookout','逆树','Inverted Tree','拿望远镜或测线盘点这里。周围 32 格的敌怪会发光 10 秒。','Use a spyglass or survey chart to reveal hostiles within 32 blocks for 10 seconds.'),
        ('大断层的悬壁船骸','The Stranded Vessel','旧船绞盘','Ship Winch','断桅','Mast','拿一份断崖丝来绞绳，一次出十六节。从甲板缺口下到底舱。','Spin cliff silk into sixteen rope segments. Look below the split deck for the hold.'),
        ('娜娜奇的隐居小屋','Nanachi’s Hideout','树屋诊疗台','Treehouse Infirmary','巨杯','Goblet','拿一片净棘兰叶来，能解中毒和反胃，回复 6 点生命，再生 8 秒。坐一会儿，等爬升归零。','Use a purging leaf to clear poison and nausea, heal 6 health and gain 8 seconds of regeneration.'),
        ('前线基地 · 伊多前线','Ido Front','绝界行祭坛','Last Dive Altar','吊舱','Capsule','拿黑笛点祭坛，为自己补氧、缓降并定位生骸村。换自己的白笛，周围十二格的同伴也能同行。','Use a black whistle for water breathing, slow falling and village coordinates. With your own white whistle the effects reach allies within 12 blocks.'),
        ('生骸村 · 伊路布鲁','Iruburu · Village of the Hollows','村中白笛工房','Village Whistle Workshop','价值','Value','主手命响之石，副手黑笛，刻自己的白笛。主手换成自己的白笛、副手放价值珠，付一颗珠打磨，得一分钟祝福。','Carve your white whistle with a life stone and an offhand black whistle. Polish your own white whistle with one offhand value pearl for a minute of blessing.'),
        ('最终之涡 · 星瞳遗址','Eye of the Vortex','星瞳共鸣台','Iris Resonator','星瞳','Iris','拿自己的白笛唤醒星瞳，获得 90 秒夜视和 30 秒缓降。上升时依然要看负荷。','Use your named white whistle for 90 seconds of night vision and 30 seconds of slow falling. Watch your ascent load.')]
    ids=[]
    for i,band in enumerate(bands):
        k=band['id']
        z,e,obj,o,seal,glyph,help,hint=landmarks[i]
        key=k+'_landmark';tag=k+'_imprint'
        band['blocks']['landmark']='device'
        band['items']['imprint']='tip'
        name('deepwell.land.'+k,z,e)
        name('deepwell.hallmsg.site.'+k,help,hint)
        name('block.deepwell.'+key,obj,o)
        name('block.deepwell.'+key+'.tip',z+'。空手查看，主手拿纸拓印。只在原址生效。',e+'. Inspect empty-handed. Use paper to make a rubbing at the original site.')
        name('item.deepwell.'+tag,seal+'拓片',glyph+' Rubbing')
        name('item.deepwell.'+tag+'.tip','副手拿着，主手用测线盘找'+z+'。七种拓片加指南针能做立体地图。','Hold offhand with a survey chart to find '+e+'. Craft all seven with a compass.')
        block(key,i,k);tile(tag,i,True)
        save(ART/'models/item'/f'{tag}.json',{'parent':'minecraft:item/generated','textures':{'layer0':'deepwell:item/'+tag}})
        ids.append({'item':'deepwell:'+tag})
        if 'deepwell:'+key not in picks['values']:picks['values'].append('deepwell:'+key)
    bands[6]['blocks']['atlas']='device'
    block('vortex_atlas',7,'vortex')
    if 'deepwell:vortex_atlas' not in picks['values']:picks['values'].append('deepwell:vortex_atlas')
    save(DATA/'recipes/vortex_atlas.json',{'type':'minecraft:crafting_shapeless','ingredients':ids+[{'item':'minecraft:compass'}],'result':{'item':'deepwell:vortex_atlas','count':1}})
    resume=DATA/'advancements/recipes'
    unlock=json.loads((resume/'ruin_chart.json').read_text('utf8').replace('deepwell:ruin_chart','deepwell:vortex_atlas').replace('deepwell:echo_flake','deepwell:rim_imprint'))
    save(resume/'vortex_atlas.json',unlock)
    name('block.deepwell.vortex_atlas','七层立体地图','Seven-Layer Relief Map')
    name('block.deepwell.vortex_atlas.tip','在深渊放下后空手右键，查七层入口。副手拿拓片，只找那一层。','Place inside the Abyss. Inspect empty-handed for all seven sites or hold a rubbing offhand to focus on one.')
    name('item.deepwell.ruin_chart.tip','右键找大遗迹，潜行找工坊。副手拿纸找本层地标，拿拓片找指定层，潜行改找第二近。','Use for ruins, sneak for workshops. Hold paper offhand for a local landmark or a rubbing for its layer. Sneak for the second closest.')
    msgs={
        'mapoutside':('进了深渊再用。','Use this inside the Abyss.'),
        'maptitle':('七层地标入口。未加载的地方按地形推算，旧区块可能没有建筑。','Seven thresholds. Predictions in unexplored chunks may be absent in older worlds.'),
        'lostsite':('离开原址后，刻纹失去了回应。','The seal only answers at its original site.'),
        'takeprint':('拿一张纸点这里，能拓下%s。拆掉这座台子只会留下碎石。','Use one sheet of paper here for %s. Breaking the station leaves only stone.'),
        'printready':('收好%s。副手拿它，主手用测线盘，就能再找到这一层的地标。','You made %s. Hold it offhand while using a survey chart to find this kind of site again.'),
        'settle':('你欠村里一笔价值。主手拿两颗价值珠，去村中白笛工房点台面，补偿后商贩才会再开口。','You owe the village. Give two value pearls at the whistle workshop to trade with the residents again.'),
        'settled':('价值重新平衡了。织匠和汤贩愿意再跟你做买卖。','Balance restored. The weaver and cook will trade again.'),
        'bouquet':('石缝里落下两朵永恒香。','Two eternal flowers fall from the stone.'),
        'echoes':('望台照出了 %s 个敌影，抬头看看树冠。','The lookout reveals %s threats. Watch the canopy.'),
        'rigging':('绞盘吐出了十六节探窟绳。','The winch pays out sixteen lengths of rope.'),
        'remedy':('药草压住了毒性。出门前先测测屋外的力场。','The herbs draw out the poison. Check the field beyond the shelter.'),
        'lastdive':('吊舱响了。%s 人获得 90 秒水下呼吸、45 秒缓降。沿崖继续下到六层。','The capsule rings for %s explorers. 90s water breathing, 45s slow falling. Continue down the cliff.'),
        'polish':('白笛的声音更清亮了。接下来一分钟，新添的负荷降到四分之一。','Your whistle rings clear. New ascent load is quartered for one minute.'),
        'abysslight':('星瞳亮起。夜视 90 秒，缓降 30 秒。','The iris lights up. 90s night vision and 30s slow falling.')}
    for k,t in msgs.items():name('deepwell.hallmsg.'+k,*t)
    for l,d in zip(locales,lang):save(ART/'lang'/(l+'.json'),d,True)
    save(RES/'deepwell-depths.json',bands,True);save(tags,picks,True)
    print('8 devices, 7 rubbings, 5 new creature definitions, both locales.')
if __name__=='__main__':main()

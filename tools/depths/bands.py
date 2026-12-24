"""Art direction and survival vocabulary for the seven layers.
Pairs are Chinese and English display names. Stable IDs use the biome path.
"""
keys='rim forest fault goblets sea city vortex'.split()
def parse(s):
    records=[tuple(line.strip().split('|')) for line in s.strip().splitlines()]
    assert len(records)==7
    return records
wood=parse("""
风铃杉|Bellpine
倒悬榕|Hanging Fig
铜脊柏|Cliff Cypress
绯穗樱|Coral Cherry
浮冰柳|Frostwillow
日冕棕|Sun Palm
夜轮树|Duskwood
""")
stone=parse("""
云母岩|Mica
藤纹岩|Verdite
铁脊岩|Ferrite
蔷薇石|Rosestone
贝霜岩|Shellstone
赭金岩|Ochrestone
螺旋岩|Spiralite
""")
metal=parse("""
青萤铜|Firefly Copper
翠鸣银|Chime Silver
风蚀钢|Gale Steel
蔷晶钛|Rose Titanium
寒潮钴|Tidal Cobalt
落日金|Sunset Gold
星髓铂|Astral Platinum
""")
epithet=parse("""
祈风|Windchime
迷音|Mimic
乘流|Updraft
露华|Dewdrop
澄海|Seaglass
偿愿|Votive
星涡|Starwell
""")
plants=parse("""
铃穗丛|Chime Bush|铃穗果|Bellberry|止血芹|Clotwort|白帽菇|Bonnet Cap
蜜壶藤|Pitcher Vine|倒蜜果|Honey Drop|静音蕨|Hush Fern|伪声菇|Echo Cap
崖枣树丛|Cliff Date Shrub|悬崖枣|Cliff Date|风绒草|Gust Grass|伞骨菌|Glider Cap
露珠莲|Dew Lotus|蜜莲子|Lotus Seed|净棘兰|Antidote Orchid|孔雀菌|Peacock Cap
盐晶丛|Saltberry Bush|霜盐梅|Brine Plum|气囊藻|Air Kelp|冰伞菌|Frost Cap
琉璃穗|Amber Grain|琉璃穗粒|Amber Kernel|金泪草|Golden Tear|秤盘菇|Scale Cap
星环藤|Starvine|星环果|Starberry|归光蕨|Gleam Fern|深瞳菌|Pupil Cap
""")
# The base hue of the timber, masonry, inlay, vegetation and local gem.
colors=parse("""
987047|83928b|efba5d|78a455|53d8b3
84543a|466b59|ef8864|439669|7ee783
ad6f54|7a5e53|f39750|a6ae55|8bd8ef
b96c87|d09a9f|fff0aa|87bd84|f863a6
558095|60819f|a5edff|52b9aa|45e3ea
ad682c|ad6549|ffdf77|c08646|ffbd3b
644d86|56416e|e0adfc|8b5aab|c883ff
""")
dungeon=parse("""
风铃葬堂|Carillon Crypt|风葬花圃|Wind Orchard
倒悬听音塔|Inverted Belfry|失声巢台|Quiet Roost
风切栈城|Windbreak Bastion|断索驿台|Broken Cable Post
巨杯水庭|Chalice Aqueduct|育露苗圃|Dew Nursery
沉冰观测站|Sunken Observatory|浮冰潜台|Floe Shelter
千价回廊|Gallery of Prices|匠人的残铺|Lost Atelier
环星仪殿|Orrery of the Pit|静星石阵|Quiet Stone Ring
""")
# Hazard, surface vent, optional wilderness device, remote vault reward, elder drop.
wonders=parse("""
刺籽蒺藜|Bur Patch|跳风苔|Spring Moss|寻矿钟|Vein Bell|归途线轴|Trail Spool|铃冠风笛|Crest Pipes
绊脚藤|Snaring Roots|落羽花|Feather Pad|拟声匣|Mimic Chest|消声面纱|Hush Veil|群鸣哨|Chorus Call
裂隙刺|Fissure Spikes|冲风眼|Gale Vent|架桥机|Span Loom|定向翼|Steering Wing|震岩钻|Rift Borer
麻痹棘|Numbing Thorn|吐露盘|Dew Cradle|萃露槽|Dew Press|解毒针囊|Fang Satchel|回春花冠|Bloom Circlet
冻鳃珊瑚|Chill Coral|呼吸孔|Air Vent|冷凝井|Cold Well|潜流鳍|Riptide Fin|冰脊杖|Ice Staff
夺力之砂|Draining Sand|振奋砖|Vigor Tile|估价台|Appraisal Scale|讨价砝码|Counterweight|金砂漏|Golden Hourglass
重力刺|Gravity Spines|浮星阀|Buoyancy Vent|星轨仪|Star Tracker|惯性轮|Inertia Wheel|双极仪|Polar Orbits
""")

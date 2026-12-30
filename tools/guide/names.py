"""Search terms for the field guide and ledger. A name alone never certifies the gameplay.

In PUBLISHED, the first name on each line is in an official description.
Chinese lookup terms include spelling variants, not all are published names.
Other Japanese spellings can be looked up in the linked field notes and lists.
Do not silently infer a name for a role, an unidentified animal or an old entry.
"""

# Only these fourteen appraised finds have a paired entry in the guide.
# Some other searchable items (e.g. recollection) are obtained differently.
RELICS = ("star_compass","sun_sphere","scale_umbrella","frost_weave","gold_shaker","weather_vane",
          "ghost_seek","iron_shears","water_cup","life_stone","thousand_wedge","blaze_reap","star_thread","unheard_bell")

PUBLISHED = {
    "goblets_kuongatari": ("クオンガタリ", "永偽蟲"),
    "recollection": ("回想器", "神話の窓", "神话之窗"),
    "rim_gankimasu": ("ガンキマス", "Gunkimasu"),
    "sea_hamashirama": ("ハマシラマ", "Salt-Rubbed Hamashirama"),
    "rim_crimsonjaw": ("ベニクチナワ", "紅蛇", "红蛇"),
    "fault_neritantan": ("ネリタンタン",),
    "goblets_orbpiercer": ("タマウガチ", "穿彈獸", "穿珠"),
    "city_mist": ("オオガスミ", "大雲霞", "大云霞"),
    "city_turbinid": ("リュウサザイ", "龍娑彩", "龙娑彩", "龍鬃螺鴆"),
    "star_compass": ("星の羅針盤", "星之羅盤"),
    "life_stone": ("命を響く石", "命響之石"),
}
SURVEYS = {
    "rim_hammerbeak": ("ツチバシ", "鎚嘴鳥", "錘嘴鳥"),
    "rim_sakawatari": ("サカワタリ",),
    "rim_gokouge": ("ゴコウゲ",),
    "forest_carrion": ("ナキカバネ",),
    "forest_inbyo": ("インビョウ",),
    "forest_ottobasu": ("オットバス",),
    "forest_rohana": ("ロオハナ",),
    "fault_madokajack": ("マドカジャク",),
    "fault_amakagame": ("アマカガメ",),
    "goblets_takeguma": ("タケグマ",),
    "goblets_onitsuchibashi": ("オニツチバシ",),
    "sea_edusan": ("イードゥーサン",),
    "sea_kassyogashira": ("カッショウガシラ",),
    "city_mizoujack": ("ミゾウジャク",),
    "city_yadone": ("ヤドネ",),
    "city_daiokaburi": ("ダイオウカブリ",),
    "sun_sphere": ("太陽玉",),
    "scale_umbrella": ("ウロコ傘", "鱗片傘", "鳞片伞"),
    "frost_weave": ("霧織り",),
    "gold_shaker": ("塵を集める壺", "ゴールドシェイカー"),
    "weather_vane": ("天気を当てる風見鶏", "トゥモローシグナル"),
    "ghost_seek": ("見えない光を見る眼鏡", "ゴーストシーク"),
    "iron_shears": ("鉄を切る鋏", "グリムリーパー"),
    "water_cup": ("水を生む盃", "ニルフォント"),
    "thousand_wedge": ("千人楔",),
    "blaze_reap": ("無尽槌", "ブレイズリーブ"),
    "star_thread": ("決して切れない糸", "スタースレッド", "無斷之線", "无断之线", "Star Thread"),
    "unheard_bell": ("時を止める鐘", "アンハードベル", "時間靜止之鐘", "时间静止之钟", "Unheard Bell"),
}
TERMS = {**PUBLISHED, **SURVEYS}

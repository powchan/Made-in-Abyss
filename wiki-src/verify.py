"""Create file:// fixtures under .cache for an isolated headless browser."""
from pathlib import Path
from html import escape
here=Path(__file__).resolve().parent
cache=here.parent/'.cache'
src=(here.parent/'wiki/来自深渊-Wiki.html').read_text('utf8')
qa=src.replace('deepwell-wiki.1','deepwell-temporary-checks').replace('</body>','<script>\n'+(here/'checks.js').read_text('utf8')+'\n</script></body>')
(cache/'wiki-check.html').write_text(qa,'utf8')
def layout(name,frames):
    html='<!doctype html><meta charset="utf-8"><style>body{margin:0;display:flex;gap:7px;background:#d2ceac}html,body{overflow:hidden}iframe{border:0;flex:none}</style><body>'
    for w,h,target in frames:
        html+=f'<iframe title="{escape(target)}" width="{w}" height="{h}" src="{target}"></iframe>'
    if name.startswith('wiki-check'):
        html+='<script>window.addEventListener("message",()=>window.scrollTo(0,0))</script>'
    (cache/(name+'.html')).write_text(html,'utf8')
layout('wiki-checksmall',[(w,600,'wiki-check.html') for w in [320,375,768]])
layout('wiki-checktab',[(w,620,'wiki-check.html') for w in [931,1100]])
layout('wiki-checkwide',[(w,710,'wiki-check.html') for w in [1350,1610]])
layout('wiki-mobile',[(w,1200,'../wiki/来自深渊-Wiki.html#'+target) for w,target in [(375,'home'),(375,'recipes'),(375,'divert'),(375,'forest')]])
layout('wiki-view',[(w,1210,'../wiki/来自深渊-Wiki.html#'+target) for w,target in [(412,'relics'),(412,'whistles'),(412,'atlas')]])
layout('wiki-gear',[(375,1450,'../wiki/来自深渊-Wiki.html#equipment'),(940,1450,'../wiki/来自深渊-Wiki.html#equipment')])
layout('wiki-finds',[(390,1470,'../wiki/来自深渊-Wiki.html#hall-vortex'),(390,1470,'../wiki/来自深渊-Wiki.html#bestiary'),(390,1470,'../wiki/来自深渊-Wiki.html#vortex_arm')])
layout('wiki-homev2',[(1280,1260,'../wiki/来自深渊-Wiki.html#home')])

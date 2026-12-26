"""Build and verify the offline single-file Chinese wiki."""
from lib import *
import begin, entries, extra, flow, life, more, relics as collection_module, stations, strata
for f in [begin.home,begin.start,strata.atlas,flow.field,collection_module.collection,life.whistles_and_fauna,
          stations.stations,entries.entries,more.more,extra.extra]:
    f()
inv=allids+special+['brush','spectral_arrow']
recipe_group={}
for name,keys in dict(start='bedrock_drill field_meter red_whistle appraisal_bench cave_rope relay',
                      supply='expedition_pot mail_balloon mail_box silk_rope brush_kit spine_arrows',
                      upgrade='blue_whistle moon_whistle black_whistle star_chime deep_relay relic_stand value_scale calling_bell').items():
    for key in keys.split():recipe_group[key]=name
for key in recipes:
    recipe_group.setdefault(key,'build')
cat={}
for k in inv:
    cat[k]=('eggs' if k.endswith('_spawn_egg') else
        'field' if k in special or k.startswith('relic_bed') or k=='glow_spore' else
        'food' if k in 'eternal_flower lantern_bush cup_bulb lantern_berry herb_soup salt_stew shell_chowder'.split() else
        'station' if k in 'gate relay deep_relay calling_bell value_scale expedition_pot relic_stand mail_box appraisal_bench cave_rope'.split() else
        'stone' if k in blocks else 'tools' if k in relic_ids+whistles+'bedrock_drill field_meter star_chime brush mail_balloon spectral_arrow'.split() else 'materials')
    pages[k]['tags']+=' '+('deepwell:'+k if k not in vanilla else 'minecraft:'+k)
for key,r in recipes.items():
    pages[r['out']]['tags']+=' '+' '.join(names[k] for k in r['cost'])+' 配方'
for key in ['life_stone','black_whistle','appraisal_bench']:pages[key]['tags']+=' 白笛'
pages['field_meter']['tags']+=' 雷达 导航 指南针'
for k in ['relay','deep_relay']:pages[k]['tags']+=' 回程梯 诅咒'
def q(data):
    return json.dumps(data,ensure_ascii=False,separators=(',',':')).replace('</','<\\/')
def nav():
    return ''.join('<section><h2>'+name+'</h2>'+''.join(f'<a data-nav="{k}" href="#{k}">{el(g,18)}<span>{titles[k]}</span></a>' for k,g in links)+'</section>' for name,links in sections)
assert len(pages)==110 and len(inv)==82 and len(recipes)==len(recipe_group)==27
assert set(pages)==set(inv+layer_ids+creatures+[k for _,links in sections for k,_ in links])
import atlasdata as v2
v2.expand(inv,cat,recipe_group)
v2.photo_update()
import expansion
expansion.install(inv,cat)
machine_names=v2.tables
import tutorials
tutorials.install()
import journey
journey.install()
import handbook
action_total=handbook.install()
assert action_total==55
def second_verify():
    assert len(pages)==len(set(pages))==921+1+len(tutorials.course)+2+len(journey.journey),len(pages)
    assert sum(len(x['steps']) for x in tutorials.course.values())==100
    assert set(tutorials.course)=={k for k,p in pages.items() if p['main']=='guides' and k!='guides'}
    assert set(allrecipes)==set(recipes)==set(recipe_group)
    assert len(blockfiles)==488 and len(itemfiles)==805
    assert len(creatures)==67 and len(inv)==819
    assert set(allids)==set(itemfiles)|set(blockfiles)
    assert set(newids)<=set(pages)
    assert set(creatures)<=set(pages)
    assert all(k in pages for _,links in sections for k,_ in links)
    icons_ok=set(icons)|set(models)|set(v2.eggs)|{'brush','spectral_arrow'}|set(creatures)|{k for k in items if k.endswith('_spawn_egg')}
    assert all(k in icons_ok for k in inv)
    for k,page in pages.items():
        txt=page['summary']+page['body']
        assert not any(t in txt for t in ('[[',']]','**','None','undefined','%s')),(k,'unexpanded')
        assert not re.search(r'\{[\w.\[\]]+\}',txt),(k,'unexpanded format')
        assert page['main'] in pages,(k,page['main'])
        assert page['icon'] in icons_ok|set(pages),(k,page['icon'])
        for q in re.findall(r'<a [^>]*href="#([^"]+)"',txt):assert q in pages,(k,q)
        for q in re.findall(r'data-shot="([^"]+)"',txt):assert q in shots,(k,q)
        for q in re.findall(r'data-pix="([^"]+)"',txt):assert q in icons_ok|set(pages),(k,q)
        assert not any(t in page['text'] for t in ('；','：')),(k,'punctuation')
    for k,r in recipes.items():
        assert r['out'] in pages and all(t in titles for t in r['cost']),(k,r)
    print(f"2.1.0  {len(pages)} pages | {len(inv)} inventory rows | {len(creatures)} creatures | {len(recipes)} recipes | {len(shots)} screenshots")
second_verify()
pack_names=dict(re.findall(r'data-list="pack" value="([^"]+)".*?<b>([^<]+)</b>',pages['start']['body']))
assert len(pack_names)==9 and set(pack_names)<=set(pages)
payload=dict(eggColors=v2.eggs,regions=v2.regions,pages=pages,inventory=inv,cat=cat,packNames=pack_names,creatures=creatures,recipes={k:dict(cost=v['cost'],count=v['count'],group=recipe_group[k],region=v2.regions.get(v['out'],-2),html=cook(k),text=machine_names[v.get('mode','crafting_shaped')]+' '+names[v['out']]+' '+k+' '+' '.join(names[t] for t in v['cost'])) for k,v in recipes.items()},
             roman=roman,layers=layer_ids,relics=relic_ids,icons=icons,models=models,shots=shots)
import downloads
payload.update(journey=journey.journey,arrivals=journey.hints,art={k:inline((SRC/'art'/(k+'.jpg')).read_bytes(),'jpeg') for k in ('rim','descent')},
               downloads=downloads.catalog(),course=tutorials.course, shopping=tutorials.shopping())
def build():
    OUT.mkdir(exist_ok=True)
    source=(SRC/'shell.html').read_text('utf8')
    replacements={'NAV':nav(),'CSS':'\n'.join((SRC/n).read_text('utf8') for n in ['skin.css','tutorials.css','downloads.css','journal.css','journey.css']),
                   'JS':'\n'.join((SRC/n).read_text('utf8') for n in ['downloads.js','app.js','tutorials.js','journey.js']),
                   'DATA':q(payload),'BADGE':icons['badge'],'COUNT':str(len(pages))}
    for key,txt in replacements.items():source=source.replace('@@'+key+'@@',txt)
    assert '@@' not in source
    path=ROOT/'.cache/wiki-draft.html' if draft else OUT/'来自深渊-Wiki.html'
    path.write_text(source,encoding='utf8')
    print(path,path.stat().st_size,'bytes')
if __name__=='__main__' and (SRC/'shell.html').exists():build()

"""Verify optional additional play profiles by mod hash and export a path-free summary."""
from __future__ import annotations

import json
import re
from pathlib import Path

from catalog import identity
from fetch import CACHE, digest
from verify import inspect_run

SCENARIOS={
    'full': 'All seven layers both ways in survival',
    'walk':'Seven layers, 72 habitat photos',
    'walk_forge':'Seven layers, 72 habitat photos',
    'book_1':'54 pages; 0 overflows',
    'book_2':'54 pages; 0 overflows',
    'delivery':'Survival post, flight and one delivery after restart',
    'photo':'Survival recovery, recording and replay',
    'start':'Red whistle, brush, mine, climb, gate, sun sphere and chart',
    'hollow':'Survival unpaid VI, armour, reload, return, restoration',
    'shell':'Client and server shell sizes matched',
    'rivals':'Two dragons met in the lower city',
    'spring':'Took two samples',
    'lift':'Rode both ways through layer II',
    'crypt':'Walked down to the third horizon',
    'grove':'Fossil grove from basket and back on foot',
    'swoop':'Natural AI selected wild prey',
    'hallucination':'Climbed ',
    'rubbings':'Star Compass entry, seven generated sites',
}


FIELD_TRIPS={
  'posts':('Sparring and pressure with real keyboard movement and sword swings','Posts PASS:','foot-finished','pressure-won'),
    'bazaar':('Village field trip, dinner and public record','Bazaar PASS:','01-gate','31-second'),
    'bodies':('Six silhouettes and training plus restitution','Bodies PASS:','01-wish','21-signed'),
    'succession':('Succession reloaded and confirmed with a physical former explorer','Succession PASS:','01-eye','10-gift'),
    'cap':('Local projection, selection, direction, block replacement, whistle and removal', 'Hat changed local light only', 'lamp-dark', 'lamp-removed'),
    'circuit':('Star hill from compass, mill, rest, lift and safe return to same gate', 'Full circuit on foot and winch', 'quay-flags', 'quay-horizon'),
    'stone':('Stone steps, lens, ark and pool at full health', 'Compass observed by spring', 'bank-5', 'bank-14'),
    'tide':('Level rendezvous and both joins on foot', 'Walked the current', 'tide-spur', 'tide-join'),
    'rescue':('Wound, circling behaviour and field dressing', 'healing and dispersal', 'flock-14', 'flock-care'),
    'village':('Village map acquired and navigated', 'Village map made at scales', 'sketch-scales', 'sketch-wheel'),
    'lens':('Seeker Camp focusing lens and field journal', 'Spyglass recorded distant', 'lens-wide', 'lens-logged'),
    'bath':('Observation from drying racks, recovery in shallow water', 'Spring fish tending patient', 'bath-step-0', 'bath-health'),
    'root':('Root shaft and fruit harvest', 'On foot from upper tunnel', 'root-turn', 'root-join'),
    'altar':('Crystalline regrowth', 'Harvested altar crystal', 'altar-gallery', 'altar-stage-3'),
    'bait':('Baited line and open ice', 'Reeled one actual Hamashirama', 'fishing-hole', 'fishing-up'),
    'soup':('Soup, smoked liver, tinder and roast', 'Cooked fish soup', 'pot-stock', 'pan-roast'),
    'meadow':('Downhill to camp, false-flower encounter', 'Both clock towers, safe harvest, camp and VI false bloom', 'meadow-last', 'meadow-swarm-15'),
    'beak':('Bird collecting gold, emptied nest, dry down', 'Hammerbeak returned', 'beak-offer', 'beak-down'),
}
for _kind, (_expected, *_) in FIELD_TRIPS.items():
    for _loader in ('fabric','forge'):
        SCENARIOS[_kind+'-'+_loader]=_expected

def profile(folder,name):
    home=(CACHE/folder).resolve()
    w=(home/name).resolve()
    assert w.parent==home and w.name==name
    return w


def journal_plates(w):
    """Read the unedited pages that show all active species in the illustrated guide."""
    root=Path(__file__).resolve().parents[1]
    species=json.loads((root/'src/main/resources/deepwell-site-fauna.json').read_bytes())
    assert len(species)==31 and species[2]['id']=='sea_lurefin'
    numbered={}
    for index,animal in enumerate(species,67):
        if index==69:
            continue
        image,=(w/'proof').glob('*/book-'+str(index)+'.png')
        data=image.read_bytes()
        assert data.startswith(bytes.fromhex('89504e470d0a1a0a0000000d4948445200000500000002d0'))
        numbered[animal['id']]=dict(page=index,sha256=digest(image,'sha256'))
    assert len({v['sha256'] for v in numbered.values()})==30
    return numbered


def from_client(key,name,expected):
    w=profile('play',name)
    v,loader=name.split('-')[:2]
    row=identity(v,loader)
    jar=w/'mods'/row['filename']
    assert digest(jar,'sha256')==row['sha256'],(key,jar.name)
    data=inspect_run(w,'client',v,loader)
    assert not data['diagnostics'],(key,data['diagnostics'])
    note=data['notes']
    assert note.startswith(expected) and len(note)<500 and not re.search(r'[\\/]|https:|@',note),(key,note)
    def check(marker,n=1):
        assert sum(marker in s for s in data['events'])==n,(key,marker)
    details={}
    if key.split('-')[0] in FIELD_TRIPS:
        test=key.split('-')[0]
        assert key==test+'-'+loader and v==('1.20.4' if loader=='fabric' else '1.20.1'),key
        _,marker,first,last=FIELD_TRIPS[test]
        check(marker)
        for image in (first,last):
            frame,=(w/'proof').glob('*/'+image+'.png')
            details[image]=digest(frame,'sha256')
        assert details[first]!=details[last]
    if key.startswith('meadow-'):
        check('Walked from village gate past both clock faces to camp')
        steps=[s for s in data['events'] if 'Meadow on foot 'in s]
        assert len(steps)==16 and all('hp=20.0' in s for s in steps[:15]),key
        hit,=(re.search(r'with ([1-5]) insects',s) for s in data['events'] if 'VI false bloom' in s)
        assert hit is not None,key
        details.update(downhill_stops=15,health_at_camp=20,checked_pillars=5,insects=int(hit[1]))
    if key.startswith('walk'):
        check('verified 176 server steps')
        check('all eight positional cues resolved with subtitles')
        check('captured enter-village')
        check('30 keyboard entries, spring fish in IV, tide bird in VII, wrap to I')
        assert '98 journal pages' in note and 'Waterfall ascended and descended' in note
        details=dict(verified_server_steps=176,blocks_down=44,cues_with_subtitles=8,active_pages_by_keyboard=30,
                     game_journal=journal_plates(w))
    if key.startswith('seat-'):
        assert f'seat-{v}-{loader}'==key
        check('Verified pilot offsets on both sides')
        check('Verified 176 steps and 44 depths')
        check('Server verified lift at',2)
        details=dict(verified_server_steps=176,lift_landings=2)
    if key.startswith('duel-'):
        from rim_check import validate
        assert f'duel-{v}-{loader}'==key
        details=dict(duels=validate(data),difficulty='normal',natural_regeneration=False,
                     arena='Y 199, illuminated 3 x 5 x 3 pen, staged splitjaw')
        for at in range(2):
            for action in ('watch','warning','hit','won'):
                check('captured '+action+'-'+str(at))
    if key.startswith('meal-'):
        from meal_check import validate
        assert f'meal-{v}-{loader}'==key
        details=dict(meals=validate(data),full_hunger=True)
    if key.startswith('book_'):
        language='zh_cn' if key=='book_1' else 'en_us'
        assert 'lang:'+language in (w/'options.txt').read_text('utf8').splitlines()
        assert data['screenshots']==55
        details=dict(language=language,pages=54)
    if key=='full':
        for y in (-288,-192):
            assert sum(f'y={y},' in s and 'alive, coverage spent' in s
                       for s in data['events'])==1,(key,y)
        assert 'Two offerings' in note and 'Back at BlockPos' in note
    if key=='rivals':
        check('Server impact nearest=')
        check('Two rivals burst their scales and separated')
        assert data['screenshots']==7
        m=re.search(r'Nearest server ([0-9.]+), client ([0-9.]+)$',note)
        assert m and float(m[1])<3.8 and float(m[2])<9.5,note
        details=dict(server_min_distance=float(m[1]),client_min_distance=float(m[2]))
    if key=='start':
        check('Red whistle round trip on foot, HP 20')
        check('Red supply check: normal, no armour, natural spawns, no regeneration, 2 appraisals, 2 star compasses, 1 sun sphere, 1 chart, 2 shards, 1 echo left')
        check('Stand 0 to 15 to 0, no hand effect at home, same gate with spare compass, night vision')
        for label in ('second-echo','second-brush','upper-ore','spare-compass','sun-home','sun-deep'):
            check('captured '+label)
        details=dict(health=20,armour=0,round_trips=2,display_light=[0,15,0],night_vision_inside=True,natural_spawning=True,natural_regeneration=False,
                     appraisals=2,star_compasses=2,sun_spheres=1,charts=1,remaining_pottery=2,remaining_echo=1)
    if key=='rubbings':
        check('all seven sites checked again after tick')
    return dict(file=row['filename'],sha256=row['sha256'],result='pass',notes=note,
                screenshots=data['screenshots'],**details)


def from_suite(key,record):
    row=identity('1.20.4','fabric')
    assert all(record[k]==v for k,v in row.items())
    assert record['result']=='pass' and not record['diagnostics']
    profile_name=record['profile']
    w=profile('suite',profile_name)
    assert digest(w/'mods'/row['filename'],'sha256')==row['sha256']
    proof,=(w/'proof').glob('*/PASS.txt')
    assert proof.read_text('utf8').strip()==record['notes']
    assert record['kind']==key.split('/')[0]
    item=dict(file=row['filename'],sha256=row['sha256'],result='pass',notes=record['notes'])
    if key.startswith('migration/'):
        assert key.split('/')[1]==record['previous'] and record['previous_sha256']==digest(w/'previous.jar.disabled','sha256')
        assert any('840 solid samples across seven layers' in e for e in record['events'])
        if record['previous'] in ('2.2.0-beta.4','2.2.0-beta.5','2.2.0-beta.6'):
            assert any('preview retained personal arrival, paid VII, journal 63 and 74' in s for s in record['events'])
            assert any('crossed staged VII and VI with two payments' in s for s in record['events'])
            item.update(journal_indices=[63,74],staged_protected_crossings=2)
            if record['previous'] in ('2.2.0-beta.5','2.2.0-beta.6'):
                assert any('retained village study 95' in s for s in record['events'])
                item['journal_indices'].append(95)
            if record['previous']=='2.2.0-beta.6':
                assert any('old village foundations, five pearls of debt once, fresh explorer' in s for s in record['events'])
                item.update(old_foundation=True,legacy_debt=5,automatic_vow=False)
        item.update(previous=record['previous'],previous_sha256=record['previous_sha256'],
                    old_recipe_ids=sorted(set(re.search(r'deepwell:\w+',s).group()
                                             for s in record['retired_recipe_messages'])))
    if key=='compass':
        for marker in ('separate compass uses','both players crossed all six','new server loaded both independent',
                       'two independent pairs of offerings spent','two separate homes restored'):
            assert any(marker in e for e in record['events']),marker
        item.update(registered_players=2,simulated_guests=1,staged_protected_crossings=4)
    return item


def published_frames(manifest, checked):
    """Bind the photographs in this release to the unedited client frames.

    Kept separate from checks() so a new run can be evaluated without
    expecting the clouds, equipment, animation or camera to be identical.
    """
    from bundle import ROOT, MOD_VERSION
    choices=json.loads(Path(manifest).read_bytes())
    dest=ROOT/'docs/field'
    record=json.loads((dest/'manifest.json').read_bytes())
    assert record['version']==MOD_VERSION and len(record['captures'])==166
    from continuity import illustrations
    checked=dict(checked)
    for key,folder,report,labels in illustrations():
        assert key not in checked and key not in choices
        checked[key]=dict(report,file=report['filename'])
        choices[key]=folder
        assert all(record['captures'][name]['scenario']==key for name in labels)
    results={}
    for stem,entry in record['captures'].items():
        assert re.fullmatch(r'[a-z0-9-]+',stem),stem
        route=entry['scenario']
        run=checked[route]
        assert run['result']=='pass' and run['sha256']==entry['archive_sha256'],stem
        expected=f"Made-in-Abyss-{entry['game']}-{entry['loader']}-{MOD_VERSION}.jar"
        assert run['file']==expected,(stem,run['file'])
        capture,=(profile('play',choices[route])/'proof').glob('*/'+stem+'.png')
        assert entry['source']==digest(capture,'sha256'),stem
        assert entry['jpeg']==digest(dest/(stem+'.jpg'),'sha256'),stem
        results[stem]=entry
    assert len({v['source'] for v in results.values()})==len(results)
    assert len({v['jpeg'] for v in results.values()})==len(results)
    assert results['orth']['source']==digest(dest/'orth.png','sha256')
    return results


def checks(manifest):
    choices=json.loads(Path(manifest).read_bytes())
    assert set(SCENARIOS)<=set(choices)
    report={k:from_client(k,choices[k],expected) for k,expected in SCENARIOS.items()}
    for k in sorted(choices):
        if k.startswith('seat-'):
            report[k]=from_client(k,choices[k],'Pilot seat, 176 steps')
        if k.startswith('duel-'):
            report[k]=from_client(k,choices[k],'Two normal survival duels')
        if k.startswith('meal-'):
            report[k]=from_client(k,choices[k],'Six full-hunger meals.')
    for k in ('compass','pair','upgrade','migration/2.0.0','migration/2.1.0','migration/2.2.0-beta.4','migration/2.2.0-beta.5','migration/2.2.0-beta.6'):
        report[k]=from_suite(k,json.loads((Path(manifest).parent/choices[k]).read_bytes()))
    assert set(report)==set(choices)
    return report

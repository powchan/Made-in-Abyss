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
    'book_1':'33 pages; 0 overflows',
    'book_2':'33 pages; 0 overflows',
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


def profile(folder,name):
    home=(CACHE/folder).resolve()
    w=(home/name).resolve()
    assert w.parent==home and w.name==name
    return w


def journal_plates(w):
    """Read the unedited pages that show all active species in the illustrated guide."""
    root=Path(__file__).resolve().parents[1]
    species=json.loads((root/'src/main/resources/deepwell-site-fauna.json').read_bytes())
    assert len(species)==29 and species[2]['id']=='sea_lurefin'
    numbered={}
    for index,animal in enumerate(species,67):
        if index==69:
            continue
        image,=(w/'proof').glob('*/book-'+str(index)+'.png')
        data=image.read_bytes()
        assert data.startswith(bytes.fromhex('89504e470d0a1a0a0000000d4948445200000500000002d0'))
        numbered[animal['id']]=dict(page=index,sha256=digest(image,'sha256'))
    assert len({v['sha256'] for v in numbered.values()})==28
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
    if key.startswith('walk'):
        check('verified 176 server steps')
        check('all eight positional cues resolved with subtitles')
        check('captured enter-village')
        assert '96 journal pages' in note and 'Waterfall ascended and descended' in note
        details=dict(verified_server_steps=176,blocks_down=44,cues_with_subtitles=8,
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
        assert data['screenshots']==34
        details=dict(language=language,pages=33)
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
        item.update(previous=record['previous'],previous_sha256=record['previous_sha256'],
                    old_recipe_ids=sorted(set(re.search(r'deepwell:\w+',s).group()
                                             for s in record['retired_recipe_messages'])))
    if key=='compass':
        for marker in ('separate compass uses','both players crossed all six','new server loaded both independent',
                       'two independent pairs of offerings spent','two separate homes restored'):
            assert any(marker in e for e in record['events']),marker
        item.update(registered_players=2,simulated_guests=1,staged_protected_crossings=4)
    return item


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
    for k in ('compass','pair','upgrade','migration/2.0.0','migration/2.1.0','migration/2.2.0-beta.4'):
        report[k]=from_suite(k,json.loads((Path(manifest).parent/choices[k]).read_bytes()))
    assert set(report)==set(choices)
    return report

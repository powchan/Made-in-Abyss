"""Collect release evidence from completed, hash-matched local test profiles.

The published report contains selected test events, screenshots and counters.
Full game logs, XML system properties, paths, credentials and saves stay local.
"""
from __future__ import annotations
import html,json,math,re,struct
from pathlib import Path
from xml.etree import ElementTree as ET

from catalog import REPORTS,proofs
from client_check import check_ascent
from bundle import OUT,ROOT,MOD_VERSION,encode
from fetch import CACHE,digest
from dedicated_bench import OLD_SHA
from save_check import inspect_save

DEPTHS='rim forest fault goblets sea city vortex'.split()
SCENARIOS='migration upgrade pair expedition atlas sites loadout route'.split()
PICTURES={
    'atlas':r'(?:hall|node|post)-[1-7]|fauna-[1-7]-[1-3]|journal-(?:0|62)|seven-sets',
    'base':r'layer-[1-7]|00-compass|01-arrival|09-meter|10-climb|11-survey|06-strain|07-rest',
    'expedition':r'01-echo|02-brush|03-appraisal|04-fauna|05-collection|06-vortex|07-vortex-echo|08-mail',
    'pair':r'02-together'
}

def require(ok,reason):
    if not ok:raise ValueError(str(reason))

def evidence_dir(report):
    base=CACHE/('play' if report['kind']=='client' else 'suite')
    profile=(base/report['profile']).resolve()
    require(profile.parent==base.resolve(),'Expected one isolated profile')
    jar=profile/'mods'/report['filename']
    require(digest(jar,'sha256')==report['sha256'],jar.name)
    passed,=(profile/'proof').glob('*/PASS.txt')
    require(passed.read_text('utf8').strip()==report['notes'],passed.name)
    require(passed.parent.resolve().parent==(profile/'proof').resolve(),'Expected local capture folder')
    return passed.parent

def screenshot(p):
    require(p.suffix=='.png' and re.fullmatch('[A-Za-z0-9_-]+',p.stem),p.name)
    b=p.read_bytes()
    require(b.startswith(b'\x89PNG\r\n\x1a\n') and b[12:16]==b'IHDR' and b[-8:-4]==b'IEND',p.name)
    w,h=struct.unpack('>II',b[16:24])
    require(w>=620 and h>=400 and len(b)>15000,p.name)
    return b

def public_log(report):
    keep=('kind','result','game','loader','loader_version','api','version','sha256','filename','java','duration',
          'external_service_messages','loader_control','notes','previous','previous_sha256','screenshots')
    summary={k:report[k] for k in keep if k in report}
    summary['events']=[s for s in report['events'] if s.startswith(('MATRIX ','[PLAYTEST] ','[REVIEW] '))]
    for value in [*summary['events'],summary.get('notes','')]:
        require(not re.search(r'(?i)[A-Z]:[\\/]|/Users/|/home/|\\users\\|password|accessToken|bearer |gh[pousr]_|github[_]pat[_]',value),
                'Do not publish system information')
    return summary

def client_folder(row,record):
    p=evidence_dir(record)
    seq=record['events']
    check_ascent(seq)
    visited=[s.split('survival drop ')[1].split(' ')[0] for s in seq if 'survival drop ' in s]
    require(visited==DEPTHS,(row['filename'],visited))
    for fragment in ['compass departure at ','natural field at ladder','natural ascent','descent and rest health','all six boundaries crossed without world change',
                     'landing and departure persisted across integrated server restart','PASS. Returned to']:
        require(any(fragment in s for s in seq),(row['filename'],fragment))
    photos=sorted(p.glob('*.png'))
    require(len(photos)==record['screenshots'] and len(photos)>=26,p.name)
    for stem in ('00-compass','09-meter','11-survey','10-climb','06-strain','07-rest','08-return'):
        require((p/(stem+'.png')) in photos,'Missing client screenshot '+stem)
    for f in photos:screenshot(f)
    return p

def xml_summary():
    groups={}
    for kind,paths,total in [('junit',sorted((ROOT/'build/test-results/test').glob('TEST-*.xml')),33),
                             ('gametest',[ROOT/'build/gametest.xml'],38)]:
        groups[kind]=[]
        for src in paths:
            for case in ET.parse(src).findall('.//testcase'):
                require(not any(case.find(tag) is not None for tag in ['failure','error','skipped']),case.get('name'))
                groups[kind].append({k:case.get(k) for k in ('classname','name','time')})
        require(len(groups[kind])==total,kind)
    return groups

def collect_matrix(rows,files):
    result=[]
    for row in rows:
        tests=proofs(row)
        require(set(tests)=={'client','server'},row['filename'])
        c,s=tests['client'],tests['server']
        profile=client_folder(row,c)
        stem=row['game']+'-'+row['loader']
        for round in (1,2):
            require(any(f'MATRIX PASS round={round} high=270 low=-96 two-ledgers=ok' in event for event in s['events']),stem)
            require(f'MATRIX compass round={round} shared-landing=ok independent-origins=ok' in s['events'],stem)
        for rec in (c,s):
            details=public_log(rec)
            details['closed_world']=inspect_save(rec)
            files[f'evidence/matrix/{stem}-{rec["kind"]}.json']=encode(details)
        capture=f'screenshots/return/{stem}.png'
        files[capture]=screenshot(profile/'08-return.png')
        result.append({**row,'size':(OUT/row['filename']).stat().st_size,'client_shots':c['screenshots'],
            'client_time_s':c['duration'],'server_time_s':s['duration'],'server_rounds':2,'return_image':capture,
            'external_service_messages':c['external_service_messages']+s['external_service_messages']})
    files['matrix.json']=encode(result)
    files['test-names.json']=encode(xml_summary())
    return result

def extras(rows):
    row=next(row for row in rows if row['game']=='1.20.4' and row['loader']=='fabric')
    checks=proofs(row,SCENARIOS)
    require(set(checks)==set(SCENARIOS),'Missing tests '+str(sorted(set(SCENARIOS)-checks.keys())))
    require(checks['migration']['previous_sha256']==OLD_SHA,'Migration input must be the original Fabric 2.0.0')
    return checks

def photo_paths(rows):
    checks=extras(rows)
    primary=next(r for r in rows if r['game']=='1.20.4' and r['loader']=='fabric')
    checks['base']=proofs(primary)['client']
    return {k:evidence_dir(checks[k]) for k in PICTURES}

def puzzle_notes(path):
    # Only this new, single-player QA world's seven interaction windows.
    # Match the original hint/answer lines, not launch, login or chat history.
    log=path.parents[1]/'logs/latest.log'
    require(log.resolve().is_relative_to(path.parents[1]),'Unexpected route log')
    active=False
    notes=[]
    opens=closes=0
    for line in log.read_text('utf8').splitlines():
        if '[PLAYTEST] route ' in line:
            require(not active,'Overlapping puzzle record')
            active=True
            opens+=1
            notes.append('')
        elif 'unique claim confirmed' in line:
            active=False
            closes+=1
        elif active and '[System] [CHAT] ' in line:
            item=line.split('[System] [CHAT] ',1)[1]
            require(not re.search(r'(?i)https?://|[a-z]:[\\/]|\\users\\|password|token=|DeepwellQA|<[^>]*>',item),'Unexpected system line')
            notes.append(item)
    require(opens==closes==7 and not active,'Incomplete puzzle record')
    raw='\n'.join(notes).strip()+'\n'
    for hint in ('尚未解开机关','宝匣已解锁','领到了','你已领过这里的奖励'):
        require(raw.count(hint)==7,'Missing in-game puzzle responses '+hint)
    return raw.encode('utf8')

def collect_scenarios(rows,files):
    checks=extras(rows)
    for name,test in checks.items():
        files[f'evidence/{name}/result.json']=encode(public_log(test))
        path=evidence_dir(test)
        if name=='atlas':
            # Preserve the existing wiki manifest. The additional model and journal captures
            # belong to the release's standalone evidence, alongside the migration photos.
            for stem in [*(f'site-fauna-{i}' for i in range(1,6)),*(f'journal-{i}' for i in range(72,75))]:
                files[f'screenshots/atlas/{stem}.png']=screenshot(path/(stem+'.png'))
            require('75 journal entries' in test['notes'],'Incomplete bestiary')
        if name=='route':
            events=[ev for ev in test['events'] if '[PLAYTEST] route ' in ev]
            require(len(events)>=7,'Missing route solutions')
            files['evidence/route/puzzles.txt']=puzzle_notes(path)
        if name=='loadout':
            files['evidence/loadout/falls.csv']=(path/'falls.csv').read_bytes()
        if name in ('migration','route','loadout'):
            for f in sorted(path.glob('*.png')):
                files[f'screenshots/{name}/{f.name}']=screenshot(f)
    shots=json.loads((ROOT/'.cache/wiki-v2-photos/manifest.json').read_bytes())
    used=set()
    for group,folder in photo_paths(rows).items():
        for p in sorted(folder.glob('*.png')):
            k=p.stem
            if not re.fullmatch(PICTURES[group],k):continue
            require(k not in used and shots[k]['group']==group,k)
            jpg=ROOT/'.cache/wiki-v2-photos'/(k+'.jpg')
            require(shots[k]['png']==digest(p,'sha256') and shots[k]['jpg']==digest(jpg,'sha256'),k)
            files[f'screenshots/{group}/{p.name}']=screenshot(p)
            used.add(k)
    require(used==set(shots) and len(used)==68,'Wiki photographs are out of date')
    files['evidence/photos.json']=encode(shots)
    return checks

def performance(rows,files):
    micro=json.loads((CACHE/'dense-report.json').read_bytes())
    require(len(micro['measurements'])==12 and min(micro['before_runs'],micro['after_runs'])>=2,'Missing paired benchmark')
    files['performance/queries.json']=encode(micro)
    for row in rows:
        if row['game']!='1.20.4':continue
        for kind in ('load','clean'):
            record=proofs(row,[kind])[kind]
            files[f"performance/{row['loader']}-{kind}.json"]=encode(public_log(record))
    paired=json.loads((CACHE/'dedicated-report.json').read_bytes())
    new=next(r['sha256'] for r in rows if r['loader']=='fabric' and r['game']=='1.20.4')
    require([v['sha256'] for v in paired['runs']]==[OLD_SHA,new,new,OLD_SHA],'Different benchmark jars')
    for group in paired['runs']:
        require([e['round'] for e in group['rounds']]==[1,2],'Missing round')
        for item in group['rounds']:
            for key in ('referenceSum','dense-checksum'):
                require(math.isclose(item[key],paired['runs'][0]['rounds'][0][key],rel_tol=0,abs_tol=1e-8),'Benchmark drift')
    files['performance/dedicated.json']=encode(paired)
    return micro,paired

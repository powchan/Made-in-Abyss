"""Run packaged mods against their real loaders, one isolated instance at a time.

python ports/verify.py server 1.20.1 --loader forge --eula-agreed
python ports/verify.py client 1.20.4 --loader both
Only pass --eula-agreed after you have read and accepted the Minecraft EULA.
Test sources are compiled into their own jar, never copied into the mod.
"""
from __future__ import annotations
import argparse,json,re,traceback,time,sys
from pathlib import Path
from client_check import check_ascent,play,probe,driver
from server_check import local_run,probe as server_driver
from bundle import OUT,jar_name,MOD_VERSION,encode
from fetch import CACHE,configs,digest
from prepare import version

RESULTS=CACHE/'reports'
NOISE=re.compile(r'Realms|authlib|Yggdrasil Key Fetcher/ERROR\].*Failed to request yggdrasil public key|Authentication service|api\.minecraftservices\.com|profile key|Failed to (?:verify|authenticate|fetch user)|signature public key|Minecraft session service|sessionserver\.mojang',re.I)
PROBLEMS=re.compile(r'/(?:ERROR|FATAL)\]|(?:Unable|Failed) to (?:load model|load texture|bake model)|Missing textures in model|missing model for|Couldn.t (?:parse|load) (?:data|tag|recipe)|Failed to parse recipe|Unbound values in registry|UUID of added entity already exists:.*Resident|MATRIX FAIL',re.I)
ANSI=re.compile(r'\x1b\[[\d;]*m')

def inspect_run(wd,kind,game=None,loader=None):
    files=[wd/'output.txt'] if kind=='client' else [wd/f'output{i}.txt' for i in (1,2)]
    events=[]
    problems=[]
    network=0
    controls=[]
    for file in files:
        text=ANSI.sub('',file.read_text('utf8',errors='replace'))
        lines=text.splitlines()
        for index,l in enumerate(lines):
            if kind=='clean':
                for marker in ('MATRIX_HIGH_OK','MATRIX_LOW_OK','Saved the game'):
                    if marker in l:events.append('MATRIX '+file.stem+' '+marker)
            if 'MATRIX ' in l: events.append(l[l.index('MATRIX '):])
            if '[REVIEW]' in l: events.append(l[l.index('[REVIEW]'):])
            if '[PLAYTEST]' in l: events.append(l[l.index('[PLAYTEST]'):])
            if PROBLEMS.search(l):
                if NOISE.search(l):network+=1
                elif game=='1.21.3' and loader=='forge' and kind=='client' and 'forge:bucket_milk#inventory:' in l:
                    from client_control import FILE,matches,reference
                    if matches(lines,index) and FILE.exists() and json.loads(FILE.read_bytes())==reference():
                        controls.append(reference())
                    else:problems.append(l[:300])
                elif l not in problems:problems.append(l[:300])
    report={'events':events,'external_service_messages':network,'diagnostics':problems[:24]}
    if controls:report['loader_control']=controls
    if kind=='client':
        report['screenshots']=len(list((wd/'proof').glob('*/*.png')))
        proof=next((wd/'proof').glob('*/PASS.txt'),None)
        if proof is None:
            cause=next((line for line in reversed(lines) if 'Caused by:' in line or '[PLAYTEST] failed' in line),None)
            raise RuntimeError(f'No client PASS in {wd.name}: {cause or events[-2:] or problems[-2:]}')
        report['notes']=proof.read_text('utf8').strip()
    return report

def verify(v,loader,kind):
    cfg=configs()[v]
    mod=OUT/jar_name(v,loader)
    sha=digest(mod,'sha256')
    record=dict(game=v,loader=loader,loader_version=cfg['forge'] if loader=='forge' else cfg['loader'],
                api=cfg['api'] if loader=='fabric' else None,java=cfg['java'],version=MOD_VERSION,
                filename=mod.name,sha256=sha,kind=kind)
    key=v+'-'+loader+'-'+kind
    print('START',key,sha[:12],flush=True)
    start=time.monotonic()
    if kind=='client':
        jar=driver(v,loader,'ClientProbe',probe(v,loader))
        wd=play(v,loader,jar)
    elif kind in ('server','load'):
        wd=local_run(v,loader,server_driver(v,loader,kind=='load'))
    elif kind=='clean':
        wd=local_run(v,loader)
    else:raise ValueError(kind)
    if digest(wd/'mods'/mod.name,'sha256')!=sha:
        raise RuntimeError('Tested jar changed while testing '+key)
    record.update(inspect_run(wd,kind,v,loader))
    if kind=='clean':
        if not all('MATRIX output'+str(part)+' '+marker in record['events'] for part in (1,2)
                   for marker in ('MATRIX_HIGH_OK','MATRIX_LOW_OK','Saved the game')):
            raise RuntimeError('Missing clean save markers')
    if kind=='load':
        for field in ['referenceSum','dense-checksum']:
            sums=[float(ev.split('=')[-1]) for ev in record['events'] if field+'=' in ev]
            if len(sums)!=2 or abs(sums[0]-sums[1])>1e-7: raise RuntimeError('Load test diverged '+field+str(sums))
    if kind in ('load','server') and sum('MATRIX PASS' in ev for ev in record['events'])!=2:
        raise RuntimeError('Missing second-pass checks')
    if kind=='client':
        check_ascent(record['events'])
        if not any('PASS. Returned' in ev for ev in record['events']):
            raise RuntimeError('Missing return coordinates')
    record.update(duration=round(time.monotonic()-start,2),profile=wd.name,result='inspect' if record['diagnostics'] else 'pass')
    RESULTS.mkdir(exist_ok=True)
    file=RESULTS/(key+'-'+sha[:12]+'.json')
    file.write_bytes(encode(record))
    if record['diagnostics']:
        print('Check logs:',record['diagnostics'][:4],flush=True)
        raise RuntimeError('Unexpected loader diagnostics: '+key)
    print('VERIFIED',key,record['duration'],flush=True)
    return record

def run_exclusive(task):
    """One production run at a time per checkout, including warm-up and shutdown."""
    import os
    CACHE.mkdir(parents=True,exist_ok=True)
    with (CACHE/'verification.lock').open('a+b') as f:
        if os.name=='nt':
            import msvcrt
            while True:
                f.seek(0)
                try:
                    msvcrt.locking(f.fileno(),msvcrt.LK_NBLCK,1)
                    break
                except OSError as exc:
                    if exc.errno not in (11,13,36):raise
                    time.sleep(3)
        else:
            import fcntl
            fcntl.flock(f,fcntl.LOCK_EX)
        task()

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('kind',choices=['server','clean','client','both','load'])
    parser.add_argument('versions',nargs='+',choices=list(configs()))
    parser.add_argument('--loader',choices=['forge','fabric','both'],default='both')
    parser.add_argument('--eula-agreed',action='store_true')
    options=parser.parse_args()
    if options.kind!='client' and not options.eula_agreed:parser.error('Read and accept the Minecraft EULA first')
    if options.loader=='forge':
        missing=[v for v in options.versions if not configs()[v].get('forge')]
        if missing:parser.error('No Forge package for '+', '.join(missing))
    failed=[]
    for v in options.versions:
        for loader in (['forge','fabric'] if options.loader=='both' else [options.loader]):
            if loader=='forge' and not configs()[v]['forge']:continue
            for kind in (['server','client'] if options.kind=='both' else [options.kind]):
                try:verify(v,loader,kind)
                except Exception as e:
                    failed.append((v,loader,kind))
                    print('FAILED',v,loader,kind,str(e),flush=True)
                    traceback.print_exc()
    print('Failed checks',failed)
    if failed:raise SystemExit(1)

if __name__=='__main__':run_exclusive(main)

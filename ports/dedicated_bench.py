"""A/B test unmodified release binaries in brand-new Fabric 1.20.4 dedicated servers.

No legacy archive or game files are distributed here. Pass the original public 2.0.0
mod and only run --eula-agreed after reading and accepting the Minecraft EULA.
"""
from __future__ import annotations
import argparse, json, re, statistics
from pathlib import Path
from bundle import MOD_VERSION, OUT, jar_name
from fetch import CACHE, digest
from server_check import local_run, probe
from verify import inspect_run, run_exclusive

GAME='1.20.4'
OLD_SHA='8ab69addd36cd6db2ca627a50a6f972a06b4921ae1e0cd6b43fd617615243ae5'

def measure(path,version):
    print('BENCHMARK',version,flush=True)
    sha=digest(path,'sha256')
    driver=probe(GAME,'fabric',True,version)
    world=local_run(GAME,'fabric',driver,archive=path)
    assert digest(world/'mods'/path.name,'sha256')==sha
    log=inspect_run(world,'load')
    assert not log['diagnostics'],log['diagnostics']
    results=[]
    for n in [1,2]:
        def data(pattern):
            event,=[s for s in log['events'] if 'MATRIX '+pattern+' round='+str(n)+' ' in s]
            return {k:float(val) for k,val in re.findall(r'([\w-]+)=([\d.eE+-]+)',event)}
        results.append(data('dense')|data('tick')|data('PASS'))
    return dict(version=version,sha256=sha,rounds=results)

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('previous',type=Path)
    p.add_argument('--eula-agreed',action='store_true')
    args=p.parse_args()
    if not args.eula_agreed:p.error('Read and accept the Minecraft EULA first')
    old=args.previous.resolve()
    new=OUT/jar_name(GAME,'fabric')
    if digest(old,'sha256')!=OLD_SHA:p.error('Expected the original 2.0.0 Fabric release')
    rows=[]
    for before in [True,False,False,True]:
        path,version=(old,'2.0.0') if before else (new,MOD_VERSION)
        run=measure(path,version)
        rows.append(run)
        for n in run['rounds']:
            assert n['relays']==4096 and n['n']==160
            for field in ('referenceSum','dense-checksum'):
                assert abs(n[field]-rows[0]['rounds'][0][field])<1e-8,(n,field)
    medians={}
    for v in ['2.0.0',MOD_VERSION]:
        assert len({r['sha256'] for r in rows if r['version']==v})==1
        group=[n for r in rows if r['version']==v for n in r['rounds']]
        medians[v]={k:statistics.median(n[k] for n in group) for k in group[0] if k.lower().endswith('ns')}
    summary=dict(minecraft=GAME,loader='fabric',runs=rows,medians=medians)
    (CACHE/'dedicated-report.json').write_text(json.dumps(summary,indent=2)+'\n',encoding='utf8')
    print(medians)

if __name__=='__main__':run_exclusive(main)

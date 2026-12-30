"""Check whether historical block entities still affect the natural field.

The same mod, same server loader and same seed are used in both conditions.
Each row has its own disposable world and a second launch to read it back.
Only use --eula-agreed after reading and accepting the Minecraft EULA.
"""
import argparse
import json
import re
import statistics

from catalog import identity, inspect
from fetch import CACHE, digest
from server_check import local_run, probe
from verify import inspect_run, run_exclusive


def parse(events, count):
    rounds=[]
    for n in (1,2):
        values={}
        for kind in ('dense','tick','PASS'):
            match=[s for s in events if s.startswith(f'MATRIX {kind} round={n} ')]
            if len(match)!=1:
                raise ValueError((n,kind,match))
            for field,number in re.findall(r'([\w-]+)=([\d.eE+-]+)',match[0]):
                values[field]=int(number) if number.isdecimal() else float(number)
        assert values['n']==160 and values['relays']==count
        assert 0<values['query50ns']<=values['query95ns']<=values['queryMaxNs']
        assert 0<values['idle50ns']<=values['idle95ns']
        assert 0<values['active50ns']<=values['active95ns']
        assert values['requestChunksNs']>0 and values['firstScanNs']>0
        rounds.append(values)
    return rounds


def benchmark(loader,reverse=False):
    jar=identity('1.20.4',loader)
    inspect(jar)
    driver=probe(jar['game'],loader,True)
    trials=[]
    order=[4096,0,0,4096] if reverse else [0,4096,4096,0]
    for count in order:
        print('Blocks',count,loader,'trial',len(trials)+1,flush=True)
        world=local_run(jar['game'],loader,driver,stone_control=count==0)
        assert digest(world/'mods'/jar['filename'],'sha256')==jar['sha256']
        log=inspect_run(world,'load',jar['game'],loader)
        assert not log['diagnostics'],log['diagnostics']
        rounds=parse(log['events'],count)
        trials.append(dict(count=count,rounds=rounds))
        for row in rounds:
            for key in ('referenceSum','dense-checksum'):
                assert abs(row[key]-trials[0]['rounds'][0][key])<1e-8,(key,row)
    medians={}
    for count in (0,4096):
        group=[row for trial in trials if trial['count']==count for row in trial['rounds']]
        assert len(group)==4
        medians[str(count)]={key:statistics.median(r[key] for r in group)
                             for key in group[0] if key.lower().endswith('ns') and key!='requestChunksNs'}
    report=dict(jar,control='minecraft:deepslate',order=[trial['count'] for trial in trials],
                seed=750714,trials=trials,medians_ns=medians)
    prefix='retired-blocks-reverse-' if reverse else 'retired-blocks-'
    path=CACHE/'reports'/(prefix+loader+'-'+jar['sha256'][:12]+'.json')
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(report,indent=2)+'\n','utf8')
    print(path.name,medians,flush=True)


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--eula-agreed',action='store_true')
    parser.add_argument('--reverse',action='store_true',
                        help='Start and finish with the old blocks. Preserve the original report.')
    parser.add_argument('--loader',choices=['fabric','forge','both'],default='both')
    args=parser.parse_args()
    if not __debug__:parser.error('Run with assertions enabled')
    if not args.eula_agreed:parser.error('Read and accept the Minecraft EULA first')
    for loader in (['fabric','forge'] if args.loader=='both' else [args.loader]):
        benchmark(loader,args.reverse)


if __name__=='__main__':
    run_exclusive(main)

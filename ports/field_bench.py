"""Check the integrated density run, return portable timings, and match the block trials in either order."""
from __future__ import annotations
import argparse
import csv
import json
import math
import statistics
from pathlib import Path

from catalog import identity
from fetch import CACHE, digest

LEVELS=(0,64,512,2048,4096)
GAME='1.20.4'


def sizes(data,key,scale=1e6):
    series=sorted(int(row[key]) for row in data)
    assert series and all(n>=0 for n in series)
    # Use nearest-rank p95 for bounded samples, not an interpolated average.
    def show(n):
        return round(n/scale,7)
    return dict(samples=len(series),p50=show(statistics.median(series)),
                p95=show(series[math.ceil(len(series)*.95)-1]),max=show(series[-1]),
                over_50ms=sum(n>50000000 for n in series))


def integrated():
    jar=identity(GAME,'fabric')
    source=CACHE/'reports'/('1.20.4-fabric-density-'+jar['sha256'][:12]+'.json')
    report=json.loads(source.read_bytes())
    assert all(report[k]==v for k,v in jar.items()) and report['result']=='pass'
    assert report['diagnostics']==[] and report['kind']=='density'
    profile=(CACHE/'suite'/report['profile']).resolve()
    assert profile.parent==(CACHE/'suite').resolve() and profile.name.startswith('density-')
    assert digest(profile/'mods'/jar['filename'],'sha256')==jar['sha256']
    proof,=(profile/'proof').glob('*/PASS.txt')
    assert 'scope timing, outcome PASS.' in proof.read_text('utf8')
    def read(key):
        with proof.with_name(key+'.csv').open(encoding='utf8',newline='') as f:
            return list(csv.DictReader(f))
    steady=read('steady')
    change=read('turnover')
    assert len(steady)==3200 and all(x['players']=='2' for x in steady)
    for i,level in enumerate(LEVELS+LEVELS[::-1]):
        block=steady[i*320:(i+1)*320]
        assert all(int(x['round'])==i//5+1 and int(x['anchors'])==level
                   and int(x['index'])==j for j,x in enumerate(block))
    for key,n in [('timing complete round=',10),('grid=172',18),
                  ('all four chunks naturally evicted',8),('reloaded four chunks',8),
                  ('bench PASS, 3200 measured steady ticks',1)]:
        assert sum(key in e for e in report['events'])==n,(key,n)
    steady_results={}
    transition_results={}
    for level in LEVELS:
        data=[x for x in steady if int(x['anchors'])==level]
        assert len(data)==640
        for kind,n in [('passive',400),('two_points',160),('pair',40),('solo',40)]:
            assert sum(x['kind']==kind for x in data)==n
        pair=[dict(time=int(x['scan1_ns'])+int(x['scan2_ns'])) for x in data if x['kind']=='pair']
        points=[x for x in data if x['kind']=='two_points']
        assert all(int(x['time'])>0 for x in pair)
        steady_results[str(level)]=dict(tick=sizes(data,'total_ns'),paired_meter_use=sizes(pair,'time'),
                                        two_readings=sizes(points,'point2_ns'))
        if level not in (0,4096):continue
        data=[x for x in change if int(x['anchors'])==level]
        for rnd in (1,2):
            for cycle in (1,2):
                group=[x for x in data if int(x['round'])==rnd and int(x['cycle'])==cycle]
                assert group[-1]['loaded_mask']=='15' and group[-1]['unloaded_mask']=='15'
                assert sum(x['stage']=='reloading' for x in group)==24
        transition_results[str(level)]={k:sizes([x for x in data if x['stage']==k],'total_ns')
                         for k in ('evict','guest_entry','waiting','arrival','reloading')
                         if any(x['stage']==k for x in data)}
    return dict(jar=jar,units='ms',sample='server tick start to probe in end callback, excluding idle wait',
                mode='one in-game client, one registered simulated guest, four chunks, 96 warm ticks per window',
                order=LEVELS+LEVELS[::-1],field_checks_per_layout=172,
                steady=steady_results,transitions=transition_results)


def dedicated(reverse=False):
    sides={}
    prefix='retired-blocks-reverse-' if reverse else 'retired-blocks-'
    order=[4096,0,0,4096] if reverse else [0,4096,4096,0]
    for loader in ('fabric','forge'):
        jar=identity(GAME,loader)
        path=CACHE/'reports'/f"{prefix}{loader}-{jar['sha256'][:12]}.json"
        if reverse and not path.exists():continue
        report=json.loads(path.read_bytes())
        assert all(report[k]==v for k,v in jar.items()) and report['order']==order
        for n,trial in zip(report['order'],report['trials'],strict=True):
            assert trial['count']==n and len(trial['rounds'])==2
            for row in trial['rounds']:
                assert row['relays']==n and row['n']==160
                for k in ('dense-checksum','referenceSum'):
                    assert abs(row[k]-report['trials'][0]['rounds'][0][k])<1e-8
        sides[loader]=report
    return sides


def results():
    original=dedicated()
    other=dedicated(True)
    report=dict(integrated=integrated(),dedicated=original)
    if not other:return report
    combined={}
    for loader,second in other.items():
        first=original[loader]
        assert first['seed']==second['seed'] and first['control']==second['control']
        trials=first['trials']+second['trials']
        merged={}
        for count in (0,4096):
            rows=[r for t in trials if t['count']==count for r in t['rounds']]
            assert len(rows)==8
            for k in ('dense-checksum','referenceSum'):
                base=trials[0]['rounds'][0][k]
                assert all(abs(r[k]-base)<1e-8 for r in rows)
            keys=first['medians_ns'][str(count)]
            merged[str(count)]={k:statistics.median(row[k] for row in rows) for k in keys}
        combined[loader]=dict(rounds_per_condition=8,medians_ns=merged)
    report.update(dedicated_reverse=other,dedicated_combined=combined)
    return report


if __name__=='__main__':
    if not __debug__:raise RuntimeError('Use assertions')
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--integrated-only',action='store_true')
    o=parser.parse_args()
    print(json.dumps(integrated() if o.integrated_only else results(),indent=2))

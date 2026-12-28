"""Observe food use, status effects and bowl return in a new local survival world."""
import argparse
from pathlib import Path
import json
import re
from client_check import probe,driver,play
from verify import inspect_run,run_exclusive


def validate(report):
    expected=[1100,180,160,1800,1200,900]
    rows=[]
    for event in report['events']:
        m=re.search(r'Meal index=(\d+) ticks=(\d+) client=(\d+) server=(\d+) bowls=1',event)
        if not m:continue
        idx,tick,client,server=map(int,m.groups())
        if idx!=len(rows) or idx>=len(expected) or tick!=expected[idx] or not all(
                tick-55<=value<=tick for value in (client,server)):
            raise ValueError('Unexpected effect '+event)
        rows.append(dict(index=idx,nominal_ticks=tick,client_remaining=client,server_remaining=server))
    if len(rows)!=len(expected) or report['diagnostics'] or not report['notes'].startswith('Six full-hunger meals.'):
        raise ValueError('Failed meal check '+str(report['diagnostics'])[:200])
    return rows


def run(args):
    game,loader=args.game,args.loader
    source=probe(game,loader)
    inc=(Path(__file__).parent/'checks/MealVisit.inc').read_text('utf8')
    source=source[:source.index('            case 5 -> {')]+inc
    source=source.replace('import dev.deepwell.Content;', 'import dev.deepwell.Content;\nimport dev.deepwell.explore.Catalog;')
    jar=driver(game,loader,'ClientProbe',source)
    if args.compile:
        print('Compiled',game,loader)
        return
    profile=play(game,loader,jar)
    report=inspect_run(profile,'client',game,loader)
    (profile/'observations.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),'utf8')
    print('Verified meals',len(validate(report)),flush=True)


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('game')
    parser.add_argument('loader',choices=('fabric','forge'))
    parser.add_argument('--compile',action='store_true')
    args=parser.parse_args()
    if args.compile:
        run(args)
    else:
        run_exclusive(lambda:run(args))

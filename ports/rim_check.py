"""Closed-pen survival duels in unmodified production JARs. No additional spawns or healing."""
import argparse
from pathlib import Path
import json
import re
from client_check import probe,driver,play
from verify import inspect_run,run_exclusive


def validate(report):
    result=[]
    for event in report['events']:
        m=re.search(r'Rim duel armour=(\d+) idle=(\d+) warned=true first=([\d.]+) swings=(\d+) hits=(\d+) final=([\d.]+) elapsed=(\d+)',event)
        if not m:continue
        defence,wait,first,swings,hits,hp,ticks=map(float,m.groups())
        if (defence!=20*len(result) or wait<100 or defence>20 or
                abs(first-(19.568 if defence else 18))>.002 or not 0<hp<=first or not 0<hits<=swings or ticks<36):
            raise ValueError('Unexpected duel result '+event)
        result.append(dict(armour=int(defence),watched_ticks=int(wait),first=first,sword='netherite' if defence else 'iron',
                           swings=int(swings),hits=int(hits),end_health=hp,elapsed_ticks=int(ticks)))
    if len(result)!=2 or report['diagnostics'] or not report['notes'].startswith('Two normal survival duels'):
        raise ValueError('Unverified rim test '+str(report['diagnostics'])[:200])
    return result


def run(args):
    game,loader=args.game,args.loader
    if (game,loader) not in (('1.20.4','fabric'),('1.20.1','forge')):
        raise ValueError('Use the documented client profiles')
    source=probe(game,loader)
    inc=(Path(__file__).parent/'checks/RimVisit.inc').read_text('utf8')
    source=source[:source.index('            case 5 -> {')]+inc
    source=source.replace('import dev.deepwell.Content;', 'import dev.deepwell.Content;\nimport net.minecraft.entity.EquipmentSlot;\nimport net.minecraft.item.Items;')
    jar=driver(game,loader,'ClientProbe',source)
    if args.compile:
        print('Compiled',game,loader)
        return
    profile=play(game,loader,jar)
    report=inspect_run(profile,'client',game,loader)
    (profile/'observations.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),'utf8')
    print('Verified duels',validate(report),flush=True)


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

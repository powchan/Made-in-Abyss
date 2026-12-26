"""Disposable client only. The photo driver is never part of a gameplay archive."""
from pathlib import Path
from client_check import probe,driver,play
from verify import inspect_run
from fetch import CACHE
import json
v='1.20.4'
loader='fabric'
src=probe(v,loader)
inc=Path(__file__).with_name('checks').joinpath('LandmarkVisit.inc').read_text('utf8')
fauna=Path(__file__).with_name('checks').joinpath('SpeciesScenario.inc').read_text('utf8')
src=src[:src.index('            case 5 -> {')]+inc.rstrip()[:-1]+fauna+'\n}\n'
jar=driver(v,loader,'ClientProbe',src)
wd=play(v,loader,jar)
summary=inspect_run(wd,'client',v,loader)
print('Screenshot count:',summary['screenshots'])
(wd/'landmarks.json').write_text(json.dumps(summary,ensure_ascii=False,indent=1),'utf8')
if summary['diagnostics']: raise RuntimeError(summary['diagnostics'])
for event in ('aerial fauna passed','fauna passed','atlas crafted and used','all seven sites checked again'):
    if not any(event in entry for entry in summary['events']): raise RuntimeError(event)
print('QA',wd,flush=True)

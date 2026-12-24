"""Compare paired opt-in SurveyChecks logs. Outputs times per measurement, not TPS."""
from __future__ import annotations
import argparse,json,math,re,statistics
from pathlib import Path
from xml.etree import ElementTree as ET

PATTERN=re.compile(r'BENCH anchors=(\d+) op=(\d+) rounds=(\d+) ns50=(\d+) ns95=(\d+) bytes50=(-?\d+) digest=([-+eE.\d]+)')
NAMES=['stationary','moving','grid_and_vertical']

def read(path):
    text=Path(path).read_text('utf8',errors='replace')
    results={}
    for anchors,op,repeats,t,p,b,digest in PATTERN.findall(text):
        key=(int(anchors),int(op))
        assert key not in results, (path,key)
        assert int(b)>=0 and int(t)>0 and int(p)>=int(t)
        results[key]=[int(t),int(p),int(b),float(digest),int(repeats)]
    assert len(results)==12 and 'Game test server shutting down' in text, path
    return results

def compare(before,after):
    runs=[list(map(read,files)) for files in (before,after)]
    rows=[]
    for key in sorted(runs[0][0]):
        values=[[x[key] for x in group] for group in runs]
        expected=values[0][0][3]
        for group in values:
            for value in group:
                if not math.isclose(expected,value[3],rel_tol=1e-12,abs_tol=1e-9):
                    raise ValueError(f'Calculations differ at {key}: {expected} vs {value[3]}')
                assert value[4]==values[0][0][4]
        cells={'anchors':key[0],'scenario':NAMES[key[1]],'samples_per_run':values[0][0][4],'sum':expected}
        for label,group in zip(('before','after'),values):
            cells[label]={metric:statistics.median(x[i] for x in group)
                      for i,metric in enumerate(('median_ns','p95_ns','median_allocated_bytes'))}
        rows.append(cells)
    return {'before_runs':len(before),'after_runs':len(after),'measurements':rows}

if __name__=='__main__':
    args=argparse.ArgumentParser(description=__doc__)
    args.add_argument('--before',type=Path,nargs='+',required=True)
    args.add_argument('--after',type=Path,nargs='+',required=True)
    args.add_argument('--write',type=Path)
    options=args.parse_args()
    result=compare(options.before,options.after)
    if options.write:options.write.write_text(json.dumps(result,indent=2)+'\n','utf8')
    print('anchors scenario median_ns (before/after) p95_ns bytes')
    for row in result['measurements']:
        print(row['anchors'],row['scenario'],*[str(row['before'][k])+'/'+str(row['after'][k]) for k in row['before']])

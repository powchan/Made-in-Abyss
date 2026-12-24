"""Compare a rebuilt JAR to the release, accounting for checkout line endings only.

This is a developer aid. For the downloaded file always check its full SHA-256.
"""
import argparse, hashlib, zipfile
from pathlib import Path

TEXT=('.json','.mcmeta','.cfg','.toml','.accesswidener','.txt')

def compare(reference,candidate):
    with zipfile.ZipFile(reference) as a,zipfile.ZipFile(candidate) as b:
        names=set(a.namelist())
        if len(names)!=len(a.namelist()) or len(names)!=len(b.namelist()) or names!=set(b.namelist()):
            raise ValueError('Different or duplicate archive entries')
        eol=0
        bad=[]
        for path in sorted(names):
            old,new=a.read(path),b.read(path)
            if old==new:continue
            if path.endswith(TEXT) and old.replace(b'\r\n',b'\n')==new.replace(b'\r\n',b'\n'):
                eol+=1
            else:
                bad.append(path)
        if bad:raise ValueError('Content differs: '+', '.join(bad[:12]))
        return dict(entries=len(names),classes=sum(p.endswith('.class') for p in names),line_endings=eol)

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('reference',type=Path)
    parser.add_argument('candidate',type=Path)
    args=parser.parse_args()
    for file in (args.reference,args.candidate):
        print(hashlib.sha256(file.read_bytes()).hexdigest(),file.name)
    print(compare(args.reference,args.candidate))

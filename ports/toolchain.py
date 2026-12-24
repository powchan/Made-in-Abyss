"""Build private development jars from the official installer profile. No game code is shipped."""
from __future__ import annotations
from pathlib import Path
import json, os, re, shutil, subprocess, sys, zipfile
from fetch import (CACHE, ROOT, LIB, archive, digest, configs, forge_info, local, maven_path,
                   common_coordinates, official, lib_artifacts, libpath)

HERE = Path(__file__).resolve().parent

def jdk(n):
    override=os.environ.get(f'JAVA{n}_HOME')
    if override:
        return Path(override)
    choices=sorted(CACHE.glob(f'jdk-{n}.*'))
    if choices:
        return choices[-1]
    return Path(os.environ['JAVA_HOME'])

def launch(java, args, *, cwd=CACHE, executable='java', verbose=False, file='build.args', **kwargs):
    # javac / java argfiles avoid the Windows command length limit.
    args=[str(x) for x in args]
    if executable=='java':
        args=['-Dfile.encoding=UTF-8','-XX:ActiveProcessorCount=5','-Xmx2200m',*args]
    cwd.mkdir(parents=True, exist_ok=True)
    argfile=cwd/file
    argfile.write_text('\n'.join('"'+v.replace('\\','\\\\').replace('"','\\"')+'"' for v in args)+'\n','utf-8')
    exe=jdk(java)/'bin'/executable
    return subprocess.run([str(exe),'@'+file],cwd=cwd,check=True,**kwargs)

def main_class(path):
    with zipfile.ZipFile(path) as z:
        manifest=z.read('META-INF/MANIFEST.MF').decode('utf8').replace('\r\n','\n').replace('\n ','')
        return re.search(r'^Main-Class: (.*)$',manifest,re.M)[1].strip()

def classpath(files):
    return os.pathsep.join(map(str,dict.fromkeys(files)))

def installer_paths(v,side):
    cfg=configs()[v]
    tag=f"{v}-{cfg['forge']}"
    prof,info=forge_info(v,cfg)
    folder=CACHE/'forge'/tag
    def resolve(val):
        if val.startswith('['):
            return str(local(val[1:-1]))
        if val.startswith("'"):
            return val.strip("'")
        if val.startswith('/data/'):
            return str(folder/val[1:])
        return val
    names = {name:resolve(values[side]) for name,values in prof['data'].items() if side in values}
    names.update(SIDE=side,ROOT=str(CACHE),LIBRARY_DIR=str(LIB),
        MINECRAFT_JAR=str(CACHE/'vanilla'/v/(side+'.jar')),INSTALLER=str(archive(v,cfg)),
        MINECRAFT_VERSION=v)
    return folder,prof,names

def forge_install(v, side):
    cfg=configs()[v]
    folder,prof,names=installer_paths(v,side)
    path=Path(names['PATCHED'])
    side_dir=folder/side
    side_dir.mkdir(parents=True,exist_ok=True)
    done=side_dir/'complete.txt'
    if done.exists() and path.exists() and digest(path)==done.read_text().strip():
        return names
    def subst(val):
        if val.startswith('[') and val.endswith(']'):
            return str(local(val[1:-1]))
        return re.sub(r'\{([A-Z_]+)\}',lambda m:names[m[1]],val)
    with zipfile.ZipFile(names['INSTALLER']) as z:
        for key in ['data/'+side+'.lzma','data/win_args.txt','data/unix_args.txt']:
            if key in z.namelist():
                (folder/key).parent.mkdir(parents=True,exist_ok=True)
                (folder/key).write_bytes(z.read(key))
    for name,val in names.items():
        if val.startswith(str(LIB)):
            Path(val).parent.mkdir(parents=True,exist_ok=True)
    for idx, step in enumerate(prof['processors']):
        if side not in step.get('sides',['client','server']):
            continue
        raw=step['args']
        task=raw[1] if raw[0]=='--task' else step['jar'].split(':')[1]
        if task=='EXTRACT_FILES':
            continue
        target_files=[(Path(subst(k)),subst(h)) for k,h in step.get('outputs',{}).items()]
        if target_files and all(f.exists() and digest(f)==h for f,h in target_files):
            continue
        tools=[local(step['jar']),*map(local,step['classpath'])]
        args=['-cp',classpath(tools),main_class(tools[0]),*map(subst,raw)]
        print('Forge',v,side,idx,task,flush=True)
        log=side_dir/f'{idx}-{task}.log'
        if task=='DOWNLOAD_MOJMAPS':
            src=CACHE/'vanilla'/v/(side+'_mappings.txt')
            if '--sanitize' not in raw:
                shutil.copyfile(src, names['MOJMAPS'])
                continue
            args=args[:2]+[HERE/'Sanitize.java',src,names['MOJMAPS']]
        # Keep the official installer arguments (with only paths expanded) inside the cache.
        if task=='BUNDLER_EXTRACT' and '--libraries' in args:
            # Writing installer jars is redundant on a repeat invocation.
            with zipfile.ZipFile(names['MINECRAFT_JAR']) as b:
                for line in b.read('META-INF/libraries.list').decode().splitlines():
                    sha,_,rel=line.split('\t')
                    dst=LIB/rel
                    if not dst.resolve().is_relative_to(LIB):
                        raise ValueError(rel)
                    if not dst.exists() or digest(dst,'sha256')!=sha:
                        payload=b.read('META-INF/libraries/'+rel)
                        import hashlib
                        if hashlib.sha256(payload).hexdigest()!=sha: raise ValueError(rel)
                        dst.parent.mkdir(exist_ok=True,parents=True)
                        dst.write_bytes(payload)
            continue
        with log.open('wb') as out:
            launch(cfg['java'],args,cwd=side_dir,stdout=out,stderr=subprocess.STDOUT)
        for f,h in target_files:
            if digest(f)!=h:
                raise ValueError(f'Processor mismatch for {f.name}: expected {h} vs {digest(f)}')
    if 'PATCHED_SHA' in names and digest(path)!=names['PATCHED_SHA']:
        raise ValueError(f"Unexpected patched file {path.name}, digest {digest(path)}")
    if 'MERGED_MAPPINGS' in names:
        shutil.copyfile(names['MERGED_MAPPINGS'],side_dir/'merged.tsrg')
    done.write_text(digest(path),'utf8')
    return names

if __name__=='__main__':
    for version in sys.argv[1:]:
        for side in ('client','server'):
            print(forge_install(version,side)['PATCHED'])

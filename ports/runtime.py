"""Official runtime inputs for isolated client and server tests. No launcher profiles."""
import hashlib,json,os,sys,zipfile
from concurrent.futures import ThreadPoolExecutor,as_completed
from pathlib import Path
from fetch import (ROOT,CACHE,LIB,GRADLE,configs,official,grab,checked,local,
                   digest,maven_path,forge_info,allowed,libpath,host_os)
from toolchain import classpath,installer_paths

ASSETS=GRADLE/'fabric-loom'/'assets'

def asset_name(v):
    return 'matrix-'+official(v)['assetIndex']['id']

def loader_libs(v,side,install=False):
    cfg=configs()[v]
    loader=local(f"net.fabricmc:fabric-loader:{cfg['loader']}")
    with zipfile.ZipFile(loader) as z:
        libraries=json.loads(z.read('fabric-installer.json'))['libraries']
    result=[loader,local(f'net.fabricmc:intermediary:{v}:v2')]
    for d in libraries['common']+libraries.get(side,[]):
        if install:
            checked(d['url'],d['name'],d.get('sha1'))
        result.append(local(d['name']))
    return result

def assets(v):
    idx=official(v)['assetIndex']
    file=ASSETS/'indexes'/(asset_name(v)+'.json')
    grab(idx['url'],file,idx['sha1'],idx['size'],[ASSETS/'indexes'/(idx['id']+'.json')])
    manifest=json.loads(file.read_bytes())['objects']
    targets={}
    for k,a in manifest.items():
        sha=a['hash']
        path=ASSETS/'objects'/sha[:2]/sha
        if path.exists() and path.stat().st_size==a['size']:continue
        targets[sha]=(f'https://resources.download.minecraft.net/{sha[:2]}/{sha}',path,sha,a['size'])
    print(v,'assets needed',len(targets),'out of',len(manifest),flush=True)
    with ThreadPoolExecutor(max_workers=5) as ex:
        futures=[ex.submit(grab,*a) for a in targets.values()]
        for f in as_completed(futures):f.result()

def vanilla_cp(v):
    return [libpath(a['downloads']['artifact']) for a in official(v)['libraries']
            if allowed(a) and 'artifact' in a['downloads']
            and not any(t in a['name'] for t in ['natives-windows-arm64','natives-windows-x86','natives-macos-arm64'])]

def fabric_args(v,side):
    base=loader_libs(v,side)
    # Like a launcher, resolve the loader's ASM modules before vanilla's.
    # Newer vanilla server bundles also contain ASM. Both jars would make
    # Knot reject the classpath before discovering any mods.
    asm_dir=LIB/'org/ow2/asm'
    provided={p.parent.parent for p in base if p.is_relative_to(asm_dir)}
    if side=='server':
        path=CACHE/'vanilla'/v/'server.jar'
        with zipfile.ZipFile(path) as z:
            if 'META-INF/versions.list' in z.namelist():
                for line in z.read('META-INF/libraries.list').decode().splitlines():
                    sha,_,rel=line.split('\t')
                    p=LIB/rel
                    if not p.resolve().is_relative_to(LIB):raise ValueError(rel)
                    if not p.is_file():
                        data=z.read('META-INF/libraries/'+rel)
                        if hashlib.sha256(data).hexdigest()!=sha:raise ValueError(rel)
                        p.parent.mkdir(exist_ok=True,parents=True)
                        p.write_bytes(data)
                    if p.parent.parent not in provided:base.append(p)
                sha,_,name=z.read('META-INF/versions.list').decode().strip().split('\t')
                path=path.with_name('server-inner.jar')
                if not path.exists() or digest(path,'sha256')!=sha:
                    data=z.read('META-INF/versions/'+name)
                    if hashlib.sha256(data).hexdigest()!=sha:raise ValueError(name)
                    path.write_bytes(data)
        base.append(path)
    else:
        base.extend(p for p in vanilla_cp(v) if p.parent.parent not in provided)
        base.append(CACHE/'vanilla'/v/'client.jar')
    for x in base:
        if not x.is_file():raise FileNotFoundError(x)
    return ['-cp',classpath(base),'net.fabricmc.loader.impl.launch.knot.Knot'+side.capitalize()]

def forge_client_args(v):
    cfg=configs()[v]
    prof,meta=forge_info(v,cfg)
    env={'library_directory':LIB.as_posix(),'classpath_separator':os.pathsep,
         'version_name':'client'}
    def expand(arg):
        for k,val in env.items():arg=arg.replace('$'+'{'+k+'}',val)
        if '$'+'{' in arg:raise ValueError(arg)
        return arg
    jars=[]
    skip=set()
    for lib in meta['libraries']:
        if not allowed(lib):continue
        a=lib['downloads']['artifact']
        jars.append(libpath(a))
        skip.add(tuple(lib['name'].split(':')[:2]))
    for p in vanilla_cp(v):
        parts=p.relative_to(LIB).parts
        if ('.'.join(parts[:-3]),parts[-3]) not in skip:jars.append(p)
    if 'MC_EXTRA' in prof['data']:
        # Standard Forge 47 launch uses the vanilla jar for the client resources.
        jars.append(CACHE/'vanilla'/v/'client.jar')
    for p in jars:
        if not p.is_file(): raise FileNotFoundError(p)
    # The 49.0.2 installer omits this argument, while its bootstrap still
    # resolves the patched client from a launcher-provided library directory.
    extra=['-DlibraryDirectory='+LIB.as_posix()] if v=='1.20.3' else []
    return [*extra,*map(expand,meta['arguments']['jvm']),'-cp',classpath(jars),
            meta['mainClass'],*map(expand,meta['arguments']['game'])]

if __name__=='__main__':
    for v in sys.argv[1:]:
        if v.startswith('--'):continue
        if '--no-loader' not in sys.argv:
            print(v,'Fabric runtime',len(loader_libs(v,'client',True)),len(loader_libs(v,'server',True)),flush=True)
        if '--no-assets' not in sys.argv: assets(v)

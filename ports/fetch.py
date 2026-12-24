"""Versioned downloads for the port builds. Nothing is installed globally."""
from __future__ import annotations
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.parse import urlsplit
from collections import defaultdict
import hashlib, io, json, os, re, shutil, sys, time, zipfile

ROOT = Path(__file__).resolve().parents[1]
CACHE = ROOT / '.cache' / 'matrix'
LIB = CACHE / 'libraries'
META = CACHE / 'metadata'
GRADLE = Path(os.environ.get("GRADLE_USER_HOME", ROOT / '.cache' / 'gradle')) / 'caches'
MC_URL = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'
FABRIC = 'https://maven.fabricmc.net/'
FORGE = 'https://maven.minecraftforge.net/'
CENTRAL = 'https://repo.maven.apache.org/maven2/'

def digest(path, alg='sha1'):
    h = hashlib.new(alg)
    with Path(path).open('rb') as f:
        for buf in iter(lambda: f.read(512*1024), b''):
            h.update(buf)
    return h.hexdigest()

def matches(path, sha, size=None):
    return path.is_file() and (not size or path.stat().st_size == size) and (not sha or digest(path) == sha)

def grab(url, path, sha=None, size=None, clones=()):
    if matches(path, sha, size):
        return path
    path.parent.mkdir(parents=True, exist_ok=True)
    if sha:
        for clone in clones:
            if matches(clone, sha, size):
                shutil.copyfile(clone, path)
                return path
    if not url or urlsplit(url).scheme != 'https':
        raise ValueError('No HTTPS source for ' + path.name)
    tmp = path.with_name(path.name + '.part')
    # Resume interrupted large files. Verify the entire result before promoting
    # a partial download. Servers may legitimately ignore a Range request.
    attempt=0
    while attempt<7:
        try:
            headers={'User-Agent':'DeepwellBuild/2.1','Accept-Encoding':'identity'}
            offset=tmp.stat().st_size if tmp.is_file() and sha else 0
            if size and offset>=size:
                if matches(tmp,sha,size):
                    tmp.replace(path)
                    return path
                offset=0
            if offset and (not size or offset<size):
                end=str(min(size-1,offset+1048575)) if size else ''
                headers['Range']=f'bytes={offset}-{end}'
            with urlopen(Request(url,headers=headers), timeout=42) as response:
                if not response.geturl().startswith('https://'):
                    raise ValueError('Expected HTTPS')
                if response.status==206 and not response.headers.get('Content-Range','').startswith(f'bytes {offset}-'):
                    raise ValueError('Incorrect range response for '+path.name)
                with tmp.open('ab' if response.status==206 else 'wb') as f:
                    shutil.copyfileobj(response, f, 64*1024)
            if size and sha and (response.status==206 or offset==0) and offset < tmp.stat().st_size < size:
                # A validated Range prefix is progress, not a failed attempt.
                continue
            if not matches(tmp, sha, size):
                raise ValueError('Wrong content, SHA-1 or size for ' + path.name)
            tmp.replace(path)
            return path
        except Exception as e:
            if getattr(e,'code',None)==416:
                tmp.write_bytes(b'')
            if attempt == 6 or getattr(e, 'code', None) in (400, 401, 403, 404):
                raise
            print('Retry',path.name,attempt+1,type(e).__name__,flush=True)
            time.sleep(1 + attempt * 2)
            attempt+=1

def maven_path(coord):
    coord, _, ext = coord.partition('@')
    group, artifact, version, *labels = coord.split(':')
    name = '-'.join((artifact, version, *labels)) + '.' + (ext or 'jar')
    return '/'.join((group.replace('.', '/'), artifact, version, name))

def local(coord):
    return LIB / maven_path(coord)

def gradle_copies(rel, sha):
    group, artifact, ver, filename = rel.rsplit('/',3)
    return [GRADLE/'modules-2'/'files-2.1'/group.replace('/', '.')/artifact/ver/sha/filename,
            META/filename]

def checked(repo, coord, sha=None):
    rel = maven_path(coord)
    dest = LIB / rel
    if not sha:
        file = dest.with_name(dest.name + '.sha1')
        extra = META / file.name
        if not file.exists() and extra.exists():
            file.parent.mkdir(parents=True,exist_ok=True)
            shutil.copyfile(extra, file)
        sha = grab(repo + rel + '.sha1', file).read_text().strip().split()[0].lower()
        if not re.fullmatch('[a-f0-9]{40}', sha):
            raise ValueError('Invalid Maven digest ' + coord)
    return grab(repo + rel, dest, sha, clones=gradle_copies(rel,sha))

def official(v):
    versions = json.loads(grab(MC_URL, META/'mc.json').read_bytes())['versions']
    info = next(k for k in versions if k['id']==v and k['type']=='release')
    return json.loads(grab(info['url'], META/f'minecraft-{v}.json', info['sha1']).read_bytes())

def vanilla(v, name, descriptor):
    path = CACHE / 'vanilla' / v / (name + ('.txt' if name.endswith('_mappings') else '.jar'))
    return grab(descriptor['url'], path, descriptor['sha1'], descriptor['size'],
                [GRADLE/'fabric-loom'/v/f'minecraft-{name}.jar'])

def host_os():
    return {'win32':'windows', 'darwin':'osx'}.get(sys.platform,'linux')

def allowed(lib):
    rules = lib.get('rules')
    if not rules:
        return True
    result = False
    for r in rules:
        req = r.get('os', {})
        if req.get('name', host_os()) == host_os() and req.get('arch','x86_64') in ('x86_64','amd64'):
            result = r.get('action')=='allow'
    return result

def libpath(a):
    return LIB / a.get('path',maven_path(a['name'])) if 'name' in a else LIB / a['path']

def library(a):
    path = libpath(a)
    if not path.resolve().is_relative_to(LIB):
        raise ValueError(path)
    sha = a['sha1']
    return grab(a['url'],path,sha,a.get('size'),gradle_copies(a['path'],sha))

def archive(v, cfg):
    return checked(FORGE, f"net.minecraftforge:forge:{v}-{cfg['forge']}:installer")

def forge_info(v,cfg):
    with zipfile.ZipFile(archive(v,cfg)) as z:
        return tuple(json.loads(z.read(k)) for k in ('install_profile.json','version.json'))

def lib_artifacts(libs):
    for lib in libs:
        if allowed(lib) and 'artifact' in lib['downloads']:
            a=lib['downloads']['artifact']
            if a.get('url'):
                yield a

def common_coordinates():
    yield FABRIC, 'net.fabricmc:tiny-remapper:0.10.4'
    yield FABRIC, 'net.fabricmc:mapping-io:0.6.1'
    for name in ['asm','asm-analysis','asm-commons','asm-tree','asm-util']:
        yield CENTRAL, f'org.ow2.asm:{name}:9.7.1'
    yield CENTRAL, 'org.jetbrains:annotations:24.1.0'

def fabric_coordinates(v,cfg):
    yield FABRIC, f'net.fabricmc:intermediary:{v}:v2'
    yield FABRIC, f"net.fabricmc:yarn:{cfg['yarn']}:v2"
    yield FABRIC, f"net.fabricmc:fabric-loader:{cfg['loader']}"
    yield FABRIC, f"net.fabricmc.fabric-api:fabric-api:{cfg['api']}"

# Early Fabric API Maven aggregates depend on dozens of separate modules.
# Pin the complete player distribution for both compilation and launch.
DISTRIBUTIONS={
    '0.58.0+1.19':('0.58.0%2B1.19','6d29acc99b293b2be7060df6d7c887812bd54e46',1496048),
    '0.58.5+1.19.1':('0.58.5%2B1.19.1','c758f5dfadf35a9ab4f7f688094d599e30b2cbdb',1498297)
}

def api_distribution(v):
    api=configs()[v]['api']
    if api not in DISTRIBUTIONS:
        return local('net.fabricmc.fabric-api:fabric-api:'+api)
    key,sha,size=DISTRIBUTIONS[api]
    name='fabric-api-'+api+'.jar'
    return grab('https://cdn.modrinth.com/data/P7dR8mSH/versions/'+key+'/'+name.replace('+','%2B'),
                CACHE/'api'/name,sha,size)

def jobs(v,cfg,forge):
    if cfg['api'] in DISTRIBUTIONS:
        yield 'sponge-mixin', (checked,FABRIC,'net.fabricmc:sponge-mixin:0.17.0+mixin.0.8.7')
        yield v+'/api', (api_distribution,v)
    manifest=official(v)
    libs=list(manifest['libraries'])
    for repo, coord in common_coordinates():
        yield coord, (checked, repo, coord)
    for repo, coord in fabric_coordinates(v,cfg):
        yield coord, (checked,repo,coord)
    if forge and cfg.get('forge'):
        prof,version=forge_info(v,cfg)
        libs.extend(prof['libraries'])
        libs.extend(version['libraries'])
        for label in ['universal','sources']:
            coord=f"net.minecraftforge:forge:{v}-{cfg['forge']}:{label}"
            yield coord,(checked,FORGE,coord)
    for name,desc in manifest['downloads'].items():
        if name in ('client','server') or forge and cfg.get('forge') and name.endswith('_mappings'):
            yield f'{v}/{name}',(vanilla,v,name,desc)
    for item in lib_artifacts(libs):
        yield item['path'],(library,item)

def configs():
    return json.loads((ROOT/'ports/versions.json').read_text('utf8'))

def fetch(versions, forge=True):
    cfgs=configs()
    errors=[]
    with ThreadPoolExecutor(max_workers=int(os.environ.get('DEEPWELL_FETCH_THREADS','6'))) as pool:
        tasks={}
        keys=set()
        for v in versions:
            print('Preparing',v,flush=True)
            try:
                for key,(fn,*args) in jobs(v,cfgs[v],forge):
                    if key not in keys:
                        keys.add(key)
                        tasks[pool.submit(fn,*args)]=key
            except Exception as e:
                errors.append((v,str(e)))
                print('Version setup failed',errors[-1],flush=True)
        for i,future in enumerate(as_completed(tasks),1):
            try:
                future.result()
            except Exception as e:
                errors.append((tasks[future],str(e)))
                print('Failed',errors[-1],flush=True)
            if i%30==0 or i==len(tasks):
                print(f'Checked {i}/{len(tasks)} files',flush=True)
    if errors:
        raise RuntimeError(f'{len(errors)} missing files, see above')

if __name__=='__main__':
    fetch([v for v in sys.argv[1:] if not v.startswith('--')], '--fabric-only' not in sys.argv)

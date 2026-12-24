"""Combine intermediary + Yarn + optional Forge's own MCP class/member mapping.
Only generated in the ignored build cache; never ship game binaries or joined mappings.
"""
from __future__ import annotations
from collections import defaultdict
from pathlib import Path
import hashlib, io, json, re, subprocess, sys, zipfile
from fetch import api_distribution,CACHE, configs, local, common_coordinates, digest, official
from toolchain import classpath, forge_install, launch

def tiny(jar):
    with zipfile.ZipFile(jar) as z:
        with z.open('mappings/mappings.tiny') as f:
            header=next(f)
            if not header.startswith(b'tiny\t2\t0'):
                raise ValueError('Not Tiny v2')
            for row in f:
                if row.startswith(b'c\t'):
                    _,owner,other=row.decode().rstrip('\r\n').split('\t')
                    yield owner, 'c', '', owner, other
                elif row.startswith((b'\tf\t',b'\tm\t')):
                    _,kind,desc,src,dst=row.decode().rstrip('\r\n').split('\t')
                    yield owner,kind,desc,src,dst

def forge_mappings(path):
    classes={}
    members={}
    with path.open(encoding='utf8') as f:
        for line in f:
            if line.startswith(('\t\t','tsrg2 ','#')) or not line.strip(): continue
            if not line.startswith('\t'):
                owner,name,*_=line.split()
                classes[owner]=name
            else:
                parts=line.split()
                method=parts[1].startswith('(')
                members[owner,parts[0],parts[1] if method else '']=parts[2] if method else parts[1]
    return classes,members

def official_members(file):
    # The newer Forge runtime uses Mojang names. Its own sanitized file is a
    # reversed TSRG (Mojang -> obfuscated), so reverse names AND descriptors.
    obf,source=forge_mappings(file)
    member={}
    for (owner,name,d),target in source.items():
        desc=re.sub(r'L([^;]+);',lambda m:'L'+obf.get(m[1],m[1])+';',d)
        member[obf.get(owner,owner),target,desc]=name
    return {b:a for a,b in obf.items()},member

def join_maps(v,output,mcp=None,official_runtime=False):
    cfg=configs()[v]
    intermediate=local(f'net.fabricmc:intermediary:{v}:v2')
    yarn=local(f"net.fabricmc:yarn:{cfg['yarn']}:v2")
    inter={a:b for a,k,_,_,b in tiny(intermediate) if k=='c'}
    named={}
    names={}
    exact={}
    for owner,kind,desc,a,b in tiny(yarn):
        if kind=='c':
            named[a]=b
        elif a.startswith(('method_','field_','comp_')):
            if not b.startswith(('method_','field_','comp_')):
                names[a]=b
                exact[owner,kind,desc,a]=b
        else:
            exact[owner,kind,desc,a]=b
    def named_class(x):
        if x in named: return named[x]
        head,mark,tail=x.rpartition('$')
        if mark: return named_class(head)+'$'+tail
        return x
    srg,obf=(official_members(mcp) if official_runtime else forge_mappings(mcp)) if mcp else ({},{})
    if mcp:
        # Both installer sides can share an MCP output filename. The server's
        # merged file deliberately omits client class names. Use the verified
        # Mojang client table for class names and MCP for member names.
        with (CACHE/'vanilla'/v/'client_mappings.txt').open(encoding='utf8') as f:
            for line in f:
                if line.startswith((' ','#')) or not line.rstrip().endswith(':'):continue
                official,short=line.rstrip()[:-1].split(' -> ')
                srg[short.replace('.','/')]=official.replace('.','/')
    # Names that Mojang already left readable (notably SAMs and rotationDegrees)
    # need no intermediary entry, but are still renamed to m_..._ on Forge.
    extras=defaultdict(list)
    if mcp:
        mapped={obf.get((owner,a,desc if k=='m' else '')) for owner,k,desc,a,b in tiny(intermediate)}
        for (owner,name,desc),member in obf.items():
            if desc and member!=name and member not in mapped:
                extras[owner].append((name,desc,member))
    class_ref=re.compile(r'L([^;]+);')
    def descriptor(d):
        return class_ref.sub(lambda m:'L'+inter.get(m[1],m[1])+';',d)
    with output.open('w',encoding='utf8',newline='\n') as out:
        out.write('tiny\t2\t0\tofficial\tintermediary\tnamed'+('\tsrg' if mcp else '')+'\n')
        for owner,kind,desc,src,id in tiny(intermediate):
            if kind=='c':
                cols=['c',src,id,named_class(id)]
                if mcp:
                    cols.append(srg.get(src,src))
                    if owner in extras:
                        out.write('\t'.join(cols)+'\n')
                        for name,d,srgname in extras[owner]:
                            proper=exact.get((id,'m',descriptor(d),name),name)
                            out.write('\t'.join(['','m',d,name,name,proper,srgname])+'\n')
                        continue
            else:
                name=exact.get((inter[owner],kind,descriptor(desc),id),names.get(id,id))
                # Forge 49.0.2 adds its own Explosion.getPosition() next to a
                # vanilla method called getPosition by Yarn. Only the compile-time
                # namespace must distinguish them; the runtime names are unchanged.
                if mcp and v=='1.20.3' and kind=='m' and obf.get((owner,src,desc))=='m_307721_':
                    name='getExplosionPosition'
                cols=['',kind,desc,src,id,name]
                if mcp:cols.append(obf.get((owner,src,desc if kind=='m' else ''),src))
            out.write('\t'.join(cols)+'\n')

def merge_classes(out, files):
    seen=set()
    with zipfile.ZipFile(out,'w',compression=zipfile.ZIP_STORED) as result:
        for file in files:
            with zipfile.ZipFile(file) as src:
                for info in src.infolist():
                    if not info.filename.endswith('.class') or info.filename.startswith('META-INF/') or info.filename=='module-info.class':
                        continue
                    if info.filename in seen:continue
                    seen.add(info.filename)
                    result.writestr(info.filename,src.read(info))

def tiny_map(java,source,dest,mapping,ns1,ns2,cp=(),*,relaxed=False):
    print('Remap',source.name,ns1,'->',dest.name,ns2,flush=True)
    tools=classpath(local(c) for _,c in common_coordinates())
    options=['--ignoreConflicts'] if relaxed else []
    temp=dest.with_name(dest.stem+'-partial.jar')
    # A new output file is required. Reusing the previous ZIP may retain deleted classes.
    if temp.exists():temp.unlink()
    log=dest.with_suffix('.log')
    with log.open('wb') as fp:
        launch(java,['-cp',tools,'net.fabricmc.tinyremapper.Main',source,temp,mapping,
               ns1,ns2,*cp,*options],cwd=dest.parent,stdout=fp,stderr=subprocess.STDOUT)
    temp.replace(dest)

def devdir(v,loader):
    return CACHE/'devkit'/v/loader

def setup(v,loader):
    cfg=configs()[v]
    out=devdir(v,loader)
    out.mkdir(parents=True,exist_ok=True)
    mapped=out/'game-named.jar'
    path=out/'mappings.tiny'
    if mapped.exists() and path.exists() and mapped.stat().st_mtime>=path.stat().st_mtime:
        return mapped,path
    if loader=='forge':
        names=forge_install(v,'client')
        src=out/'forge-game.jar'
        universal=local(f"net.minecraftforge:forge:{v}-{cfg['forge']}:universal")
        if 'MC_OFF' in names:
            merge_classes(src,[Path(names['PATCHED']),Path(names['MC_OFF']),universal])
            join_maps(v,path,Path(names['MOJMAPS']),True)
        else:
            merge_classes(src,[Path(names['PATCHED']),Path(names['MC_SRG']),universal])
            join_maps(v,path,Path(names['MERGED_MAPPINGS']))
        tiny_map(cfg['java'],src,mapped,path,'srg','named',relaxed=True)
    elif loader=='fabric':
        join_maps(v,path)
        client=CACHE/'vanilla'/v/'client.jar'
        tiny_map(cfg['java'],client,mapped,path,'official','named',relaxed=True)
    else:
        raise ValueError(loader)
    return mapped,path

def fabric_api(v):
    cfg=configs()[v]
    out=devdir(v,'fabric')
    game,path=setup(v,'fabric')
    dest=out/'api-named.jar'
    api=api_distribution(v)
    if dest.exists() and dest.stat().st_size>1024 and dest.stat().st_mtime >= max(game.stat().st_mtime,api.stat().st_mtime):return dest
    with zipfile.ZipFile(api) as jar:
        parts=[io.BytesIO(jar.read(n)) for n in jar.namelist() if n.endswith('.jar') and n.startswith('META-INF/jars/')]
        src=out/'api.jar'
        merge_classes(src,[api,*parts])
    tiny_map(cfg['java'],src,dest,path,'intermediary','named',relaxed=True)
    return dest

if __name__=='__main__':
    for v in sys.argv[2:]:
        if sys.argv[1]=='forge': setup(v,'forge')
        elif sys.argv[1]=='fabric': fabric_api(v)
        else: raise ValueError('Use forge or fabric')

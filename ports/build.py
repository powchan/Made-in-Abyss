"""Build variant jars using only the common production tree and loader adapters."""
from __future__ import annotations
import json, os, re, subprocess, sys, tempfile, zipfile
from pathlib import Path
from fetch import (ROOT,CACHE,LIB,local,configs,forge_info,official,lib_artifacts,
                   common_coordinates,libpath,fetch)
from mappings import devdir,setup,fabric_api,tiny_map
from toolchain import launch,classpath
from prepare import java_sources
from bundle import writejar, package, resources, jar_name, OUT
from access import widened,forge_widened

def build_cp(v,loader):
    cfg=configs()[v]
    jar,mapping=setup(v,loader)
    jars=[jar]
    if loader=='fabric':
        jars[0]=widened(v,jar,mapping)
        jars.extend((fabric_api(v),local(f"net.fabricmc:fabric-loader:{cfg['loader']}")))
        if v in ('1.19','1.19.1'):
            from runtime import loader_libs
            jars.extend(p for p in loader_libs(v,'client') if 'sponge-mixin' in p.name)
    elif loader=='forge':
        jars[0]=forge_widened(v,jar,mapping)
        p,i=forge_info(v,cfg)
        libs=[*i['libraries'],*p['libraries']]
        jars.extend(libpath(a) for a in lib_artifacts(libs)
                  if 'universal.jar' not in a['path'] and a['path'].endswith('.jar') and
                  not any(x in a['path'] for x in ['/autorenamingtool/','/ForgeAutoRenamingTool/','/binarypatcher/','/installertools/']))
    jars.extend(libpath(a) for a in lib_artifacts(official(v)['libraries']) if '-natives-' not in a['path'])
    jars.extend(local(c) for _,c in common_coordinates())
    return list(dict.fromkeys(jars))

def compile_src(v,loader,folder,sources,cp):
    files=[]
    for file,text in sources:
        dst=folder/'src'/file
        dst.parent.mkdir(parents=True, exist_ok=True)
        dst.write_text(text,encoding='utf8',newline='\n')
        files.append(dst)
    classes=folder/'classes'
    classes.mkdir(parents=True,exist_ok=True)
    java=configs()[v]['java']
    result=devdir(v,loader)/'compile.log'
    env={**os.environ, 'JAVA_TOOL_OPTIONS':'-Duser.language=en -Duser.country=US -Dfile.encoding=UTF-8'}
    cmd=['-proc:none','--release',str(java),'-Xmaxerrs','500','-encoding','UTF-8','-cp',classpath(cp),'-d',classes,*files]
    with result.open('wb') as out:
        try:
            launch(java,cmd,cwd=folder,executable='javac',env=env,stdout=out,stderr=subprocess.STDOUT,file='javac.args')
        except subprocess.CalledProcessError:
            print(result.read_text('utf8',errors='ignore')[-1500:],flush=True)
            raise
    return classes

def build(v,loader,compile_only=False):
    print('Building',v,loader,flush=True)
    cp=build_cp(v,loader)
    folder=Path(tempfile.mkdtemp(dir=devdir(v,loader),prefix='build-'))
    classes=compile_src(v,loader,folder,java_sources(v,loader),cp)
    if compile_only: return classes
    raw=folder/'named.jar'
    writejar(raw,((p.relative_to(classes).as_posix(),p.read_bytes()) for p in sorted(classes.rglob('*.class'))))
    mapped=folder/'runtime.jar'
    tiny_map(configs()[v]['java'],raw,mapped,devdir(v,loader)/'mappings.tiny',
             'named','intermediary' if loader=='fabric' else 'srg',cp)
    # A compile-only or failed rebuild must never make a working probe
    # pick an unfinished directory. Publish only a completely checked JAR.
    target=OUT/jar_name(v,loader)
    target.parent.mkdir(parents=True,exist_ok=True)
    with tempfile.TemporaryDirectory(dir=target.parent,prefix='packing-') as stage:
        archive=package(Path(stage)/target.name,mapped,resources(v,loader),loader)
        archive.replace(target)
    marker=folder/'latest.txt'
    marker.write_text(str(folder),'utf8')
    marker.replace(devdir(v,loader)/'latest.txt')
    return target

if __name__=='__main__':
    arguments=[arg for arg in sys.argv[1:] if not arg.startswith('--')]
    if len(arguments)<2 or arguments[0] not in ('fabric','forge'):
        raise SystemExit('Usage: python ports/build.py (forge|fabric) 1.20.1 ... [--offline] [--compile]')
    loader,*versions=arguments
    invalid=[v for v in versions if v not in configs() or (loader=='forge' and not configs()[v].get('forge'))]
    if invalid:raise SystemExit('Unsupported '+loader+' release: '+', '.join(invalid))
    if '--offline' not in sys.argv:fetch(versions,loader=='forge')
    for v in versions:
        print(build(v,loader,'--compile' in sys.argv))

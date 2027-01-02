"""Play through the packaged mod with two independent clients and a private local server.

The two invented profiles are allow-listed on 127.0.0.1 in a fresh disposable world.
No launcher account, existing server configuration or player save is used.
Only run with --eula-agreed after reading and accepting the Minecraft EULA.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shutil
import socket
import subprocess
import tempfile
import time
import uuid
from pathlib import Path

from bundle import MOD_VERSION, OUT, jar_name
from client_check import driver, configure_display
from fetch import CACHE, ROOT, api_distribution, configs, digest
from runtime import ASSETS, asset_name, fabric_args, forge_client_args
from server_check import server_args
from toolchain import jdk
from verify import ANSI, NOISE, PROBLEMS, RESULTS, run_exclusive

GAMES={'fabric':'1.20.4','forge':'1.20.1'}
FABRIC_GAMES=('1.20.4','1.20.3','1.20.2')
NAMES=('RimAlpha','RimBeta')
HOST='127.0.0.1'


def drivers(v, loader, *, compose=None):
    result={}
    for side in ('server','client'):
        name='Link'+side.title()
        code=(Path(__file__).with_name('checks')/(name+'.java')).read_text('utf8')
        if compose is not None:code=compose(code,side)
        if loader=='forge':
            handler='e.getServer()' if side=='server' else 'MinecraftClient.getInstance()'
            entry=f'''@net.minecraftforge.fml.common.Mod("deepwell_verify")
public final class {name} {{
    public {name}(){{
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(this::handle);
    }}
    private void handle(net.minecraftforge.event.TickEvent.{side.title()}TickEvent e){{
        if(e.phase==net.minecraftforge.event.TickEvent.Phase.END)tick({handler});
    }}'''
            code,count=re.subn(r'public final class Link\w+ implements net\.fabricmc\..*?\n    }',entry,code,flags=re.S)
            if count!=1 or 'net.fabricmc.' in code:raise ValueError(name)
        result[side]=driver(v,loader,name,code,side)
    return result


def identity(v,loader):
    jar=OUT/jar_name(v,loader)
    return dict(game=v,loader=loader,version=MOD_VERSION,filename=jar.name,sha256=digest(jar,'sha256'))


def path_for(info):
    return RESULTS/f"loopback-{info['game']}-{info['loader']}-{info['sha256'][:12]}.json"


def setup(info,jars,*,control=False):
    v=info['game']
    loader=info['loader']
    base=CACHE/'link'
    base.mkdir(parents=True,exist_ok=True)
    wd=Path(tempfile.mkdtemp(prefix=f'{v}-{loader}-',dir=base))
    assert wd.resolve().parent==base.resolve() and not any(wd.iterdir())
    print('Local test',wd,flush=True)
    args={}
    for name in ('server',*NAMES):
        side='server' if name=='server' else 'client'
        folder=wd/name
        mods=folder/'mods'
        mods.mkdir(parents=True)
        if not control:shutil.copyfile(OUT/info['filename'],mods/info['filename'])
        if not control or side=='client':shutil.copyfile(jars[side],mods/jars[side].name)
        if loader=='fabric':
            api=api_distribution(v)
            shutil.copyfile(api,mods/api.name)
            args[name]=fabric_args(v,side)
        else:
            args[name]=server_args(v,folder) if side=='server' else forge_client_args(v)
        if loader=='fabric':
            # Keep stack traces from Minecraft's connection handler on a failed join.
            # Only test processes get this logger, without network packet dumps.
            (folder/'link-logging.xml').write_text("""<Configuration status="WARN">
 <Appenders><Console name="Output" target="SYSTEM_OUT">
   <PatternLayout pattern="[%d{HH:mm:ss}] [%t/%level] [%c]: %msg%n%throwable"/>
 </Console></Appenders>
 <Loggers>
  <Logger name="net.minecraft.class_2535" level="debug"/>
  <Logger name="net.minecraft.network.ClientConnection" level="debug"/>
  <Root level="info"><AppenderRef ref="Output"/></Root>
 </Loggers>
</Configuration>""",'utf8')
        if side=='client':
            configure_display(folder/'config',v,loader)
            opts=(ROOT/'tools/probe-options.txt').read_text('utf8')
            opts=opts.replace('renderDistance:7','renderDistance:4').replace('maxFps:45','maxFps:30')
            (folder/'options.txt').write_text(opts,'utf8')
    server=wd/'server'
    # UUID v3 for the two local, fictional offline test profiles only.
    profiles=[]
    for name in NAMES:
        key=hashlib.md5(('OfflinePlayer:'+name).encode(),usedforsecurity=False).digest()
        profiles.append(dict(name=name,uuid=str(uuid.UUID(bytes=key,version=3))))
    (server/'whitelist.json').write_text(json.dumps(profiles),'ascii')
    (server/'eula.txt').write_text('eula=true\n','ascii')
    return wd,args


def configure(wd):
    with socket.socket(socket.AF_INET,socket.SOCK_STREAM) as sock:
        sock.bind((HOST,0))
        port=sock.getsockname()[1]
    props=(f'server-ip={HOST}\nserver-port={port}\n'
           'level-name=isolated-abyss\nlevel-seed=750714\n'
           'white-list=true\nenforce-whitelist=true\nonline-mode=false\n'
           'enable-query=false\nenable-rcon=false\nenable-status=false\n'
           'spawn-protection=0\nspawn-animals=false\nspawn-monsters=false\n'
           'view-distance=4\nsimulation-distance=3\nmax-players=2\n'
           'max-tick-time=180000\nsync-chunk-writes=true\ndifficulty=normal\n')
    (wd/'server/server.properties').write_text(props,'ascii')
    return f'{HOST}:{port}'


def launch(wd,name,n,v,args,local,*,after_title=False):
    cwd=wd/name
    root=wd/f'round-{n}'
    common=['-Xmx3072m','-XX:ActiveProcessorCount=4','-Djava.net.preferIPv4Stack=true',
            '-Dfile.encoding=UTF-8','-Duser.language=en','-Dterminal.ansi=false','-Dterminal.jline=false',
            '-Ddeepwell.probe=true','-Ddeepwell.link='+str(root),'-Ddeepwell.round='+str(n)]
    if name=='server' and v==GAMES['forge']:common.append('-Ddeepwell.useRopes=true')
    if (cwd/'link-logging.xml').exists():common.append('-Dlog4j.configurationFile=link-logging.xml')
    if name=='server':
        values=[*common,*args[name],'nogui']
    else:
        values=[*common,'-Dfml.earlyprogresswindow=false','-Dforge.logging.console.level=info',
                '-Ddeepwell.player='+name,*args[name],'--gameDir',str(cwd),'--assetsDir',str(ASSETS),
                '--assetIndex',asset_name(v),'--username',name,'--version',v,'--accessToken','0',
                '--width','960','--height','540']
        if after_title:
            assert local.startswith(HOST+':') and v==GAMES['forge']
            values.insert(0,'-Ddeepwell.joinAfterTitle='+local)
        else:
            values.extend(['--quickPlayMultiplayer',local])
    (cwd/'link.args').write_text('\n'.join('"'+a.replace('\\','\\\\').replace('"','\\"')+'"' for a in values)+'\n','utf8')
    java=jdk(configs()[v]['java'])/'bin/java'
    startup=None
    if os.name=='nt':
        startup=subprocess.STARTUPINFO()
        startup.dwFlags|=subprocess.STARTF_USESHOWWINDOW
        startup.wShowWindow=0
    with (root/(name+'.txt')).open('wb') as out:
        return subprocess.Popen([str(java),'@link.args'],cwd=cwd,stdout=out,stderr=subprocess.STDOUT,
                                startupinfo=startup,stdin=subprocess.PIPE if name=='server' else subprocess.DEVNULL)


def end(group,root):
    (root/'done').touch()
    for name in (*NAMES,'server'):
        child=group.get(name)
        if child is None or child.poll() is not None:continue
        if name=='server':
            try:
                child.stdin.write(b'stop\n')
                child.stdin.flush()
                child.stdin.close()
            except BrokenPipeError:pass
        try:child.wait(timeout=75)
        except subprocess.TimeoutExpired:
            if child.poll() is None:child.terminate()
            child.wait(timeout=30)


def read_log(root,name):
    path=root/(name+'.txt')
    return ANSI.sub('',path.read_text('utf8',errors='replace')) if path.exists() else ''


def play(wd,n,v,args,*,expected=None,signoff=(),ordered=False):
    if ordered and v!=GAMES['forge']:raise ValueError('Staggered launches only apply to the Forge control')
    local=configure(wd)
    root=wd/f'round-{n}'
    root.mkdir()
    (root/'isolated').touch()
    group={}
    start=time.monotonic()
    seen=0
    try:
        group['server']=launch(wd,'server',n,v,args,local)
        while time.monotonic()-start<550:
            log=read_log(root,'server')
            events=[s[s.index('[LINK]'):] for s in log.splitlines() if '[LINK]' in s]
            for s in events[seen:]:print(s,flush=True)
            seen=len(events)
            if any(root.glob('*.fail')) or '[LINK] FAIL' in log:
                raise RuntimeError(f'Probe failure in {root}')
            if (root/'done').exists():break
            # The resident can leave after depositing the order. A disconnect
            # during initial login cannot be that deliberate departure.
            if 'lost connection:' in log and not all(k+' joined the game' in log for k in NAMES):
                raise RuntimeError(f'Disconnect before both players joined in {root}')
            for key,child in group.items():
                if key!='server':
                    client=read_log(root,key)
                    if 'Client disconnected with reason:' in client or 'Failed to connect to the server' in client:
                        raise RuntimeError(f'Disconnect during round {n}. See {root}/{key}.txt')
                if child.poll() is not None:
                    # Only the named resident may sign out early, once the server has
                    # witnessed their deposit and requested an offline delivery.
                    if key in signoff and child.returncode==0 and (root/(key+'.exit')).exists():
                        continue
                    raise RuntimeError(f'Early exit in {root}/{key}.txt')
            if len(group)==1 and 'Done (' in log:
                assert local in log, 'Expected server on loopback'
                print('Local server ready, round',n,flush=True)
                for name in (NAMES[:1] if ordered else NAMES):
                    group[name]=launch(wd,name,n,v,args,local)
            if ordered and len(group)==2 and NAMES[0]+' joined the game' in log:
                print('First player in world, starting second client',flush=True)
                (root/'ordered').touch()
                group[NAMES[1]]=launch(wd,NAMES[1],n,v,args,local)
            time.sleep(.4)
        else:raise RuntimeError(f'Timeout in {root}')
    finally:
        end(group,root)
    assert len(group)==3 and all(p.returncode==0 for p in group.values()),'Unexpected JVM exit'
    return check_round(root,n,expected=expected)


def check_round(root,n,*,expected=None):
    events={}
    images={}
    for key in ('server',*NAMES):
        lines=read_log(root,key).splitlines()
        problems=[s[:210] for s in lines if (PROBLEMS.search(s) and not NOISE.search(s))
                  or '[LINK] FAIL' in s or 'moved too quickly' in s or 'moved wrongly' in s]
        assert not problems,(key,problems[:3])
        events[key]=[s[s.index('[LINK] ')+7:] for s in lines if '[LINK] ' in s]
    assert any(s.startswith(f'PASS round={n} ') for s in events['server'])
    for name in NAMES:
        tasks=(['enter','together','launch','deep']+(['pay7'] if name==NAMES[0] else []) if n==1
               else ['reload']+(['pay7'] if name==NAMES[1] else [])+['rise7','pay6','rise6','return','home'])
        if expected is not None:tasks=expected[name]
        assert [s.split()[1] for s in events[name]]==tasks,events[name]
        for task in tasks:
            assert (root/f'{name}-{task}.ack').is_file()
            if task not in ('enter','launch','pay7','pay6'):
                path=root/f'{name}-{task}.png'
                assert path.stat().st_size>1500 and path.read_bytes()[:8]==b'\x89PNG\r\n\x1a\n',path
                images[path.name]=digest(path,'sha256')
        if expected is not None:continue
        if n==1:
            assert [int(s.split()[1].split('=')[1]) for s in events['server'] if s.startswith(name+' layer=')]==list(range(1,8))
        else:
            for layer in (7,6):
                assert sum(s.startswith(name+f' ladder={layer} ') for s in events['server'])==1
    result=dict(round=n,events=events,screenshots=images)
    if (root/'ordered').exists():
        server=read_log(root,'server')
        assert server.index(NAMES[0]+' joined the game') < server.index(NAMES[1]+' joined the game')
        result['launch_order']='second client started after first joined'
    return result


def verify(info,wd):
    assert wd.resolve().parent==(CACHE/'link').resolve()
    for key in ('server',*NAMES):
        assert digest(wd/key/'mods'/info['filename'],'sha256')==info['sha256']
    rounds=[check_round(wd/f'round-{n}',n) for n in (1,2)]
    rope=info['loader']=='forge'
    descent='rope descents' if rope else 'drops'
    assert any(s.startswith(f'two survival {descent} 255 to water -346') for s in rounds[0]['events']['server'])
    if not rope:
        for result in rounds:
            logs=read_log(wd/f"round-{result['round']}",'server')
            line,=re.findall(r'Prepared registry snapshot for concurrent joins: (\d+) bytes in (\d+) us',logs)
            assert logs.index('Prepared registry snapshot')<logs.index('joined the game')
            assert int(line[0])>0 and int(line[1])>0
            lookups,=re.findall(r'Prepared Fabric registry attribute lookups: (\d+)',logs)
            assert int(lookups)>0 and logs.index('Prepared Fabric registry attribute lookups')<logs.index('joined the game')
            result['registry_preparation']=dict(bytes=int(line[0]),microseconds=int(line[1]),attribute_holders=int(lookups))
    return dict(**info,seed=750714,mode='Two independent local survival clients on a loopback-only dedicated server. '
                'Temporary fixtures for positions, equipment, water and ladders. Ordinary client actions for '
                'compass, '+('cave rope descent' if rope else 'fall')+', climbing, offerings and return. '
                'Full shutdown between rounds.',rounds=rounds)


def closed_world(info,wd,report):
    """Read actual player files and dimension data only after both processes exit."""
    import math
    from save_check import inside, nbt, block, packed
    parent=(CACHE/'link').resolve()
    assert wd.resolve()==wd and wd.parent==parent and wd.name.startswith(info['game']+'-'+info['loader']+'-')
    root=inside(wd,wd/'server/isolated-abyss')
    abyss=inside(root,root/'dimensions/deepwell/abyss')
    world=nbt(root,root/'level.dat')['Data']
    assert world['Version']['Name']==info['game'] and world['WorldGenSettings']['seed']==750714
    pages=nbt(root,root/'data/deepwell_folio.dat')['data']['Pages']
    routes=nbt(root,abyss/'data/deepwell_arrivals.dat')['data']
    assert not routes['Arrivals'] and len(pages)==2
    landing,=routes['CompassLandings']
    events=report['rounds'][1]['events']['server']
    matched,=(re.search(r'restarted gate=(?:BlockPos|class_2338)\{x=(-?\d+), y=(-?\d+), z=(-?\d+)\}',x) for x in events if 'restarted gate=' in x)
    gate=list(map(int,matched.groups()))
    assert packed(gate)==landing['Gate']
    state,be=block(root,abyss,gate)
    assert state['Name']==be['id']=='deepwell:gate' and be['Compass']==1 and 'Partner' not in be
    players=[nbt(root,p) for p in inside(root,root/'playerdata').glob('*.dat')]
    assert len(players)==2 and {tuple(p['UUID']) for p in players}=={tuple(p['Explorer']) for p in pages}
    assert len({tuple(p['UUID']) for p in players})==2
    returns=[]
    for home,item,count in [([48,180,16],'copper_ingot',7),([127,180,-80],'amethyst_shard',11)]:
        p,=(p for p in players if [math.floor(n) for n in p['Pos']]==home)
        page,=(x for x in pages if p['UUID']==x['Explorer'])
        assert p['Dimension']=='minecraft:overworld' and p['Health']>0 and p['playerGameType']==0
        assert page['Visited']==127 and not page.get('Hollow') and not page.get('AscentPass')
        inv={i['Slot']:i for i in p['Inventory']}
        assert inv[0]['id']=='deepwell:star_compass' and 1 not in inv and 2 not in inv
        assert inv[8]['id']=='minecraft:'+item and inv[8]['Count']==count
        assert block(root,root,[home[0],home[1]-1,home[2]])[0]['Name']=='minecraft:sea_lantern'
        returns.append(dict(home=home,hp=p['Health'],visited=page['Visited'],marker=item,marker_count=count,
                            offerings_left=0,pass_layer=0,hollow=False))
    return dict(players=returns,common_gate=gate,pending_returns=0)


def results():
    reports={}
    for loader,v in [('forge',GAMES['forge']),*(('fabric',x) for x in FABRIC_GAMES)]:
        info=identity(v,loader)
        report=json.loads(path_for(info).read_bytes())
        wd=CACHE/'link'/report.pop('fixture')
        assert report==verify(info,wd)
        report['closed_world']=closed_world(info,wd,report)
        key=loader if v==GAMES[loader] else loader+'-'+v
        reports[key]=report
    return reports


def run(loader,v=None,*,ordered=False):
    v=v or GAMES[loader]
    assert (loader=='fabric' and v in FABRIC_GAMES) or v==GAMES[loader]
    info=identity(v,loader)
    wd,args=setup(info,drivers(v,loader))
    for i in (1,2):play(wd,i,v,args,ordered=ordered)
    report=verify(info,wd)
    assert identity(v,loader)==info
    closed_world(info,wd,report)
    RESULTS.mkdir(parents=True,exist_ok=True)
    path=path_for(info)
    path.write_text(json.dumps(dict(report,fixture=wd.name),indent=2)+'\n','utf8')
    print('Verified two independent clients with restart',path.name,flush=True)


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--loader',choices=[*GAMES,'both'],default='both')
    parser.add_argument('--game',choices=[*FABRIC_GAMES,GAMES['forge']],help='Test only this reference build')
    parser.add_argument('--eula-agreed',action='store_true')
    parser.add_argument('--ordered',action='store_true',help='Forge only. Start player two after the first login.')
    args=parser.parse_args()
    if not __debug__:parser.error('Use assertions')
    if not args.eula_agreed:parser.error('Read and accept the Minecraft EULA first')
    if args.ordered and args.loader!='forge':parser.error('Use --loader forge for ordered launches')
    if args.game:
        loader='forge' if args.game==GAMES['forge'] else 'fabric'
        if args.loader not in (loader,'both'):parser.error('Unsupported loader for the selected test')
        run(loader,args.game,ordered=args.ordered)
        return
    for loader in (GAMES if args.loader=='both' else [args.loader]):
        for v in (FABRIC_GAMES if loader=='fabric' else (GAMES[loader],)):run(loader,v,ordered=args.ordered)


if __name__=='__main__':run_exclusive(main)

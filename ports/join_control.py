"""Two local joins with or without the packaged mod. 1.20.1 uses Forge, other versions use Fabric.
Run in disposable worlds only. Read and accept the Minecraft EULA before using --eula-agreed.
"""
import argparse,json,time,zipfile,shutil
from pathlib import Path
import loopback as pair
from bundle import encode,writejar

VERSIONS=('1.20.2','1.20.3','1.20.4','1.20.5')
CODE="""package dev.matrix;
import java.nio.file.Files;
import java.nio.file.Path;
public final class JoinControl implements net.fabricmc.api.ClientModInitializer {
    private boolean hidden,seen;
    private int ticks;
    public void onInitializeClient(){
        Path dir=Path.of(System.getProperty("deepwell.link"));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(!hidden){
                hidden=true;
                org.lwjgl.glfw.GLFW.glfwHideWindow(mc.getWindow().getHandle());
            }
            if(Files.exists(dir.resolve("done"))){mc.scheduleStop();return;}
            if(!seen&&mc.getServer()==null&&mc.player!=null&&mc.world!=null&&mc.currentScreen==null&&
                   mc.getOverlay()==null&&++ticks>=30) {
                System.out.println("JOIN_CONTROL_READY");
                seen=true;
            }
        });
    }
}
"""


def client_jar(v):
    compiled=pair.driver(v,'fabric','JoinControl',CODE)
    with zipfile.ZipFile(compiled) as src:
        entry='dev/matrix/JoinControl.class'
        body=src.read(entry)
        assert b'dev/deepwell' not in body
    # A test-only client listener. Nothing is injected into the dedicated server.
    jar=compiled.with_name('join-control.jar')
    meta=dict(schemaVersion=1,id='join_control',name='Join control',version='1.0.0',
              environment='client',entrypoints=dict(client=['dev.matrix.JoinControl']),depends={'fabric-api':'*'})
    writejar(jar,[('fabric.mod.json',encode(meta)),(entry,body)])
    return jar


def sample(wd,args,n,v,modded):
    local=pair.configure(wd)
    root=wd/f'round-{n}'
    root.mkdir()
    (root/'isolated').touch()
    group={}
    start=time.monotonic()
    result=None
    try:
        group['server']=pair.launch(wd,'server',n,v,args,local)
        while time.monotonic()-start<300:
            log=pair.read_log(root,'server')
            if any(p.poll() is not None for p in group.values()):raise RuntimeError('Early exit')
            if len(group)==1 and 'Done (' in log:
                assert local in log
                print('Control ready',n,flush=True)
                for k in pair.NAMES:group[k]=pair.launch(wd,k,n,v,args,local)
            if len(group)==3:
                client=[pair.read_log(root,k) for k in pair.NAMES]
                if any('Client disconnected with reason:' in s or 'Failed to connect to the server' in s for s in client):
                    result='ConcurrentModificationException' if any('ConcurrentModificationException' in s for s in client) else 'unexpected disconnect'
                    break
                if all('JOIN_CONTROL_READY' in s for s in client) and log.count('joined the game')==2:
                    result='connected'
                    break
            time.sleep(.5)
        if result is None:raise RuntimeError('Join control timeout')
    finally:
        pair.end(group,root)
    for key in ('server',*pair.NAMES):
        log=pair.read_log(root,key)
        assert ('deepwell ' in log)==modded and 'fabric-api ' in log,key
    assert all(p.returncode==0 for p in group.values())
    print('Control round',n,result,flush=True)
    return result


MENU_OBSERVER="""
        if (!attempted) {
            if(!(mc.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen) || mc.getOverlay()!=null){
                readyTicks=0;
                return;
            }
            if(++readyTicks<60)return;
            var destination=System.getProperty("deepwell.joinAfterTitle");
            var address=net.minecraft.client.network.ServerAddress.parse(destination);
            if(!"127.0.0.1".equals(address.getAddress()))throw new IllegalStateException("Expected test server");
            attempted=true;
            var info=new net.minecraft.client.network.ServerInfo("Local control",destination,false);
            System.out.println("JOIN_CONTROL_TITLE_READY 60");
            net.minecraft.client.gui.screen.ConnectScreen.connect(mc.currentScreen,mc,address,info,false);
            return;
        }
"""


def forge_observer(after_title):
    from fall_control import CODE as observer
    if after_title:
        hook='        if(mc.getServer()!=null'
        assert observer.count(hook)==1
        observer=observer.replace('private int ticks;', 'private int ticks,readyTicks; private boolean attempted;')
        observer=observer.replace(hook,MENU_OBSERVER+hook)
    return observer


def forge_sample(wd,args,n,ordered,after_title):
    """Connect to a server without any server-side probe or custom game rules."""
    v=pair.GAMES['forge']
    root=wd/f'round-{n}'
    root.mkdir()
    local=pair.configure(wd)
    assert local.startswith('127.0.0.1:')
    group={}
    first,second=pair.NAMES
    start=time.monotonic()
    result='timeout'
    samples={key:0 for key in pair.NAMES}
    try:
        group['server']=pair.launch(wd,'server',n,v,args,local)
        while time.monotonic()-start<340:
            log=pair.read_log(root,'server')
            if any(child.poll() is not None for child in group.values()):
                raise RuntimeError('Process exited during Forge login')
            if len(group)==1 and 'Done (' in log:
                assert local in log
                print('Forge control ready',n,flush=True)
                group[first]=pair.launch(wd,first,n,v,args,local,after_title=after_title)
                if not ordered:
                    group[second]=pair.launch(wd,second,n,v,args,local,after_title=after_title)
            samples={key:pair.read_log(root,key).count('SURFACE_SAMPLE ') for key in pair.NAMES}
            if 'lost connection:' in log:
                result='disconnect'
                break
            if len(group)==2 and samples[first]>=4 and first+' joined the game' in log:
                print('Starting second client after first player joined',flush=True)
                group[second]=pair.launch(wd,second,n,v,args,local,after_title=after_title)
            if min(samples.values())>=4 and all(key+' joined the game' in log for key in pair.NAMES):
                result='connected'
                break
            time.sleep(.5)
    finally:
        pair.end(group,root)
    assert all(child.returncode==0 for child in group.values())
    if after_title:
        for key in pair.NAMES:
            if key in group:
                assert pair.read_log(root,key).count('JOIN_CONTROL_TITLE_READY 60')==1
    print('Forge login',n,result,samples,flush=True)
    return dict(round=n,outcome=result,joined=log.count('joined the game'),samples=samples)


def forge_control(opt):
    # Ordinary login, with no test hooks installed on the server.
    observer=forge_observer(opt.after_title)
    v=opt.game
    jar=pair.driver(v,'forge','SurfaceObserver',observer,target=None)
    with zipfile.ZipFile(jar) as z:
        assert b'dev/deepwell' not in z.read('dev/matrix/SurfaceObserver.class')
        assert b'modId="deepwell"' not in z.read('META-INF/mods.toml')
    info=pair.identity(v,'forge')
    wd,args=pair.setup(info,{'client':jar},control=True)
    for side in ('server',*pair.NAMES):
        files=wd/side/'mods'
        expected=set() if side=='server' else {jar.name}
        if opt.with_mod:
            copy=files/info['filename']
            shutil.copyfile(pair.OUT/info['filename'],copy)
            assert pair.digest(copy,'sha256')==info['sha256']
            expected.add(copy.name)
        assert {f.name for f in files.iterdir()}==expected
    data=dict(game=v,loader='forge',mod_loaded=opt.with_mod,server_mods=int(opt.with_mod),
              launch_order='sequential' if opt.ordered else 'concurrent',
              after_title=opt.after_title,client_observer='SurfaceObserver',rounds=[])
    if opt.with_mod:data['sha256']=info['sha256']
    for n in (1,2):
        data['rounds'].append(forge_sample(wd,args,n,opt.ordered,opt.after_title))
        (wd/'join.json').write_text(json.dumps(data,indent=2)+'\n','utf8')
    if any(item['outcome']!='connected' for item in data['rounds']):
        raise AssertionError('Incomplete Forge login. See join.json and the two round logs.')


def run():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--game',choices=(pair.GAMES['forge'],*VERSIONS),default='1.20.4')
    parser.add_argument('--ordered',action='store_true',
                        help='Forge only. Start the second client once the first is in the world.')
    parser.add_argument('--after-title',action='store_true',
                        help='Forge only. Wait 60 ticks on the title screen before connecting, without Quick Play.')
    parser.add_argument('--with-mod',action='store_true')
    parser.add_argument('--eula-agreed',action='store_true')
    opt=parser.parse_args()
    if not __debug__ or not opt.eula_agreed:parser.error('Enable assertions and read and accept the EULA first')
    if opt.game==pair.GAMES['forge']:return forge_control(opt)
    if opt.ordered or opt.after_title:parser.error('These connection options require the 1.20.1 Forge control')
    v=opt.game
    jar=client_jar(v)
    info=pair.identity(v,'fabric')
    wd,args=pair.setup(info,dict(client=jar),control=True)
    api=pair.api_distribution(v)
    for name in ('server',*pair.NAMES):
        expected={api.name}
        if opt.with_mod:
            copy=wd/name/'mods'/info['filename']
            shutil.copyfile(pair.OUT/info['filename'],copy)
            assert pair.digest(copy,'sha256')==info['sha256']
            expected.add(copy.name)
        if name!='server':expected.add(jar.name)
        assert {p.name for p in (wd/name/'mods').iterdir()}==expected
    result=dict(version=v,loader=pair.configs()[v]['loader'],api=pair.configs()[v]['api'],
                fabric_api_sha256=pair.digest(api,'sha256'),mod_loaded=opt.with_mod,rounds=[])
    if opt.with_mod:result["sha256"]=info["sha256"]
    for i in (1,2):
        outcome=sample(wd,args,i,v,opt.with_mod)
        result['rounds'].append(outcome)
        if outcome!='connected':
            log=pair.read_log(wd/f'round-{i}','server')
            print('At', [name for name in ('RegistryAttributeImpl.getHolder','class_6903$1','RegistryOps$1') if name in log],flush=True)
        if result['rounds'][-1]!='connected':break
    (wd/'control.json').write_text(json.dumps(result,indent=2)+'\n','utf8')
    print('Control',result,flush=True)
    if opt.with_mod and result['rounds']!=['connected','connected']:raise AssertionError('Failed concurrent join')


if __name__=='__main__':pair.run_exclusive(run)

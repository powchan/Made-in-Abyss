"""Two local joins with the same Minecraft and Fabric API, with or without the packaged mod.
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


def run():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--game',choices=VERSIONS,default='1.20.4')
    parser.add_argument('--with-mod',action='store_true')
    parser.add_argument('--eula-agreed',action='store_true')
    opt=parser.parse_args()
    if not __debug__ or not opt.eula_agreed:parser.error('Enable assertions and read and accept the EULA first')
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

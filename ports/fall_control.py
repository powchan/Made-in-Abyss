"""Measure a long survival fall on a local unmodified Forge server with no mods.
Requires the same isolated setup and EULA confirmation as ports/loopback.py.
"""
import json, sys, time,zipfile
from pathlib import Path
import loopback as p

V=p.GAMES['forge']
CODE="""package dev.matrix;
import java.nio.file.*;
import net.minecraft.client.MinecraftClient;
@net.minecraftforge.fml.common.Mod("deepwell_verify")
public class SurfaceObserver {
    private final Path root=Path.of(System.getProperty("deepwell.link"));
    private boolean hidden;
    private int ticks;
    public SurfaceObserver(){
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(this::observe);
    }
    private void observe(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
        if(e.phase!=net.minecraftforge.event.TickEvent.Phase.END)return;
        var mc=MinecraftClient.getInstance();
        if(!hidden){hidden=true;org.lwjgl.glfw.GLFW.glfwHideWindow(mc.getWindow().getHandle());}
        if(Files.exists(root.resolve("done"))){mc.scheduleStop();return;}
        if(mc.getServer()!=null||mc.player==null||mc.world==null||mc.getOverlay()!=null||mc.currentScreen!=null)return;
        if(++ticks%10==0){
            var player=mc.player;
            System.out.println("SURFACE_SAMPLE "+player.getY()+" "+player.isOnGround()+" "+player.isTouchingWater()+" "+player.getHealth());
        }
    }
}
"""


def control():
    if '--eula-agreed' not in sys.argv or not __debug__:raise SystemExit('Read and accept the Minecraft EULA first')
    # Only a client-side observer, no movement changes or test listeners on the server.
    jar=p.driver(V,'forge','SurfaceObserver',CODE,target=None)
    with zipfile.ZipFile(jar) as z:
        assert b'dev/deepwell' not in z.read('dev/matrix/SurfaceObserver.class')
        assert b'modId="deepwell"' not in z.read('META-INF/mods.toml')
    wd,args=p.setup(p.identity(V,'forge'),{'client':jar},control=True)
    local=p.configure(wd)
    assert not list((wd/'server/mods').iterdir())
    with (wd/'server/server.properties').open('a',encoding='ascii') as f:
        f.write('level-type=minecraft\\:flat\ngenerate-structures=false\n')
    root=wd/'round-1'
    root.mkdir()
    group={}
    phase=0
    def send(command):
        server=group['server']
        server.stdin.write((command+'\n').encode('ascii'))
        server.stdin.flush()

    try:
        group['server']=p.launch(wd,'server',1,V,args,local)
        begin=time.monotonic()
        while time.monotonic()-begin<280:
            log=p.read_log(root,'server')
            if any(proc.poll() is not None for proc in group.values()):raise RuntimeError('Early exit')
            if not phase and 'Done (' in log:
                assert local in log
                print('Control ready',flush=True)
                for k in p.NAMES:group[k]=p.launch(wd,k,1,V,args,local)
                phase=1
            elif phase:
                samples={k:[x.split('SURFACE_SAMPLE ')[1] for x in p.read_log(root,k).splitlines() if 'SURFACE_SAMPLE ' in x] for k in p.NAMES}
                if phase==1 and all(samples.values()) and log.count('joined the game')==2:
                    send('gamerule doMobSpawning false')
                    for x,k in zip((2,8),p.NAMES):
                        send(f'fill {x-1} 64 -1 {x+1} 64 1 minecraft:glass')
                        send(f'fill {x-1} 65 -1 {x+1} 67 1 minecraft:water')
                        send(f'setblock {x} 299 0 minecraft:glass')
                        send(f'tp {k} {x}.5 300 0.5 180 55')
                    phase=2
                if phase==2 and all(len(arr)>=4 and all(s.startswith('300.0 true ') for s in arr[-4:]) for arr in samples.values()):
                    print('Both standing on glass in superflat at y=300',flush=True)
                    for x in (2,8):send(f'setblock {x} 299 0 minecraft:air')
                    phase=3
                    start=time.monotonic()
                if phase==3 and (time.monotonic()-start>13 or log.count('was kicked for floating too long!')==2):
                    for k,arr in samples.items():print(k,arr[-12:],flush=True)
                    count=log.count('was kicked for floating too long!')
                    entries={k:any(x.split()[2]=='true' and float(x.split()[0])<69 for x in a) for k,a in samples.items()}
                    print('Unmodified Forge server, no installed mods. Kicks',count,'reached the water',entries,flush=True)
                    (wd/'observations.json').write_text(json.dumps(dict(version=V,kicks=count,landings=entries,positions=samples),indent=2),'utf8')
                    break
            time.sleep(.4)
        else:raise AssertionError('Control timed out in phase '+str(phase))
    finally:p.end(group,root)
    assert all(j.returncode==0 for j in group.values())
    assert not list((wd/'server/mods').iterdir())


if __name__=='__main__':p.run_exclusive(control)

"""Reproduce one Forge-owned resource warning with the mod absent.

The only mod in this disposable instance is a screen-close listener with no
assets. It exits at the title screen, without opening or creating a world.
"""
import json,re,zipfile
from client_check import driver,play
from fetch import CACHE,configs,local,digest
from bundle import encode

GAME='1.21.3'
FORGE='53.1.16'
FILE=CACHE/'model-control.json'
WARN='Missing textures in model forge:bucket_milk#inventory:'
TEXTURES=sorted('minecraft:textures/atlas/blocks.png:forge:items/bucket_'+t for t in ['base','cover','fluid'])
JAVA="""package dev.matrix;
@net.minecraftforge.fml.common.Mod("deepwell_verify")
public class CloseOnTitle {
    public CloseOnTitle() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(this::tick);
    }
    private boolean hidden;
    private void tick(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
        if (!Boolean.getBoolean("deepwell.probe") || e.phase!=net.minecraftforge.event.TickEvent.Phase.END) return;
        var mc=net.minecraft.client.MinecraftClient.getInstance();
        if(!hidden) {
            hidden=true;
            mc.options.onboardAccessibility=false;
            org.lwjgl.glfw.GLFW.glfwHideWindow(mc.getWindow().getHandle());
        }
        if(mc.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen && mc.getOverlay()==null) {
            System.out.println("CONTROL: title ready");
            mc.scheduleStop();
        }
    }
}
"""

def matches(lines,i):
    if not lines[i].endswith('[minecraft/ModelManager]: '+WARN) or '/WARN]' not in lines[i]:return False
    if len(lines)<=i+3:return False
    names=sorted(line.strip() for line in lines[i+1:i+4])
    if len(lines)>i+4 and lines[i+4].startswith('    '):return False
    return names==TEXTURES

def reference():
    v=configs()[GAME]['forge']
    assert v==FORGE
    source=local(f'net.minecraftforge:forge:{GAME}-{v}:universal')
    with zipfile.ZipFile(source) as z:
        entry='assets/forge/models/item/bucket_milk.json'
        original=json.loads(z.read(entry))
        refs=sorted('minecraft:textures/atlas/blocks.png:'+s for s in original['textures'].values())
        assert refs==TEXTURES
        assert all('assets/forge/textures/'+s.split(':',1)[1]+'.png' not in z.namelist()
                   for s in original['textures'].values())
    return dict(minecraft=GAME,forge=v,forge_sha256=digest(source,'sha256'),model=entry,
                mod_loaded=False,warning=WARN,textures=TEXTURES)

def run():
    from verify import ANSI
    expected=reference()
    jar=driver(GAME,'forge','CloseOnTitle',JAVA,target=None)
    with zipfile.ZipFile(jar) as z:
        assert not any(p.startswith(('assets/','data/','dev/deepwell/')) for p in z.namelist())
        assert 'dependencies' not in z.read('META-INF/mods.toml').decode()
    wd=play(GAME,'forge',jar,timeout=330,control=True)
    assert list((wd/'mods').iterdir())==[wd/'mods'/jar.name]
    log=ANSI.sub('',(wd/'output.txt').read_text('utf8',errors='replace'))
    lines=log.splitlines()
    assert 'CONTROL: title ready' in log and any(matches(lines,i) for i in range(len(lines)))
    FILE.write_bytes(encode(expected))
    print('Verified loader-only model warning',GAME,FORGE,WARN,flush=True)

if __name__=='__main__':
    from verify import run_exclusive
    run_exclusive(run)

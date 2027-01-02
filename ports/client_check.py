"""Run the existing real-client scenario on the packaged jar, in a new throwaway instance."""
from __future__ import annotations
import json,os,re,shutil,subprocess,sys,tempfile,time
from pathlib import Path
from build import build_cp,compile_src
from fetch import api_distribution,CACHE,ROOT,configs,local
from mappings import devdir,tiny_map
from bundle import OUT,jar_name,MOD_VERSION,encode,writejar
from toolchain import launch
from runtime import asset_name,ASSETS,fabric_args,forge_client_args
from prepare import version

def main_jar(v,loader):
    path=devdir(v,loader)
    return Path((path/'latest.txt').read_text())/'named.jar'

def check_ascent(events):
    """A real climb must lose health once and keep that health at the foot of the ladder."""
    def sample(pattern):
        found=[m.groups() for line in events if (m:=re.search(r'\[PLAYTEST\] '+pattern,line))]
        if len(found)!=1:
            raise ValueError('Expected exactly one ascent sample for '+pattern)
        return tuple(float(item) for item in found[0])
    rise,injury=sample(r'natural ascent ([0-9.]+) health ([0-9.]+)')
    rest,=sample(r'descent and rest health ([0-9.]+)')
    if not (3.5<rise<22 and 0<injury<20 and rest==injury):
        raise ValueError(f'Unexpected natural ascent: rise={rise}, injury={injury}, rest={rest}')

def probe(v,loader):
    text=(ROOT/'src/probe/java/dev/deepwell/probe/ClientProbe.java').read_text('utf8')
    text=text.replace('package dev.deepwell.probe;','package dev.matrix;')
    text=text.replace('WorldProbe.SAVE','"unused"').replace('if(UPGRADE) WorldProbe.verify(ow);','')
    if version(v)>=(1,21,2):
        text=text.replace('new GameRules()', 'new GameRules(net.minecraft.resource.featuretoggle.FeatureFlags.VANILLA_FEATURES)')
        def teleport(match):
            args=match[1].split(',')
            if len(args)!=6: raise ValueError('Unsupported QA teleport: '+match[1])
            return 'player.teleport('+','.join([*args[:4],'java.util.Set.of()',*args[4:],'true'])+')'
        text=re.sub(r'player\.teleport\(([^;]+?)\)(?=\)?;)',teleport,text)
    if version(v)<(1,20,0):
        text=text.replace('player.getServerWorld()','player.getWorld()').replace('.getServerWorld()', '.getWorld()')
    if version(v)<(1,19,4):
        text=text.replace('client.options.onboardAccessibility = false;', '')
    if version(v)<(1,19,3):
        text=text.replace('net.minecraft.registry.Registries.ITEM','net.minecraft.util.registry.Registry.ITEM')
        text=re.sub(r'import [^;]*\.DataConfiguration;', '', text)
        # 1.19–1.19.2 load dynamic registry entries in the Create World screen.
        # A builtin-only DynamicRegistryManager misses ALL datapack dimensions.
        text=re.sub(r'                var rules = new GameRules\(\);.*?WorldPresets::createDemoOptions,mc.currentScreen\);',
            '''                net.minecraft.client.gui.screen.world.CreateWorldScreen.create(mc,mc.currentScreen);
                require(mc.currentScreen instanceof net.minecraft.client.gui.screen.world.CreateWorldScreen,
                        "Failed to initialize world creation UI");
                var screen=(net.minecraft.client.gui.screen.world.CreateWorldScreen)mc.currentScreen;
                java.util.function.Supplier<net.minecraft.client.gui.widget.TextFieldWidget> field=()->
                    screen.children().stream()
                        .filter(c->c instanceof net.minecraft.client.gui.widget.TextFieldWidget f && f.isVisible())
                        .map(c->(net.minecraft.client.gui.widget.TextFieldWidget)c).findFirst().orElseThrow();
                var nameBox=field.get();
                nameBox.setText(ID);
                String moreLabel=net.minecraft.text.Text.translatable("selectWorld.moreWorldOptions").getString();
                var more=screen.children().stream().filter(c->c instanceof ButtonWidget b && b.visible && b.active
                        && b.getMessage().getString().equals(moreLabel)).map(c->(ButtonWidget)c).findFirst().orElseThrow();
                more.onPress();
                var seedBox=field.get();
                require(nameBox!=seedBox,"No seed field");
                seedBox.setText("750714");
                more.onPress();
                require(nameBox.getText().equals(ID),"Wrong test world name");
                Deepwell.LOG.info("[PLAYTEST] create world via default screen with seed {}",seedBox.getText());
                screen.keyPressed(GLFW.GLFW_KEY_ENTER,0,0);''',text,count=1,flags=re.S)
        if 'seedBox' not in text:raise ValueError('World creation step missing')
        # Forge first displays a vanilla fallback and then applies all mod packs.
        # A simulated create click in that same tick races its asynchronous reload.
        if loader=='forge':
            text=text.replace('                if (!(mc.currentScreen instanceof TitleScreen) || mc.getOverlay() != null) return;',
                '''                if (mc.getOverlay()!=null) return;
                if (mc.currentScreen instanceof TitleScreen) {''',1)
            text=text.replace('''                require(mc.currentScreen instanceof net.minecraft.client.gui.screen.world.CreateWorldScreen,
                        "Failed to initialize world creation UI");
                var screen=(net.minecraft.client.gui.screen.world.CreateWorldScreen)mc.currentScreen;''',
                '''                    wait=8;
                    return;
                }
                if (!(mc.currentScreen instanceof net.minecraft.client.gui.screen.world.CreateWorldScreen screen)) return;
                var biomes=screen.moreOptionsDialog.getRegistryManager().get(net.minecraft.util.registry.Registry.BIOME_KEY);
                if (!biomes.containsId(Deepwell.id("rim"))) return;
                Deepwell.LOG.info("[PLAYTEST] mod worldgen loaded, preset worlds {}",
                        screen.moreOptionsDialog.getGeneratorOptionsHolder().generatorOptions().getWorlds());''')
            if 'mod worldgen loaded' not in text:raise ValueError('Missing delayed Forge screen')
        text=text.replace('                    require(ow.getRegistryKey()==World.OVERWORLD,',
            '''                    require(ow.getSeed()==750714L,"Unexpected seed");
                    ow.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,ow.getServer());
                    ow.getGameRules().get(GameRules.NATURAL_REGENERATION).set(false,ow.getServer());
                    require(ow.getRegistryKey()==World.OVERWORLD,''')
        text=text.replace('        switch (phase) {','''        // Legacy CreateWorldScreen may be restored after its synchronous
        // Enter callback. Dismiss just that screen after the new local player joins.
        if (phase==1 && p!=null && world!=null && mc.getServer()!=null &&
                mc.currentScreen instanceof net.minecraft.client.gui.screen.world.CreateWorldScreen) {
            require(Files.isDirectory(Path.of("saves", ID)), "Missing local test world");
            Deepwell.LOG.info("[PLAYTEST] closing completed world creation screen");
            mc.setScreen(null);
            wait=4;
            return;
        }
        if (phase==1 && mc.currentScreen instanceof net.minecraft.client.gui.screen.ConfirmScreen confirm) {
            String title=confirm.getTitle().getString();
            require(title.equals(net.minecraft.text.Text.translatable("selectWorld.import_worldgen_settings.experimental.title").getString())
                    || title.equals(net.minecraft.text.Text.translatable("selectWorld.backupQuestion.experimental").getString()),
                    "Unexpected dialog "+title);
            var choices=confirm.children().stream().filter(c->c instanceof ButtonWidget).map(c->(ButtonWidget)c).toList();
            require(choices.size()==2,"Unexpected button count");
            if(choices.get(0).active) { choices.get(0).onPress(); wait=20; }
            return;
        }
        switch (phase) {''')
    if version(v)<(1,20,3):
        text=text.replace('gui.screen.world.BackupPromptScreen','gui.screen.BackupPromptScreen')
        text=text.replace('WorldPresets::createDemoOptions,mc.currentScreen','WorldPresets::createDemoOptions')
        text=text.replace('.start(ID, () -> mc.setScreen(new TitleScreen()))','.start(new TitleScreen(),ID)')
    if loader=='forge':
        text=text.replace('        switch (phase) {','''        if (phase==19 && mc.currentScreen instanceof net.minecraft.client.gui.screen.ConfirmScreen confirm
                && confirm.getTitle().getString().equals(net.minecraft.text.Text.translatable("selectWorld.backupQuestion.experimental").getString())) {
            // This exact dialog is issued by Forge on the first reload of a new custom dimension.
            var buttons=confirm.children().stream().filter(c -> c instanceof ButtonWidget).map(c -> (ButtonWidget)c).toList();
            if(buttons.size()==2 && buttons.get(0).active) {
                Deepwell.LOG.info("[PLAYTEST] continue experimental confirmation for disposable world");
                buttons.get(0).onPress();
                wait=30;
            }
            return;
        }
        switch (phase) {''')
        text=re.sub(r'(?m)^import net.fabricmc.*;\n','',text)
        text=text.replace('public class ClientProbe implements ClientModInitializer {',
            '@net.minecraftforge.fml.common.Mod("deepwell_verify")\npublic class ClientProbe {')
        text=text.replace('    @Override public void onInitializeClient() {','''    public ClientProbe() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(this::clientTick);
    }
    private boolean booted;
    private void clientTick(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
        if (e.phase!=net.minecraftforge.event.TickEvent.Phase.END) return;
        var client=MinecraftClient.getInstance();''')
        text=text.replace('ClientLifecycleEvents.CLIENT_STARTED.register(client -> {','if (!booted) {\n            booted=true;')
        text=text.replace('        });\n        ClientTickEvents.END_CLIENT_TICK.register(client -> {','        }\n        {')
        text=text.replace('        });\n    }\n\n    protected static void require','        }\n    }\n\n    protected static void require')
    return text

def metadata(v,loader,entry,mode='client',target=MOD_VERSION):
    if loader=='fabric':
        return 'fabric.mod.json',encode(dict(schemaVersion=1,id='deepwell_verify',version='1.0.0',
                name='Deepwell test driver',environment=mode,entrypoints={mode:[entry]},
                depends={'deepwell':target,('fabric' if v in ('1.19','1.19.1') else 'fabric-api'):'*'}))
    major=configs()[v]['forge'].split('.')[0]
    toml=f"""modLoader="javafml"
loaderVersion="[{major},)"
license="Internal test driver"
[[mods]]
modId="deepwell_verify"
displayName="Deepwell test driver"
version="1.0.0"
[[dependencies.deepwell_verify]]
modId="deepwell"
mandatory=true
versionRange="[{target}]"
ordering="AFTER"
side="{mode.upper()}"
"""
    if target is None:toml=toml.partition('[[dependencies.deepwell_verify]]')[0]
    return 'META-INF/mods.toml',toml.encode('utf8')

def driver(v,loader,name,code,mode='client',target=MOD_VERSION):
    cfg=configs()[v]
    module=main_jar(v,loader)
    if not module.exists():raise FileNotFoundError('Run the full production build first: '+str(module))
    cp=[module,*build_cp(v,loader)]
    out=Path(tempfile.mkdtemp(prefix='probe-',dir=devdir(v,loader)))
    classes=compile_src(v,loader,out,[(Path('dev/matrix')/(name+'.java'),code)],cp)
    named=out/'driver-named.jar'
    files=[(p.relative_to(classes).as_posix(),p.read_bytes()) for p in classes.rglob('*.class')]
    files.append(metadata(v,loader,'dev.matrix.'+name,mode,target))
    files.append(('pack.mcmeta',encode({'pack':{'pack_format':cfg['pack'],'description':'Test driver'}})))
    writejar(named,files)
    jar=out/'qa-driver.jar'
    tiny_map(cfg['java'],named,jar,devdir(v,loader)/'mappings.tiny','named',
             'intermediary' if loader=='fabric' else 'srg',cp)
    return jar

def configure_display(directory,game,loader):
    """Configure only our new, isolated test instance."""
    if loader!='forge':
        return
    # FML 41..46 have splashscreen. Passing the newer key forces a
    # removal during FMLConfig correction, which can abort early startup.
    key='splashscreen' if version(game)<(1,20,1) else 'earlyWindowControl'
    directory.mkdir(exist_ok=True)
    with (directory/'fml.toml').open('x',encoding='utf8',newline='\n') as file:
        file.write(key+'=false\n')


def play(v,loader,jar,timeout=1200,*,control=False,language="zh_cn"):
    cfg=configs()[v]
    base=CACHE/('client_control' if control else 'play')
    base.mkdir(parents=True,exist_ok=True)
    wd=Path(tempfile.mkdtemp(prefix=v+'-'+loader+'-',dir=base))
    print('Client',v,loader,wd,flush=True)
    (base/(v+'-'+loader+'.txt')).write_text(str(wd),'utf8')
    (wd/'mods').mkdir()
    configure_display(wd/'config',v,loader)
    main=OUT/jar_name(v,loader)
    if not control:shutil.copyfile(main,wd/'mods'/main.name)
    shutil.copyfile(jar,wd/'mods'/jar.name)
    opts=(ROOT/'tools/probe-options.txt').read_text('utf8')
    (wd/'options.txt').write_text(opts.replace('renderDistance:7','renderDistance:5').replace('lang:zh_cn','lang:'+language),'utf8')
    if loader=='fabric':
        api=api_distribution(v)
        shutil.copyfile(api,wd/'mods'/api.name)
        args=fabric_args(v,'client')
    else:
        args=forge_client_args(v)
    index=asset_name(v)
    if not (ASSETS/'indexes'/(index+'.json')).exists(): raise FileNotFoundError(index)
    opts=['-Xmx3456m','-Ddeepwell.probe=true','-Duser.language=en',
          '-Djava.net.preferIPv4Stack=true','-Dfml.earlyprogresswindow=false',
          '-Dforge.logging.console.level=info',
          *args,'--gameDir',str(wd),'--assetsDir',str(ASSETS),'--assetIndex',index,
          '--username','DeepwellQA','--version',v,'--accessToken','0',
          '--width','1280','--height','720']
    startup=None
    if os.name=='nt':
        startup=subprocess.STARTUPINFO()
        startup.dwFlags|=subprocess.STARTF_USESHOWWINDOW
        startup.wShowWindow=0
    log=wd/'output.txt'
    try:
        with log.open('wb') as fp:
            launch(cfg['java'],opts,cwd=wd,stdout=fp,stderr=subprocess.STDOUT,timeout=timeout,
                   startupinfo=startup,stdin=subprocess.DEVNULL)
    except (subprocess.CalledProcessError,subprocess.TimeoutExpired) as exc:
        raise RuntimeError('Abnormal client exit. See '+str(log)) from exc
    if control:return wd
    passed=list((wd/'proof').glob('*/PASS.txt'))
    if not passed:
        print(log.read_text('utf8',errors='replace')[-688:],flush=True)
        raise RuntimeError('Client failed. See '+str(log))
    print(v,loader,passed[0].read_text(),flush=True)
    return wd

if __name__=='__main__':
    loader,v=sys.argv[1:3]
    jar=driver(v,loader,'ClientProbe',probe(v,loader))
    print('Driver',jar,flush=True)
    if '--compile' not in sys.argv:
        wd=play(v,loader,jar)
        check_ascent((wd/'output.txt').read_text('utf8',errors='replace').splitlines())

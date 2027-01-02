"""Isolated dedicated test. Default is --initSettings. Local play requires prior EULA consent."""
import os,re,shutil,subprocess,sys,tempfile,zipfile
from prepare import version,ROOT
from pathlib import Path
from fetch import api_distribution,configs,CACHE,LIB,local,digest
from toolchain import installer_paths,launch,forge_install
from bundle import OUT,jar_name,MOD_VERSION

def server_args(v,wd):
    cfg=configs()[v]
    forge_install(v,'server')
    folder,p,names=installer_paths(v,'server')
    args_file=folder/'data'/('win_args.txt' if os.name=='nt' else 'unix_args.txt')
    shim=local(f"net.minecraftforge:forge:{v}-{cfg['forge']}:shim")
    if args_file.is_file(): raw=args_file.read_text().strip()
    elif shim.is_file(): raw='-jar '+shim.name
    else: raise FileNotFoundError(args_file)
    if '-jar ' in raw:
        dest=CACHE/shim.name
        if not dest.exists():shutil.copyfile(shim,dest)
        if digest(dest)!=digest(shim):raise ValueError('Shim mismatch')
        raw=raw.replace(shim.name,str(dest))
        with zipfile.ZipFile(shim) as z:
            manifest=z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','')
            needed=re.search(r'(?m)^Class-Path: (.+)',manifest)[1].split()
            if 'bootstrap-shim.list' in z.namelist():
                for line in z.read('bootstrap-shim.list').decode().splitlines():
                    sha,_,key=line.split('\t')
                    if (LIB/key).is_file() and digest(LIB/key,'sha256')!=sha:
                        raise ValueError('Wrong Forge library '+key)
                    needed.append('libraries/'+key)
            # Some 49.0.x shims list loader dependencies but use relative paths for
            # processor outputs and the mod file. Expose them in this run only.
            if not args_file.is_file():
                own=[Path(names['PATCHED']),local(f"net.minecraftforge:forge:{v}-{cfg['forge']}:universal")]
                own.extend(Path(names[k]) for k in ('MC_SRG','MC_OFF') if k in names)
                needed.extend(p.relative_to(CACHE).as_posix() for p in own)
            missing=[k for k in needed if not (CACHE/k).is_file()]
            if missing:raise ValueError('Manifest files missing: '+str(missing))
            for key in needed:
                src=CACHE/key
                dst=wd/key
                if not src.resolve().is_relative_to(LIB) or not dst.resolve().is_relative_to(wd):
                    raise ValueError(key)
                if not dst.exists():
                    dst.parent.mkdir(parents=True,exist_ok=True)
                    try: os.link(src,dst)
                    except OSError: shutil.copyfile(src,dst)
    raw=raw.replace('libraries/',LIB.as_posix()+'/').replace('=libraries','= '+LIB.as_posix()).replace('= ','=')
    return raw.split()

def smoke(v):
    base=CACHE/'dedicated'
    base.mkdir(exist_ok=True)
    wd=Path(tempfile.mkdtemp(prefix=v+'-',dir=base))
    (wd/'mods').mkdir()
    jar=OUT/jar_name(v,'forge')
    shutil.copyfile(jar,wd/'mods'/jar.name)
    log=wd/'output.txt'
    print('Dedicated',v,wd,flush=True)
    args=server_args(v,wd)
    (base/(v+'.txt')).write_text(str(wd),'utf8')
    with log.open('wb') as f:
        try:
            launch(configs()[v]['java'],[*args,'--initSettings','nogui'],cwd=wd,stdout=f,stderr=subprocess.STDOUT,timeout=280)
        except (subprocess.CalledProcessError,subprocess.TimeoutExpired) as err:
            print(str(err),flush=True)
    print(log.read_text('utf8',errors='replace')[-720:],flush=True)

def probe(v,loader,dense=False,target=MOD_VERSION):
    from client_check import driver
    code=Path(__file__).with_name('checks').joinpath('ServerProbe.java').read_text('utf8')
    names=sorted(p.stem for p in (ROOT/'src/main/resources/data/deepwell/recipes').glob('*.json'))
    if target!=MOD_VERSION:
        # The archived comparison server has the original paired gates.
        code=code.replace('            verifyCompass(w,run);','')
        code=code.replace('            verifyJournal(w,run);','')
        if target=='2.0.0' and dense and v=='1.20.4' and loader=='fabric':
            # Match the archived benchmark's catalog, without changing any
            # checks on the current release (or adding content to the old jar).
            from port_data import RETIRED_RECIPES
            added={'abyss_stew','hamashirama_soup','ottobasu_pot','salt_hamashirama','vibration_stone','water_cap','hearth_plate'}
            added.update(f'{meal}_{method}' for method in ('campfire_cooking','smelting','smoking')
                         for meal in ('baked_spring_egg','neritantan_roast','ottobasu_roast','roast_gankimasu'))
            added.update({'adjustment_lens','field_dressing','hammerbeak_nest','kelp_bait','lens_from_crystal',
                          'miso_gankimasu_liver','miso_stick','old_paving','smoked_gankimasu_liver','stone_lamp_hat'})
            added.update('roast_hammerbeak_from_'+method for method in ('campfire_cooking','smelting','smoking'))
            names=[key for key in names if key not in added and not key.endswith('_log_clad')]
            names.extend(RETIRED_RECIPES)
            names.remove('vortex_atlas')
            names[names.index('star_compass')]='bedrock_drill'
            code=code.replace('blocks==539 && items==944 && eggs==90 && mobs==98',
                              'blocks==488 && items==805 && eggs==59 && mobs==67')
            code=code.replace('mobs==67 && other==5','mobs==67 && other==2')
            code=code.replace('RECIPES.length==845','RECIPES.length==869')
    if version(v)<(1,20,0):names.append('field_brush')
    code=code.replace('RECIPE_PATHS',' '.join(names))
    entry='public final class ServerProbe {'
    if loader=='forge':
        code=code.replace(entry,'''@net.minecraftforge.fml.common.Mod("deepwell_verify")
public final class ServerProbe {
    public ServerProbe() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ServerProbe::started);
    }
    private static void started(net.minecraftforge.event.server.ServerStartedEvent e) { run(e.getServer()); }
''')
    else:
        code=code.replace(entry,'''public final class ServerProbe implements net.fabricmc.api.DedicatedServerModInitializer {
    public void onInitializeServer() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(ServerProbe::run);
    }
''')
    if version(v)<(1,20,0):
        brush=Path(__file__).with_name('checks').joinpath('BrushScenario.inc').read_text('utf8')
        if version(v)<(1,19,3):brush=brush.replace('quickMove(','transferSlot(')
        if version(v)>=(1,19,4):brush=brush.replace('recipe.craft(grid)','recipe.craft(grid,w.getRegistryManager())')
        code=code.replace('items==944','items==945').replace('RECIPES.length==845','RECIPES.length==846')
        code=code.replace('verifyDefinitions(w);','verifyDefinitions(w); verifyBrush(w);')
        code=code[:code.rfind('}')]+brush+'}\n'
    if version(v)<(1,19,3):code=code.replace('net.minecraft.registry.Registries','net.minecraft.util.registry.Registry').replace('Registries.','Registry.')
    if version(v)>=(1,21,2):
        code=code.replace('ENTITY_TYPE.get(id).create(w)','ENTITY_TYPE.get(id).create(w,net.minecraft.entity.SpawnReason.LOAD)')
        if target==MOD_VERSION:
            # The ordinary health check cannot catch a missing TEMPT_RANGE.
            # Exercise the vanilla goal's lookup even with no clients online.
            code=code.replace('int items=0,eggs=0,mobs=0,other=0;', 'int items=0,eggs=0,mobs=0,other=0,lured=0;')
            code=code.replace('                mobs++;','''                mobs++;
                if (mob instanceof dev.deepwell.fauna.LeafearEntity ||
                    mob instanceof dev.deepwell.wild.Resident animal && !animal.kind().trader &&
                    !(animal instanceof dev.deepwell.wild.ShellLizard)) {
                    var path=(net.minecraft.entity.mob.PathAwareEntity)mob;
                    check(path.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.TEMPT_RANGE)==10.0,
                        "Wrong temptation range "+id);
                    new net.minecraft.entity.ai.goal.TemptGoal(path,1.0,
                        net.minecraft.recipe.Ingredient.ofItems(net.minecraft.item.Items.GOLD_NUGGET),false).canStart();
                    lured++;
                }''')
            code=code.replace('        for(String path:RECIPES)','''        check(lured>1,"No temptation coverage");
        Deepwell.LOG.info("MATRIX temptation types={} range=10 goal=checked",lured);
        for(String path:RECIPES)''')
        code=code.replace('getRecipeManager().get(Deepwell.id(path))',
             'getRecipeManager().get(net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.RECIPE, Deepwell.id(path)))')
    if not dense and v=='1.20.4' and loader=='fabric' and target==MOD_VERSION:
        suite=Path(__file__).with_name('checks').joinpath('SettlementScenario.inc').read_text('utf8')
        code=code.replace('verifyState(w,run);','verifyState(w,run); verifySettlement(w,run);')
        code=code[:code.rfind('}')]+suite+'}\n'
    if dense:
        code=code[:code.rfind('}')]+Path(__file__).with_name('checks').joinpath('DenseScenario.inc').read_text('utf8')+'}\n'
        code=re.sub(r'            Deepwell.LOG.info\("MATRIX PASS round=.*?;', '            setupLoad(w,run);',code,count=1)
        if loader=='forge':
            code=code.replace('addListener(ServerProbe::started);','''addListener(ServerProbe::started);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent e)->{
            if (e.phase==net.minecraftforge.event.TickEvent.Phase.START) beginTick(); else endTick();
        });''')
        else:
            code=code.replace('register(ServerProbe::run);','''register(ServerProbe::run);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.START_SERVER_TICK.register(server->beginTick());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server->endTick());''')
    return driver(v,loader,'ServerProbe',code,'server',target)

def local_run(v,loader='forge',extra=None,rounds=2,fixture=None,archive=None,*,stone_control=False):
    from toolchain import jdk
    import threading,time
    if '--eula-agreed' not in sys.argv:
        raise SystemExit('Only run after reading and accepting the Minecraft EULA')
    base=CACHE/'dedicated'
    base.mkdir(exist_ok=True)
    wd=Path(tempfile.mkdtemp(prefix=f'{v}-{loader}-',dir=base))
    assert wd.resolve().parent==base.resolve() and not any(wd.iterdir())
    if fixture is not None:
        source=(base/fixture).resolve()
        if (source.parent!=base.resolve() or not source.name.startswith(f'{v}-{loader}-') or
            'MATRIX PASS round=1' not in (source/'output1.txt').read_text('utf8',errors='ignore')):
            raise ValueError('Expected a prior disposable server test')
        src=source/'isolated-abyss'
        if src.resolve().parent!=source or any(not file.resolve().is_relative_to(src) for file in src.rglob('*')):
            raise ValueError('Expected self-contained test world')
        shutil.copytree(src,wd/'isolated-abyss')
    (wd/'mods').mkdir()
    jar=Path(archive) if archive is not None else OUT/jar_name(v,loader)
    shutil.copyfile(jar,wd/'mods'/jar.name)
    if extra:shutil.copyfile(extra,wd/'mods'/extra.name)
    print('Testing',v,loader,wd,flush=True)
    if loader=='fabric':
        from runtime import fabric_args
        args=fabric_args(v,'server')
        api=api_distribution(v)
        shutil.copyfile(api,wd/'mods'/api.name)
    else:
        args=server_args(v,wd)
    (base/(v+'-'+loader+'.txt')).write_text(str(wd),'utf8')
    (wd/'server.properties').write_text('server-ip=127.0.0.1\nserver-port=0\nonline-mode=true\nenable-query=false\nenable-rcon=false\nenable-status=false\nlevel-name=isolated-abyss\nlevel-seed=750714\nview-distance=4\nsimulation-distance=3\nspawn-protection=0\nspawn-animals=false\nspawn-monsters=false\nmax-players=2\nmax-tick-time=180000\nsync-chunk-writes=true\n','ascii')
    (wd/'eula.txt').write_text('eula=true\n','ascii')
    for run in range(2 if fixture is not None else 1,rounds+1):
        log=wd/f'output{run}.txt'
        values=['-Xmx2700m','-XX:ActiveProcessorCount=5','-Dfile.encoding=UTF-8','-Dterminal.jline=false',
                '-Dterminal.ansi=false','-Ddeepwell.test.round='+str(run),*args,'nogui']
        if stone_control:values.insert(1,'-Ddeepwell.test.stoneControl=true')
        (wd/'server.args').write_text('\n'.join('"'+a.replace('\\','\\\\').replace('"','\\"')+'"' for a in values)+'\n','utf8')
        java=jdk(configs()[v]['java'])/'bin/java'
        def run_server():
            with log.open('wb') as f,subprocess.Popen([str(java),'@server.args'],cwd=wd,
                     stdin=subprocess.PIPE,stdout=f,stderr=subprocess.STDOUT) as proc:
                def command(line):
                    if proc.poll() is None:
                        proc.stdin.write((line+'\n').encode())
                        proc.stdin.flush()
                try:
                    started=time.monotonic()
                    ready=False
                    while time.monotonic()-started < 660 and proc.poll() is None:
                        txt=log.read_text('utf8',errors='replace')
                        if "Failed to load datapacks, can't proceed" in txt or 'Failed to start the minecraft server' in txt:
                            break
                        if 'Done (' in txt or 'For help, type "help"' in txt:
                            if not ready:
                                ready=True
                                print(v,run,'ready',flush=True)
                                command('list')
                            if not extra:
                                command('execute in deepwell:abyss run forceload add 0 0')
                                time.sleep(5)
                                if run==1:
                                    command('execute in deepwell:abyss run setblock 5 270 5 deepwell:deep_relay[facing=east]')
                                    command('execute in deepwell:abyss run setblock 5 -96 5 deepwell:relay[facing=south]')
                                command('execute in deepwell:abyss if block 5 270 5 deepwell:deep_relay[facing=east,powered=false] run say MATRIX_HIGH_OK')
                                command('execute in deepwell:abyss if block 5 -96 5 deepwell:relay[facing=south,powered=false] run say MATRIX_LOW_OK')
                                command('execute in deepwell:abyss run data get block 5 270 5')
                                command('execute in deepwell:abyss run data get block 5 -96 5')
                                command('save-all flush')
                                time.sleep(2)
                                break
                            if 'MATRIX PASS' in txt or 'MATRIX FAIL' in txt: break
                        time.sleep(.5)
                finally:
                    if proc.poll() is None:
                        try:
                            command('stop')
                            proc.stdin.close()
                            try: proc.wait(timeout=18)
                            except subprocess.TimeoutExpired:
                                # Diagnose a slow stop on this child JVM only. Retain the trace locally.
                                with (wd/f'shutdown{run}.txt').open('wb') as trace:
                                    try:
                                        subprocess.run([str(java.with_name('jcmd')),str(proc.pid),'Thread.print'],
                                            cwd=wd,stdout=trace,stderr=subprocess.STDOUT,timeout=10)
                                    except (OSError,subprocess.TimeoutExpired):pass
                                proc.wait(timeout=80)
                        except (BrokenPipeError,subprocess.TimeoutExpired):
                            if proc.poll() is None:proc.terminate()
                return proc.wait()
        code=run_server()
        txt=log.read_text('utf8',errors='replace')
        print(v,run,'exit',code,flush=True)
        for l in txt.splitlines():
            if 'MATRIX ' in l:print(l[l.index('MATRIX '):],flush=True)
        if (code or 'MATRIX FAIL' in txt or 'Done (' not in txt or ('MATRIX PASS' if extra else 'deepwell:relay') not in txt
                or (not extra and not all(key in txt for key in ('MATRIX_HIGH_OK','MATRIX_LOW_OK','Saved the game')))):
            print(txt[-1100:],flush=True)
            raise RuntimeError('Dedicated test failed: '+str(log))
        print(v,run,'verified',flush=True)
    return wd

if __name__=='__main__':
    for mc in sys.argv[1:]:
        if mc.startswith('--'):continue
        loader='fabric' if '--fabric' in sys.argv else 'forge'
        extra=probe(mc,loader) if '--coverage' in sys.argv else None
        if '--run-local' in sys.argv: local_run(mc,loader,extra)
        elif '--coverage' in sys.argv:print(extra)
        else:smoke(mc)

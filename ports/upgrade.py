"""Full Fabric 1.20.4 integration suite. Only uses fresh project-local profiles.

Run Gradle's remapClientDriver and build the 1.20.4 Fabric variant first.
For pair, compass or density, build remapReview using review/qa.init.gradle.
The migration test requires a pre-existing archived mod jar, never a saved game.
"""
from __future__ import annotations
import argparse,re,os,shutil,subprocess,tempfile,zipfile,json,time
from pathlib import Path
from runtime import ASSETS,asset_name,fabric_args
from toolchain import launch,configs,CACHE,ROOT,local,digest
from bundle import OUT,jar_name,MOD_VERSION,encode
from verify import RESULTS,inspect_run,run_exclusive

V='1.20.4'

def exercise(which,old=None):
    cfg=configs()[V]
    base=CACHE/'suite'
    base.mkdir(parents=True,exist_ok=True)
    wd=Path(tempfile.mkdtemp(prefix=which+'-',dir=base)).resolve()
    if wd.parent!=base.resolve() or not wd.is_relative_to(ROOT.resolve()) or any(wd.iterdir()):
        raise RuntimeError('Expected an empty isolated instance')
    print('TEST',which,wd,flush=True)
    (base/(which+'.txt')).write_text(str(wd),'utf8')
    mods=wd/'mods'
    mods.mkdir()
    paired=which in ('pair','compass','density')
    driver=ROOT/('build/review/review.jar' if paired else 'build/probe/client-driver.jar')
    jar=OUT/jar_name(V,'fabric')
    api=local(f"net.fabricmc.fabric-api:fabric-api:{cfg['api']}")
    for file in (api,driver):shutil.copyfile(file,mods/file.name)
    options=(ROOT/'tools/probe-options.txt').read_text('utf8')
    if paired:
        options=options.replace('renderDistance:7','renderDistance:4').replace('maxFps:45','maxFps:30')
    (wd/'options.txt').write_text(options,'utf8')
    start=time.monotonic()
    def boot(flags,log):
        cmd=['-Xmx3456m','-Ddeepwell.probe=true','-Duser.language=en','-Djava.net.preferIPv4Stack=true',
           *['-Ddeepwell.'+entry for entry in flags],*fabric_args(V,'client'),
           '--gameDir',str(wd),'--assetsDir',str(ASSETS),'--assetIndex',asset_name(V),
           '--username','DeepwellQA','--version',V,'--accessToken','0','--width','1280','--height','720']
        startup=None
        if os.name=='nt':
            startup=subprocess.STARTUPINFO()
            startup.dwFlags|=subprocess.STARTF_USESHOWWINDOW
            startup.wShowWindow=0
        with (wd/log).open('wb') as fp:
            launch(cfg['java'],cmd,cwd=wd,stdout=fp,stderr=subprocess.STDOUT,timeout=1200,
                   startupinfo=startup,stdin=subprocess.DEVNULL)
    scope={'pair':'seal','compass':'compass','density':'timing'}
    flags=['review=true','scope='+scope[which],'runs='+('2' if which=='density' else '1')] if paired else [which+'=true']
    if which=='migration':
        old=Path(old or ROOT/'build/libs/deepwell-1.20.4-2.0.0.jar')
        with zipfile.ZipFile(old) as z:
            m=json.loads(z.read('fabric.mod.json'))
        previous=m['version']
        if m['id']!='deepwell' or previous not in ('1.0.0','1.1.0','2.0.0','2.1.0','2.2.0-beta.1','2.2.0-beta.4','2.2.0-beta.5','2.2.0-beta.6'):raise ValueError(str(old))
        preview=previous in ('2.2.0-beta.4','2.2.0-beta.5','2.2.0-beta.6')
        # Both launches need the same entry mechanic. Only the old jar seeds a world.
        flags+=['previous='+previous,'current='+MOD_VERSION]
        if preview:flags.append('previewMigration=true')
        copy=mods/'legacy-test.jar'
        shutil.copyfile(old,copy)
        seeding='seedPreview=true' if preview else 'seedLegacy=true'
        boot([*flags,seeding],'previous.txt')
        if not (wd/'legacy-meta.txt').exists():raise AssertionError('Previous release could not create test save')
        if copy.resolve().parent!=mods.resolve() or not copy.resolve().is_relative_to(wd):
            raise ValueError('Unexpected temporary copy')
        copy.rename(wd/'previous.jar.disabled')
    elif which=='upgrade':
        boot(['prepare=true'],'overworld.txt')
        if not (wd/'baseline-ok.txt').exists():raise AssertionError('Missing overworld control')
    elif which=='sites':flags.append('atlas=true')
    shutil.copyfile(jar,mods/jar.name)
    boot(flags,'output.txt')
    report=inspect_run(wd,'client')
    if which=='migration':
        # The Minecraft recipe book deliberately purges retired entries on
        # the first load. Preserve the exact messages in this report alone.
        retired=re.compile(r'^\[\d\d:\d\d:\d\d\] \[Server thread/ERROR\]: Tried to load unrecognized recipe: deepwell:(?:deep_)?relay removed now\.$')
        report['retired_recipe_messages']=[l for l in report['diagnostics'] if retired.fullmatch(l)]
        report['diagnostics']=[l for l in report['diagnostics'] if not retired.fullmatch(l)]
        if not any('840 solid samples across seven layers' in event for event in report['events']):
            raise AssertionError('New terrain not verified')
    if which in ('compass','density'):
        required=('separate compass uses','both players crossed all six','new server loaded both independent',
                  'two independent pairs of offerings spent','two separate homes restored') if which=='compass' else (
                    'bench PASS, 3200 measured steady ticks', 'all four chunks naturally evicted','reloaded four chunks')
        for message in (*required,'PASS ending isolated world'):
            if not any(message in event for event in report['events']):raise AssertionError(message)
    elif which=='pair':
        for message in ('staged legacy gate on bedrock','both players crossed all six','new server loaded both independent',
                        'offline guest protected','guest first, seal second in same tick','putting away the compass cancelled',
                        'owner first, guest second in same tick','bedrock restored','PASS ending isolated world'):
            if not any(message in event for event in report['events']):raise AssertionError(message)
    elif which in ('upgrade','migration'):
        proof,=(wd/'proof').glob('*/PASS.txt')
        # The migration profile still starts on an actual historical release.
        # A fresh vanilla world, in contrast, must enter with the compass.
        required=('00-compass',)
        if which=='migration':
            required=(('00-compass','before','after','return') if preview
                      else ('00-bedrock','before','after','return','sealed'))
            if preview:
                markers=['preview retained personal arrival, paid VII','crossed staged VII and VI with two payments']
                if previous in ('2.2.0-beta.5','2.2.0-beta.6'):markers.append('retained village study 95')
                if previous=='2.2.0-beta.6':markers.append('old village foundations, five pearls of debt once, fresh explorer')
                for marker in markers:
                    if not any(marker in event for event in report['events']):raise AssertionError(marker)
        for shot in required:
            if not proof.with_name(shot+'.png').is_file():raise AssertionError('Missing '+shot)
    sha=digest(jar,'sha256')
    assert sha==digest(mods/jar.name,'sha256')
    report.update(game=V,loader='fabric',loader_version=cfg['loader'],api=cfg['api'],java=cfg['java'],
            filename=jar.name,version=MOD_VERSION,sha256=sha,kind=which,profile=wd.name,duration=round(time.monotonic()-start,2),
            result='inspect' if report['diagnostics'] else 'pass')
    if which=='migration':report.update(previous=previous,previous_sha256=digest(old,'sha256'))
    RESULTS.mkdir(exist_ok=True)
    (RESULTS/f'{V}-fabric-{which}-{sha[:12]}.json').write_bytes(encode(report))
    if report['diagnostics']:raise AssertionError(report['diagnostics'][:3])
    print('VERIFIED',which,report['notes'],flush=True)

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('checks',nargs='+',choices=['migration','upgrade','expedition','atlas','sites','loadout','route','pair','compass','density'])
    parser.add_argument('--old',type=Path)
    options=parser.parse_args()
    for scenario in options.checks:exercise(scenario,options.old)

if __name__=='__main__':run_exclusive(main)

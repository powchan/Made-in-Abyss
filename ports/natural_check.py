"""Exercise real, remapped client movement and render the new travel journal."""
from pathlib import Path
import json,sys
from client_check import probe,driver,play
from verify import inspect_run

def main():
    release,loader=('1.20.1','forge') if '--forge' in sys.argv else ('1.20.4','fabric')
    riding='--ride' in sys.argv
    memory='--memory' in sys.argv
    hollow='--hollow' in sys.argv
    post='--post' in sys.argv
    red='--red' in sys.argv
    vision='--vision' in sys.argv
    water='--water' in sys.argv
    through='--through' in sys.argv
    burial='--burial' in sys.argv
    rivals='--rivals' in sys.argv
    shell='--shell' in sys.argv
    grove='--grove' in sys.argv
    swoop='--swoop' in sys.argv
    source=probe(release,loader)
    inc=Path(__file__).with_name('checks').joinpath('MemoryVisit.inc' if memory else 'RideVisit.inc' if riding else 'NaturalVisit.inc').read_text('utf8')
    if red:
        hoist=inc[inc.index('            case 51 -> {'):inc.index('            case 54 -> {')]
        inc=Path(__file__).with_name('checks').joinpath('RedVisit.inc').read_text('utf8').replace('            // HOIST\n',hoist)
    if hollow or post:
        inc=Path(__file__).with_name('checks').joinpath('HollowVisit.inc' if hollow else 'PostVisit.inc').read_text('utf8')
        reload=source[source.index('            case 17 -> {'):source.index('            case 20 -> {')]
        inc=inc.replace('            // RESTART\n',reload)
    if vision:
        inc=Path(__file__).with_name('checks').joinpath('VisionVisit.inc').read_text('utf8')
    if water:
        inc=Path(__file__).with_name('checks').joinpath('WaterVisit.inc').read_text('utf8')
    if through:
        inc=Path(__file__).with_name('checks').joinpath('ThroughVisit.inc').read_text('utf8')
        source=source.replace('++frame > 1600','++frame > 11500')
    if burial:
        inc=Path(__file__).with_name('checks').joinpath('BurialVisit.inc').read_text('utf8')
    if rivals:
        inc=Path(__file__).with_name('checks').joinpath('RivalVisit.inc').read_text('utf8')
        entry,hook=(('public ClientProbe() {','dev.deepwell.forge.ForgeHooks.worldTick') if loader=='forge' else
            ('@Override public void onInitializeClient() {','net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_WORLD_TICK.register'))
        assert source.count(entry)==1
        source=source.replace(entry,entry+'\n        '+hook+'(this::followContest);',1)
    if shell:
        inc=Path(__file__).with_name('checks').joinpath('ShellVisit.inc').read_text('utf8')
    if swoop:
        inc=Path(__file__).with_name('checks').joinpath('SwoopVisit.inc').read_text('utf8')
    if grove:
        inc=Path(__file__).with_name('checks').joinpath('GroveVisit.inc').read_text('utf8')
    if '--quick' in sys.argv:
        inc=inc.replace('if(++camera<labels.length)','if(false)')
    source=source[:source.index('            case 5 -> {')]+inc
    jar=driver(release,loader,'ClientProbe',source)
    run=play(release,loader,jar,timeout=2000 if through else 1200)
    summary=inspect_run(run,'client',release,loader)
    (run/'observations.json').write_text(json.dumps(summary,ensure_ascii=False,indent=2),'utf8')
    if summary['diagnostics']:raise RuntimeError(summary['diagnostics'])
    if swoop:
        frames=next((run/'proof').iterdir())
        if not any('Wild lodger hunted' in e for e in summary['events']):raise RuntimeError('No hunt')
        for label in ('high','fall','catch','rise'):
            if not (frames/('swoop-'+label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if grove:
        frames=next((run/'proof').iterdir())
        if not any('Fossil stair round trip' in e for e in summary['events']):raise RuntimeError('No dry route')
        for label in ('basket','branch','sun','moon','opening','down','home'):
            if not (frames/('grove-'+label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if shell:
        frames=next((run/'proof').iterdir())
        if not any('Shell growth synchronized' in e for e in summary['events']):raise RuntimeError('No synced growth')
        for label in ('small','1','2','3','warning','fed'):
            if not (frames/('shell-'+label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if burial:
        frames=next((run/'proof').iterdir())
        if not any('Returned by both staircases' in e for e in summary['events']):raise RuntimeError('No return')
        for label in ('start','before','after','note','exit'):
            if not (frames/('burial-'+label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if rivals:
        frames=next((run/'proof').iterdir())
        if sum('Server impact nearest=' in e for e in summary['events'])!=1:raise RuntimeError('No server contact')
        if not any('Two rivals burst their scales' in e for e in summary['events']):raise RuntimeError('No physical contest')
        for label in ('display','charge','clash','rain','separation'):
            if not (frames/('rival-'+label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if through:
        observed=summary['events']
        for action,count in [('Climbed ',7),('Descended ',7),('Single offering active',2),('coverage spent',2),
                             ('Home with',1),('All seven layers both ways',1)]:
            events=[e for e in observed if action in e]
            if len(events)!=count:raise RuntimeError(f'{action}: expected {count}, found {events}')
        print('Verified continuous shaft in both directions, separate payments and original return')
        return
    if water:
        frames=next((run/'proof').iterdir())
        if not any('Drink triggered illness' in e for e in summary['events']):raise RuntimeError('No illness')
        for label in ('sample-pool','sample-lamp','sample-drink','sample-sick'):
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        print('Tested both samples and recovered bottles')
        return
    if vision:
        frames=next((run/'proof').iterdir())
        if not any('Fault mirage passed' in e for e in summary['events']):raise RuntimeError('No mirage')
        for label in ('window','shape','falling','trailing','cleared'):
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        print('Verified transient mirage on a climb')
        return
    if red:
        frames=next((run/'proof').iterdir())
        if not any('Red whistle round trip on foot' in e for e in summary['events']):
            raise RuntimeError('Incomplete trip')
        for label in ('echo','rope','outcrop','last-brush','ore','climb','returned','sun','chart-recipe','home'):
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        print('Verified first trip and ingredients')
        return
    if post:
        frames=next((run/'proof').iterdir())
        if not any('Blocked launch, flight, save and single delivery verified' in e for e in summary['events']):
            raise RuntimeError('Incomplete delivery')
        for label in ('blocked','dispatch','letter','letter-high','received'):
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        print('Verified post and delivery')
        return
    if hollow:
        frames=next((run/'proof').iterdir())
        if not any('Hollow state survived restart and gate' in e for e in summary['events']):
            raise RuntimeError('No restoration proof')
        for label in ('before','changed','armoured','behind','home','restored'):
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        from PIL import Image, ImageChops
        with Image.open(frames/'before.png') as a, Image.open(frames/'changed.png') as b:
            # The same room, viewpoint and skin in both frames. Count opaque
            # pixels changed near the face, well away from HUD and lettering.
            x,y=a.width//2,a.height//2
            diff=ImageChops.difference(a.convert('RGB'),b.convert('RGB')).crop((x-63,y-99,x+63,y+36))
            if sum(diff.convert('L').histogram()[26:])<800:raise RuntimeError('No visible form in third person')
        print('Verified change and restoration')
        return
    if memory:
        frames=next((run/'proof').iterdir())
        if not any('[PLAYTEST] recorded 7056 pixels' in e for e in summary['events']):
            raise RuntimeError('Missing memory check')
        from PIL import Image,ImageChops
        def view(file):
            with Image.open(frames/file) as shot:
                w,h=shot.size
                return shot.convert('RGB').crop((w//2-240,h//2-120,w//2+240,h//2+120))
        first,second=view('memory-replay.png'),view('memory-return.png')
        if ImageChops.difference(first,second).getbbox() or len(first.getcolors(100000) or ())<5:
            raise RuntimeError('The recorded scene changed or was blank')
        print('Identical detail in both dimensions')
        return
    if riding:
        if not any('Telescope logged wild Inbyo' in e for e in summary['events']):
            raise RuntimeError('Missing observation through the telescope')
        if not any('White vessel. One raw beef spent' in e for e in summary['events']):
            raise RuntimeError('Missing vessel observation')
        if len([e for e in summary['events'] if 'Gondola phase=' in e])!=2:
            raise RuntimeError('Did not see two gondola trips')
        return
    if not any('physical dive steps=' in e for e in summary['events']):
        raise RuntimeError('Missing continuous descent')
    for evidence in ['verified 176 server steps','dry route ','all eight positional cues resolved']:
        if not any(evidence in e for e in summary['events']):raise RuntimeError('Missing '+evidence)
    books=sorted((run/'proof').glob('*/book-*.png'))
    if len(books)!=30 or len({f.read_bytes() for f in books})!=len(books):
        raise RuntimeError('Unrendered journal page or duplicate frame')
    print('Verified',summary['screenshots'],'real client frames')

if __name__=='__main__':
    main()

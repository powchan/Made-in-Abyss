"""Exercise real, remapped client movement and render the new travel journal."""
from pathlib import Path
import json,sys
from client_check import probe,driver,play
from verify import inspect_run
from prepare import version


def target_game():
    """Only these visits support changing the default game version."""
    import argparse
    from fetch import configs
    parser=argparse.ArgumentParser(description=__doc__,allow_abbrev=False)
    parser.add_argument('--game',choices=configs(),required=True)
    parser.add_argument('--forge',action='store_true')
    parser.add_argument('--compile',action='store_true')
    visits=parser.add_mutually_exclusive_group(required=True)
    for name in ('soup','cap','village','armor','succession','bazaar'):
        visits.add_argument('--'+name,action='store_true')
    args=parser.parse_args()
    if args.forge and not configs()[args.game]['forge']:
        parser.error('This version has no Forge build')
    return args.game


def adapt_visit(inc,game):
    if version(game)<(1,20,0):
        inc=inc.replace('player.getServerWorld()','player.getWorld()')
        inc=inc.replace('var w=p.getServerWorld();w.getChunk(feet);','var w=p.getWorld();w.getChunk(feet);')
        inc=inc.replace('pos.toCenterPos()','Vec3d.ofCenter(pos)')
    if version(game)>=(1,20,5) and 'var tag=diary.getOrCreateNbt();' in inc:
        # The test creates the same two-page signed book on both sides of
        # the 1.20.5 data component change. Keep the visible page checks.
        i=inc.index('var tag=diary.getOrCreateNbt();')
        loop=inc.index('for(var entry:new String[]{',i)
        body=inc.index('pages.add(',loop)
        end=inc.index('player.setStackInHand(Hand.MAIN_HAND,diary);',body)
        inc=(inc[:i]+'var pages=new java.util.ArrayList<net.minecraft.text.RawFilteredPair<net.minecraft.text.Text>>();\n'
             +inc[loop:body]+'''pages.add(net.minecraft.text.RawFilteredPair.of(net.minecraft.text.Text.literal(entry)));
                    }
                    diary.set(net.minecraft.component.DataComponentTypes.WRITTEN_BOOK_CONTENT,
                        new net.minecraft.component.type.WrittenBookContentComponent(
                            net.minecraft.text.RawFilteredPair.of("晚饭"),player.getName().getString(),0,pages,false));
                    '''+inc[end:])
    if version(game)>=(1,21,2):
        inc=inc.replace('feet.getZ()+.5,yaw,pitch);','feet.getZ()+.5,java.util.Set.of(),yaw,pitch,true);')
        inc=inc.replace('.getZ()+.5,0,0);','.getZ()+.5,java.util.Set.of(),0,0,true);')
    return inc


def main():
    release,loader=('1.20.1','forge') if '--forge' in sys.argv else ('1.20.4','fabric')
    if any(arg.split('=',1)[0]=='--game' for arg in sys.argv[1:]):
        release=target_game()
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
    armor='--armor' in sys.argv
    cap='--cap' in sys.argv or armor
    circuit='--circuit' in sys.argv
    tide='--tide' in sys.argv
    rescue='--rescue' in sys.argv
    village='--village' in sys.argv
    stone='--stone' in sys.argv
    lens='--lens' in sys.argv
    bath='--bath' in sys.argv
    root='--root' in sys.argv
    altar='--altar' in sys.argv
    bait='--bait' in sys.argv
    soup='--soup' in sys.argv
    beak='--beak' in sys.argv
    meadow='--meadow' in sys.argv
    grove='--grove' in sys.argv
    swoop='--swoop' in sys.argv
    succession='--succession' in sys.argv
    bazaar='--bazaar' in sys.argv
    bodies='--bodies' in sys.argv
    posts='--posts' in sys.argv
    source=probe(release,loader)
    inc=Path(__file__).with_name('checks').joinpath('MemoryVisit.inc' if memory else 'RideVisit.inc' if riding else 'NaturalVisit.inc').read_text('utf8')
    if red:
        # Move the entry compass to an empty inventory slot before equipping the red whistle.
        clear='player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);'
        if source.count(clear)!=1:raise ValueError('Cannot find kit handoff')
        source=source.replace(clear,'player.getInventory().setStack(26,player.getMainHandStack()); '+clear)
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
    if cap:
        checks=Path(__file__).with_name('checks')
        inc=(checks/'CapVisit.inc').read_text('utf8')
        if armor:
            start=inc.index('            case 15 -> {')
            end=inc.index('    private static final net.minecraft.entity.EquipmentSlot HEAD=')
            inc=inc[:start]+(checks/'ArmorVisit.inc').read_text('utf8')+inc[end:]
    if circuit:
        inc=Path(__file__).with_name('checks').joinpath('CircuitVisit.inc').read_text('utf8')
    if tide:
        inc=Path(__file__).with_name('checks').joinpath('TideVisit.inc').read_text('utf8')
    if rescue:
        inc=Path(__file__).with_name('checks').joinpath('RescueVisit.inc').read_text('utf8')
    if village:
        inc=Path(__file__).with_name('checks').joinpath('VillageVisit.inc').read_text('utf8')
    if stone:
        inc=Path(__file__).with_name('checks').joinpath('StoneVisit.inc').read_text('utf8')
    if lens:
        inc=Path(__file__).with_name('checks').joinpath('LensVisit.inc').read_text('utf8')
    if bath:
        inc=Path(__file__).with_name('checks').joinpath('BathVisit.inc').read_text('utf8')
    if root:
        inc=Path(__file__).with_name('checks').joinpath('RootVisit.inc').read_text('utf8')
    if altar:
        inc=Path(__file__).with_name('checks').joinpath('AltarVisit.inc').read_text('utf8')
    if bait:
        inc=Path(__file__).with_name('checks').joinpath('BaitVisit.inc').read_text('utf8')
    if soup:
        inc=Path(__file__).with_name('checks').joinpath('SoupVisit.inc').read_text('utf8')
    if beak:
        inc=Path(__file__).with_name('checks').joinpath('BeakVisit.inc').read_text('utf8')
    if meadow:
        inc=Path(__file__).with_name('checks').joinpath('MeadowVisit.inc').read_text('utf8')
    if succession:
        inc=Path(__file__).with_name('checks').joinpath('SuccessionVisit.inc').read_text('utf8')
        restart=source[source.index('            case 17 -> {'):source.index('            case 19 -> {')]
        restart=restart.replace('if(!ready || !world.getBlockState(gate).isOf(Content.GATE))return;', 'if(!ready || world.getRegistryKey()!=World.OVERWORLD)return;')
        inc=inc.replace('            // SAVE_AND_LOAD\n',restart)
    if bazaar:
        checks=Path(__file__).with_name('checks')
        helper=(checks/'SuccessionVisit.inc').read_text('utf8')
        source=source.replace('photo(mc,"00-compass");','photo(mc,"00-compass");server(mc,this::captureDaylight);')
        inc=(checks/'BazaarVisit.inc').read_text('utf8')+helper[helper.index('    private static void moveTo('):]
    if bodies:
        checks=Path(__file__).with_name('checks')
        helper=(checks/'SuccessionVisit.inc').read_text('utf8')
        inc=(checks/'BodiesVisit.inc').read_text('utf8')+helper[helper.index('    private static void moveTo('):]
    if posts:
        checks=Path(__file__).with_name('checks')
        helper=(checks/'SuccessionVisit.inc').read_text('utf8')
        stations=(checks/'BodiesVisit.inc').read_text('utf8')
        inc=(checks/'PostsVisit.inc').read_text('utf8')+stations[stations.index('    private void station('):stations.index('    private void glass(')]+helper[helper.index('    private static void moveTo('):]
    if '--quick' in sys.argv:
        inc=inc.replace('if(++camera<labels.length)','if(false)')
    source=source[:source.index('            case 5 -> {')]+adapt_visit(inc,release)
    jar=driver(release,loader,'ClientProbe',source)
    if '--compile' in sys.argv:
        print('Compiled',release,loader)
        return
    run=play(release,loader,jar,timeout=2000 if through else 1200)
    summary=inspect_run(run,'client',release,loader)
    (run/'observations.json').write_text(json.dumps(summary,ensure_ascii=False,indent=2),'utf8')
    if summary['diagnostics']:raise RuntimeError(summary['diagnostics'])
    if posts:
        frames=next((run/'proof').iterdir())
        if not any('Posts PASS:' in e for e in summary['events']):raise RuntimeError('Missing successful bout')
        for label in [kind+'-'+cue for kind in ('foot','pressure') for cue in ('0','1','2','go')]+['foot-finished','pressure-enter','pressure-won']:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        print('Verified sparring and pressure by keyboard on',release,loader,run)
        return
    if bodies:
        frames=next((run/'proof').iterdir())
        if not any('Bodies PASS' in e for e in summary['events']):raise RuntimeError('No restitution proof')
        for label in ['0'+str(i)+'-wish' for i in range(1,7)]+['07-training','07-practice','08-hall','09-window',
                '10-window','11-comparison','12-price','13-tailor','14-lend','15-wear','16-bound','17-repay','18-court','19-ink','20-sign','21-signed']:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        print('Verified six visual fixtures, posts and restitution on',release,loader,run)
        return
    if bazaar:
        frames=next((run/'proof').iterdir())
        if not any('Bazaar PASS' in e for e in summary['events']):raise RuntimeError('No playback proof')
        for label in ('01-gate','02-map','03-market-plan','04-artisan','05-offer','06-transfer','07-stairs','08-street','09-stand','10-cabinet','11-view','12-court','13-street-actor','15-street-actor','17-street-actor','19-street-actor','20-street-visit','21-reading','22-cartographer','23-barter','24-barter-price','25-sold','26-binder','27-diary','28-permission','29-library','30-first','31-second'):
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        print('Verified daylight, six stalls, archive and map on',release,loader,run)
        return
    if succession:
        frames=next((run/'proof').iterdir())
        if not any('Succession PASS' in e for e in summary['events']):raise RuntimeError('Missing second life')
        for label in ('01-eye','02-desires','03-vow','04-body','05-house','06-handoff','07-surface','08-reunion','09-memento','10-gift'):
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        print('Verified succession with a full restart on',release,loader,run)
        return
    if armor:
        frames=next((run/'proof').iterdir())
        names={'00-compass','lamp-dark','lamp-lit','lamp-removed','lamp-hat','armor-cap'}
        names.update(f'armor-{i}-{side}'for i in range(7)for side in ('front','back'))
        if {p.stem for p in frames.glob('*.png')}!=names:raise RuntimeError('Missing armor view')
        sets=[line for line in summary['events'] if 'in both views, 4 slots on client and server' in line]
        if len(set(sets))!=7 or summary['screenshots']!=20:raise RuntimeError('Missing armor set')
        print('Verified all 28 armor pieces and the stone lamp hat',release,loader)
        return
    if cap:
        frames=next((run/'proof').iterdir())
        if not any('Hat changed local light only' in e for e in summary['events']):raise RuntimeError('Missing cap result')
        for label in ["lamp-dark","lamp-lit","lamp-hat","lamp-removed"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if circuit:
        frames=next((run/'proof').iterdir())
        if not any('Full circuit on foot and winch' in e for e in summary['events']):raise RuntimeError('Missing circuit result')
        for label in ["quay-flags","quay-bridge","quay-top","quay-skywalk","quay-toward","quay-hill","quay-windmill","quay-sails","quay-steps","quay-door","quay-cot","quay-spray","quay-house","quay-skull","quay-falls","quay-nest","quay-car","quay-ascent","quay-ride","quay-horizon"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if tide:
        frames=next((run/'proof').iterdir())
        if not any('Walked the current' in e for e in summary['events']):raise RuntimeError('Missing tide result')
        for label in ["tide-spur","tide-dawn","tide-hanging","tide-bend","tide-shelf","tide-pocket","tide-pool","tide-across","tide-branch","tide-return","tide-join"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if rescue:
        frames=next((run/'proof').iterdir())
        if not any('healing and dispersal' in e for e in summary['events']):raise RuntimeError('Missing rescue result')
        for label in ["flock-14","flock-31","flock-55","flock-89","flock-hurt","flock-care"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if village:
        frames=next((run/'proof').iterdir())
        if not any('Village map made at scales' in e for e in summary['events']):raise RuntimeError('Missing village result')
        for label in ["sketch-scales","sketch-market","sketch-eye","sketch-inn","sketch-wheel"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if stone:
        frames=next((run/'proof').iterdir())
        if not any('Compass observed by spring' in e for e in summary['events']):raise RuntimeError('Missing stone result')
        for label in ["bank-5","bank-6","bank-8","bank-study","bank-glass","bank-9","bank-10","bank-11","bank-12","bank-13","bank-14"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if lens:
        frames=next((run/'proof').iterdir())
        if not any('Spyglass recorded distant' in e for e in summary['events']):raise RuntimeError('Missing lens result')
        for label in ["lens-wide","lens-hold","lens-logged"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if bath:
        frames=next((run/'proof').iterdir())
        if not any('Spring fish tending patient' in e for e in summary['events']):raise RuntimeError('Missing bath result')
        for label in ["bath-step-0","bath-step-1","bath-step-2","bath-step-3","bath-water","bath-health"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if root:
        frames=next((run/'proof').iterdir())
        if not any('On foot from upper tunnel' in e for e in summary['events']):raise RuntimeError('Missing root result')
        for label in ["root-turn","root-lip","root-rope","root-foot","root-nook","root-fruit","root-den","root-join"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if altar:
        frames=next((run/'proof').iterdir())
        if not any('Harvested altar crystal' in e for e in summary['events']):raise RuntimeError('Missing altar result')
        for label in ["altar-gallery","altar-full","altar-split","altar-stage-3"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if bait:
        frames=next((run/'proof').iterdir())
        if not any('Reeled one actual Hamashirama' in e for e in summary['events']):raise RuntimeError('Missing bait result')
        for label in ["fishing-hole","fishing-cast","fishing-bite","fishing-up"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if soup:
        frames=next((run/'proof').iterdir())
        if not any('Cooked fish soup' in e for e in summary['events']):raise RuntimeError('Missing soup result')
        for label in ["pot-stock","pot-miso","pot-serve","pot-smoke","pot-preserve","pan-down","pan-heat","pan-roast"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if beak:
        frames=next((run/'proof').iterdir())
        if not any('Hammerbeak returned' in e for e in summary['events']):raise RuntimeError('Missing beak result')
        for label in ["beak-offer","beak-taken","beak-nest","beak-shard","beak-down"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
    if meadow:
        frames=next((run/'proof').iterdir())
        if not any('Both clock towers, safe harvest, camp and VI false bloom' in e for e in summary['events']):raise RuntimeError('Missing meadow result')
        for label in ["meadow-throat","meadow-fork","meadow-note","meadow-last","meadow-last-near","meadow-base","meadow-later","meadow-later-near","meadow-broken","meadow-opening","meadow-flowers","meadow-pick","meadow-down","meadow-camp","meadow-case","meadow-mimic","meadow-swarm-6","meadow-swarm-15","meadow-swarm-28"]:
            if not (frames/(label+'.png')).is_file():raise RuntimeError('Missing '+label)
        return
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
        if not any('2 shards, 1 echo left' in e for e in summary['events']):
            raise RuntimeError('Missing second excavation or leftover materials')
        for label in ('echo','rope','outcrop','last-brush','second-echo','second-brush','ore','upper-ore','climb','returned','sun','spare-compass','chart-recipe','home','sun-home','sun-deep'):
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
    if len(books)!=32 or len({f.read_bytes() for f in books})!=len(books):
        raise RuntimeError('Unrendered journal page or duplicate frame')
    print('Verified',summary['screenshots'],'real client frames')

if __name__=='__main__':
    main()

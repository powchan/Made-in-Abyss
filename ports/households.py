"""Play a delivery, handoff and reunion with two independent clients.
Only the local harness's allow-listed profiles and newly generated world are used.
"""
from pathlib import Path
import argparse
import json
import shutil
import loopback as link
from save_check import inside, nbt

STEPS={
    1:(['enter','together','h-vow','h-post'],['enter','together','h-witness','h-hit','h-first','h-rest','h-deliver']),
    2:(['h-receive','h-retire'],['h-meet']),
    3:(['enter','h-reunion','h-collect'],['h-remember']),
}
def expected(n):
    return dict(zip(link.NAMES,STEPS[n]))

def compose(code,side):
    inc=(Path(__file__).with_name('checks')/('House'+side.title()+'.inc')).read_text('utf8')
    code=code.rstrip().removesuffix('}')+'\n'+inc+'}\n'
    if side=='server':
        code=code.replace('ROUND==1||ROUND==2','ROUND==1||ROUND==2||ROUND==3')
        code=code.replace('if(player==null){', 'if(player==null){if(offlineDelivery(i))continue;',1)
        return code.replace('            step(server);','            house(server);')
    code=code.replace('if(Files.exists(ROOT.resolve("done")))',
                      'if(Files.exists(ROOT.resolve("done"))||Files.exists(ROOT.resolve(NAME+".exit")))')
    tasks=sorted({s for i in STEPS for row in STEPS[i] for s in row})
    code=code.replace('{"enter","together","launch","deep","reload","pay7","rise7","pay6","rise6","return","home"}',
                      '{'+','.join(map(json.dumps,tasks))+'}')
    code=code.replace('mc.currentScreen!=null||mc.getOverlay()', '(mc.currentScreen!=null&&!(mc.currentScreen instanceof dev.deepwell.client.LedgerScreen))||mc.getOverlay()')
    return code.replace('if(!perform(mc,task))return;', 'if(!(task.startsWith("h-")?household(mc,task):perform(mc,task)))return;')

def snapshot(wd,n):
    """Keep the two player records and the village ledger from this closed test world."""
    assert wd.resolve()==wd and wd.parent==(link.CACHE/'link').resolve()
    source=inside(wd,wd/'server/isolated-abyss')
    target=inside(wd,wd/f'round-{n}')/'household'
    target.mkdir(exist_ok=False)
    players=list(inside(source,source/'playerdata').glob('*.dat'))
    assert len(players)==2
    for p in [*players,source/'data/deepwell_folio.dat']:
        path=inside(source,p)
        dest=target/path.relative_to(source)
        dest.parent.mkdir(parents=True,exist_ok=True)
        shutil.copyfile(path,dest)
        assert link.digest(dest,'sha256')==link.digest(path,'sha256')


def data(wd,n,*,live=False):
    # Use the saved NBT itself, after the JVM has exited. Markers do not
    # suffice to establish the old account and the successor are distinct.
    assert wd.resolve()==wd and wd.parent==(link.CACHE/'link').resolve()
    root=inside(wd,wd/('server/isolated-abyss' if live else f'round-{n}/household'))
    tag=nbt(root,root/'data/deepwell_folio.dat')['data']
    players=[nbt(root,p) for p in inside(root,root/'playerdata').glob('*.dat')]
    assert len(players)==2
    lives=tag['Lives']
    old=tag.get('Ancestors',[])
    jobs=tag.get('Errands',[])
    if n==1:
        first=wd/'round-1'
        assert (first/(link.NAMES[0]+'.exit')).exists()
        log=link.read_log(first,'server')
        assert log.index('[LINK] Off duty')<log.index('[LINK] Part paid')<log.index('[LINK] Debt paid')<log.index('[LINK] PASS round=1')
    assert len(lives)==1
    life=lives[0]
    one,=(p for p in players if tuple(p['UUID'])==tuple(life['Account']))
    other,=(p for p in players if tuple(p['UUID'])!=tuple(life['Account']))
    def count(p,item):
        return sum(s['Count'] for s in p['Inventory'] if s['id']==item)
    assert count(other,'deepwell:value_pearl')==0
    assert count(one,'deepwell:value_pearl')==(5 if n==3 else 0)
    if n<3:
        payment,=tag['Reparations']
        assert tuple(payment['To'])==tuple(one['UUID']) and payment['Paid']==5 and 'Owes' not in payment
    else:
        assert not tag.get('Reparations')
    assert count(other,'minecraft:iron_axe')==1 and count(one,'minecraft:iron_axe')==0
    assert all(count(p,'deepwell:cliff_silk')==0 for p in players)
    if n==1:
        assert len(old)==0 and life['Body']==5 and life['Generation']==1
        assert len(jobs)==1 and jobs[0]['Delivered'] and jobs[0]['Parcel']['id']=='deepwell:cliff_silk'
        assert one['Dimension']==other['Dimension']=='deepwell:abyss'
    else:
        assert len(old)==1 and not jobs and life['Generation']==2 and not life['Body']
        prior=old[0]
        assert life['Id']!=prior['Id'] and prior['Account']==life['Account']
        assert prior['Token']['id']=='deepwell:cliff_silk' and prior['Hat']['id']=='minecraft:golden_helmet'
        assert prior['Body']==5 and prior['Wish']==5 and prior['Name']==link.NAMES[0]
        if n==2:
            assert one['Dimension']=='minecraft:overworld' and not one['Inventory'] and not one['XpTotal']
        else:
            assert one['Dimension']==other['Dimension']=='deepwell:abyss'
            note,=tag['Treasures']
            assert note['Object']['id']=='deepwell:baracocha' and note['Shelf']==-1-prior['Seat']
            assert all(count(p,'deepwell:baracocha')==0 for p in players)
    return dict(day=n,life=life['Generation'],former=len(old),orders=len(jobs),gifts=len(tag.get('Treasures',[])),
                paid=5 if n<3 else 0,collected=5 if n==3 else 0,
                axe='courier',silk='escrow' if n==1 else 'former',folio=link.digest(root/'data/deepwell_folio.dat','sha256'))

def run(loader,*,ordered=False):
    version=link.GAMES[loader]
    info=link.identity(version,loader)
    wd,args=link.setup(info,link.drivers(version,loader,compose=compose))
    print('Household',version,loader,wd,flush=True)
    rounds=[];saves=[]
    for n in STEPS:
        rounds.append(link.play(wd,n,version,args,ordered=ordered,expected=expected(n),signoff=link.NAMES[:1] if n==1 else ()))
        snapshot(wd,n)
        saves.append(data(wd,n))
        assert saves[-1]==data(wd,n,live=True)
        print('Save',n,saves[-1],flush=True)
    assert info==link.identity(version,loader)
    for key in ('server',*link.NAMES):
        assert link.digest(wd/key/'mods'/info['filename'],'sha256')==info['sha256']
    report=dict(**info,fixture=wd.name,rounds=rounds,saves=saves,
        mode='Two clients on localhost. Real menus, compass, recognition and exchange. Position, XP and inventory fixtures. Two full restarts.')
    path=path_for(info)
    path.parent.mkdir(exist_ok=True,parents=True)
    path.write_text(json.dumps(report,indent=2)+'\n','utf8')
    print('Household verified',path,flush=True)

def path_for(info):
    path=link.path_for(info)
    return path.with_name('households-'+path.name.removeprefix('loopback-'))


def results():
    summary={}
    for loader,version in link.GAMES.items():
        info=link.identity(version,loader)
        record=json.loads(path_for(info).read_bytes())
        wd=(link.CACHE/'link'/record.pop('fixture')).resolve()
        assert wd.parent==(link.CACHE/'link').resolve() and wd.name.startswith(version+'-'+loader+'-')
        assert info=={k:record[k] for k in info}
        for key in ('server',*link.NAMES):
            assert link.digest(inside(wd,wd/key/'mods'/info['filename']),'sha256')==info['sha256']
        assert record['rounds']==[link.check_round(inside(wd,wd/f'round-{n}'),n,expected=expected(n)) for n in STEPS]
        assert record['saves']==[data(wd,n) for n in STEPS]
        assert record['saves'][-1]==data(wd,3,live=True)
        summary[loader]=record
    return summary


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--loader',choices=link.GAMES,default='fabric')
    parser.add_argument('--eula-agreed',action='store_true')
    parser.add_argument('--ordered',action='store_true',help='Forge only. Start player two after the first login.')
    args=parser.parse_args()
    if not args.eula_agreed:parser.error('Accept the Minecraft EULA before starting a local test server')
    if args.ordered and args.loader!='forge':parser.error('Use --loader forge for ordered launches')
    run(args.loader,ordered=args.ordered)
if __name__=='__main__':link.run_exclusive(main)

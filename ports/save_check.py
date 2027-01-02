"""Cross-check closed QA worlds independently of the in-game test driver.

Only read the disposable client and server worlds attached to a passed run
of the exact artifact. Do not export NBT, player IDs, world paths or logs.
"""
from __future__ import annotations
import gzip,io,math,re,struct,zlib
from fetch import CACHE,digest

MAX_BYTES=12*1024*1024
LAYERS='rim forest fault goblets sea city vortex'.split()
ABYSS='deepwell:abyss'

def decode(raw):
    """Read the uncompressed compound root used by these Java Edition versions."""
    body=io.BytesIO(raw)
    def get(n):
        assert 0<=n<=MAX_BYTES
        a=body.read(n)
        if len(a)!=n:raise EOFError('Truncated test record')
        return a
    def one(c):
        return struct.unpack('>'+c,get(struct.calcsize('>'+c)))[0]
    def size():
        n=one('i')
        assert 0<=n<2400000
        return n
    def string():
        # All fields and identifiers checked below are ASCII.
        return get(one('H')).decode('utf8','replace')
    def parse(kind,d=0):
        assert d<140
        if 1<=kind<=6:return one('bhiqfd'[kind-1])
        if kind==7:return get(size())
        if kind==8:return string()
        if kind==9:
            t=one('B')
            return [parse(t,d+1) for _ in range(size())]
        if kind==10:
            obj={}
            while (t:=one('B'))!=0:
                k=string()
                assert k not in obj
                obj[k]=parse(t,d+1)
            return obj
        if kind in (11,12):return [one('i' if kind==11 else 'q') for _ in range(size())]
        raise ValueError('Unrecognized NBT tag')
    assert one('B')==10
    string()
    decoded=parse(10)
    assert body.tell()==len(raw)
    return decoded

def inside(root,p):
    assert p.resolve()==p and p.is_relative_to(root)
    return p

def nbt(world,p):
    with gzip.open(inside(world,p),'rb') as f:
        raw=f.read(MAX_BYTES+1)
    assert len(raw)<=MAX_BYTES
    return decode(raw)

def directory(rec):
    c=rec['kind']=='client'
    assert c or rec['kind']=='server'
    root=CACHE.resolve()/('play' if c else 'dedicated')
    wd=inside(root,root/rec['profile'])
    assert wd.parent==root and wd.name.startswith(rec['game']+'-'+rec['loader']+'-')
    jar=inside(wd,wd/'mods'/rec['filename'])
    assert rec['result']=='pass' and digest(jar,'sha256')==rec['sha256']
    if c:
        p,=inside(wd,wd/'saves').glob('deepwell-play-*/level.dat')
    else:p=wd/'isolated-abyss/level.dat'
    return inside(wd,p).parent

def chunk(world,path,pos):
    """Read only the region slot at the tested coordinates, including negative chunks."""
    x,z=pos[0]//16,pos[2]//16
    f=inside(world,path/'region'/f'r.{x//32}.{z//32}.mca')
    with f.open('rb') as data:
        data.seek(4*((x&31)+(z&31)*32))
        offset=int.from_bytes(data.read(3),'big')
        sectors=int.from_bytes(data.read(1),'big')
        assert offset>=2 and sectors>0
        data.seek(offset*4096)
        length,mode=struct.unpack('>IB',data.read(5))
        assert 1<length and length+4<=4096*sectors and mode==2
        body=zlib.decompressobj()
        raw=body.decompress(data.read(length-1),MAX_BYTES+1)
        assert body.eof and len(raw)<=MAX_BYTES
    value=decode(raw)
    assert (value['xPos'],value['zPos'])==(x,z)
    return value

def block(world,path,pos):
    record=chunk(world,path,pos)
    x,y,z=pos
    section,=(s for s in record['sections'] if s['Y']==y//16)
    blocks=section['block_states']
    palette=blocks['palette']
    idx=0
    if len(palette)>1:
        bits=max(4,(len(palette)-1).bit_length())
        entry,slot=divmod((x&15)+16*(z&15)+256*(y&15),64//bits)
        idx=(blocks['data'][entry]>>(slot*bits))&((1<<bits)-1)
    tiles=[t for t in record['block_entities'] if (t['x'],t['y'],t['z'])==tuple(pos)]
    assert len(tiles)<=1
    return palette[idx],tiles[0] if tiles else None

def packed(pos):
    x,y,z=pos
    return (x<<38)|((z&0x3ffffff)<<12)|(y&0xfff)

def logged(record,label):
    event,=(s for s in record['events'] if label in s)
    match=re.search(r'\{x=(-?\d+), y=(-?\d+), z=(-?\d+)\}',event)
    if not match:raise ValueError('No coordinates for '+label)
    return [int(v) for v in match.groups()]

def settlement_studies(visitors):
    """The cook's customer never feeds a Rohana. The weaver's customer does."""
    # Match the two Visitor numbers in checks/SettlementScenario.inc even if
    # the order of the NBT list changes across processes.
    expected={1:[71],2:[70,78,95]}
    assert len(visitors)==len(expected)
    for number,slots in expected.items():
        key=(0x64457655,0x9ef54c30,0xb7d7778f,0x08a40000+number)
        person,=(v for v in visitors if tuple(x&0xffffffff for x in v['Explorer'])==key)
        bits=[0,sum(1<<(slot-64) for slot in slots)]
        assert person['Visited']==0
        assert person['Sightings']==person['Studies']==bits,(number,person['Sightings'],person['Studies'],slots)
    return {'cook_customer':expected[1],'weaver_customer':expected[2]}


def inspect_save(record):
    if not __debug__:raise RuntimeError('Enable assertions when verifying saves')
    root=directory(record)
    abyss=inside(root,root/'dimensions/deepwell/abyss')
    level=nbt(root,root/'level.dat')['Data']
    game=level['Version']['Name']
    assert game==record['game']
    settings=level['WorldGenSettings']
    assert settings['seed']==750714
    dims=settings['dimensions']
    assert set(dims)=={ABYSS,'minecraft:overworld','minecraft:the_nether','minecraft:the_end'}
    dim=dims[ABYSS]
    assert dim['type']==dim['generator']['type']==ABYSS
    biomes=dim['generator']['biome_source']
    assert biomes['type']=='deepwell:depth'
    assert biomes['strata']==['deepwell:'+k for k in LAYERS]
    routes=nbt(root,abyss/'data/deepwell_arrivals.dat')['data']
    arrivals=routes['Arrivals']
    pages=nbt(root,root/'data/deepwell_folio.dat')['data']['Pages']
    assert not arrivals and all(not page['Mail'] for page in pages)
    result={'minecraft':game,'dimensions':len(dims),'strata':biomes['strata'],
            'visits':sorted(p['Visited'] for p in pages),'pending_returns':len(arrivals)}
    if record['kind']=='client':
        player,=inside(root,root/'playerdata').glob('*.dat')
        p=nbt(root,player)
        assert p['Dimension']=='minecraft:overworld' and p['Health']>0
        page,=pages
        assert page['Explorer']==p['UUID'] and page['Visited']==127
        entry=logged(record,'[PLAYTEST] compass departure at ')
        exit_pos=logged(record,'[PLAYTEST] arrival ')
        final=logged(record,'PASS. Returned to ')
        x,y,z=entry
        assert (x,z)==(60,0) and y>=65
        assert final==[math.floor(n) for n in p['Pos']]==entry
        for height,name in [(-64,'bedrock'),(y-1,'stone'),(y,'air'),(y+1,'air')]:
            state,entity=block(root,root,[x,height,z])
            assert state['Name']=='minecraft:'+name and entity is None
        state,entity=block(root,abyss,exit_pos)
        assert state['Name']==entity['id']=='deepwell:gate'
        assert entity['Compass']==1 and 'Partner' not in entity and 'Driller' not in entity
        landing,=routes['CompassLandings']
        assert landing['Gate']==packed(exit_pos)
        result.update(compass_departure=entry,abyss_gate=exit_pos,return_block=final,
                      return_dimension=p['Dimension'],unchanged_bedrock=True,compass_landing=True)
    else:
        a,b,*visitors=sorted(pages,key=lambda p:-p['Visited'])
        assert a['Visited']==127 and b['Visited']==1 and a['Explorer']!=b['Explorer']
        # This profile sees the historical emperor (66) and slots 72..97.
        # Only 73 is an observation without a completed study.
        mask=(1<<(66-64)) | sum(1<<(i-64) for i in range(72,98))
        assert a['Studies']==[0,mask^(1<<(73-64))] and a['Sightings']==[0,mask]
        assert b['Studies']==[] and b['Sightings']==[16,0x200]
        if game=='1.20.4' and record['loader']=='fabric':
            # Two extra market visitors only exist in the settlement scenario.
            assert len(visitors)==2 and len({tuple(p['Explorer']) for p in pages})==4
            result['market_studies']=settlement_studies(visitors)
        else:assert not visitors
        trial,=nbt(root,root/'data/deepwell_halls.dat')['data']['Puzzles']
        assert trial['Player']==a['Explorer'] and trial['Vault']==1357
        assert trial['Bits']==19 and trial['End']==22000 and not trial['Solved'] and not trial['Claimed']
        anchors=[]
        # Preserve both legacy block states for old saves. These are inert
        # compatibility blocks even when the stored powered flag is true.
        for y,name,facing,powered in [(270,'deep_relay','east',False),(-96,'relay','south',True)]:
            pos=[-17,y,-18]
            state,entity=block(root,abyss,pos)
            assert state['Name']=='deepwell:'+name and entity['id']=='deepwell:relay'
            assert state['Properties']['powered']==str(powered).lower() and state['Properties']['facing']==facing
            anchors.append(dict(pos=pos,name=name,facing=facing,powered=powered))
        result.update(anchors=anchors,two_owners=True,new_journal_slots=list(range(72,98)),trial_bits=trial['Bits'],
                      trial_deadline=trial['End'],mail_collected=True)
    return result

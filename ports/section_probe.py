"""Read two approved test profiles. Export only two one-block slices, never a save.

python -X utf8 ports/section_probe.py --field-cases .cache/.../gameCases.json
The default checks the committed data and aggregate terrain measurements.
Use --export only to refresh the sample for the guide.
"""
import argparse
from base64 import b64encode
from collections import Counter
from hashlib import sha256
from itertools import groupby
import json
from pathlib import Path
import re

from bundle import ROOT, MOD_VERSION
from catalog import identity
from field_cases import SCENARIOS, from_client
from save_check import directory, chunk, nbt

TARGET = ROOT/'tools/guide/cutaway.json'
WIDTH, HEIGHT = 384, 672
AXIS = (-24,-9)
LEFT = (-208,-192)
SEED = 750714
AIR = 'minecraft:air'


def read_world(key, profile, game, loader):
    # Require a verified tour on this loader and this exact JAR. Never walk .minecraft.
    info=from_client(key,profile,SCENARIOS[key])
    row=identity(game,loader)
    assert info['file']==row['filename']
    root=directory(dict(**row,kind='client',profile=profile,result='pass'))
    level=nbt(root,root/'level.dat')['Data']
    assert level['WorldGenSettings']['seed']==SEED
    log=(root.parents[1]/'output.txt').read_text('utf8',errors='replace')
    assert any('[PLAYTEST] arrival' in t and 'well axis -24 -9' in t for t in log.splitlines())
    return root,info['sha256']


def records(root):
    # The strips intersect once. Only use chunks saved at full status.
    coords=[(x,AXIS[1]//16) for x in range(-13,11)]
    coords.extend((AXIS[0]//16,z) for z in range(-12,12) if z!=AXIS[1]//16)
    assert len(coords)==len(set(coords))==47
    for x,z in coords:
        data=chunk(root,root/'dimensions/deepwell/abyss',(16*x,0,16*z))
        assert data['Status'].split(':')[-1]=='full'
        sections={s['Y']:s['block_states'] for s in data['sections'] if -24<=s['Y']<=17}
        for y in range(-24,18):
            block=sections[y]
            palette=[b['Name'] for b in block['palette']]
            if len(palette)==1:
                names=[palette[0]]*4096
            else:
                bits=max(4,(len(palette)-1).bit_length())
                shifts=range(0,(64//bits)*bits,bits)
                mask=(1<<bits)-1
                names=[palette[(word>>shift)&mask] for word in block['data'] for shift in shifts][:4096]
            assert len(names)==4096
            yield (x,y,z),names


def families(a,b):
    """Keep raw differences, and describe their scope without normalizing them away."""
    left,right=(x.removeprefix('minecraft:') for x in (a,b))
    if {left,right}=={'short_grass','grass'}:return 'grass_id'
    if {left,right}<={'dirt','grass_block'}:return 'dirt_and_grass'
    if {left,right}<={'air','cave_vines','cave_vines_plant'}:return 'cave_vines'
    if {left,right}=={'air','red_mushroom'}:return 'red_mushroom'
    if {left,right}=={'air','snow'}:return 'snow_layer'
    copper=r'(?:weathered_|oxidized_|exposed_)?(cut_copper(?:_slab)?|copper)'
    m,n=re.fullmatch(copper,left),re.fullmatch(copper,right)
    if m and n and m[1]==n[1]:return 'copper'
    raise ValueError('Unclassified block difference, review the two saves: '+a+' vs '+b)


def encode(names,index):
    pairs=bytearray()
    assert len(names)==WIDTH*HEIGHT and None not in names
    for name,group in groupby(names):
        length=sum(1 for _ in group)
        while length>0:
            count=min(256,length)
            pairs.extend([count-1,index[name]])
            length-=count
    return b64encode(pairs).decode('ascii')


def column_counts(names,index):
    ids=names[index::WIDTH]
    assert len(ids)==HEIGHT
    sky=next((i for i,k in enumerate(ids) if k!=AIR),HEIGHT)
    return [sky,ids.count(AIR)]


def sample(path):
    inputs=json.loads(path.read_bytes())
    main,fabric=read_world('walk',inputs['walk'],'1.20.4','fabric')
    match,forge=read_world('walk_forge',inputs['walk_forge'],'1.20.1','forge')
    result=[[None]*(HEIGHT*WIDTH) for _ in range(2)]
    material=Counter()
    checked=0
    for (xyz,first),(coord,other) in zip(records(main),records(match),strict=True):
        assert xyz==coord
        checked+=len(first)
        if first!=other:
            for a,b in zip(first,other):
                if a!=b:material[families(a,b)]+=1
        x,y,z=xyz
        for ly in range(16):
            row=287-y*16-ly
            offset=ly*256
            if z==AXIS[1]//16:
                start=row*WIDTH+x*16-LEFT[0]
                src=offset+16*(AXIS[1]&15)
                result[0][start:start+16]=first[src:src+16]
            if x==AXIS[0]//16:
                start=row*WIDTH+z*16-LEFT[1]
                src=offset+(AXIS[0]&15)
                result[1][start:start+16]=first[src:src+256:16]
    assert checked==47*256*HEIGHT
    palette=sorted(set(result[0])|set(result[1]))
    assert len(palette)<256 and all(re.fullmatch(r'(minecraft|deepwell):[a-z0-9_]+',k) for k in palette)
    index={name:i for i,name in enumerate(palette)}
    controls=[]
    for i,layer in enumerate(result):
        centre=AXIS[i]-LEFT[i]
        checks=[column_counts(layer,centre+delta) for delta in (-176,0,176)]
        assert checks[1]==[665,665] and max(checks[j][0] for j in (0,2))<96,checks
        controls.append(checks)
    assert result[0][AXIS[0]-LEFT[0]::WIDTH]==result[1][AXIS[1]-LEFT[1]::WIDTH]
    report=dict(width=WIDTH,height=HEIGHT,axis=AXIS,left=LEFT,top=287,seed=SEED,version=MOD_VERSION,
                fabric=fabric,forge=forge,checked=checked,differences=dict(sorted(material.items())),columns=controls,
                palette=palette,sections=[encode(row,index)for row in result])
    print('Full chunks',47,'positions',checked,'differences',material)
    print('From the sky and total air, west to east, then north to south',controls)
    return (json.dumps(report,ensure_ascii=False,separators=(',',':'))+'\n').encode('utf8')


def verification(path):
    """Re-read both saves, check the published sample and return a compact summary."""
    data=sample(path)
    if data!=TARGET.read_bytes().replace(b'\r\n',b'\n'):
        raise ValueError('The guide slice is different from the selected world')
    obj=json.loads(data)
    return dict(seed=SEED,axis_xz=AXIS,top=287,bottom=-384,
                profiles={'1.20.4-fabric':obj['fabric'],'1.20.1-forge':obj['forge']},
                sampled_chunks=47,block_ids_checked=obj['checked'],differences=obj['differences'],
                different_ids=sum(obj['differences'].values()),
                air_columns={direction:dict(consecutive_from_top=first,total=total)
                             for direction,(first,total) in zip(
                        ('west_176','axis','east_176','north_176','south_176'),
                        obj['columns'][0]+obj['columns'][1][::2],strict=True)},
                display_source='1.20.4-fabric',planes=['Z=-9','X=-24'],
                width=WIDTH,height=HEIGHT,guide_data_sha256_lf=sha256(data).hexdigest())


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--field-cases',required=True,type=Path)
    parser.add_argument('--export',action='store_true')
    options=parser.parse_args()
    if not __debug__:parser.error('Assertions are required')
    if options.export:
        out=sample(options.field_cases)
        TARGET.write_bytes(out)
        print(TARGET.name,len(out),sha256(out).hexdigest())
    else:
        print(json.dumps(verification(options.field_cases),indent=2))

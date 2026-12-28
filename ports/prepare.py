"""Version-specific adapters. Keep content, IDs and game rules in the shared sources."""
from pathlib import Path
import re
from fetch import ROOT

HERE=Path(__file__).resolve().parent

def version(v):
    return (tuple(int(x) for x in v.split('.'))+(0,0))[:3]

def needs_registry_preparation(v,loader):
    # These Fabric builds share the same configuration packet and lookup cache.
    return loader=='fabric' and (1,20,2)<=version(v)<=(1,20,4)

def shared(path,text,v,loader):
    name=path.stem
    release=version(v)
    if release < (1,20,3):
        if name in ('Hunter','Resident'):
            # These releases predate the can_breathe_under_water entity tag.
            # Mirror the swimmers and shore species in the resource generator.
            text=text[:text.rfind('}')]+'''    @Override public boolean canBreatheInWater() {
        return kind().swimmer || switch(kind().data.rig()) {
            case "jelly", "whale", "otter", "turtle", "seal" -> true;
            default -> super.canBreatheInWater();
        };
    }
}
'''
        if '/block/' in path.as_posix() or '/explore/' in path.as_posix() or '/depth/' in path.as_posix():
            text=re.sub(r'(?m)^.*?MapCodec<.*?getCodec\(\)\s*\{[^}]*\}\n?', '',text)
            text=re.sub(r'(?m)^.*?MapCodec<.*?=\s*createCodec\(.*?;\n','',text)
        text=text.replace('SHORT_GRASS','GRASS')
        if release < (1,20,2):
            text=text.replace('isFertilizable(WorldView w,BlockPos p,BlockState s)',
                'isFertilizable(WorldView w,BlockPos p,BlockState s,boolean client)')
        if name=='Band':
            text=text.replace('new FenceGateBlock(WoodType.OAK,wood)','new FenceGateBlock(wood,WoodType.OAK)')
            for block in ['Door','Trapdoor']:
                typ=block.upper()
                text=text.replace(f'new {block}Block(BlockSetType.OAK,copy(Blocks.OAK_{typ}))',
                                  f'new {block}Block(copy(Blocks.OAK_{typ}),BlockSetType.OAK)')
            text=text.replace('new ButtonBlock(BlockSetType.OAK,30,copy(Blocks.OAK_BUTTON))',
                              'new ButtonBlock(copy(Blocks.OAK_BUTTON),BlockSetType.OAK,30,true)')
            text=text.replace('new PressurePlateBlock(BlockSetType.OAK,copy(Blocks.OAK_PRESSURE_PLATE))',
                              'new PressurePlateBlock(PressurePlateBlock.ActivationRule.EVERYTHING,copy(Blocks.OAK_PRESSURE_PLATE),BlockSetType.OAK)')
    if release < (1,20,2):
        text=text.replace('mc.getDebugHud().shouldShowDebugHud()', 'mc.options.debugEnabled')
        if name in ('JournalScreen','Notebook'):
            text=text.replace('double hx,double vy','double vy')
            text=re.sub(r'renderBackground\(DrawContext d,int mx,int my,float \w+\)','renderBackground(DrawContext d)',text)
            text=re.sub(r'super.renderBackground\(d,mx,my,\w+\);','super.renderBackground(d);',text)
            text=text.replace('super.render(d,mx,my,','renderBackground(d);\n        super.render(d,mx,my,')
            text=text.replace('InventoryScreen.drawEntity(d,x+128,y+42,x+223,y+121,size,.015f,mx,my,model);',
                'InventoryScreen.drawEntity(d,x+175,y+115,size,x+175-mx,y+75-my,model);')
        if name in ('ReturnLedger','Folio','TrialLedger'):
            text=re.sub(r'(?m)^.*?private static final Type<.*?\n','',text)
            text=text.replace('getOrCreate(TYPE,',f'getOrCreate({name}::read,{name}::new,')
    if (release==(1,20,2) or (release==(1,20,3) and loader=='forge')) and name in ('ReturnLedger','Folio','TrialLedger'):
        # 1.20.2 and Forge 49.0.2 dereference the fixer even for same-version saves.
        # The vanilla command storage schema is an opaque NBT payload.
        text=re.sub(r'::read,\s*null\)', '::read,net.minecraft.datafixer.DataFixTypes.SAVED_DATA_COMMAND_STORAGE)',text)
    if release<(1,20,0):
        import legacy
        text=legacy.adapt(name,text,release,loader)
    if release>=(1,20,5):
        import modern
        text=modern.adapt(name,text,release,loader)
    if release>=(1,21,2):
        import evolution
        text=evolution.adapt(name,text,release,loader)
    return text

def java_sources(v,loader):
    base=ROOT/'src/main/java'
    sources={p.relative_to(base):p.read_text('utf8') for p in sorted(base.rglob('*.java'))}
    if loader=='forge':
        import forge_sources
        sources.update(forge_sources.all_sources())
    for file,text in sources.items():
        if file.stem=='RegistryPreparation' and not needs_registry_preparation(v,loader):continue
        if loader=='forge': text=forge_sources.adapt(file,text,version(v))
        yield file,shared(file,text,v,loader)
    if version(v)>=(1,20,5):
        import modern
        for file,text in modern.sources(loader):
            if version(v)>=(1,21,2):
                import evolution
                text=evolution.adapt(file.stem,text,version(v),loader)
            yield file,text

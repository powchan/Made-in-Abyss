"""Apply public method entries declared by the installed Fabric API to the compiler jar."""
import io,zipfile,re
from pathlib import Path
from fetch import api_distribution,configs,local,common_coordinates
from toolchain import launch,classpath

def widened(v,game,path):
    cfg=configs()[v]
    api=api_distribution(v)
    out=game.with_name('fabric-compile.jar')
    if out.exists() and out.stat().st_mtime>max(game.stat().st_mtime,api.stat().st_mtime,Path(__file__).stat().st_mtime):return out
    entries=set()
    classes=set()
    with zipfile.ZipFile(api) as z:
        for n in z.namelist():
            if not n.endswith('.jar'):continue
            with zipfile.ZipFile(io.BytesIO(z.read(n))) as child:
                for key in child.namelist():
                    if not key.endswith(('.accesswidener','.classtweaker')): continue
                    for line in child.read(key).decode().splitlines():
                        fields=line.split('#',1)[0].split()
                        if fields[:2]==['transitive-accessible','method']:
                            entries.add(tuple(fields[2:5]))
                        elif fields[:2]==['transitive-accessible','class']:
                            classes.add(fields[2])
    cls={}
    methods={}
    with path.open(encoding='utf8') as lines:
        for line in lines:
            if line.startswith('c\t'):
                _,_,owner,named,*_=line.rstrip().split('\t')
                cls[owner]=named
            elif line.startswith('\tm\t'):
                _,_,_,_,inter,named,*_=line.rstrip().split('\t')
                methods[owner,inter]=named
    aw=out.parent/'access.list'
    with aw.open('w',encoding='utf8') as f:
        for owner in sorted(classes): print(cls.get(owner,owner),file=f)
        for owner,n,desc in sorted(entries):
            remap=re.sub(r'L([^;]+);',lambda m:'L'+cls.get(m[1],m[1])+';',desc)
            print(cls.get(owner,owner),methods.get((owner,n),n),remap,file=f)
    temp=out.with_suffix('.tmp')
    launch(cfg['java'],['-cp',classpath(local(c) for _,c in common_coordinates()),
           Path(__file__).with_name('FabricAccess.java'),aw,game,temp],cwd=out.parent)
    temp.replace(out)
    return out

def forge_widened(v,game,path):
    cfg=configs()[v]
    at=Path(__file__).parent/'forge/META-INF/accesstransformer.cfg'
    api=local(f"net.minecraftforge:forge:{v}-{cfg['forge']}:universal")
    dest=game.with_name('forge-compile.jar')
    if dest.exists() and dest.stat().st_mtime>max(x.stat().st_mtime for x in [game,api,at,Path(__file__)]):
        return dest
    with zipfile.ZipFile(api) as z:
        text=z.read('META-INF/accesstransformer.cfg').decode()+'\n'+at.read_text()
    if cfg['java']>=21: text=text.replace('m_53444_(', 'setFlammable(')
    entries=[]
    cls={}
    methods={}
    with path.open(encoding='utf8') as lines:
        for line in lines:
            if line.startswith('c\t'):
                _,_,_,named,owner=line.rstrip().split('\t')
                cls[owner]=named
            elif line.startswith('\tm\t'):
                _,_,_,_,_,named,srg=line.rstrip().split('\t')
                methods[owner,srg]=named
    for line in text.splitlines():
        parts=line.split('#',1)[0].split()
        if not parts or not parts[0].startswith('public') or len(parts)<2: continue
        owner=parts[1].replace('.','/')
        name=cls.get(owner,owner)
        if len(parts)==2:
            entries.append(name)
        elif '(' in parts[2]:
            member,sep,desc=parts[2].partition('(')
            mapped=re.sub(r'L([^;]+);',lambda m:'L'+cls.get(m[1],m[1])+';',sep+desc)
            entries.append(' '.join([name,methods.get((owner,member),member),mapped]))
    if v=='1.21':entries.append('net/minecraft/client/gui/hud/InGameHud field layeredDrawer')
    table=dest.parent/'access.list'
    table.write_text('\n'.join(entries)+'\n','utf8')
    temp=dest.with_suffix('.tmp')
    launch(cfg['java'],['-cp',classpath(local(c) for _,c in common_coordinates()),
           Path(__file__).with_name('FabricAccess.java'),table,game,temp],cwd=dest.parent)
    temp.replace(dest)
    return dest

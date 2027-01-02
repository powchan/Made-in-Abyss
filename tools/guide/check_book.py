"""Check text, navigation and fonts in the final printable booklet."""
from pathlib import Path
import sys

from pypdf import PdfReader

ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'tools'))
from landmark_guide import DEST, VERSION, TAG, RELICS, LANG

def check():
    file=ROOT/'output/pdf'/f'Made-in-Abyss-{VERSION}-Guide.pdf'
    assert file.read_bytes()==(DEST/'入门手册.pdf').read_bytes()
    doc=PdfReader(file)
    assert len(doc.pages)==40 and VERSION in doc.metadata.title
    assert [doc.get_destination_page_number(target) for target in doc.outline]==list(range(40))
    numbers={page.indirect_reference.idnum:i+1 for i,page in enumerate(doc.pages)}
    alltext=[]
    links=[]
    external=[]
    fonts=set()
    for no,page in enumerate(doc.pages,1):
        words=page.extract_text()
        assert '来自深渊' in words and VERSION in words and '\ufffd' not in words
        alltext.append(''.join(words.split()))
        for a in page.get('/Annots',[]):
            obj=a.get_object()
            assert obj.get('/Subtype')=='/Link'
            x,y,r,t=obj['/Rect']
            assert 0<=x<r<=page.mediabox.width and 0<=y<t<=page.mediabox.height
            if '/Dest' in obj:
                links.append((no,numbers[obj['/Dest'][0].idnum]))
            else:
                external.append(obj['/A']['/URI'])
        for ref in page['/Resources']['/Font'].values():
            font=ref.get_object()
            if font['/BaseFont']=='/Helvetica':continue
            assert '/ToUnicode' in font
            assert '/FontFile2' in font['/FontDescriptor']
            fonts.add(font['/BaseFont'])
    assert all((2,i) in links for i in range(3,21))
    assert all((i,2) in links for i in range(3,41))
    assert all((20,i) in links and (i,20) in links for i in range(21,41))
    assert (2,40) in links and (17,18) in links and (18,17) in links
    assert TAG=='https://github.com/powchan/Made-in-Abyss/releases/latest' and len(external)==3
    assert set(external)=={TAG,'https://powchan.github.io/made-in-abyss/wiki/'}
    assert all(LANG['item.deepwell.'+k] in alltext[17] for k in RELICS)
    for n,word in ((3,'祈祷陶片'),(5,'太阳玉'),(10,'净棘兰'),(11,'命响之石'),(12,'44格'),(14,'价值珠'),(15,'龙鬃螺鸩'),(15,'钟塔'),(15,'永伪虫'),
                   (16,'观测崖'),(17,'Y=-288'),(17,'Y=-192'),(17,'成骸'),(19,'传报船'),(21,'星见之丘'),
                   (22,'石之方舟'),(23,'锤嘴鸟'),(24,'莉可汤'),(25,'鱼肝'),(26,'镜片'),(27,'蔷子果'),
                   (28,'温泉'),(29,'祭祀场'),(30,'手绘图'),(31,'敷料'),(32,'原生矿层'),(33,'栈铃'),(34,'潜尺'),
                   (35,'半页'),(36,'绕线'),(37,'这一生'),(38,'卧茧'),(39,'交接下一代'),(40,'Fabric')):
        assert word in alltext[n-1],(n,word)
    for n, label in zip((6,8,9,10,11,14,16),('跪祷拓片','逆树拓片','断桅拓片','巨杯拓片','吊舱拓片','价值拓片','观测崖拓片')):
        assert label in alltext[n-1],(n,label)
    print(len(doc.pages),'pages,',len(links),'internal links,',len(external),'external links,',
          len(fonts),'embedded font subsets,',len("".join(alltext)),'non-space characters')
if __name__=='__main__':check()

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
    assert len(doc.pages)==20 and VERSION in doc.metadata.title
    assert [doc.get_destination_page_number(target) for target in doc.outline]==list(range(20))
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
    assert all((i,2) in links for i in range(3,21))
    assert (17,18) in links and (18,17) in links
    assert TAG=='https://github.com/powchan/Made-in-Abyss/releases/latest' and len(external)==3
    assert set(external)=={TAG,'https://powchan.github.io/made-in-abyss/wiki/'}
    assert all(LANG['item.deepwell.'+k] in alltext[17] for k in RELICS)
    for n,word in ((3,'祈祷陶片'),(5,'太阳玉'),(10,'净棘兰'),(11,'命响之石'),(12,'44格'),(14,'价值珠'),(15,'龙鬃螺鸩'),
                   (16,'观测崖'),(17,'Y-288'),(17,'Y-192'),(19,'传报船')):
        assert word in alltext[n-1],(n,word)
    print(len(doc.pages),'pages,',len(links),'internal links,',len(external),'external links,',
          len(fonts),'embedded font subsets,',len("".join(alltext)),'non-space characters')
if __name__=='__main__':check()

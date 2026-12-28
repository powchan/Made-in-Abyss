"""Generate local static font instances for the field booklet. Font files stay out of Git."""
import argparse
from pathlib import Path
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

ROOT=Path(__file__).resolve().parents[2]
FONTS=ROOT/'tmp/pdfs/fonts'
if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source',default=Path('C:/Windows/Fonts'),type=Path)
    args=parser.parse_args()
    FONTS.mkdir(exist_ok=True,parents=True)
    for family,weight,stem in [('Sans',420,'body'),('Sans',680,'bold'),('Serif',710,'title')]:
        name='Noto'+family+'SC-VF.ttf'
        font=TTFont(args.source/name)
        if font['OS/2'].fsType!=0 or 'glyf' not in font:
            raise ValueError('Use the free Noto SC variable TTF')
        instantiateVariableFont(font,{'wght':weight},inplace=True,optimize=False)
        for key in (1,4,6):
            font['name'].setName('Noto'+family+'SC-W'+str(weight),key,3,1,0x409)
        font.save(FONTS/(stem+'.ttf'))
        print(name,weight,len(font.getBestCmap()),flush=True)

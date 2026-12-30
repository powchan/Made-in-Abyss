"""Read every page in a disposable remapped client, measure real fonts and exercise the route buttons."""
from pathlib import Path
from hashlib import sha256
from client_check import probe, driver, play
import sys,re

def check(language,jar,v,loader):
    from PIL import Image
    run=play(v,loader,jar,language=language)
    proof=next((run/'proof').iterdir())
    def digest(f):
        with Image.open(f) as im:
            W,H=im.size
            # The panorama moves outside the page. Measure only the opaque paper.
            return sha256(im.crop((W//2-298,H//2-224,W//2+298,H//2+218)).tobytes()).hexdigest()
    pages=[digest(f) for f in sorted(proof.glob('guide-*.png'))]
    print('Pages',language, len(pages),'unique',len(set(pages)))
    err=[l for l in (run/'output.txt').read_text('utf8','replace').splitlines() if '[PLAYTEST] SIZE ' in l]
    for line in err:print(line)
    if len(pages)!=44 or len(set(pages))!=44 or digest(proof/'jump-sea.png')!=pages[35]:err.append('Incorrect navigation, screen or page count')
    with Image.open(proof/'guide-19.png') as im:
        W,H=im.size
        for i in range(7):
            x=W//2-306+500
            y=H//2-234+108+42*i
            # Header text can still be visible if a later fill has covered
            # the body of the button. Check the dark border as well.
            button=im.crop((x,y,x+90,y+34)).convert('L')
            dark=sum(button.histogram()[:65])
            if dark<260:err.append(f'Faint or obscured button {i+1}: {dark}')
    return err

if __name__=='__main__':
    v,loader='1.20.4','fabric'
    source=probe(v,loader)
    source=source[:source.index('    protected void step(MinecraftClient mc)')]+Path(__file__).with_name('checks').joinpath('GuideVisit.inc').read_text('utf8')
    jar=driver(v,loader,'ClientProbe',source)
    errors=[]
    for lang in sys.argv[1:] or ('zh_cn','en_us'):
        errors.extend(check(lang,jar,v,loader))
    if errors:raise RuntimeError(f'{len(errors)} handbook layout failures: {errors[-1]}')

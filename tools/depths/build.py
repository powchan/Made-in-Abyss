import bands as B
from makers import finish,lang
from natural import natural
import animals
import halls
import gear
import journal
journal.intro()
halls.intro()
animals.text()
catalog=[]
for i,k in enumerate(B.keys):
    band={'id':k,'colors':list(B.colors[i]),'blocks':{},'items':{},'animals':[]}
    natural(i,band)
    animals.populate(i,band)
    halls.add(i,band)
    gear.add(i,band)
    catalog.append(band)
    lang('itemGroup.deepwell.'+k,'来自深渊 · '+B.epithet[i][0],'Made in Abyss · '+B.epithet[i][1])
finish(catalog)
print(sum(len(b['blocks']) for b in catalog),'blocks,',sum(len(b['items']) for b in catalog),'items')

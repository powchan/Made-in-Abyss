"""The packing list uses the guide's real 3x3 and shapeless recipe data."""
from collections import Counter

GROUPS = (
    ('star_compass', 'field_meter', 'red_whistle', 'appraisal_bench', 'field_brush'),
    ('ruin_chart',),
    ('blue_whistle', 'moon_whistle', 'black_whistle'),
)
GATHER = {'祈祷陶片': 1, '鸣纹碎片': 1, '软绒': 2, '断崖丝': 3, '日轮棱晶': 4, '骸海盐': 5}
VANILLA = ('钻石', '指南针', '铁锭', '铜锭', '红石粉', '玻璃', '线', '任意木板', '羽毛', '木棍', '纸', '紫水晶碎片')


def build(recipes):
    """Net consumption in crafting order. A whistle becomes the next one."""
    result=[]
    for stop in range(len(GROUPS)):
        for flags in range(8):
            need=Counter()
            ready=Counter()
            for stage in GROUPS[:stop+1]:
                for key in stage:
                    if key=='field_brush' and flags & 1:
                        continue
                    if key=='appraisal_bench' and flags & 2:
                        continue
                    output,_,count,cells,_=recipes[key]
                    for item in filter(None,cells):
                        if ready[item]:
                            ready[item]-=1
                        else:
                            need[item]+=1
                    ready[output]+=count
            # The table consumed in the bench is in addition to the one
            # on which the player is assembling the supplies.
            need['任意木板']+=4*need.pop('工作台',0)
            if flags & 4:
                number=need.pop('指南针')
                need['铁锭']+=4*number
                need['红石粉']+=number
            if set(need).difference(VANILLA,GATHER):
                raise ValueError(f'Unexpected packing materials: {need}')
            if stop==2 and (ready['黑笛']!=1 or any(ready[k] for k in ('赤笛','苍笛','月笛'))):
                raise ValueError('Review the upgraded whistle path')
            result.append(dict(home=[[n,need[n]] for n in VANILLA if need[n]],
                               finds=[[n,need[n],i] for n,i in GATHER.items() if need[n]]))
    return result

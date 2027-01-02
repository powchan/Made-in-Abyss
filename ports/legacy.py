"""Adapters for pre-1.20 rendering, creative tabs, materials and archaeology."""
from __future__ import annotations
import re

def drawing(name,s,version):
    if 'DrawContext' not in s: return s
    s=s.replace('net.minecraft.client.gui.DrawContext','net.minecraft.client.util.math.MatrixStack')
    s=s.replace('DrawContext','MatrixStack').replace('event.getGuiGraphics()','event.getPoseStack()')
    s=s.replace('d.getMatrices()','d')
    if name=='CompassView':
        s=s.replace('d.drawTexture(PLATE,','com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0,PLATE); net.minecraft.client.gui.DrawableHelper.drawTexture(d,')
    if name=='VillageSheet':
        s=s.replace('d.drawTexture(SHEET,l,t,0f,0f,W,H,W,H);',
            'com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0,SHEET); net.minecraft.client.gui.DrawableHelper.drawTexture(d,l,t,0f,0f,W,H,W,H);')
    s=re.sub(r'\b(d|draw)\.drawText\((\w+),([^;]+?),\s*false\)',r'\2.draw(\1,\3)',s)
    s=re.sub(r'\b(d|draw)\.(fill|drawBorder)\(',r'net.minecraft.client.gui.DrawableHelper.\2(\1,',s)
    s=s.replace('d.drawItemTooltip(textRenderer,','renderTooltip(d,')
    s=s.replace('d.drawItem(','client.getItemRenderer().renderInGuiWithOverrides(d,')
    return s

def creative(name,s,version,loader):
    if version<(1,19,3):return old_tab(name,s,loader)
    if name in ('Content','Band'):
        def tab(m):
            key,chain=m.groups()
            if loader=='fabric':
                return 'FabricItemGroup.builder('+key+')'+chain+'.build();'
            return 'ForgeContent.tab('+key+', builder -> builder'+chain+');'
        s,count=re.subn(r'(?:ForgeContent|Registry)\.register\(Registries\.ITEM_GROUP,\s*(id\("[a-z]+"\)),\s*(?:[.\w]+)\.builder\(\)(.*?)\.build\(\)\);',tab,s,flags=re.S)
        if not count:raise ValueError('Cannot find tab: '+name)
    if name=='ForgeContent':
        s=s.replace('    private static boolean prepared;', '''    private static final List<Consumer<net.minecraftforge.event.CreativeModeTabEvent.Register>> TABS=new ArrayList<>();
    public static void tab(Identifier id,Consumer<net.minecraft.item.ItemGroup.Builder> contents) {
        TABS.add(e->e.registerCreativeModeTab(id,contents));
    }
    private static void tabs(net.minecraftforge.event.CreativeModeTabEvent.Register e) {
        TABS.forEach(tab->tab.accept(e));
    }
    private static boolean prepared;''')
        s=s.replace('        bus.addListener(ForgeContent::onRegister);','        bus.addListener(ForgeContent::tabs);\n        bus.addListener(ForgeContent::onRegister);')
    return s

def old_fabric(name,s,version):
    # 0.58.x inserts getName() verbatim after textures/models/armor/.
    # A colon there is an invalid Identifier. See the aliases in bundle.py.
    if name=='Gear':
        old='return Deepwell.ID+":"+skin;'
        if s.count(old)!=1:raise ValueError('Check legacy Fabric armor material')
        s=s.replace(old,'return Deepwell.ID+"_"+skin;')
    # 1.19.x before 0.59 has the Mob builder and no AFTER_DEATH callback.
    s=s.replace('BlockEntityRendererFactories.register(', 'net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(')
    s=re.sub(r'new (AxeItem|PickaxeItem)\(this,([^;]+),settings\);',r'new \1(this,\2,settings){};',s)
    if name=='FieldJournal':
        s=s.replace('import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;','')
        s=re.sub(r'        ServerLivingEntityEvents.AFTER_DEATH.register\(.*?\n        }\);','',s,flags=re.S)
    if name in ('CarapaceEntity','Hunter'):
        s=s[:s.rfind('}')]+'''
    @Override public void onDeath(net.minecraft.entity.damage.DamageSource source) {
        boolean first=!isRemoved()&&!dead;
        super.onDeath(source);
        if(first && dead && source.getAttacker() instanceof net.minecraft.server.network.ServerPlayerEntity player)
            dev.deepwell.wild.FieldJournal.study(player,this);
    }
}
'''
    if name in ('Fauna','Species'):
        conditions=[]
        def remember(m):
            conditions.append(m[1])
            return ''
        s=re.sub(r'        (?:if \(type != EMPEROR\) )?SpawnRestriction\.register\((?:type|LEAFEAR),([^;]+)\);',remember,s)
        if name=='Fauna':
            beast,leaf=conditions
            s=s.replace('FabricEntityTypeBuilder.create(SpawnGroup.CREATURE,LeafearEntity::new)',
                        'FabricEntityTypeBuilder.<LeafearEntity>createMob().spawnGroup(SpawnGroup.CREATURE).entityFactory(LeafearEntity::new).spawnRestriction('+leaf+')')
            s=s.replace('return register(name,FabricEntityTypeBuilder.create(SpawnGroup.MONSTER,CarapaceEntity::new)',
                '''var builder=FabricEntityTypeBuilder.<CarapaceEntity>createMob().spawnGroup(SpawnGroup.MONSTER).entityFactory(CarapaceEntity::new);
        if(!name.equals("abyss_emperor"))builder.spawnRestriction('''+beast+''');
        return register(name,builder''')
        else:
            def builder(m):
                mob=m[1]
                return 'FabricEntityTypeBuilder.<'+mob+'>createMob().spawnGroup(group).entityFactory('+mob+'::new).spawnRestriction('+conditions[0].replace('Deepwell.inside','!boss&&Deepwell.inside')+')'
            s=re.sub(r'FabricEntityTypeBuilder.create\(group,(Hunter|Resident|ShellLizard)::new\)',builder,s)
    return s

def adapt(name,s,version,loader):
    if name=='ChoiceBoard' and version<(1,19,3):s=s.replace('ItemStack quickMove(','ItemStack transferSlot(')
    if version<(1,19,2) and loader=='fabric':
        s=old_fabric(name,s,version)
    s=drawing(name,s,version)
    s=creative(name,s,version,loader)
    s=s.replace('BLOCK_AMETHYST_BLOCK_RESONATE','BLOCK_AMETHYST_BLOCK_CHIME')
    s=s.replace('SUSPICIOUS_GRAVEL','GRAVEL').replace('ITEM_BRUSH_BRUSHING_GRAVEL','BLOCK_GRAVEL_HIT')
    s=s.replace('.getServerWorld()', '.getWorld()')
    s=s.replace('source.isOf(DamageTypes.GENERIC_KILL) || ','')
    if version<(1,19,2) and name=='ForgeContent':
        s=re.sub(r'(?m)^import .*\.SpawnPlacementRegisterEvent;\n', '',s)
        s=s.replace('List<Consumer<SpawnPlacementRegisterEvent>>','List<Runnable>')
        s=s.replace('        bus.addListener(ForgeContent::spawns);','')
        s=s.replace('<T extends Entity> void addSpawn','<T extends net.minecraft.entity.mob.MobEntity> void addSpawn')
        s=s.replace('SPAWNS.add(e->e.register(type,where,map,test,SpawnPlacementRegisterEvent.Operation.REPLACE));',
                    'SPAWNS.add(()->SpawnRestriction.register(type,where,map,test));')
        s=re.sub(r'    private static void spawns\(SpawnPlacementRegisterEvent e\).*?\n    }\n', '',s,flags=re.S)
        s=s.replace('            FIRE.clear();','            FIRE.clear();\n            SPAWNS.forEach(Runnable::run);\n            SPAWNS.clear();')
    if name=='Catalog':
        s=s.replace('Settings.create().strength(.35f)','Settings.of(net.minecraft.block.Material.DECORATION).strength(.35f)')
        s=s.replace('Settings.create().noCollision().nonOpaque().replaceable()', 'Settings.of(net.minecraft.block.Material.REPLACEABLE_PLANT).noCollision().nonOpaque()')
        s=s.replace('Settings.create().nonOpaque().noCollision().breakInstantly()', 'Settings.of(net.minecraft.block.Material.PLANT).nonOpaque().noCollision().breakInstantly()')
    # The legacy engine stores piston behavior on the material.
    blocked='Settings.of(new net.minecraft.block.Material(net.minecraft.block.MapColor.STONE_GRAY,false,true,true,true,false,false,PistonBehavior.BLOCK))'
    s=s.replace('Settings.copy(Blocks.STONE_BRICKS).pistonBehavior(PistonBehavior.BLOCK)',blocked)
    s=s.replace('Settings.create()',blocked)
    s=re.sub(r'\.pistonBehavior\(PistonBehavior\.(?:DESTROY|BLOCK)\)','',s)
    if version<(1,19,4):s=before_damage_registry(name,s,version)
    if version<(1,19,3):s=registry_1192(name,s)
    # Across the whole 1.19 line the two-argument update is private.
    # Passenger offsets must be applied via the public entry point.
    if name=='DivingBellEntity':
        s=s.replace('protected void updatePassengerPosition(Entity passenger, Entity.PositionUpdater updater)',
                    'public void updatePassengerPosition(Entity passenger)')
        s=s.replace('updater.accept(passenger,','passenger.setPosition(')
    if name=='Content':
        s=s.replace('    private Content() {}','''    private Content() {}
    public static final Item BRUSH=item("brush",new Item(new Item.Settings().maxDamage(64)));''')
        s=s.replace('out.add(METER);','out.add(BRUSH); out.add(METER);')
    if name in ('DigBlock','PrayerRemains'):
        s=s.replace('Items.BRUSH','Content.BRUSH')
    return s


def before_damage_registry(name,s,version):
    s=s.replace('getHorizontalPlayerFacing()', 'getPlayerFacing()')
    s=s.replace('import net.minecraft.entity.damage.DamageTypes;', '')
    s=s.replace('source.isOf(DamageTypes.OUT_OF_WORLD)','source==net.minecraft.entity.damage.DamageSource.OUT_OF_WORLD')
    s=s.replace('!src.isOf(net.minecraft.entity.damage.DamageTypes.THORNS)','!"thorns".equals(src.getName())')
    s=s.replace('src.isOf(net.minecraft.entity.damage.DamageTypes.THORNS)','"thorns".equals(src.getName())')
    def old_damage(m):
        name=m[1]
        method={'playerAttack':'player','mobAttack':'mob','thorns':'thorns','thrown':'thrownProjectile'}.get(name)
        return 'net.minecraft.entity.damage.DamageSource.'+(method+'(' if method else 'IN_FIRE' if name=='inFire' else name.upper())
    s=re.sub(r'(?:\b\w+\.)?getDamageSources\(\)\.(\w+)\(\)?',old_damage,s)
    s=s.replace('CHERRY_PLANKS','PINK_TERRACOTTA').replace('CHERRY_LEAVES','FLOWERING_AZALEA_LEAVES')
    s=s.replace('getGuiGraphics()','getPoseStack()')
    s=s.replace('.renderInGuiWithOverrides(d,','.renderInGuiWithOverrides(')
    s=s.replace('InventoryScreen.drawEntity(d,','InventoryScreen.drawEntity(')
    s=s.replace('light,overlay,m,vertices,stand.getWorld(),0);','light,overlay,m,vertices,0);')
    s=s.replace('ModelTransformationMode','ModelTransformation.Mode').replace('model.json.ModelTransformation.Mode;', 'model.json.ModelTransformation;')
    if 'DrawableHelper.drawBorder(' in s:
        s=s.replace('net.minecraft.client.gui.DrawableHelper.drawBorder(', 'border(')
        s=s[:s.rfind('}')]+'''
    private static void border(MatrixStack stack,int x,int y,int w,int h,int c) {
        net.minecraft.client.gui.DrawableHelper.fill(stack,x,y,x+w,y+1,c);
        net.minecraft.client.gui.DrawableHelper.fill(stack,x,y+h-1,x+w,y+h,c);
        net.minecraft.client.gui.DrawableHelper.fill(stack,x,y+1,x+1,y+h-1,c);
        net.minecraft.client.gui.DrawableHelper.fill(stack,x+w-1,y+1,x+w,y+h-1,c);
    }
}
'''
    if name=='Gear':
        s=s.replace('ArmorItem.Type.valueOf(k.toUpperCase(Locale.ROOT))',
            'switch (k) {case "helmet" -> EquipmentSlot.HEAD; case "chestplate" -> EquipmentSlot.CHEST; case "leggings" -> EquipmentSlot.LEGS; default -> EquipmentSlot.FEET;}')
        s=s.replace('ArmorItem.Type type','EquipmentSlot type').replace('Gear m,Type t','Gear m,EquipmentSlot t')
        s=s.replace('[type.ordinal()]','[3-type.getEntitySlotId()]').replace('getProtection(EquipmentSlot type)','getProtectionAmount(EquipmentSlot type)')
    if name=='DepthBiomes':
        s=s.replace('        if (strata.size()', '        super(strata);\n        if (strata.size()')
        s=re.sub(r'    @Override protected Stream<.*\n','',s)
    if name in ('Band','Content') and version>=(1,19,3):
        s=re.sub(r'\.entries\(\((\w+),\s*out\)',r'.entries((\1,out,enabled)',s)
    if name=='Band' and version>=(1,19,3):
        prefix='net.minecraft.sound.SoundEvents.BLOCK_'
        def sounds(a,b):return prefix+a+','+prefix+b
        for suffix,kind in [('wood,WoodType.OAK','FENCE_GATE'),('copy(Blocks.OAK_DOOR),BlockSetType.OAK','WOODEN_DOOR'),
                 ('copy(Blocks.OAK_TRAPDOOR),BlockSetType.OAK','WOODEN_TRAPDOOR'),
                 ('copy(Blocks.OAK_PRESSURE_PLATE),BlockSetType.OAK','WOODEN_PRESSURE_PLATE')]:
            pair=sounds(kind+'_CLICK_OFF',kind+'_CLICK_ON') if 'PRESSURE' in kind else sounds(kind+'_CLOSE',kind+'_OPEN')
            s=s.replace(suffix,suffix.rsplit(',',1)[0]+','+pair)
        s=s.replace('copy(Blocks.OAK_BUTTON),BlockSetType.OAK,30,true','copy(Blocks.OAK_BUTTON),30,true,'+
              sounds('WOODEN_BUTTON_CLICK_OFF','WOODEN_BUTTON_CLICK_ON'))
    return s

def brush_model():
    """Handheld brush using game material references, only for releases without archaeology."""
    def box(a,b,texture):
        return {'from':a,'to':b,'rotation':{'angle':-45,'axis':'z','origin':[8,8,8]},
                'faces':{f:{'texture':'#'+texture} for f in ('north','south','west','east','up','down')}}
    return {'parent':'minecraft:item/handheld','gui_light':'front','ambientocclusion':False,
            'textures':{'handle':'minecraft:block/spruce_planks','cuff':'minecraft:block/copper_block',
                        'bristles':'minecraft:block/white_wool','tips':'minecraft:block/light_gray_wool',
                        'particle':'#cuff'},
            'elements':[box([7,0,7],[9,10,9],'handle'),box([6,9,6.5],[10,12,9.5],'cuff'),
                        box([6,12,7],[10,15,9],'bristles'),box([6,15,7],[7,16,9],'tips'),
                        box([8,15,7],[9,16,9],'bristles')]}


def old_tab(name,s,loader):
    if name not in ('Band','Content'):return s
    s=s.replace('import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;','')
    s=s.replace('import net.minecraft.item.ItemStack;','import net.minecraft.item.ItemStack;')
    def tab(m):
        key=m[1]
        icon='new net.minecraft.item.ItemStack(METER)' if name=='Content' else 'stack("ingot",1)'
        label=('Text.translatable("group.deepwell.tools")' if name=='Content' else
               'Text.literal(layer.numeral+"  ").append(Text.translatable(layer.key()))')
        body=('for (var value:items.values()) if (!dev.deepwell.explore.LegacyRituals.hidden(value)) dest.add(value.getDefaultStack());' if name=='Band' else
            '''for (net.minecraft.item.ItemConvertible value:new net.minecraft.item.ItemConvertible[]{
                    BRUSH,METER,CHIME,ECHO,PRISM,STAR,ECHO_ORE,PRISM_ORE,STAR_ORE})
                dest.add(value.asItem().getDefaultStack());
            for (var value:Catalog.entries()) if (!dev.deepwell.explore.LegacyRituals.hidden(value.asItem())) dest.add(value.asItem().getDefaultStack());''')
        if loader=='fabric':
            return f'''net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder.create({key})
            .icon(()->{icon}).appendItems(dest->{{ {body} }}).build();'''
        return f'''new net.minecraft.item.ItemGroup({key}.toString()) {{
            @Override public net.minecraft.item.ItemStack createIcon() {{ return {icon}; }}
            @Override public net.minecraft.text.Text getDisplayName() {{ return {label}; }}
            @Override public void appendStacks(net.minecraft.util.collection.DefaultedList<net.minecraft.item.ItemStack> dest) {{ {body} }}
        }};'''
    result,n=re.subn(r'(?:ForgeContent|Registry)\.register\(Registries\.ITEM_GROUP,\s*(id\("[a-z]+"\)),\s*(?:[.\w]+)\.builder\(\)(.*?)\.build\(\)\);',tab,s,flags=re.S)
    if n!=1: raise ValueError('Unknown legacy group '+name)
    return result

def registry_1192(name,s):
    if name=='ExpeditionSounds':s=s.replace('SoundEvent.of(id)','new SoundEvent(id)')
    # Gson 2.8.9 predates Java record support. Use the canonical constructors.
    if name in ('Gear','Species'):
        typ='Stats' if name=='Gear' else 'Definition'
        params=re.search(r'\brecord '+typ+r'\(([^)]+)\)',s)[1].split(',')
        args=[]
        for param in params:
            kind,key=param.strip().split()
            if kind=='int[]':expr='new Gson().fromJson(info.get("'+key+'"),int[].class)'
            else:
                var='info' if name=='Gear' else 'json'
                method={'String':'String','float':'Float','int':'Int'}[kind]
                expr=var+'.get("'+key+'").getAs'+method+'()'
                if kind=='String':expr=var+'.has("'+key+'") && !'+var+'.get("'+key+'").isJsonNull()?'+expr+':null'
            args.append(expr)
        init='new '+typ+'('+',\n                '.join(args)+')'
        if name=='Gear':s=s.replace('new Gson().fromJson(info,Stats.class)',init)
        else:s=s.replace('Definition d=GSON.fromJson(element,Definition.class);','var json=element.getAsJsonObject();\n            Definition d='+init+';')
    s=s.replace('net.minecraft.registry.tag.FluidTags','net.minecraft.tag.FluidTags')
    s=s.replace('net.minecraft.registry.tag.BlockTags','net.minecraft.tag.BlockTags')
    s=s.replace('net.minecraft.registry.entry.RegistryEntry','net.minecraft.util.registry.RegistryEntry')
    s=s.replace('net.minecraft.registry.RegistryKeys','net.minecraft.util.registry.Registry')
    s=s.replace('net.minecraft.registry.Registries','net.minecraft.util.registry.Registry')
    s=s.replace('net.minecraft.registry.', 'net.minecraft.util.registry.')
    s=s.replace('RegistryKeys.WORLD','Registry.WORLD_KEY').replace('Registries.','Registry.')
    s=s.replace('.isReplaceable()', '.getMaterial().isReplaceable()')
    s=s.replace('.scheduleBlockTick(','.createAndScheduleBlockTick(')
    s=s.replace('LEAFEAR.spawn(world,p,SpawnReason.NATURAL)','LEAFEAR.spawn(world,null,null,null,p,SpawnReason.NATURAL,false,false)')
    s=s.replace('SoundEvents.GOAT_HORN_SOUNDS.get(2).value()','SoundEvents.GOAT_HORN_SOUNDS.get(2)')
    s=s.replace('org.joml.Vector3f','net.minecraft.util.math.Vec3f').replace('new Vector3f(', 'new Vec3f(')
    s=s.replace('net.minecraft.util.math.RotationAxis','net.minecraft.util.math.Vec3f')
    s=s.replace('RotationAxis.POSITIVE_Z.rotationDegrees(', 'Vec3f.POSITIVE_Z.getDegreesQuaternion(')
    s=s.replace('RotationAxis.POSITIVE_Y.rotationDegrees(', 'Vec3f.POSITIVE_Y.getDegreesQuaternion(')
    s=re.sub(r'ButtonWidget\.builder\(([^;]+?)\)\s*\.dimensions\(([^;]+?)\)\.build\(\)',r'new ButtonWidget(\2,\1)',s)
    if name=='Band':
        s=s.replace('wood,WoodType.OAK','wood').replace(',BlockSetType.OAK,30,true','').replace(',BlockSetType.OAK','')
        s=s.replace('new ButtonBlock(','new WoodenButtonBlock(')
    if name=='Gear':
        s=s.replace('new HoeItem(this,-(int)s.attack,-.5f,settings);','new HoeItem(this,-(int)s.attack,-.5f,settings){};')
    s=s.replace('isFertilizable(WorldView w,','isFertilizable(net.minecraft.world.BlockView w,')
    if name in ('RemnantEntity','BalloonEntity','GondolaEntity','DivingBellEntity'):
        s=s.replace('    @Override protected void initDataTracker()', '''    @Override public net.minecraft.network.Packet<?> createSpawnPacket() {
        return new net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket(this);
    }
    @Override protected void initDataTracker()''')
    if name=='BalloonItem':
        s=s.replace('cargo.getNbt().getSizeInBytes() > budget(cargo)','oversize(cargo.getNbt(),budget(cargo))')
        s=s[:s.rfind('}')]+'''
    private static boolean oversize(net.minecraft.nbt.NbtCompound tag,int limit) {
        try (var out=new java.io.DataOutputStream(java.io.OutputStream.nullOutputStream())) {
            net.minecraft.nbt.NbtIo.write(tag,(java.io.DataOutput)out);
            return out.size()>limit;
        } catch (java.io.IOException ex) { return true; }
    }
}
'''
    if '.copyWithCount(' in s:
        s=re.sub(r'(\w+)\.copyWithCount\((\w+)\)',r'copyCount(\1,\2)',s)
        s=s[:s.rfind('}')]+'''
    private static net.minecraft.item.ItemStack copyCount(net.minecraft.item.ItemStack stack,int n) {
        var copy=stack.copy();
        copy.setCount(n);
        return copy;
    }
}
'''
    s=s.replace('SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value()','SoundEvents.BLOCK_NOTE_BLOCK_CHIME')
    s=s.replace('SoundEvents.GOAT_HORN_SOUNDS.get(1).value()','SoundEvents.GOAT_HORN_SOUNDS.get(1)')
    s=re.sub(r'(\w+)\.toCenterPos\(\)',r'net.minecraft.util.math.Vec3d.ofCenter(\1)',s)
    s=s.replace('p.addVelocity(p.getRotationVector().multiply(-.42));','var kick=p.getRotationVector().multiply(-.42); p.addVelocity(kick.x,kick.y,kick.z);')
    if name=='AbyssGenerator':
        s=s.replace('super(source);','super(net.minecraft.util.registry.BuiltinRegistries.STRUCTURE_SET, java.util.Optional.of(net.minecraft.util.registry.RegistryEntryList.of(java.util.List.of())), source);')
    return s

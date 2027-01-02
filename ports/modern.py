"""1.20.5+ data components, registry-aware serialization and event adapters."""
from pathlib import Path
import re

BASE=Path(__file__).parent/'modern/java'

def sources(loader):
    for f in BASE.rglob('*.java'):
        if f.name=='FabricDisplays.java' and loader!='fabric': continue
        yield f.relative_to(BASE),f.read_text('utf8')

def with_item(match):
    params=match[1]
    args=','.join(arg.split()[-1] for arg in params.split(','))
    return '''@Override public net.minecraft.util.ItemActionResult onUseWithItem(net.minecraft.item.ItemStack interactionStack,''' + params + ''') {
        return switch (useDeepwell(''' + args + ''')) {
            case SUCCESS -> net.minecraft.util.ItemActionResult.SUCCESS;
            case CONSUME -> net.minecraft.util.ItemActionResult.CONSUME;
            case FAIL -> net.minecraft.util.ItemActionResult.FAIL;
            default -> net.minecraft.util.ItemActionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        };
    }
    private ActionResult useDeepwell('''+params+') {'

def data(name,s,version):
    lookup='net.minecraft.registry.RegistryWrapper.WrapperLookup registries'
    if name in ('Folio','TrialLedger','ReturnLedger','AnchorEntity','StandEntity'):
        s=re.sub(r'\b(read|readNbt|writeNbt)\(NbtCompound (\w+)\)',r'\1(NbtCompound \2,'+lookup+')',s)
        s=re.sub(r'super\.(writeNbt|readNbt)\((\w+)\)',r'super.\1(\2,registries)',s)
        s=s.replace('toInitialChunkDataNbt() { return createNbt(); }','toInitialChunkDataNbt('+lookup+') { return createNbt(registries); }')
        s=s.replace('ItemStack.fromNbt(', 'ItemStack.fromNbtOrEmpty(registries,')
        s=s.replace('.writeNbt(new NbtCompound())','.encode(registries)')
    if name in ('BalloonItem','WhistleItem','FindItem','Treasure','MemoryItem','VillageMap','ItemTrail'):
        s=s.replace('package dev.deepwell.explore;', 'package dev.deepwell.explore;\nimport dev.deepwell.ItemData;')
        s=s.replace('package dev.deepwell.ruins;', 'package dev.deepwell.ruins;\nimport dev.deepwell.ItemData;')
        s=re.sub(r'(\w+)\.getOrCreateNbt\(\)\.(put\w*\([^;]+\));',r'ItemData.update(\1, data->data.\2);',s)
        s=s.replace('stack.getOrCreateNbt().put(KEY,frame);','ItemData.update(stack, data->data.put(KEY,frame));')
        s=s.replace('var tag=item.getOrCreateNbt();','var tag=ItemData.read(item);')
        s=s.replace('tag.putString("Realm",id);','tag.putString("Realm",id); ItemData.write(item,tag);')
        s=s.replace('stack.setNbt(attune(player).getNbt());','ItemData.write(stack,ItemData.read(attune(player)));')
        s=s.replace('cargo.hasNbt() && (cargo.getNbt().contains("BlockEntityTag") || cargo.getNbt().getSizeInBytes() > budget(cargo))','ItemData.unsuitable(cargo,world.getRegistryManager(),budget(cargo))')
        s=re.sub(r'(\w+)\.removeSubNbt\(("[^"]+")\);',r'ItemData.update(\1, data->data.remove(\2));',s)
        s=re.sub(r'(\w+)\.getNbt\(\)',r'ItemData.read(\1)',s)
        s=re.sub(r'(\w+)\.hasNbt\(\)',r'ItemData.has(\1)',s)
    return s

def gear(s,loader,version):
    s=s.replace('    @Override public int getMiningLevel(){return s.tier;}','''    @Override public net.minecraft.registry.tag.TagKey<net.minecraft.block.Block> getInverseTag(){
        return switch(s.tier) {
            case 0->net.minecraft.registry.tag.BlockTags.INCORRECT_FOR_WOODEN_TOOL;
            case 1->net.minecraft.registry.tag.BlockTags.INCORRECT_FOR_STONE_TOOL;
            case 2->net.minecraft.registry.tag.BlockTags.INCORRECT_FOR_IRON_TOOL;
            case 3->net.minecraft.registry.tag.BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
            default->net.minecraft.registry.tag.BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
        };
    }''')
    reg=('dev.deepwell.forge.ForgeContent.register' if loader=='forge' else 'net.minecraft.registry.Registry.register')
    s=s.replace('s=new Gson().fromJson(info,Stats.class);','''s=new Gson().fromJson(info,Stats.class);
        var protection=new java.util.EnumMap<ArmorItem.Type,Integer>(ArmorItem.Type.class);
        for(var type:ArmorItem.Type.values()) protection.put(type,type.ordinal()<4?s.defense[type.ordinal()]:0);
        var materialId=Deepwell.id(skin);
        var material=new ArmorMaterial(protection,s.enchant,SoundEvents.ITEM_ARMOR_EQUIP_IRON,
                this::getRepairIngredient,List.of(new ArmorMaterial.Layer(materialId)),s.toughness,s.knockback);
        '''+reg+'''(net.minecraft.registry.Registries.ARMOR_MATERIAL,materialId,material);
        armor=net.minecraft.registry.Registries.ARMOR_MATERIAL.getEntry(material);''')
    s=re.sub(r'    // ToolMaterial.*?(?=    private static void describe)','    private final net.minecraft.registry.entry.RegistryEntry<ArmorMaterial> armor;\n',s,flags=re.S)
    s=re.sub(r'new (AxeItem|HoeItem|ShovelItem|PickaxeItem)\(this,([^,]+),([^,]+),settings\)',r'new \1(this,settings.attributeModifiers(MiningToolItem.createAttributeModifiers(this,\2,\3)))',s)
    s=s.replace('super(m,3,-2.4f,s);','super(m,s.attributeModifiers(SwordItem.createAttributeModifiers(m,3,-2.4f)));')
    s=s.replace('Piece(Gear m,Type t,Settings s){super(m.armor,t,s);}', '''private final Gear gear;
        Piece(Gear m,Type t,Settings settings){
            super(m.armor,t,settings.maxDamage(WEAR[t.ordinal()]*m.s.factor));
            gear=m;
        }''')
    s=s.replace('||!(part.getMaterial() instanceof Protective g)','').replace('var b=g.material().band;', 'var b=part.gear.band;')
    return s

def fabric(name,s,version):
    if name=='Deepwell':
        s=s.replace('public void onInitialize() {','public void onInitialize() {\n        FabricDisplays.init();')
    s=s.replace('ServerPlayNetworking.send(', 'dev.deepwell.FabricDisplays.send(')
    s=s.replace('ServerPlayNetworking.canSend(', 'dev.deepwell.FabricDisplays.canSend(')
    s=re.sub(r'ClientPlayNetworking.registerGlobalReceiver\((Deepwell\.\w+),\s*\((\w+),\s*\w+,\s*buf,\s*sender\)',
             r'dev.deepwell.FabricDisplays.Client.receive(\1,(\2,buf)',s)
    if version>=(1,21,0) and name=='DeepwellClient':
        s=s.replace('HudRenderCallback.EVENT.register(this::render);','HudRenderCallback.EVENT.register((draw,tick)->render(draw,tick.getTickDelta(false)));')
    return s

def forge(name,s,version):
    if name=='ForgeClient' and version==(1,21,0):
        # Forge 51 has neither the old Post hook nor Forge 52's layered draw event.
        s=s.replace('        game.addListener(ForgeClient::draw);','')
        s=s.replace('    private static void tick(TickEvent.ClientTickEvent e) {','''    private static net.minecraft.client.gui.hud.InGameHud installed;
    private static void tick(TickEvent.ClientTickEvent e) {
        var hud=MinecraftClient.getInstance().inGameHud;
        if (hud!=null && installed!=hud) {
            installed=hud;
            hud.layeredDrawer.addLayer((draw,counter)->{
                for(var callback:HUD)callback.accept(draw,counter.getTickDelta(false));
            });
        }''')
        s=re.sub(r'    private static void draw\(RenderGuiEvent.Post event\) \{[^}]*\}', '',s)
    elif name=='ForgeClient':
        s=s.replace('game.addListener(ForgeClient::draw);','mod.addListener(ForgeClient::draw);')
        s=s.replace('''private static void draw(RenderGuiEvent.Post event) {
        for (var callback:HUD) callback.accept(event.getGuiGraphics(),event.getPartialTick());
    }''','''private static void draw(AddGuiOverlayLayersEvent event) {
        event.getLayeredDraw().add(dev.deepwell.Deepwell.id("meter"),(draw,counter)->{
            for (var callback:HUD) callback.accept(draw,counter.getTickDelta(false));
        });
    }''')
        if version<(1,21,0):s=s.replace('counter.getTickDelta(false)','counter')
    if name=='ForgeContent':
        s=s.replace('SpawnRestriction.Location ', 'net.minecraft.entity.SpawnLocation ')
    return s

def adapt(name,s,version,loader):
    if name in ('FabricDisplays','ItemData'):return s
    if name=='ShellLizard':
        s=s.replace('getDimensions(', 'getBaseDimensions(')
    if name=='StillBottle' and version>=(1,21,0):
        s=s.replace('getMaxUseTime(ItemStack stack)','getMaxUseTime(ItemStack stack,LivingEntity user)')
    if name in ('Expeditions','VillageLives'):
        s=s.replace('EntityStatusEffectS2CPacket(p.getId(),current)','EntityStatusEffectS2CPacket(p.getId(),current,true)')
    if name=='Dressing':
        s=s.replace('import net.minecraft.potion.PotionUtil;', 'import net.minecraft.component.type.PotionContentsComponent;')
        s=s.replace('PotionUtil.getPotion(stack)==Potions.WATER',
                    'stack.getOrDefault(net.minecraft.component.DataComponentTypes.POTION_CONTENTS,PotionContentsComponent.DEFAULT).matches(Potions.WATER)')
    if name in ('RelicItem','Resident','CavePlant'):
        s=s.replace('import net.minecraft.potion.PotionUtil;', 'import net.minecraft.component.type.PotionContentsComponent;')
        s=s.replace('PotionUtil.setPotion(new ItemStack(Items.POTION),Potions.WATER)', 'PotionContentsComponent.createStack(Items.POTION,Potions.WATER)')
    s=s.replace('import net.minecraft.client.item.TooltipContext;', 'import net.minecraft.item.tooltip.TooltipType;')
    s=re.sub(r'(void appendTooltip\(ItemStack \w+,)\s*(World|BlockView) (\w+),\s*List<Text> (\w+),\s*TooltipContext (\w+)',r'\1 net.minecraft.item.Item.TooltipContext \3, List<Text> \4, TooltipType \5',s)
    wrapper=with_item if version<(1,21,2) else r'@Override public ActionResult onUseWithItem(net.minecraft.item.ItemStack interactionStack,\1) {'
    s=re.sub(r'@Override public ActionResult onUse\((BlockState [^)]*)\)\s*{',wrapper,s)
    s=s.replace('net.minecraft.item.FoodComponent','net.minecraft.component.type.FoodComponent')
    if 'FoodComponent' in s and 'import net.minecraft.component.type.FoodComponent;' not in s:
        s=re.sub(r'(^package [^;]*;)',r'\1\nimport net.minecraft.component.type.FoodComponent;',s)
    s=s.replace('.hunger(', '.nutrition(')
    s=s.replace('new StewItem(new Item.Settings().maxCount(1).food(new FoodComponent.Builder()', 'new Item(new Item.Settings().maxCount(1).food(new FoodComponent.Builder().usingConvertsTo(Items.BOWL)')
    s=s.replace('EntityAttributeModifier.Operation.MULTIPLY_TOTAL','EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL')
    if version>=(1,21,0):
        s=s.replace('new Identifier(ID, path)','Identifier.of(ID, path)')
        s=s.replace('"9ee78722-bda2-4071-b422-d87cba2d531a"', 'id("hollow_slowdown")')
    s=re.sub(r'\bStatusEffect (effect|type)\b(?!\()', r'net.minecraft.registry.entry.RegistryEntry<StatusEffect> \1',s)
    s=re.sub(r'\b(?:dev\.deepwell\.explore\.)?Catalog\.(NUMB|HOLLOW|BLESSING|DIVING|MASKED|VISION|PLEDGE)\b',
              r'net.minecraft.registry.Registries.STATUS_EFFECT.getEntry(dev.deepwell.explore.Catalog.\1)',s)
    s=s.replace('SoundEvents.ENTITY_GENERIC_EXPLODE,','SoundEvents.ENTITY_GENERIC_EXPLODE.value(),')
    s=s.replace('isSuitableFor(BlockState s)','isCorrectForDrops(net.minecraft.item.ItemStack tool,BlockState s)')
    s=s.replace('player.playSound(SoundEvents.ENTITY_PHANTOM_AMBIENT,','player.playSoundToPlayer(SoundEvents.ENTITY_PHANTOM_AMBIENT,')
    s=s.replace('player.playSound(SoundEvents.BLOCK_STONE_STEP,','player.playSoundToPlayer(SoundEvents.BLOCK_STONE_STEP,')
    s=s.replace('player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos))\n                            <= ServerPlayNetworkHandler.MAX_BREAK_SQUARED_DISTANCE','player.canInteractWithBlockAt(pos,1.0)')
    s=s.replace('void initDataTracker()', 'void initDataTracker(net.minecraft.entity.data.DataTracker.Builder tracker)')
    s=s.replace('super.initDataTracker();','super.initDataTracker(tracker);').replace('dataTracker.startTracking(','tracker.add(')
    s=s.replace('protected float getGravity()', 'protected double getGravity()')
    s=s.replace('SpawnRestriction.Location.','net.minecraft.entity.SpawnLocationTypes.')
    s=s.replace('.setDimensions(','.dimensions(').replace('.createSimpleBoundingBox(','.getSpawnBox(')
    s=s.replace('w.getLocalDifficulty(p),why,null,null','w.getLocalDifficulty(p),why,null')
    s=re.sub(r'\.damage\(1, player, \w+ -> \w+\.sendToolBreakStatus\((hand|ctx\.getHand\(\))\)\)',r'.damage(1, player, net.minecraft.entity.LivingEntity.getSlotForHand(\1))',s)
    if name=='ChoiceBoard':
        s=s.replace('icon.setCustomName(name);','icon.set(net.minecraft.component.DataComponentTypes.CUSTOM_NAME,name);')
    if name=='VillageLives':
        s=s.replace('EntityAttributeModifier.Operation.ADDITION','EntityAttributeModifier.Operation.ADD_VALUE')
        if version>=(1,21,0):
            s=re.sub(r'private static final UUID TAX=[^;]+;', 'private static final net.minecraft.util.Identifier TAX=Deepwell.id("sold_hearts");',s)
            s=s.replace('new EntityAttributeModifier(TAX,"deepwell_sold_hearts",','new EntityAttributeModifier(TAX,')
    if name in ('AbyssGenerator','DepthBiomes'):
        s=s.replace('import com.mojang.serialization.Codec;','import com.mojang.serialization.MapCodec;')
        s=s.replace('Codec<','MapCodec<').replace(').codec();',');')
        s=s.replace('populateNoise(Executor executor, Blender blender','populateNoise(Blender blender')
        s=s.replace('}, executor);','}, net.minecraft.util.Util.getMainWorkerExecutor());')
    if name=='Gear':s=gear(s,loader,version)
    if version<(1,21,0):
        s=s.replace('net.minecraft.item.tooltip.TooltipType', 'net.minecraft.client.item.TooltipType')
        s=s.replace('new Item(new Item.Settings().maxCount(1).food(new FoodComponent.Builder().usingConvertsTo(Items.BOWL)', 'new StewItem(new Item.Settings().maxCount(1).food(new FoodComponent.Builder()')
        s=s.replace('populateNoise(Blender blender','populateNoise(Executor executor, Blender blender')
        s=s.replace('}, net.minecraft.util.Util.getMainWorkerExecutor());','}, executor);')
    s=data(name,s,version)
    return forge(name,s,version) if loader=='forge' else fabric(name,s,version)

"""1.21.2+: registry keys at construction, equipment assets and detached render states."""
import re

def actions(s):
    s=s.replace('TypedActionResult<ItemStack>', 'ActionResult').replace('import net.minecraft.util.TypedActionResult;', 'import net.minecraft.util.ActionResult;')
    s=re.sub(r'TypedActionResult\.(consume|fail|pass)\([^;]*?\)(?=;)',lambda m:'ActionResult.'+m[1].upper(),s)
    s=re.sub(r'TypedActionResult\.success\([^,]+,\s*', 'ActionResult.success(',s)
    s=re.sub(r'ActionResult\.success\(([^;]+)\)(?=;)',r'(\1 ? ActionResult.SUCCESS : ActionResult.CONSUME)',s)
    return s.replace('net.minecraft.util.UseAction','net.minecraft.item.consume.UseAction')

def equip(s,version):
    s=s.replace(' implements ToolMaterial','').replace('import net.minecraft.item.*;', 'import net.minecraft.item.*;\nimport net.minecraft.item.equipment.*;')
    key='net.minecraft.registry.RegistryKey.of(EquipmentAssetKeys.REGISTRY_KEY,materialId)' if version>=(1,21,4) else 'materialId'
    s=re.sub(r'        var material=new ArmorMaterial.*?(?=    }\n    @Override public int getDurability)', '''        var repair=net.minecraft.registry.tag.TagKey.of(net.minecraft.registry.RegistryKeys.ITEM,
                Deepwell.id("repair/"+band.layer.id));
        armor=new ArmorMaterial(s.factor,protection,s.enchant,SoundEvents.ITEM_ARMOR_EQUIP_IRON,
                s.toughness,s.knockback,repair,'''+key+''');
        tools=new ToolMaterial(getInverseTag(),s.uses,s.speed,s.attack,s.enchant,repair);
''',s,flags=re.S)
    s=s.replace('ArmorItem.Type','EquipmentType').replace('Piece(Gear m,Type t','Piece(Gear m,EquipmentType t')
    s=re.sub(r'    @Override public int getDurability.*?\n','',s)
    s=s.replace('@Override public net.minecraft.registry.tag.TagKey','private net.minecraft.registry.tag.TagKey')
    s=re.sub(r'    @Override public float getMiningSpeedMultiplier.*?RegistryEntry<ArmorMaterial> armor;', '''    private final ArmorMaterial armor;
    private final ToolMaterial tools;''',s,flags=re.S)
    s=re.sub(r'new (\w+Item)\(this,settings\.attributeModifiers\(MiningToolItem.createAttributeModifiers\(this,(.*?)\)\)\)',r'new \1(tools,\2,settings)',s)
    s=s.replace('super(m,s.attributeModifiers(SwordItem.createAttributeModifiers(m,3,-2.4f)));','super(m.tools,3,-2.4f,s);')
    s=s.replace('settings.maxDamage(WEAR[t.ordinal()]*m.s.factor)', 'settings')
    return s

def food(s):
    base='net.minecraft.component.type.ConsumableComponents.food()'
    effect='.consumeEffect(new net.minecraft.item.consume.ApplyEffectsConsumeEffect('
    s=s.replace('.snack().build()', '.build(),'+base+'.consumeSeconds(.8f).build()')
    s=s.replace('.statusEffect(meal(),1).build()', '.build(),'+base+effect+'meal())).build()')
    s=s.replace('.food(new FoodComponent.Builder().usingConvertsTo(Items.BOWL)', '.useRemainder(Items.BOWL).food(new FoodComponent.Builder()')
    return s.replace('.statusEffect(new StatusEffectInstance(effect, duration * 20), 1f).build()',
        '.build(),'+base+effect+'new StatusEffectInstance(effect, duration * 20))).build()')

def key(cat,expr):
    return f'net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.{cat},{expr})'

def keys(name,s,version,loader):
    def bid(expr):return '.registryKey('+key('BLOCK',expr)+')'
    def item(expr):return '.registryKey('+key('ITEM',expr)+')'
    def local(expr):return 'dev.deepwell.Deepwell.id('+expr+')'
    if name in ('Fauna','Species'):
        s=s.replace('.build(id.toString())','.build()').replace('.build()','.build('+key('ENTITY_TYPE','id')+')')
        egg=('b.id(skill+"_spawn_egg")' if name=='Species' else local(('ForgeContent.pending(type)' if loader=='forge' else 'Registries.ENTITY_TYPE.getId(type)')+'.getPath()+"_spawn_egg"'))
        s=s.replace('new Item.Settings()', 'new Item.Settings()'+item(egg))
        if version>=(1,21,4):
            s=re.sub(r'new (?:net\.minecraftforge\.common\.Forge)?SpawnEggItem\((?:\(\)->)?type,(?:tint,b\.layer\.color|base,flecks),', 'new net.minecraft.item.SpawnEggItem(type,',s)
    if name in ('Content','Catalog'):
        s=re.sub(r'(block\((\w+|"[^"]+"),\s*new \w+\((?:AbstractBlock\.Settings\.(?:copy|create)\([^)]*\)|machine\(\)|RelayBlock\.settings\(\)))',lambda m:m[1]+bid('id('+m[2]+')'),s)
        s=re.sub(r'(item\((\w+|"[^"]+"),\s*new \w+\(.*?new Item.Settings\(\))',lambda m:m[1]+item('id('+m[2]+')')+('.useBlockPrefixedTranslationKey()' if 'new BlockItem' in m[1] else ''),s)
        for k,t in [('gate','AnchorBlock'),('glow_spore','GlowBlock')]:
            head='new '+t+'(\n            AbstractBlock.Settings.create()'
            s=s.replace(head,head+bid(f'id("{k}")'))
        s=s.replace('new dev.deepwell.depth.InscribedBlockItem(block)', 'new dev.deepwell.depth.InscribedBlockItem(block,id(name))')
        s=s.replace(': new BlockItem(block, new Item.Settings())',': new BlockItem(block, new Item.Settings()'+item('id(name)')+'.useBlockPrefixedTranslationKey())')
        s=s.replace('new WhistleItem(WHISTLES.size())','new WhistleItem(WHISTLES.size(),color)')
        if loader=='forge':
            s=re.sub(r'net\.minecraft\.block\.entity\.BlockEntityType\.Builder\.create\(([^,]+),\s*([^)]+)\)\.build\(null\)',r'new net.minecraft.block.entity.BlockEntityType<>(\1,java.util.Set.of(\2))',s)
    if name=='Band':
        s=re.sub(r'\bcopy\(Blocks\.\w+\)',lambda m:m[0]+bid('id(k)'),s)
        s=s.replace('var basic=new Item.Settings()', 'var basic=new Item.Settings()'+item('id(key)'))
        s=s.replace('new BlockItem(b,new Item.Settings()', 'new BlockItem(b,new Item.Settings()'+item('id(k)')+'.useBlockPrefixedTranslationKey()')
        s=s.replace('new InscribedBlockItem(b)', 'new InscribedBlockItem(b,id(k))')
        for t in ('Roost','Vent','Nursery'):
            s=s.replace('new '+t+'(this','new '+t+'(this,k')
        for t in ('Tisane','Treasure'):
            s=s.replace('new '+t+'(this','new '+t+'(this,key')
    if name=='InscribedBlockItem':
        s=s.replace('InscribedBlockItem(Block block)', 'InscribedBlockItem(Block block,net.minecraft.util.Identifier id)')
        s=s.replace('new Settings()', 'new Settings()'+item('id')+'.useBlockPrefixedTranslationKey()')
    if name in ('Roost','Nursery','Vent','Tisane','Treasure'):
        s=s.replace(name+'(Band b',name+'(Band b,String entry')
        s=s.replace('new Settings()', 'new Settings()'+item('b.id(entry)'))
    if name in ('Garden','Mechanism','Roost','Nursery','Vent'):
        expr={'Garden':'band.id(kind)','Mechanism':'band.id(k)'}.get(name,'b.id(entry)')
        s=re.sub(r'Settings.copy\(Blocks\.\w+\)',lambda m:m[0]+bid(expr),s)
    if name=='DigBlock':
        s=s.replace('Settings.create()', 'Settings.create()'+bid(local('"relic_bed_" + layer.id')))
    if name=='Gear':
        s=s.replace('var settings=new Item.Settings()','var settings=new Item.Settings()'+item('gearId(k)'))
    fixed={'Bait':'"kelp_bait"','GeburoItem':'"geburo_tuft"','MemoryItem':'"recollection"','VillageMap':'"village_map"','FindItem':'"sealed_relic"','BalloonItem':'"mail_balloon"','WhistleItem':'color+"_whistle"',
           'RelicItem':'relic.id','FieldJournal':'"field_journal"','Surveyor':'"ruin_chart"'}
    if name in fixed:
        s=s.replace('WhistleItem(int rank)', 'WhistleItem(int rank,String color)')
        s=s.replace('new Settings()', 'new Settings()'+item(local(fixed[name])))
    # Compile success cannot detect unkeyed builders. Their constructors
    # fail during registry bootstrap. The two reusable settings helpers
    # receive their key at the call sites in Content and Catalog.
    for line in s.splitlines():
        if '.registryKey(' in line:continue
        if name=='RelayBlock' and 'return Settings.create()' in line:continue
        if name=='Catalog' and 'return AbstractBlock.Settings.create()' in line:continue
        if re.search(r'(?:Settings\.(?:copy|create)\(|new (?:Item\.)?Settings\(\))',line):
            raise ValueError(f'Missing registry key in {name} on {version}: {line.strip()}')
    return s

def render(name,s,version):
    if name=='HollowForm':
        state='net.minecraft.client.render.entity.state.PlayerEntityRenderState'
        s=s.replace('FeatureRenderer<AbstractClientPlayerEntity,PlayerEntityModel<AbstractClientPlayerEntity>>','FeatureRenderer<'+state+',PlayerEntityModel>')
        old='AbstractClientPlayerEntity player,float swing,float distance,float delta,float age,float yaw,float pitch){'
        s=s.replace(old,state+''' state,float yaw,float pitch){
        var world=net.minecraft.client.MinecraftClient.getInstance().world;
        if(world==null||!(world.getEntityById(state.id) instanceof AbstractClientPlayerEntity player))return;
        float age=state.age;''')
    if name in ('GondolaRenderer','DivingBellRenderer','BalloonRenderer','RemnantRenderer'):
        s=s.replace('float t=entity.age+delta;','float t=state.age;')
        state='net.minecraft.client.render.entity.state.EntityRenderState'
        entity=name.replace('Renderer','Entity')
        s=s.replace('EntityRenderer<'+entity+'>', 'EntityRenderer<'+entity+','+state+'>')
        start=s.index('    @Override public Identifier getTexture')
        end=s.index('MatrixStack m,',start)
        s=s[:start]+('    @Override public '+state+' createRenderState(){return new '+state+'();}\n'
                     '    @Override public void render('+state+' state,')+s[end:]
    s=s.replace('net.minecraft.client.render.entity.model.SinglePartEntityModel;', 'net.minecraft.client.render.entity.model.EntityModel;')
    if name in ('CavernModel','WildModel'):
        wild=name=='WildModel'
        s=s.replace(' extends SinglePartEntityModel<T>','')
        state='''    static final class Pose extends net.minecraft.client.render.entity.state.LivingEntityRenderState {
        boolean charging, stunned, special, threat;
        float swing, growth;
        int identity;
    }
    EntityModel<Pose> view() {
        return new EntityModel<Pose>(root) {
            @Override public void setAngles(Pose pose) {
                super.setAngles(pose);
                poseParts(pose);
            }
        };
    }
    private void poseParts(Pose pose) {
        float stride=pose.limbFrequency, ''' + ('amplitude' if wild else 'pace') + '''=pose.limbAmplitudeMultiplier,
              age=pose.age, yaw=pose.yawDegrees, pitch=pose.pitch, handSwingProgress=pose.swing;
'''
        if wild:
            s=s.replace('mob instanceof dev.deepwell.wild.Resident r&&r.special()', 'pose.special')
            s=s.replace('mob instanceof dev.deepwell.wild.Resident villager?villager.appearance():0','pose.identity')
            s=s.replace('mob instanceof dev.deepwell.wild.ShellLizard l&&l.isAttacking()', 'pose.threat')
            s=s.replace('dev.deepwell.wild.ShellLizard.sizeOf(e)', 'pose.growth')
            s=s.replace('        super(material(species));','')
            state=state.replace('new EntityModel<Pose>(root)', 'new EntityModel<Pose>(root,material(s))')
        s=re.sub(r'    @Override public ModelPart getPart.*?public void setAngles[^{]*\{\n',state,s,flags=re.S)
        s=re.sub(r'mob instanceof (?:CarapaceEntity c|Hunter h)\s*&&\s*[ch]\.charging\(\)','pose.charging',s)
        s=re.sub(r'mob instanceof (?:CarapaceEntity c|Hunter h)\s*&&\s*[ch]\.(?:exposed|staggered)\(\)','pose.stunned',s)
    if name in ('FieldArt','WildModel'):
        wild=name=='WildModel'
        typ,model,test,method=('M','WildModel','dev.deepwell.wild.Hunter','staggered') if wild else ('T','CavernModel','dev.deepwell.fauna.CarapaceEntity','exposed')
        state=model+'.Pose'
        s=s.replace('MobEntityRenderer<'+typ+','+model+'<'+typ+'>>',
             'MobEntityRenderer<'+typ+','+state+',net.minecraft.client.render.entity.model.EntityModel<'+state+'>>')
        s=re.sub(r'new (WildModel|CavernModel)<>\((s|shape)\)',r'new \1<>(\2).view()',s)
        hooks='''@Override public STATE createRenderState(){return new STATE();}
            @Override public void updateRenderState(TYPE mob,STATE pose,float partial) {
                super.updateRenderState(mob,pose,partial);
                pose.charging=mob instanceof CLASS h && h.charging();
                pose.stunned=mob instanceof CLASS h && h.METHOD();
                pose.special=mob instanceof dev.deepwell.wild.Resident r&&r.special();
                pose.identity=mob instanceof dev.deepwell.wild.Resident villager?villager.appearance():0;
                pose.threat=mob instanceof dev.deepwell.wild.ShellLizard l&&l.isAttacking();
                pose.growth=dev.deepwell.wild.ShellLizard.sizeOf(mob);
                pose.swing=mob.getHandSwingProgress(partial);
            }
            @Override public Identifier getTexture(STATE pose)'''.replace('STATE',state).replace('TYPE',typ).replace('CLASS',test).replace('METHOD',method)
        s=re.sub(r'@Override public Identifier getTexture\([^)]+\)',hooks,s)
        s=re.sub(r'void scale\([TM] \w+,\s*MatrixStack (\w+),float \w+\)',r'void scale('+state+r' pose,MatrixStack \1)',s)
    if version>=(1,21,2):
        s=s.replace('net.minecraft.client.render.model.json.ModelTransformationMode','net.minecraft.item.ModelTransformationMode')
    return s

def blocks(name,s):
    s=s.replace('Block block, BlockPos from, boolean notify','Block block, net.minecraft.world.block.WireOrientation from, boolean notify')
    if name in ('PotBlock','BeakSkull','RopeBlock'):
        def neighbor(m):
            return '''getStateForNeighborUpdate(BlockState state, net.minecraft.world.WorldView world,
            net.minecraft.world.tick.ScheduledTickView ticks, BlockPos pos,
            Direction '''+m[1]+''', BlockPos '''+m[3]+''', BlockState '''+m[2]+''', net.minecraft.util.math.random.Random random) {''' +m[4].replace('world.scheduleBlockTick','ticks.scheduleBlockTick')
        s=re.sub(r'getStateForNeighborUpdate\(BlockState state, Direction (\w+), BlockState (\w+),\s*WorldAccess world, BlockPos pos, BlockPos (\w+)\) \{([^}]+)',neighbor,s)
    s=s.replace('.isOpaqueFullCube(net.minecraft.world.EmptyBlockView.INSTANCE,net.minecraft.util.math.BlockPos.ORIGIN)', '.isOpaqueFullCube()')
    s=s.replace('world.getTopY()', '(world.getTopYInclusive()+1)').replace('w.getTopY()-1','w.getTopYInclusive()')
    s=s.replace('player.canModifyAt(world,','player.canModifyAt(player.getServerWorld(),')
    s=s.replace('feet.getZ()+.5, yaw, goingDown ? 18 : 0);','feet.getZ()+.5, java.util.Set.of(), yaw, goingDown ? 18 : 0, true);')
    s=s.replace('void getDebugHudText(', 'void appendDebugHudText(')
    return s

def mobs(name,s,version):
    world='net.minecraft.server.world.ServerWorld'
    s=s.replace('EntityAttributes.GENERIC_', 'EntityAttributes.')
    # From 1.21.2 TemptGoal reads TEMPT_RANGE even without any bait nearby.
    # The vanilla animal builder supplies the 10-block default. MobEntity
    # alone does not. Keep the original builder for entities without that AI.
    if name in ('Fauna','Species'):
        mob='MobEntity.createMobAttributes()'
        animal='net.minecraft.entity.passive.AnimalEntity.createAnimalAttributes()'
        if s.count(mob)!=1:raise ValueError('Check temptation attributes: '+name)
        if name=='Species':
            animal='(hunter||trader||skill.equals("daiokaburi")?'+mob+':'+animal+')'
        s=s.replace(mob,animal)
    s=s.replace('n.setCanEnterOpenDoors(false);','')
    s=s.replace('.type().create(client.world)', '.type().create(client.world,net.minecraft.entity.SpawnReason.LOAD)')
    s=s.replace('var entity=type.create(w);','var entity=type.create(w,why);')
    s=s.replace('EMPEROR.create(world)', 'EMPEROR.create(world,net.minecraft.entity.SpawnReason.EVENT)')
    s=s.replace('player.kill();','player.kill(player.getServerWorld());')
    if version>=(1,21,4):s=s.replace('spawnParticles(p,ParticleTypes.END_ROD,true,','spawnParticles(p,ParticleTypes.END_ROD,true,false,')
    s=s.replace('void mobTick()','void mobTick('+world+' tickWorld)').replace('super.mobTick();','super.mobTick(tickWorld);')
    s=s.replace('boolean tryAttack(Entity ', 'boolean tryAttack('+world+' attackWorld,Entity ').replace('super.tryAttack(', 'super.tryAttack(attackWorld,')
    s=s.replace('boolean damage(DamageSource ', 'boolean damage('+world+' damageWorld,DamageSource ').replace('super.damage(', 'super.damage(damageWorld,')
    s=re.sub(r'(new ActiveTargetGoal<>\(this,[^\n]+?,(?:true|false),\s*)(t|target)\s*->',r'\1(\2,goalWorld)->',s)
    # Since 1.21.2 Entity.startRiding rejects *types* marked no-save on
    # the logical server, even for a forced mount. These two rides live
    # only while occupied. Decline actual saves at the instance boundary,
    # including RootVehicle, and leave all non-rideable types unchanged.
    if name=='Fauna':
        for ride in ('GondolaEntity','DivingBellEntity'):
            s,n=re.subn(r'(\b'+ride+r'::new[^;]*?)\.disableSaving\(\)',r'\1',s)
            if n!=1:raise ValueError('Missing transient ride registration: '+ride)
    if name in ('GondolaEntity','DivingBellEntity'):
        signature='extends Entity {'
        if s.count(signature)!=1:raise ValueError('Missing transient ride: '+name)
        s=s.replace(signature,signature+'''
    @Override public boolean shouldSave(){return false;}
    @Override public boolean saveSelfNbt(NbtCompound nbt){return false;}''')
    if name in ('GondolaEntity','DivingBellEntity','BalloonEntity','RemnantEntity'):
        s=s.replace('extends Entity {','extends Entity {\n    @Override public boolean damage('+world+' w,net.minecraft.entity.damage.DamageSource source,float amount){return false;}')
    if name=='SpineEntity':
        s=s.replace('target && target.damage(getDamageSources()', 'target && getWorld() instanceof '+world+' impact && target.damage(impact,getDamageSources()')
    s=s.replace('e.damage(w.getDamageSources()', 'e.damage(('+world+')w,w.getDamageSources()')
    s=s.replace('a.damage(getDamageSources().thorns','a.damage(damageWorld,getDamageSources().thorns')
    s=re.sub(r'(\w+)\.damage\(p\.getDamageSources\(\)',r'\1.damage(p.getServerWorld(),p.getDamageSources()',s)
    s=s.replace('p.damage(npc.getDamageSources()', 'p.damage(w,npc.getDamageSources()')
    s=s.replace('player.damage(player.getDamageSources()','player.damage(player.getServerWorld(),player.getDamageSources()')
    s=re.sub(r'(\w+)\.damage\(getDamageSources\(\).mobAttack',r'\1.damage(('+world+r')getWorld(),getDamageSources().mobAttack',s)
    return s

def modern_items(s):
    s=re.sub(r'(getItemCooldownManager\(\)\.(?:isCoolingDown|set)\()((?:this\.asItem\(\))|(?:[\w.]+))',r'\1new net.minecraft.item.ItemStack(\2)',s)
    s=s.replace('.encode(registries)', '.toNbt(registries)')
    s=re.sub(r'new DustParticleEffect\(new Vector3f\(\(col.*?\),1.05f\)', 'new DustParticleEffect(col,1.05f)',s)
    return s

def adapt(name,s,version,loader):
    s=s.replace('net.minecraft.client.option.ParticlesMode', 'net.minecraft.particle.ParticlesMode')
    if name=='VillageLives':
        s=s.replace('at.getZ()+.5,p.getYaw(),0);','at.getZ()+.5,java.util.Set.of(),p.getYaw(),0,true);')
    if name=='CompassView':
        s=s.replace('d.drawTexture(PLATE,','d.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured,PLATE,')
    if name=='VillageSheet':
        s=s.replace('d.drawTexture(SHEET,','d.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured,SHEET,')
    s=blocks(name,s)
    s=mobs(name,s,version)
    s=modern_items(s)
    s=actions(s)
    if name=='Gear':s=equip(s,version)
    s=food(s)
    s=keys(name,s,version,loader)
    s=render(name,s,version)
    s=s.replace(', GenerationStep.Carver step','')
    return s

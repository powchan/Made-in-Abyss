"""Bind common sources to Forge's native lifecycle, registries, renderer and network."""
import re
from pathlib import Path

BASE=Path(__file__).parent/'forge/java'

def all_sources():
    for file in BASE.rglob('*.java'):
        yield file.relative_to(BASE),file.read_text('utf8')

SUBSTITUTIONS={
    ' implements ModInitializer':'',
    ' implements ClientModInitializer':'',
    '@Override public void onInitialize':'public void onInitialize',
    'FabricLoader.getInstance().getConfigDir()':'net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get()',
    'FabricItemGroup.builder()':'net.minecraft.item.ItemGroup.builder()',
    'StrippableBlockRegistry.register':'ForgeContent.addStrip',
    '        var fire=FlammableBlockRegistry.getDefaultInstance();\n':'',
    'fire.add(':'ForgeContent.flammable(',
    'FabricEntityTypeBuilder<T>':'EntityType.Builder<T>',
    '.trackRangeChunks(':'.maxTrackingRange(',
    '.trackedUpdateRate(':'.trackingTickInterval(',
    'var dims=EntityDimensions.fixed(d.width,d.height);':'',
    '.dimensions(dims)':'.setDimensions(d.width,d.height)',
    'FabricDefaultAttributeRegistry.register':'ForgeContent.addAttributes',
    'SpawnRestriction.register':'ForgeContent.addSpawn',
    'new SpawnEggItem(type,':'new net.minecraftforge.common.ForgeSpawnEggItem(()->type,',
    'ServerTickEvents.END_SERVER_TICK.register':'ForgeHooks.serverTick',
    'ServerTickEvents.END_WORLD_TICK.register':'ForgeHooks.worldTick',
    'handler.player':'player',
    'ServerLifecycleEvents.SERVER_STOPPED.register':'ForgeHooks.stopped',
    'ServerPlayerEvents.AFTER_RESPAWN.register':'ForgeHooks.respawn',
    'ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register':'ForgeHooks.change',
    'ServerLivingEntityEvents.ALLOW_DEATH.register((entity,source,damage)':'ForgeHooks.preventDeath((entity,source)',
    'ServerLivingEntityEvents.AFTER_DEATH.register':'ForgeHooks.afterDeath',
    'PacketByteBufs.create()':'ForgePackets.create()',
    'ServerPlayNetworking.':'ForgePackets.',
    '        FieldArt.init();\n':'',
    'DimensionRenderingRegistry.registerDimensionEffects':'ForgeClient.sky',
    'ClientPlayConnectionEvents.DISCONNECT.register((handler,':'ForgeClient.onLogout((',
    'HudRenderCallback.EVENT.register':'ForgeClient.hud',
    'ClientTickEvents.END_CLIENT_TICK.register':'ForgeClient.onTick',
    'BlockEntityRendererFactories.register':'ForgeClient.renderers.registerBlockEntityRenderer',
    'EntityRendererRegistry.register':'ForgeClient.renderers.registerEntityRenderer',
}

def adapt(path,text,version):
    name=path.stem
    if name=='HollowForm':
        start=text.index('    static void install(){')
        end=text.index('    @Override public void render',start)
        text=text[:start]+text[end:]
    if name=='DeepwellClient':
        text=text.replace('        HollowForm.install();\n','')
    if name=='ForgeClient' and version<(1,20,1):
        text=text.replace('e.getPlayerSkin(key)','e.getSkin(key)')
    if name=='ForgePackets' and version>=(1,20,2):
        text=text.replace('import net.minecraftforge.common.util.FakePlayer;\n','')
        text=text.replace('!(p instanceof FakePlayer) && ','')
        text=text.replace('import net.minecraftforge.network.simple.SimpleChannel;','import net.minecraftforge.network.SimpleChannel;\nimport net.minecraftforge.network.ChannelBuilder;')
        text=text.replace('import net.minecraftforge.network.NetworkRegistry;\n','')
        text=re.sub(r'    private static final String VERSION=.*?::equals\);',
                    '    private static final SimpleChannel CHANNEL=ChannelBuilder.named(Deepwell.id("display")).networkProtocolVersion(1).simpleChannel();',text,flags=re.S)
        text=text.replace('CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new Display(id,data));',
                          'CHANNEL.send(new Display(id,data),PacketDistributor.PLAYER.with(player));')
    if path.is_relative_to('dev/deepwell/forge') or name=='ForgeClient':
        return text
    if 'net.fabricmc' in text or 'Registry.register(' in text:
        text=re.sub(r'(^package [^;]+;)',r'\1\n\nimport dev.deepwell.forge.*;',text)
    text=re.sub(r'(?m)^import net\.fabricmc\..*;\n','',text)
    if 'net.fabricmc' in text:
        raise ValueError('Unmapped Fabric call: '+str(path))
    text=re.sub(r'\bRegistry\.register\(', 'ForgeContent.register(',text)
    text=re.sub(r'FabricBlockEntityTypeBuilder\.create\(([^;]+?)\)\.build\(\)',
                r'net.minecraft.block.entity.BlockEntityType.Builder.create(\1).build(null)',text)
    text=re.sub(r'FabricEntityTypeBuilder\.create\(([^,]+),\s*(\w+)::new\)',
                r'EntityType.Builder.create(\2::new,\1)',text)
    text=re.sub(r'\.dimensions\(EntityDimensions\.(?:changing|fixed)\(([^)]*)\)\)',r'.setDimensions(\1)',text)
    text=re.sub(r'ServerPlayConnectionEvents\.DISCONNECT\.register\(\(handler,\s*server\) -> ',r'ForgeHooks.disconnect(player -> ',text)
    text=re.sub(r'ClientPlayNetworking.registerGlobalReceiver\((Deepwell\.\w+),\s*\((\w+),\s*\w+,\s*buf,\s*sender\)',
                r'ForgeClient.receive(\1,(\2,buf)',text)
    for src,dst in SUBSTITUTIONS.items():
        text=text.replace(src,dst)
    if name=='Fauna':
        # The pending map exists only during registration. Later book lookups
        # must go through the live registry, after Forge has cleared this map.
        text=text.replace('Registries.ENTITY_TYPE.getId(type)','ForgeContent.pending(type)')
        text=re.sub(r'ForgeContent.addAttributes\((\w+),\s*',r'ForgeContent.addAttributes(\1,()->',text)
    if name=='Species':
        text=text.replace('var attributes=MobEntity.createMobAttributes()',
                          'java.util.function.Supplier<net.minecraft.entity.attribute.DefaultAttributeContainer.Builder> attributes=()->MobEntity.createMobAttributes()')
    if name in ('Fauna','Species'):
        text=text.replace('.build());','.build(id.toString()));')
    if name=='FieldArt':
        # Derive the layers from FieldArt itself. Maintaining a second list
        # dropped translucent blocks such as the bell hatch on Forge.
        start=text.index('        for(var s:dev.deepwell.world.Stratum.values())')
        end=text.index('        creature(Fauna.',start)
        layers=text[start:end]
        layers=layers.replace('BlockRenderLayerMap.INSTANCE.putBlock(b,RenderLayer.getCutout())','ForgeClient.cutout(b)')
        for method,dest in [('getCutout','cutout'),('getTranslucent','translucent')]:
            layers=layers.replace('BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.'+method+'(),','ForgeClient.'+dest+'(')
        if 'BlockRenderLayerMap' in layers:raise ValueError('Unmapped render layer')
        text=text[:start]+text[end:]
        text=text.replace('    static void init() {','    static void layers() {\n'+layers+'    }\n    static void init() {')
    return text

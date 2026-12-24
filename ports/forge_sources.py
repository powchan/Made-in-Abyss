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
    'Registries.ENTITY_TYPE.getId(type)':'ForgeContent.pending(type)',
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
        text=re.sub(r'ForgeContent.addAttributes\((\w+),\s*',r'ForgeContent.addAttributes(\1,()->',text)
    if name=='Species':
        text=text.replace('var attributes=MobEntity.createMobAttributes()',
                          'java.util.function.Supplier<net.minecraft.entity.attribute.DefaultAttributeContainer.Builder> attributes=()->MobEntity.createMobAttributes()')
    if name in ('Fauna','Species'):
        text=text.replace('.build());','.build(id.toString()));')
    if name=='FieldArt':
        text=re.sub(r'        for\(var s:dev\.deepwell\.world\.Stratum\.values\(\)\) \{.*?BlockRenderLayerMap\.INSTANCE\.putBlocks\([^;]+;\n','',text,flags=re.S)
        text=text.replace('    static void init() {','''    static void layers() {
        for (var s:dev.deepwell.world.Stratum.values())
            for (var block:dev.deepwell.depth.Band.of(s).cutouts()) ForgeClient.cutout(block);
        ForgeClient.cutout(Catalog.FLOWER,Catalog.BUSH,Catalog.BULB,Catalog.GLOW,Catalog.ROPE);
    }
    static void init() {''')
    return text

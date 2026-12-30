package dev.deepwell.client;

import dev.deepwell.Deepwell;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Eddies form only above live, submerged pores in the fourth layer. The
 * vanilla display tick discovers them. No vent list, chunk query, server
 * timer or packet, and no effect on the view from inside a sealed refuge.
 */
final class BasinMist extends SpriteBillboardParticle {
    private static long sample;
    private static int emitted;
    private final float span;

    private BasinMist(ClientWorld w,BlockPos at,MinecraftClient mc) {
        super(w,at.getX()+.5,at.getY()+.06,at.getZ()+.5);
        setSprite(mc.getSpriteAtlas(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).apply(Deepwell.id("block/cup_vapour")));
        collidesWithWorld=false;
        velocityMultiplier=.989f;
        maxAge=54+random.nextInt(27);
        double heading=w.getTime()*.012+at.getZ()*.17+at.getX()*.11;
        double turn=heading+random.nextDouble()*1.75-.875;
        velocityX=.059*Math.cos(turn);
        velocityZ=.059*Math.sin(turn);
        velocityY=.042+.048*random.nextDouble();
        span=1.75f+1.13f*random.nextFloat();
        scale=.48f;
        alpha=0;
    }

    static void emit(World world,BlockPos at) {
        var mc=MinecraftClient.getInstance();
        if(mc.world!=world||mc.player==null||mc.isPaused()||mc.player.squaredDistanceTo(at.getX()+.5,
                at.getY()+.5,at.getZ()+.5)>27*27)return;
        var mode=mc.options.getParticles().getValue();
        if(mode==ParticlesMode.MINIMAL)return;
        long tick=world.getTime();
        if(tick!=sample){sample=tick;emitted=0;}
        int cap=mode==ParticlesMode.DECREASED?1:2;
        if(emitted>=cap)return;
        if(world.getBlockState(at.down(5)).isOf(dev.deepwell.explore.Catalog.TERRACE))
            SpringColour.scatter(mc,at,mode==ParticlesMode.DECREASED);
        int n=mode==ParticlesMode.DECREASED?1:2;
        for(int i=0;i<n&&emitted<cap;i++){
            emitted++;
            mc.particleManager.addParticle(new BasinMist(mc.world,at,mc));
        }
    }

    @Override public ParticleTextureSheet getType(){return ParticleTextureSheet.TERRAIN_SHEET;}
    @Override public void tick(){
        super.tick();
        float t=age/(float)maxAge;
        float spread=1-(1-t)*(1-t);
        scale=.56f+span*spread;
        alpha=.65f*Math.min(1,t*6)*Math.min(1,Math.max(0,(1-t)*2));
    }
}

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

/** A dim, horizontal drift in the light. No server packets. Nearby
 * sprites fade out so a player looking down can still see each foothold. */
final class CurrentHaze extends SpriteBillboardParticle {
    private static long last;
    private static boolean started;
    private final float size;

    private CurrentHaze(ClientWorld w,BlockPos p,MinecraftClient mc){
        super(w,p.getX()+.5,p.getY()+.5,p.getZ()+.5);
        setSprite(mc.getSpriteAtlas(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).apply(Deepwell.id("block/current_haze")));
        collidesWithWorld=false;
        velocityMultiplier=.994f;
        maxAge=81+random.nextInt(25);
        double heading=w.getTime()*.0018;
        velocityX=.085*Math.cos(heading);
        velocityZ=.085*Math.sin(heading);
        velocityY=.008+random.nextFloat()*.008;
        size=3.8f+random.nextFloat()*2.3f;
        alpha=0;
    }
    static void emit(World world,BlockPos at){
        var mc=MinecraftClient.getInstance();
        if(mc.world!=world||mc.player==null||mc.isPaused()||at.getY()>-300
                ||!Deepwell.inside(world))return;
        var preference=mc.options.getParticles().getValue();
        if(preference==ParticlesMode.MINIMAL)return;
        long tick=world.getTime();
        if(started&&tick>=last&&tick-last<(preference==ParticlesMode.DECREASED?6:2))return;
        if(mc.player.squaredDistanceTo(at.getX()+.5,at.getY()+.5,at.getZ()+.5)<36)return;
        started=true;last=tick;
        mc.particleManager.addParticle(new CurrentHaze(mc.world,at,mc));
    }
    @Override public ParticleTextureSheet getType(){return ParticleTextureSheet.TERRAIN_SHEET;}
    @Override protected int getBrightness(float delta){return 0xf000f0;}
    @Override public void tick(){
        super.tick();
        var player=MinecraftClient.getInstance().player;
        if(player==null){markDead();return;}
        float ageFactor=age/(float)maxAge;
        float reach=(float)Math.max(0,Math.min(1,(player.squaredDistanceTo(x,y,z)-16)/48));
        scale=size*(.67f+ageFactor*.57f);
        alpha=.58f*reach*(float)Math.sin(ageFactor*Math.PI);
    }
}

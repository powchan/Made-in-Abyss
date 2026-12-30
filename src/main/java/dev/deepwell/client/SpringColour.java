package dev.deepwell.client;

import dev.deepwell.Deepwell;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;

/** Floating surface colour disperses at the player's feet. Only a
 * submerged vent above sinter emits. No water updates or server particles. */
final class SpringColour extends SpriteBillboardParticle {
    private static final int[] HUES={0xfc949b,0xffcb73,0xa6edc0,0x69f6f9,0xf6b9e7};
    private static long last;
    private static boolean started;
    private final float radius;
    private SpringColour(ClientWorld world,BlockPos at,MinecraftClient mc){
        super(world,at.getX()+.5,at.getY()+.018,at.getZ()+.5);
        setSprite(mc.getSpriteAtlas(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).apply(Deepwell.id("block/current_haze")));
        collidesWithWorld=false;
        maxAge=65+random.nextInt(21);
        radius=.57f+random.nextFloat()*.34f;
        int tone=HUES[Math.floorMod(at.getX()+at.getZ(),HUES.length)];
        setColor((tone>>16)/255f,(tone>>8&255)/255f,(tone&255)/255f);
        alpha=0;
    }
    static void scatter(MinecraftClient mc,BlockPos at,boolean limited){
        var w=mc.world;
        long time=w.getTime();
        if(started&&time>=last&&time-last<(limited?12:5))return;
        started=true;last=time;
        for(int i=0;i<(limited?2:6);i++){
            int x=w.random.nextInt(7)-3,z=w.random.nextInt(7)-3;
            var q=at.add(x,0,z);
            if(w.isAir(q)&&w.getBlockState(q.down()).isOf(Blocks.WATER))
                mc.particleManager.addParticle(new SpringColour(w,q,mc));
        }
    }
    @Override public ParticleTextureSheet getType(){return ParticleTextureSheet.TERRAIN_SHEET;}
    @Override protected int getBrightness(float delta){return 0xf000f0;}
    @Override public void tick(){
        super.tick();
        var p=MinecraftClient.getInstance().player;
        if(p==null){markDead();return;}
        double dx=x-p.getX(),dz=z-p.getZ();
        double dist=dx*dx+dz*dz;
        float phase=age/(float)maxAge;
        float reach=1;
        if(dist<5&&Math.abs(y-p.getY())<2.5){
            if(dist<.65){markDead();return;}
            reach=(float)((dist-.65)/4.35);
            move(.019*dx,0,.019*dz);
        }
        scale=radius*(1.23f-.38f*phase);
        alpha=.89f*reach*(float)Math.sin(phase*Math.PI);
    }
}

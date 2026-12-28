package dev.deepwell.client;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.world.Stratum;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import static java.lang.Math.*;

/**
 * A false mail balloon drifts the wrong way. It exists only in the affected
 * player's particle engine. No entity, collision, item or server-side scan.
 * Dust uses the player's normal particle settings. The ghost never steers the
 * camera, alters a block or puts a decoy in an adjacent room.
 */
final class FaultVision {
    private FaultVision(){}
    private static DustParticleEffect color(int col){
        return new DustParticleEffect(new Vector3f((col>>16&255)/255f,(col>>8&255)/255f,(col&255)/255f),1.05f);
    }
    private static final DustParticleEffect FOAM=color(0xffe5aa),RUST=color(0xe65849),ICE=color(0x9cdfea);
    private static Vec3d place,right;
    private static int last;

    static void tick(MinecraftClient mc){
        if(mc.isPaused())return;
        var p=mc.player;
        if(p==null||mc.world==null||p.isSpectator()||!Deepwell.inside(mc.world)
                ||Stratum.at(p.getBlockY())!=Stratum.FAULT||!p.hasStatusEffect(Catalog.VISION)){
            place=null;last=0;return;
        }
        var echo=p.getStatusEffect(Catalog.VISION);
        int remaining=echo==null?0:echo.getDuration();
        int age=68-remaining;
        if(place==null||remaining>last) {
            // Fix the apparition in space. Turning away leaves it behind.
            double yaw=toRadians(p.getYaw());
            right=new Vec3d(-cos(yaw),0,-sin(yaw));
            Vec3d dir=p.getRotationVec(1);
            Vec3d eye=p.getEyePos();
            place=eye.add(dir.multiply(4.65)).add(right.multiply(1.18));
        }
        last=remaining;
        if(age<0||age>=58||p.squaredDistanceTo(place)>144)return;
        // Interleaved points trace the envelope, the seam and its
        // suspended cargo. The silhouette fades before the sound dies.
        double swing=.31*sin(age*.055);
        double y=.82-.028*age;
        double phase=age*.036;
        for(int i=0;i<7;i++){
            double a=((age*11+i*7)%48)*PI/24;
            double x=.70*sin(a)*(1+.26*cos(a));
            double h=.81*cos(a);
            dot(mc,cos(a)<-.65?RUST:i==1||i==5?ICE:FOAM,swing+x,y+h);
            if(i<2)dot(mc,ICE,swing+x*.36,y+h);
        }
        double t=(age%5)/5.0;
        dot(mc,FOAM,swing+.22*(1-t),y-.72-.45*t);
        dot(mc,FOAM,swing-.22*(1-t),y-.72-.45*t);
        dot(mc,RUST,swing+.14*sin(phase*5),y-1.22);
    }
    private static void dot(MinecraftClient mc,DustParticleEffect dust,double x,double h){
        mc.world.addParticle(dust,place.x+right.x*x,place.y+h,place.z+right.z*x,0,-.005,0);
    }
}

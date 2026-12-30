package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.fauna.Fauna;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Landmark;
import dev.deepwell.world.Stratum;
import dev.deepwell.world.Transect;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Independent single-passenger lines at Orth and in the forest.
 * Their motion is visible to other players and contributes to strain.
 * No moving blocks or temporary platforms to repair after a disconnect. */
public final class GondolaEntity extends Entity {
    public static final int RISE=20, STEPS=RISE*8+32;
    public static final int ORTH_FOOT=226, ORTH_RISE=253-ORTH_FOOT;
    private static int rise(Landmark s){return s.layer()==Stratum.RIM?ORTH_RISE:RISE;}
    private static int heading(Landmark s){return s.layer()==Stratum.RIM?-1:1;}
    public static int steps(Landmark s){return rise(s)*8+32;}
    private Landmark site;
    private boolean up;
    private int step;
    public GondolaEntity(EntityType<? extends GondolaEntity> type,World w){super(type,w);}
    @Override protected void initDataTracker() {}
    @Override protected void readCustomDataFromNbt(NbtCompound tag) {}
    @Override protected void writeCustomDataToNbt(NbtCompound tag) {}
    public static BlockPos berth(Landmark s,boolean upper){
        if(s.layer()==Stratum.RIM)return s.point(26,upper?253:ORTH_FOOT,upper?-67:-63);
        return s.point(0,upper?RISE:0,upper?-12:-16);
    }
    private static boolean open(ServerWorld w,BlockPos p){
        if(!w.isChunkLoaded(p)||!w.getWorldBorder().contains(p))return false;
        var state=w.getBlockState(p);
        return state.isAir()||state.isOf(Catalog.ROPE);
    }
    private static boolean intact(ServerWorld w,BlockPos p){
        return w.isChunkLoaded(p)&&w.getBlockState(p).isOf(Catalog.HOIST);
    }
    public static boolean clear(ServerWorld w,Landmark s){
        if(!intact(w,berth(s,true))||!intact(w,berth(s,false)))return false;
        // The basket is wider than the rider. Check its corners too,
        // including the lip of the upper deck, before taking a passenger.
        var base=berth(s,false);
        for(int h=1;h<=rise(s)+3;h++){
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)
                if(!open(w,base.add(x,h,z)))return false;
            if(h>=3&&!w.getBlockState(base.up(h)).isOf(Catalog.ROPE))return false;
        }
        for(int i=2;i<=5;i++)for(int u=-1;u<=1;u++)for(int h=1;h<=3;h++){
            int run=heading(s)*i;
            if(!open(w,base.add(run*s.dx()+u*s.dz(),rise(s)+h,run*s.dz()-u*s.dx())))return false;
        }
        return true;
    }
    public static void board(ServerWorld w,ServerPlayerEntity p,BlockPos pos) {
        if(!Deepwell.inside(w))return;
        var layer=Stratum.at(pos.getY());
        if(layer!=Stratum.FOREST && layer!=Stratum.RIM){FieldBlock.say(p,"loose");return;}
        long seed=Surveyor.seed(w);
        var land=new Landform(seed);
        var s=layer==Stratum.RIM?Transect.frame(seed,land,layer):Landmark.forCell(seed,land,0,0,layer);
        var bottom=berth(s,false);var top=berth(s,true);
        if(!bottom.equals(pos)&&!top.equals(pos)){FieldBlock.say(p,"loose");return;}
        if(p.hasVehicle()||p.getAbilities().flying||p.isSpectator()||!p.isAlive()||p.isSneaking()
                ||!p.getBlockPos().equals(pos.up())||Math.abs(p.getY()-pos.getY()-1)>.04
                ||Math.abs(p.getX()-.5-pos.getX())>.35||Math.abs(p.getZ()-.5-pos.getZ())>.35){
            FieldBlock.say(p,"ride");return;
        }
        if(!clear(w,s)){FieldBlock.say(p,"jam");return;}
        // A second interaction can arrive on the same tick, before a
        // newly loaded entity section is included in spatial queries.
        for(var rider:w.getServer().getPlayerManager().getPlayerList())
            if(rider.getVehicle() instanceof GondolaEntity cabin && cabin.isAlive() && cabin.getWorld()==w
                    && cabin.site!=null && cabin.site.layer()==layer){
                FieldBlock.say(p,"occupied");return;
            }
        if(!w.getEntitiesByClass(GondolaEntity.class,new Box(bottom).expand(6,rise(s)+3,6),Entity::isAlive).isEmpty()){
            FieldBlock.say(p,"occupied");return;
        }
        var car=new GondolaEntity(Fauna.GONDOLA,w);
        car.site=s;car.up=pos.equals(bottom);car.step=car.up?0:steps(s);
        car.setPosition(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5);
        if(!w.spawnEntity(car)||!p.startRiding(car,true)){
            car.discard();FieldBlock.say(p,"occupied");return;
        }
        FieldBlock.say(p,layer==Stratum.RIM?(car.up?"cable_up":"cable_down"):(car.up?"hoist_up":"hoist_down"));
        car.rattle(w);
    }
    private void rattle(ServerWorld w) {
        w.playSound(null,getBlockPos(),SoundEvents.BLOCK_CHAIN_PLACE,SoundCategory.BLOCKS,.52f,.83f);
    }
    @Override public void tick(){
        super.tick();
        if(!(getWorld() instanceof ServerWorld w))return;
        if(site==null||!(getFirstPassenger() instanceof ServerPlayerEntity p)||!p.isAlive()){
            discard();return;
        }
        p.fallDistance=0;
        if(age<=7)return;
        if(step==(up?steps(site):0)){
            w.playSound(null,getBlockPos(),SoundEvents.BLOCK_BELL_USE,SoundCategory.BLOCKS,.48f,1.3f);
            discard();return;
        }
        int next=step+(up?1:-1);
        var base=berth(site,false);
        double run=heading(site)*Math.max(0,next-8*rise(site))/8.0;
        double height=Math.min(rise(site),next/8.0);
        Vec3d dest=new Vec3d(base.getX()+.5+site.dx()*run,base.getY()+1+height,base.getZ()+.5+site.dz()*run);
        Vec3d delta=dest.subtract(getPos());
        // Stop before crossing any new wall or ceiling. The central rope
        // catches a rider on a vertical stop. The upper track is over a deck.
        var cell=new BlockPos((int)Math.floor(dest.x),(int)Math.floor(dest.y),(int)Math.floor(dest.z));
        if(delta.lengthSquared()>.025 || !intact(w,base) || !intact(w,berth(site,true))
                || !open(w,cell)||!open(w,cell.up())||!open(w,cell.up(2))
                || !w.isSpaceEmpty(p,p.getBoundingBox().stretch(delta))
                || !w.isSpaceEmpty(this,getBoundingBox().stretch(delta).stretch(0,2,0))){
            Deepwell.LOG.debug("Stopped hoist at {} before step {}, rider at {}",getPos(),next,p.getPos());
            FieldBlock.say(p,"jam");discard();return;
        }
        move(MovementType.SELF,delta);
        if(getPos().squaredDistanceTo(dest)>.0001){
            FieldBlock.say(p,"jam");discard();return;
        }
        step=next;
        if(age%20==0)rattle(w);
    }
}

package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.fauna.Fauna;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Landmark;
import dev.deepwell.world.Stratum;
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

/** A temporary single-passenger basket between the bridge and the tree
 * hollow. Its motion is visible to other players and contributes to strain.
 * No moving blocks or temporary platforms to repair after a disconnect. */
public final class GondolaEntity extends Entity {
    public static final int RISE=20, STEPS=RISE*8+32;
    private Landmark site;
    private boolean up;
    private int step;
    public GondolaEntity(EntityType<? extends GondolaEntity> type,World w){super(type,w);}
    @Override protected void initDataTracker() {}
    @Override protected void readCustomDataFromNbt(NbtCompound tag) {}
    @Override protected void writeCustomDataToNbt(NbtCompound tag) {}
    public static BlockPos berth(Landmark s,boolean upper){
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
        for(int y=1;y<=RISE+3;y++){
            for(int u=-1;u<=1;u++)for(int v=-17;v<=-15;v++)
                if(!open(w,s.point(u,y,v)))return false;
            if(y>=3&&!w.getBlockState(s.point(0,y,-16)).isOf(Catalog.ROPE))return false;
        }
        for(int v=-15;v<=-12;v++)for(int h=1;h<=3;h++)if(!open(w,s.point(0,h+RISE,v)))return false;
        return true;
    }
    public static void board(ServerWorld w,ServerPlayerEntity p,BlockPos pos) {
        if(!Deepwell.inside(w)||Stratum.at(pos.getY())!=Stratum.FOREST)return;
        long seed=Surveyor.seed(w);
        var s=Landmark.forCell(seed,new Landform(seed),0,0,Stratum.FOREST);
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
            if(rider.getVehicle() instanceof GondolaEntity cabin && cabin.isAlive() && cabin.getWorld()==w){
                FieldBlock.say(p,"occupied");return;
            }
        if(!w.getEntitiesByClass(GondolaEntity.class,new Box(bottom).expand(6,23,6),Entity::isAlive).isEmpty()){
            FieldBlock.say(p,"occupied");return;
        }
        var car=new GondolaEntity(Fauna.GONDOLA,w);
        car.site=s;car.up=pos.equals(bottom);car.step=car.up?0:STEPS;
        car.setPosition(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5);
        if(!w.spawnEntity(car)||!p.startRiding(car,true)){
            car.discard();FieldBlock.say(p,"occupied");return;
        }
        FieldBlock.say(p,car.up?"hoist_up":"hoist_down");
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
        if(step==(up?STEPS:0)){
            w.playSound(null,getBlockPos(),SoundEvents.BLOCK_BELL_USE,SoundCategory.BLOCKS,.48f,1.3f);
            discard();return;
        }
        int next=step+(up?1:-1);
        var base=berth(site,false);
        double run=Math.max(0,next-8*RISE)/8.0;
        double height=Math.min(RISE,next/8.0);
        Vec3d dest=new Vec3d(base.getX()+.5+site.dx()*run,base.getY()+1+height,base.getZ()+.5+site.dz()*run);
        Vec3d delta=dest.subtract(getPos());
        // Stop before crossing any new wall or ceiling. The central rope
        // catches a rider on a vertical stop. The upper track is over a deck.
        var cell=new BlockPos((int)Math.floor(dest.x),(int)Math.floor(dest.y),(int)Math.floor(dest.z));
        if(delta.lengthSquared()>.025 || !intact(w,base) || !intact(w,berth(site,true))
                || !open(w,cell)||!open(w,cell.up())||!open(w,cell.up(2))
                || !w.isSpaceEmpty(p,p.getBoundingBox().stretch(delta))){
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

package dev.deepwell.ruins;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.wild.*;
import dev.deepwell.world.Stratum;
import net.minecraft.block.*;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.*;
import static net.minecraft.state.property.Properties.LIT;

/** All devices run on use or contact. No block entities, chunk loaders or ticking searches. */
public class Mechanism extends Block {
    public static final IntProperty MARK=IntProperty.of("mark",0,2);
    private final Band b;
    private final String form;
    private Mechanism(Band band,String k,Settings s){super(s);b=band;form=k;}
    public static Mechanism create(Band band,String k,String type){
        var s=Settings.copy(Blocks.STONE_BRICKS).pistonBehavior(PistonBehavior.BLOCK).requiresTool()
                .strength(2.1f,6).sounds(BlockSoundGroup.COPPER);
        return switch(type){
            case "rune" -> new Rune(band,k,s.luminance(v->13));
            case "switch"-> new Switch(band,k,s.luminance(v->k.equals("ward")&&v.get(LIT)?15:0));
            default-> new Mechanism(band,k,s.luminance(v->k.equals("trap")?2:8));
        };
    }
    private static final class Rune extends Mechanism {
        Rune(Band b,String k,Settings s){super(b,k,s);setDefaultState(getDefaultState().with(MARK,0));}
        @Override protected void appendProperties(StateManager.Builder<Block,BlockState> b){b.add(MARK);}
    }
    private static final class Switch extends Mechanism {
        private final boolean alarm;
        Switch(Band b,String k,Settings s){super(b,k,s);alarm=k.equals("ward");setDefaultState(getDefaultState().with(LIT,false));}
        @Override protected void appendProperties(StateManager.Builder<Block,BlockState> b){b.add(LIT);}
        @Override public boolean emitsRedstonePower(BlockState s){return alarm;}
        @Override public int getWeakRedstonePower(BlockState s,BlockView w,BlockPos p,Direction d){return alarm&&s.get(LIT)?15:0;}
        @Override public void scheduledTick(BlockState s,ServerWorld w,BlockPos p,Random r){
            if(alarm&&s.get(LIT))w.setBlockState(p,s.with(LIT,false),NOTIFY_ALL);
        }
    }
    public static void tell(ServerPlayerEntity p,String key,Object... args){
        p.sendMessage(Text.translatable("deepwell.hallmsg."+key,args).formatted(Formatting.AQUA),false);
    }
    @Override public ActionResult onUse(BlockState s,World level,BlockPos pos,PlayerEntity user,Hand hand,BlockHitResult hit) {
        if(form.equals("trap")||hand!=Hand.MAIN_HAND||!user.canModifyBlocks()||user.isSpectator())return ActionResult.PASS;
        if(level.isClient)return ActionResult.SUCCESS;
        if(!(level instanceof ServerWorld w)||!(user instanceof ServerPlayerEntity p)||!w.canPlayerModifyAt(p,pos))return ActionResult.FAIL;
        switch(form){
            case "guide","rune","vault" -> Trial.use(b,form,s,w,pos,p);
            case "altar","trophy" -> { /* Legacy blocks retain their saved state only. */ }
            case "cache" -> {
                if(!p.getMainHandStack().isEmpty()){tell(p,"free");break;}
                if(w.setBlockState(pos,b.state("glyph"),NOTIFY_ALL)){
                    p.getInventory().offerOrDrop(b.stack("fruit",3));
                    p.getInventory().offerOrDrop(b.stack("ingot",1));
                    p.getInventory().offerOrDrop(new ItemStack(Items.TORCH,6));
                    w.playSound(null,pos,SoundEvents.BLOCK_CHEST_OPEN,SoundCategory.BLOCKS,.75f,1f);
                    tell(p,"stock");
                }
            }
            case "landmark" -> SiteUse.visit(b,w,pos,p);
            case "atlas" -> SiteUse.atlas(p);
            case "workshop" -> Workshop.use(b,w,pos,p);
            case "ward" -> {
                int count=w.getEntitiesByClass(HostileEntity.class,new Box(pos).expand(16),
                        e->e.isAlive()&&e.squaredDistanceTo(pos.toCenterPos())<=256).size();
                w.setBlockState(pos,s.with(LIT,count>0),NOTIFY_ALL);
                if(count>0)w.scheduleBlockTick(pos,this,100);
                tell(p,"alarm",count);
            }
        }
        return ActionResult.CONSUME;
    }
    // A false call or alarm in the forest can attract one nearby bird. Repeated
    // alarms must never create a flock or redirect an existing fight.
    private static void alertBird(ServerWorld w,ServerPlayerEntity p) {
        var bird=Species.site(0);
        Hunter closest=null;
        double best=100;
        for(var h:w.getEntitiesByClass(Hunter.class,p.getBoundingBox().expand(10),
                h->h.isAlive()&&h.kind()==bird&&h.squaredDistanceTo(p)<=100)){
            if(h.getTarget()==p)return;
            double distance=h.squaredDistanceTo(p);
            if(h.getTarget()==null&&distance<=best&&h.canSee(p)){
                closest=h;
                best=distance;
            }
        }
        if(closest!=null)closest.setTarget(p);
    }
    static boolean alert(ServerWorld w,ServerPlayerEntity p,BlockPos pos,Band b) {
        if(!Deepwell.inside(w)||Stratum.at(pos.getY())!=b.layer)return false;
        // Keep previously generated alarms working without spawning legacy hunters.
        if(b.layer==Stratum.RIM)return true;
        if(b.layer==Stratum.FOREST){
            if(w.getDifficulty()!=Difficulty.PEACEFUL&&!p.isCreative()&&!p.isSpectator())alertBird(w,p);
            return true;
        }
        if(w.getDifficulty()==Difficulty.PEACEFUL||!w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)
                ||w.getEntitiesByClass(Hunter.class,new Box(pos).expand(14),Entity::isAlive).size()>=5)return false;
        int k=w.random.nextInt(4);
        for(int i=0;i<4;i++){
            var species=Species.get(b,4+((i+k)&3));
            for(Direction d:Direction.Type.HORIZONTAL)for(int dy:new int[]{1,0,-1}){
                var q=pos.offset(d,2).up(dy);
                if(Stratum.at(q.getY())!=b.layer)continue;
                var hunter=species.spawn(w,q,SpawnReason.TRIGGERED);
                if(hunter!=null){if(!p.isCreative())hunter.setTarget(p);return true;}
            }
        }
        return false;
    }
    @Override public void onSteppedOn(World level,BlockPos pos,BlockState s,Entity e){
        if(!form.equals("trap")||!(level instanceof ServerWorld w)||!(e instanceof ServerPlayerEntity p)
                ||p.isCreative()||p.isSpectator()||p.isSneaking()||!w.getBlockState(pos).isOf(this))return;
        if(alert(w,p,pos,b)){
            w.setBlockState(pos,b.state("tiles"),NOTIFY_ALL);
            w.playSound(null,pos,SoundEvents.BLOCK_BELL_USE,SoundCategory.HOSTILE,.85f,1.5f);
            tell(p,"trap");
        }
    }
}

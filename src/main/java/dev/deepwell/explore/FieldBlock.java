package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import dev.deepwell.Deepwell;
import dev.deepwell.wild.Ecology;
import dev.deepwell.world.Stratum;
import net.minecraft.block.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** No block ticks or block entities. Ambient particles are client-local.
 * Water sheets and the altar change movement on both sides of the connection. */
public final class FieldBlock extends Block {
    private static final MapCodec<FieldBlock> CODEC=createCodec(FieldBlock::new);
    public static java.util.function.BiConsumer<World,BlockPos> drift=(world,pos)->{};
    public static java.util.function.BiConsumer<World,BlockPos> vapour=(world,pos)->{};
    public FieldBlock(Settings settings){super(settings);}
    @Override public MapCodec<FieldBlock> getCodec(){return CODEC;}

    @Override public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        // One floor, different collision for the bell and for bystanders.
        // There is no shared opening, block replacement or chunk ticket.
        if ((this==Catalog.CRADLE||this==Catalog.HATCH) && context instanceof EntityShapeContext c &&
                DivingBellEntity.hatch(c.getEntity()))
            return VoxelShapes.empty();
        return super.getCollisionShape(state,world,pos,context);
    }

    @Override public boolean isSideInvisible(BlockState state,BlockState adjacent,net.minecraft.util.math.Direction side){
        if((this==Catalog.HATCH||this==Catalog.UPSTREAM||this==Catalog.FLOE||this==Catalog.MIMIC)&&adjacent.isOf(this))return true;
        return super.isSideInvisible(state,adjacent,side);
    }

    @Override public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (this!=Catalog.UPSTREAM || entity.isSpectator() || entity.hasVehicle())return;
        var v=entity.getVelocity();
        double speed=entity.isSneaking()?-.145:.235;
        entity.setVelocity(v.x,speed,v.z);
        entity.fallDistance=0;
    }

    @Override public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        double x=pos.getX()+random.nextDouble(),z=pos.getZ()+random.nextDouble();
        int y=pos.getY();
        if(this==Catalog.GLEAM||this==Catalog.WISP){
            if(this==Catalog.WISP||world.isAir(pos.up()))drift.accept(world,pos.up());
            else if(world.isAir(pos.down()))drift.accept(world,pos.down());
        }
        if(this==Catalog.STEAM) {
            int top=1;
            while(top<=8 && world.getBlockState(pos.up(top)).isOf(Blocks.WATER))top++;
            var surface=pos.up(top);
            if(world.isAir(surface)){
                world.addParticle(ParticleTypes.CLOUD,x,y+top,z,0,.096,0);
                if(top>1 && Deepwell.inside(world) && Stratum.at(y)==Stratum.GOBLETS)
                    vapour.accept(world,surface);
            }
        } else if(this==Catalog.UPSTREAM && random.nextInt(5)==0) {
            world.addParticle(ParticleTypes.BUBBLE_POP,x,y+.7,z,0,.16,0);
            if(random.nextInt(72)==0)world.playSound(x,y,z,SoundEvents.BLOCK_WATER_AMBIENT,SoundCategory.BLOCKS,.42f,1.4f,false);
        } else if(this==Catalog.FALSE_BLOOM && random.nextInt(7)==0) {
            world.addParticle(ParticleTypes.ASH,x,y+.81,z,.006,.01,0);
        } else if(this==Catalog.MIMIC && random.nextInt(13)==0) {
            world.addParticle(ParticleTypes.MYCELIUM,x,y+.89,z,0,.001,0);
        } else if(this==Catalog.DARK_EYE && random.nextInt(4)==0){
            world.addParticle(ParticleTypes.SQUID_INK,x,y+1.3,z,0,.036,0);
        } else if(this==Catalog.WISP && random.nextInt(12)==0) {
            world.addParticle(ParticleTypes.END_ROD,x,y+.5,z,.028,.006,-.014);
        } else if(this==Catalog.GLEAM && random.nextInt(15)==0 && world.isAir(pos.up())){
            world.addParticle(ParticleTypes.END_ROD,x,y+1,z,.012,.017,-.006);
        } else if(this==Catalog.ORGAN && random.nextInt(14)==0) {
            world.addParticle(ParticleTypes.CRIMSON_SPORE,x,y+1,z,0,.04,0);
        } else if(this==Catalog.SCOUR && random.nextInt(12)==0) {
            world.addParticle(ParticleTypes.FALLING_SPORE_BLOSSOM,x,y+1.3,z,.02,0,.02);
        }
    }

    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        var held=player.getStackInHand(hand);
        boolean egg=this==Catalog.STEAM && held.isOf(Catalog.SPRING_EGG);
        boolean jar=this==Catalog.MIMIC && held.isOf(Items.GLASS_BOTTLE);
        boolean read=(this==Catalog.HOIST || this==Catalog.CASE || this==Catalog.TOLL || this==Catalog.RIM_SEAL ||
                this==Catalog.ORGAN || this==Catalog.GLEAM || this==Catalog.MIST_BUD)&&held.isEmpty();
        boolean room=this==Catalog.LAP||this==Catalog.COCOON||this==Catalog.DARK_EYE;
        if((room||this==Catalog.CASE)&&hand!=Hand.MAIN_HAND)return ActionResult.PASS;
        if(!read&&!egg&&!jar&&!room&&this!=Catalog.CRADLE&&this!=Catalog.HATCH)return ActionResult.PASS;
        if(world.isClient)return ActionResult.SUCCESS;
        if(!(player instanceof ServerPlayerEntity p) || player.isSpectator())return ActionResult.FAIL;
        ServerWorld w=p.getServerWorld();
        if(jar || egg) {
            if(!player.canModifyBlocks() || !world.canPlayerModifyAt(player,pos))return ActionResult.FAIL;
            if(egg && !world.getBlockState(pos.up()).isOf(Blocks.WATER)) {
                say(p,"dry");return ActionResult.CONSUME;
            }
            if(!p.isCreative())held.decrement(1);
            p.getInventory().offerOrDrop(new ItemStack(jar?Catalog.SAMPLE:Catalog.HOT_EGG));
            w.playSound(null,pos,jar?SoundEvents.ITEM_BOTTLE_FILL:SoundEvents.BLOCK_FIRE_EXTINGUISH,SoundCategory.BLOCKS,.6f,1.4f);
            say(p,jar?"bottle":"boil");
        }else if(!Deepwell.inside(w))say(p,"outside");
        else if(room)dev.deepwell.ruins.SiteUse.room(w,pos,p);
        else if(this==Catalog.HOIST) GondolaEntity.board(w,p,pos);
        else if(this==Catalog.CRADLE||this==Catalog.HATCH) DivingBellEntity.board(w,p,pos,hand);
        else if(this==Catalog.GLEAM)say(p,"tide");
        else if(this==Catalog.TOLL) Ecology.lure(w,p,pos);
        else if(this==Catalog.RIM_SEAL && player.isSneaking())say(p,"orth_path");
        else if(this==Catalog.RIM_SEAL){
            var book=Folio.get(w);
            int layers=Integer.bitCount(book.visited(p.getUuid())&127);
            say(p,"plaque",p.getName(),layers,Relic.counted(book.known(p.getUuid())),book.pending(p.getUuid()));
        }else if(this==Catalog.CASE) {
            MemoryItem.readCase(w,p,pos);
        }else if(this==Catalog.MIST_BUD)say(p,"north");
        else {
            say(p,"vent");
            w.playSound(null,pos,SoundEvents.BLOCK_SCULK_SENSOR_CLICKING,SoundCategory.AMBIENT,.8f,.48f);
        }
        return ActionResult.CONSUME;
    }
    public static void say(ServerPlayerEntity p,String key,Object...args){
        p.sendMessage(Text.translatable("deepwell.expedition."+key,args),false);
    }
}

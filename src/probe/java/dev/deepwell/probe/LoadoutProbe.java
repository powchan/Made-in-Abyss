package dev.deepwell.probe;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.depth.Gear;
import java.nio.file.Files;
import java.util.Locale;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

/** Real movement packets on a disposable survival client, with an identical
 * water landing and two negative controls. Never inject velocity or effects. */
public final class LoadoutProbe extends ClientProbe {
    private static final BlockPos FLOOR=new BlockPos(26,260,16);
    private static final int DEPTH=24;
    private static final String[] CASES={"unequipped","mixed","fault-standing","fault-sneaking","vortex-sneaking"};
    private final StringBuilder log=new StringBuilder("case,clientTicks,clientSlow,serverSamples,serverSneak,serverSlow,serverMinVy,serverMaxFall\n");
    private final int[] durations=new int[CASES.length];
    private int step,elapsed;
    private boolean slow;
    private volatile boolean sample;
    private int ticks,sneaking,slowed;
    private double minSpeed,maxFall;
    private boolean passed=true;

    @Override public void onInitializeClient(){
        super.onInitializeClient();
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(!sample)return;
            for(var p:server.getPlayerManager().getPlayerList()){
                if(!Deepwell.inside(p.getWorld()) || p.isOnGround()||p.isTouchingWater())continue;
                ticks++;
                minSpeed=Math.min(minSpeed,p.getVelocity().y);
                maxFall=Math.max(maxFall,p.fallDistance);
                if(p.isSneaking())sneaking++;
                if(p.hasStatusEffect(StatusEffects.SLOW_FALLING))slowed++;
            }
        });
    }

    private void prepare(ServerPlayerEntity p){
        var w=p.getServerWorld();
        if(step==0)for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
            for(int dy=-DEPTH-3;dy<=4;dy++){
                boolean wall=x!=0||z!=0;
                var block=dy==-DEPTH-3?Blocks.SEA_LANTERN:wall?Blocks.GLASS:dy<=-DEPTH?Blocks.WATER:Blocks.AIR;
                w.setBlockState(FLOOR.add(x,dy,z),block.getDefaultState());
            }
        }
        w.setBlockState(FLOOR,Blocks.GLASS.getDefaultState());
        for(var type:ArmorItem.Type.values()){
            int layer=step==4?6:step==1&&type==ArmorItem.Type.HELMET?0:2;
            p.equipStack(type.getEquipmentSlot(),step==0?ItemStack.EMPTY:Band.at(layer).stack(type.name().toLowerCase(Locale.ROOT),1));
        }
        require(Gear.worn(p)==(step<2?null:Band.at(step==4?6:2).layer),"Unexpected suit "+CASES[step]);
        p.clearStatusEffects();
        p.teleport(w,FLOOR.getX()+.5,FLOOR.getY()+1,FLOOR.getZ()+.5,0,85);
        p.fallDistance=0;
        p.playerScreenHandler.sendContentUpdates();
    }
    private void release(ServerPlayerEntity p){
        require((step!=2)==p.isSneaking(),"Server has not received correct sneak state");
        ticks=sneaking=slowed=0;
        minSpeed=maxFall=0;
        sample=true;
        p.getServerWorld().removeBlock(FLOOR,false);
    }
    @Override protected void step(MinecraftClient mc)throws Exception {
        if(phase<5){super.step(mc);return;}
        var p=mc.player;
        if(p==null||mc.world==null||mc.currentScreen!=null||mc.getOverlay()!=null)return;
        require(Deepwell.inside(mc.world)&&!p.isCreative()&&!p.isSpectator(),"Expected survival dimension");
        switch(phase){
            case 5->{
                mc.options.sneakKey.setPressed(step!=2);
                server(mc,this::prepare);
                next(26);
            }
            case 6->{
                mc.options.sneakKey.setPressed(step!=2);
                if(!p.isOnGround()||p.getBlockY()!=FLOOR.getY()+1||p.isSneaking()!=(step!=2))return;
                require(p.getHealth()==20,"Not a clean start");
                require(!p.hasStatusEffect(StatusEffects.SLOW_FALLING),"Previous effect");
                server(mc,this::release);
                elapsed=0;slow=false;
                next(0);
            }
            case 7->{
                mc.options.sneakKey.setPressed(step!=2);
                if(p.getY()<FLOOR.getY()+.999)elapsed++;
                slow|=p.hasStatusEffect(StatusEffects.SLOW_FALLING);
                if(!p.isTouchingWater())return;
                sample=false;
                require(p.getHealth()==20&&elapsed>10,"Expected water landing");
                next(3);
            }
            case 8->{
                mc.options.sneakKey.setPressed(false);
                durations[step]=elapsed;
                String row=String.format(Locale.ROOT,"%s,%d,%s,%d,%d,%d,%.4f,%.4f",CASES[step],elapsed,slow,ticks,sneaking,slowed,minSpeed,maxFall);
                Deepwell.LOG.info("[PLAYTEST] fall {}",row);
                Files.writeString(results.resolve("falls.csv"),log.append(row).append("\n"));
                boolean expected=step>=3;
                passed&=(step==2?sneaking==0:sneaking>0)&&ticks>5&&slow==expected&&(slowed>0)==expected;
                if(++step<CASES.length){phase=5;frame=0;wait=8;return;}
                require(passed&&durations[3]>durations[0]+8&&durations[4]>durations[0]+8,"Check suit effects against falls.csv");
                Files.writeString(results.resolve("PASS.txt"),"Survival movement over 24 blocks. Both full suits slow crouched falls. No effect for bare, mixed or standing controls.\n");
                stop=true;mc.scheduleStop();
            }
        }
    }
}

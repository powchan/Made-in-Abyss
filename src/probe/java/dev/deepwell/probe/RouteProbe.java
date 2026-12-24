package dev.deepwell.probe;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.explore.Catalog;
import dev.deepwell.ruins.*;
import dev.deepwell.world.*;
import java.nio.file.Files;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.world.BackupPromptScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * Hands and positions are set up by the harness. Actions run through ordinary
 * survival right-click packets against generated structures in the production jar.
 * No progress, loot, target block or gate is injected by this driver.
 */
public final class RouteProbe extends ClientProbe {
    private record Step(String name,BlockPos pos,String form,Item held,boolean sneak) {}
    private final List<Step> route=new ArrayList<>();
    private final List<Hall> explored=new ArrayList<>();
    private int layer,index;
    private Step current;
    private void click(String name,BlockPos pos,String form,Item held,boolean sneak){
        route.add(new Step(name,pos,form,held,sneak));
    }
    private void rune(Hall h,int n,Item offer,boolean reverse){click("node-"+n,h.node(n),"rune",offer,reverse);}
    private void plan(ServerPlayerEntity p){
        var b=Band.at(layer);
        var w=p.getServerWorld();
        var h=Surveyor.plan(w,new BlockPos(0,b.layer.top(),0));
        explored.add(h);
        index=0;
        route.clear();
        click("read",h.sign(),"guide",null,false);
        click("locked",h.vault(),"vault",null,false);
        switch(b.layer){
            case RIM->{for(int n=0;n<3;n++)rune(h,h.pitch(n),null,false);}
            case FOREST->{
                for(int n=0;n<3;n++)rune(h,n,null,true);
                rune(h,h.real(),Catalog.WHISTLES.get(0),false);
            }
            case FAULT,SEA->{for(int n=0;n<3;n++)rune(h,n,null,false);}
            case GOBLETS->{
                rune(h,0,Items.WATER_BUCKET,false);
                rune(h,1,b.item("leaf"),false);
                rune(h,2,Catalog.DEW,false);
            }
            case CITY->{
                if(h.balance()!=5)rune(h,h.balance()==7?0:1,null,false);
                rune(h,2,null,false);
            }
            case VORTEX->{
                // Exercise the sneak-click direction twice before solving.
                rune(h,2,null,true);rune(h,2,null,false);
                int carry=0;
                for(int j=0;j<3;j++){
                    int times=Math.floorMod(h.target(j)-carry,4);
                    for(int n=0;n<(times==3?1:times);n++)rune(h,j,null,times==3);
                    carry=times;
                }
            }
        }
        click("claim",h.vault(),"vault",null,false);
        click("repeat",h.vault(),"vault",null,false);
        Deepwell.LOG.info("[PLAYTEST] route {} {} actions={} turn={}",b.layer,h.sign(),route.size(),h.turn());
        move(p);
    }
    private void move(ServerPlayerEntity p){
        current=route.get(index);
        BlockPos pos=current.pos;
        var w=p.getServerWorld();
        w.getChunk(pos);
        require(w.getBlockState(pos).isOf(Band.at(layer).block(current.form)),"Missing natural "+current);
        require(!p.isCreative()&&!p.isSpectator(),"Expected survival");
        p.setStackInHand(Hand.MAIN_HAND,current.held==null?ItemStack.EMPTY:new ItemStack(current.held));
        p.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
        p.playerScreenHandler.sendContentUpdates();
        p.teleport(w,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,90,89);
        p.fallDistance=0;
    }
    private void check(ServerPlayerEntity p){
        var b=Band.at(layer);
        var h=explored.get(layer);
        var state=TrialLedger.get(p.getServerWorld()).read(p.getUuid(),h.vault().asLong());
        var inv=p.getInventory();
        boolean paid=current.name.equals("claim")||current.name.equals("repeat");
        require(state.claimed()==paid,"Unexpected claim "+b.layer+" "+current.name+" "+state);
        require(inv.count(b.item("prize"))==(paid?1:0)&&inv.count(b.item("token"))==(paid?1:0),"Rewards mismatch "+b.layer+" "+current.name);
        if(current.name.equals("claim")){
            for(int n=0;n<2;n++){
                Item want=b.item(n==0?"prize":"token");
                int spare=9+2*layer+n;
                require(inv.getStack(spare).isEmpty(),"Occupied cargo");
                for(int k=0;k<9;k++)if(inv.getStack(k).isOf(want)){inv.setStack(spare,inv.removeStack(k));break;}
                require(inv.getStack(spare).isOf(want),"Reward did not reach hotbar");
            }
        }
        if(current.held==Items.WATER_BUCKET)require(inv.count(Items.BUCKET)==1,"Bucket missing");
        if(layer==6&&index==2)require(state.bits()==48,"Reverse did not turn the last ring");
        if(current.name.equals("repeat"))Deepwell.LOG.info("[PLAYTEST] vault {} unique claim confirmed",b.layer);
        if(++index<route.size())move(p);
    }
    private void verifyAll(ServerPlayerEntity p){
        require(explored.size()==7,"Missing layer");
        var ledger=TrialLedger.get(p.getServerWorld());
        for(var h:explored){
            var b=Band.of(h.layer());
            var state=ledger.read(p.getUuid(),h.vault().asLong());
            require(state.claimed()&&state.solved(),"Lost vault claim "+b.layer);
            require(p.getInventory().count(b.item("prize"))==1&&p.getInventory().count(b.item("token"))==1,"Lost items "+b.layer);
        }
    }
    @Override protected void step(MinecraftClient mc)throws Exception {
        // Reuse the base probe's quit, reopen and backup-confirmation path.
        if (phase==19 && mc.currentScreen instanceof BackupPromptScreen) {
            photo(mc,"backup-prompt");
            super.step(mc);
            return;
        }
        if (phase<5 || phase==17 || phase==18) {
            super.step(mc);
            return;
        }
        var p=mc.player;
        if(p==null||mc.world==null||mc.getOverlay()!=null)return;
        if(phase==21&&mc.currentScreen instanceof InventoryScreen){
            photo(mc,"reward-inventory");
            mc.currentScreen.close();phase=22;wait=10;return;
        }
        if(mc.currentScreen!=null||!Deepwell.inside(mc.world))return;
        switch(phase){
            case 5->{
                server(mc,this::plan);
                next(20);
            }
            case 6->{
                if(index==route.size()){
                    mc.options.sneakKey.setPressed(false);
                    if(++layer<7){phase=5;frame=0;return;}
                    server(mc,this::verifyAll);
                    phase=17;wait=10;return;
                }
                if(!mc.world.getBlockState(current.pos).isOf(Band.at(layer).block(current.form)))return;
                if(!p.getBlockPos().equals(current.pos.up()))return;
                if(current.held==null?!p.getMainHandStack().isEmpty():!p.getMainHandStack().isOf(current.held))return;
                mc.options.sneakKey.setPressed(current.sneak);
                next(6);
            }
            case 7->{
                if(p.isSneaking()!=current.sneak)return;
                if(layer==4&&current.form.equals("rune")&&!p.isSubmergedInWater())return;
                use(mc,current.pos);
                next(8);
            }
            case 8->{
                if(current.name.equals("claim"))photo(mc,"reward-"+(layer+1));
                mc.options.sneakKey.setPressed(false);
                server(mc,this::check);
                phase=6;frame=0;wait=9;
            }
            case 19->{
                server(mc,this::verifyAll);
                next(15);
            }
            case 20->{
                mc.setScreen(new InventoryScreen(p));
                next(10);
            }
            case 22->{
                Files.writeString(results.resolve("PASS.txt"),"Seven natural halls. Survival right-clicks, locked and repeated vaults, and 14 genuine rewards retained across an integrated server restart. Positions and materials provided by the fixture.\n");
                Deepwell.LOG.info("[PLAYTEST] HALL ROUTE PASS");
                stop=true;mc.scheduleStop();
            }
        }
    }
}

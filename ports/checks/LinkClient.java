package dev.matrix;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Relic;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Separate client process. The server writes signals in a new temporary directory.
 * Movement and use are ordinary client controls. No test payloads go over the wire. */
public final class LinkClient implements net.fabricmc.api.ClientModInitializer {
    @Override public void onInitializeClient() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private static final Path ROOT=Path.of(System.getProperty("deepwell.link"));
    private static final String NAME=System.getProperty("deepwell.player");
    private static final String[] STEPS={"enter","together","launch","deep","reload","pay7","rise7","pay6","rise6","return","home"};
    private final Set<String> sent=new HashSet<>();
    private boolean done,holding,hidden;
    private int timer;

    private void tick(MinecraftClient mc){
        if(done)return;
        if(!hidden && mc.getWindow()!=null){
            org.lwjgl.glfw.GLFW.glfwHideWindow(mc.getWindow().getHandle());
            hidden=true;
        }
        try {
            if(Files.exists(ROOT.resolve("done"))){
                done=true;
                mc.options.forwardKey.setPressed(false);
                mc.options.sneakKey.setPressed(false);
                mc.scheduleStop();
                return;
            }
            if(mc.player==null||mc.world==null||mc.interactionManager==null||mc.currentScreen!=null||mc.getOverlay()!=null)return;
            if(mc.getServer()!=null || !mc.player.getGameProfile().getName().equals(NAME))
                throw new AssertionError("Expected a dedicated server and the correct test player");
            if(holding)mc.options.sneakKey.setPressed(true);
            for(String task:STEPS) {
                if(sent.contains(task) || !Files.exists(ROOT.resolve(NAME+"-"+task+".go")))continue;
                if(!perform(mc,task))return;
                mark(mc,task);
                return;
            }
        } catch(Throwable ex) {
            done=true;
            ex.printStackTrace();
            Deepwell.LOG.error("[LINK] FAIL {} {}",NAME,ex.toString());
            try { Files.writeString(ROOT.resolve(NAME+".fail"),ex.toString()); }
            catch(Exception ignored) {}
            mc.scheduleStop();
        }
    }

    private void mark(MinecraftClient mc,String task)throws Exception{
        if(!task.startsWith("pay")&&!task.equals("enter")&&!task.equals("launch")){
            try(var image=ScreenshotRecorder.takeScreenshot(mc.getFramebuffer())){
                image.writeTo(ROOT.resolve(NAME+"-"+task+".png"));
            }
        }
        Deepwell.LOG.info("[LINK] {} {} {} y={}",NAME,task,mc.world.getRegistryKey().getValue(),mc.player.getY());
        Files.createFile(ROOT.resolve(NAME+"-"+task+".ack"));
        sent.add(task);
        timer=0;
    }

    private boolean perform(MinecraftClient mc,String task){
        var p=mc.player;
        var w=mc.world;
        boolean surface=w.getRegistryKey()==World.OVERWORLD;
        if(surface!=(task.equals("enter")||task.equals("home")))return false;
        if(!surface&&!Deepwell.inside(w))return false;
        if(task.equals("launch")){
            if(p.getBlockY()!=255 || !p.isOnGround() ||
                    !w.getBlockState(p.getBlockPos().down()).isOf(net.minecraft.block.Blocks.GLASS))return false;
            return ++timer>=32;
        }
        if(task.equals("together")||task.equals("deep")||task.equals("reload")){
            if(w.getPlayers().size()!=2)return false;
            return ++timer>=24;
        }
        if(task.equals("home"))return ++timer>=12;
        if(task.startsWith("rise")){
            int stop=task.equals("rise7")?-285:-189;
            if(p.getY()<stop){
                holding=false;
                mc.options.sneakKey.setPressed(false);
                mc.options.forwardKey.setPressed(true);
                return false;
            }
            mc.options.forwardKey.setPressed(false);
            holding=true;
            mc.options.sneakKey.setPressed(true);
            return ++timer>=12;
        }
        if(task.equals("return")){
            var gate=p.getBlockPos().down();
            if(!w.getBlockState(gate).isOf(Content.GATE))return false;
            holding=false;
            mc.options.sneakKey.setPressed(false);
            p.getInventory().selectedSlot=3;
            if(++timer<20||p.isSneaking()||!p.getMainHandStack().isEmpty())return false;
            var hit=new BlockHitResult(Vec3d.ofCenter(gate).add(0,.5,0),Direction.UP,gate,false);
            if(!mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,hit).isAccepted())
                throw new AssertionError("Gate interaction rejected");
            return true;
        }
        int slot=switch(task){case "enter"->0;case "pay7"->1;case "pay6"->2;default->throw new AssertionError(task);};
        var relic=slot==0?Relic.STAR_COMPASS:slot==1?Relic.IRON_SHEARS:Relic.GHOST_SEEK;
        p.getInventory().selectedSlot=slot;
        holding=slot!=0;
        mc.options.sneakKey.setPressed(holding);
        if(!p.getMainHandStack().isOf(Catalog.relic(relic))||p.isSneaking()!=holding||++timer<10)return false;
        if(!mc.interactionManager.interactItem(p,Hand.MAIN_HAND).isAccepted())
            throw new AssertionError("Item interaction rejected "+relic);
        return true;
    }
}

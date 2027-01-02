package dev.deepwell.probe;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorEntity;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.client.Notebook;
import dev.deepwell.explore.*;
import dev.deepwell.fauna.CarapaceEntity;
import dev.deepwell.fauna.Fauna;
import dev.deepwell.world.*;
import java.nio.file.Files;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.world.BackupPromptScreen;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

/** Packaged integration check. The separate driver never ships with the playable mod. */
public final class ExpeditionProbe extends ClientProbe {
    private BlockPos dig, bench, stand, post, vortex;
    private Prospect rim;
    private int page;
    private static final Item FIND=Catalog.relic(Relic.STAR_COMPASS);

    private static void hands(ServerPlayerEntity who, Item main, Item off) {
        who.setStackInHand(Hand.MAIN_HAND,main==null? ItemStack.EMPTY:new ItemStack(main));
        who.setStackInHand(Hand.OFF_HAND,off==null? ItemStack.EMPTY:new ItemStack(off));
        who.playerScreenHandler.sendContentUpdates();
    }

    private static void face(ServerPlayerEntity who, Vec3d feet, Vec3d target) {
        Vec3d delta=target.subtract(feet.add(0,who.getStandingEyeHeight(),0));
        float yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z));
        float pitch=(float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalLength()));
        who.teleport(who.getServerWorld(),feet.x,feet.y,feet.z,yaw,pitch);
        who.setVelocity(Vec3d.ZERO);
        who.fallDistance=0;
    }
    private static Prospect nearest(ServerWorld world, Stratum layer, BlockPos start) {
        long seed=AbyssGenerator.seed(world.getChunkManager().getNoiseConfig());
        var land=new Landform(seed);
        Prospect best=null;
        double limit=1e9;
        for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++){
            var plan=Prospect.plan(seed,land,(start.getX()>>4)+x,(start.getZ()>>4)+z,layer);
            if(plan==null)continue;
            double d=start.getSquaredDistance(plan.x(),start.getY(),plan.z());
            if(d<limit){limit=d;best=plan;}
        }
        require(best!=null,"No site in "+layer);
        var p=new BlockPos(best.bedX(false),best.y(),best.bedZ(false));
        require(world.getBlockState(p).isOf(Catalog.bed(layer)),"Natural site not found "+layer);
        return best;
    }
    private static BlockPos at(Prospect site,int dx,int dy,int dz) {
        return new BlockPos(site.px(dx,dz),site.y()+dy,site.pz(dx,dz));
    }
    private static Vec3d feet(BlockPos p) { return Vec3d.ofBottomCenter(p); }
    static void verifyFreshChunk(ServerWorld world) {
        // 2.1 repeated its well far beyond the landing. Generate fresh far-away
        // chunks at multiples of that spacing and inspect the actual column in
        // each layer. A discovery out here would now indicate a regression.
        long seed=AbyssGenerator.seed(world.getChunkManager().getNoiseConfig());
        var land=new Landform(seed);
        int checks=0;
        for(int[] offset:new int[][]{{1536,0},{-9*Landform.PITCH,0},{0,9*Landform.PITCH}}) {
            int x=offset[0],z=offset[1];
            var chunk=world.getChunk(x>>4,z>>4);
            for(Stratum layer:Stratum.values()) {
                require(Prospect.plan(seed,land,x>>4,z>>4,layer)==null,"Repeated site in "+layer);
                for (int y=layer.bottom()+1;y<=layer.bottom()+40;y++) {
                    var pos=new BlockPos(x,y,z);
                    require(!chunk.getBlockState(pos).isAir(),"Repeated opening at "+pos);
                    checks++;
                }
            }
        }
        Deepwell.LOG.info("[PLAYTEST] fresh distant terrain: {} solid samples across seven layers",checks);
    }

    @Override protected void step(MinecraftClient mc) throws Exception {
        if (phase<5 || phase==17 || phase==18 || phase==19 && mc.currentScreen instanceof BackupPromptScreen) {
            super.step(mc);
            return;
        }
        var user=mc.player;
        var level=mc.world;
        if (user==null || level==null || mc.getOverlay()!=null || mc.currentScreen!=null && !(mc.currentScreen instanceof Notebook))return;
        switch(phase) {
            case 5 -> {
                server(mc,p->{
                    var w=p.getServerWorld();
                    rim=nearest(w,Stratum.RIM,gate);
                    dig=at(rim,-2,0,1);
                    bench=at(rim,-1,1,0);
                    stand=at(rim,-3,1,0);
                    face(p,feet(at(rim,-2,1,2)),dig.toCenterPos().add(0,.4,0));
                    hands(p,Catalog.WHISTLES.get(0),null);
                });
                next(55);
            }
            case 6 -> {
                if(!user.getMainHandStack().isOf(Catalog.WHISTLES.get(0)) || !level.getBlockState(dig).isOf(Catalog.bed(Stratum.RIM)))return;
                mc.interactionManager.interactItem(user,Hand.MAIN_HAND);
                next(9);
            }
            case 7 -> {
                require(user.getItemCooldownManager().isCoolingDown(Catalog.WHISTLES.get(0)),"Whistle failed");
                photo(mc,"01-echo");
                server(mc,p->hands(p,Items.BRUSH,null));
                next(10);
            }
            case 8,9,10 -> {
                if(!user.getMainHandStack().isOf(Items.BRUSH))return;
                require(level.getBlockState(dig).get(DigBlock.DUST)==phase-8,"Unexpected excavation state");
                if(phase==10)photo(mc,"02-brush");
                use(mc,dig);
                next(13);
            }
            case 11 -> {
                require(user.getInventory().count(Catalog.SEALED)==1 && user.getInventory().count(Catalog.SHARD)==2
                        && user.getMainHandStack().getDamage()==1,"Bad brush yield or wear");
                server(mc,p->{
                    var w=p.getServerWorld();
                    var inv=p.getInventory();
                    int slot=-1;
                    for(int n=0;n<inv.size();n++){
                        var test=inv.getStack(n);
                        if(test.isOf(Catalog.SEALED)&&FindItem.layer(test)==Stratum.RIM&&!FindItem.reverse(test)
                                &&ItemTrail.seal(test)!=null){slot=n;break;}
                    }
                    require(slot>=0,"Missing sealed discovery");
                    w.setBlockState(bench,Catalog.BENCH.getDefaultState());
                    w.setBlockState(stand,Catalog.STAND.getDefaultState());
                    p.setStackInHand(Hand.MAIN_HAND,inv.removeStack(slot));
                    p.playerScreenHandler.sendContentUpdates();
                    face(p,feet(at(rim,-2,1,2)),bench.toCenterPos());
                });
                next(18);
            }
            case 12 -> {
                if(!user.getMainHandStack().isOf(Catalog.SEALED))return;
                use(mc,bench);
                next(14);
            }
            case 13 -> {
                require(user.getMainHandStack().isOf(FIND),"Appraisal failed");
                use(mc,stand);
                next(23);
            }
            case 14 -> {
                require(level.getBlockEntity(stand) instanceof StandEntity d && d.display().isOf(FIND),"Stand was not synced");
                photo(mc,"03-appraisal");
                server(mc,p->{
                    var inv=p.getInventory();
                    int slot=inv.getSlotWithStack(new ItemStack(Catalog.SHARD));
                    require(slot>=0,"No pottery to mail");
                    p.setStackInHand(Hand.OFF_HAND,inv.removeStack(slot));
                    p.setStackInHand(Hand.MAIN_HAND,new ItemStack(Catalog.BOAT));
                    p.playerScreenHandler.sendContentUpdates();
                    face(p,feet(at(rim,-2,1,2)),at(rim,0,4,-1).toCenterPos());
                });
                next(10);
            }
            case 15 -> {
                if (!user.getMainHandStack().isOf(Catalog.BOAT) || !user.getOffHandStack().isOf(Catalog.SHARD))return;
                mc.interactionManager.interactItem(user,Hand.MAIN_HAND);
                next(12);
            }
            case 16 -> {
                require(user.getMainHandStack().isEmpty() && user.getOffHandStack().isEmpty(),"Mail was not launched");
                server(mc,p->{
                    require(Folio.get(p.getServerWorld()).pending(p.getUuid())==1,"Mail not queued");
                    hands(p,Content.METER,null);
                });
                phase=30;wait=10;
            }
            case 30 -> {
                mc.options.sneakKey.setPressed(true);
                next(5);
            }
            case 31 -> {
                mc.interactionManager.interactItem(user,Hand.MAIN_HAND);
                next(9);
            }
            case 32 -> {
                mc.options.sneakKey.setPressed(false);
                if (!(mc.currentScreen instanceof Notebook book))return;
                photo(mc,String.format("book-%02d",page+1));
                if (++page<Notebook.PAGES) {
                    book.keyPressed(GLFW.GLFW_KEY_RIGHT,0,0);
                    wait=4;
                } else {
                    book.close();
                    next(12);
                }
            }
            case 33 -> {
                mc.options.hudHidden=true;
                server(mc,p->{
                    p.changeGameMode(GameMode.CREATIVE);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,4800,0,false,false,false));
                    hands(p,null,null);
                    exhibit(p);
                });
                next(55);
            }
            case 34 -> {
                photo(mc,"04-fauna");
                server(mc,this::collection);
                next(42);
            }
            case 35 -> {
                photo(mc,"05-collection");
                server(mc,p->{
                    Prospect site=nearest(p.getServerWorld(),Stratum.VORTEX,gate);
                    vortex=at(site,0,1,0);
                    require(!p.getWorld().getBlockState(vortex).isOf(Catalog.BELL),"Natural calling bell survived");
                    face(p,feet(at(site,0,1,4)),at(site,-2,0,1).toCenterPos());
                    hands(p,Catalog.WHISTLES.get(3),null);
                });
                next(65);
            }
            case 36 -> {
                if(!user.getMainHandStack().isOf(Catalog.WHISTLES.get(3)))return;
                photo(mc,"06-vortex");
                mc.options.hudHidden=false;
                mc.interactionManager.interactItem(user,Hand.MAIN_HAND);
                next(13);
            }
            case 37 -> {
                require(user.getItemCooldownManager().isCoolingDown(Catalog.WHISTLES.get(3)),"Whistle did not activate");
                photo(mc,"07-vortex-echo");
                server(mc,p->{
                    var w=p.getServerWorld();
                    require(w.getEntitiesByType(Fauna.EMPEROR,new net.minecraft.util.math.Box(vortex).expand(12),
                            CarapaceEntity::isAlive).isEmpty(),"Unexpected emperor at VII");
                });
                next(15);
            }
            case 38 -> {
                server(mc,p->{
                    var w=p.getServerWorld();
                    p.teleport(w,gate.getX()+.5,gate.getY()+1,gate.getZ()+.5,0,89);
                    p.setVelocity(Vec3d.ZERO);p.fallDistance=0;
                    p.changeGameMode(GameMode.SURVIVAL);
                    p.clearStatusEffects();
                    hands(p,null,null);
                });
                phase=17;wait=48;
            }
            case 19 -> {
                if (!Deepwell.inside(level) || !level.getBlockState(gate).isOf(Content.GATE))return;
                server(mc,p->{
                    var w=p.getServerWorld();
                    var book=Folio.get(w);
                    require(book.pending(p.getUuid())==1 && book.waitTime(p.getUuid(),w.getServer().getOverworld().getTime())==0,"Mail lost on disk");
                    require((book.known(p.getUuid())&Relic.STAR_COMPASS.bit)!=0 && (book.visited(p.getUuid())&65)==65,"Collection lost on disk");
                    require(w.getBlockEntity(stand) instanceof StandEntity display && display.display().isOf(FIND),"Stand changed after restart");
                    require(w.getBlockEntity(gate) instanceof AnchorEntity link && link.compass() && link.partner()==null
                            && bed.up().equals(ReturnLedger.get(w).origin(p.getUuid()))
                            && gate.equals(ReturnLedger.get(w).arrival(p.getUuid())),"Gate lost after restart");
                    require(!w.getBlockState(vortex).isOf(Catalog.BELL),"Retired bell appeared on reload");
                });
                next(20);
            }
            case 20 -> {
                use(mc,gate);
                next(45);
            }
            case 21 -> {
                if(level.getRegistryKey()!=World.OVERWORLD)return;
                require(user.getBlockPos().equals(bed.up()),"Wrong return position");
                post=bed.east(2).up();
                server(mc,p->{
                    p.getServerWorld().setBlockState(post,Catalog.BOX.getDefaultState());
                    face(p,feet(bed.up()),post.toCenterPos());
                    hands(p,null,null);
                });
                next(25);
            }
            case 22 -> {
                if(!level.getBlockState(post).isOf(Catalog.BOX))return;
                use(mc,post);
                next(13);
            }
            case 23 -> {
                require(user.getInventory().count(Catalog.SHARD)==2,"Mail not delivered after restart");
                photo(mc,"08-mail");
                server(mc,p->require(Folio.get(p.getServerWorld()).pending(p.getUuid())==0,"Mail not consumed"));
                next(7);
            }
            case 24 -> {
                Files.writeString(results.resolve("PASS.txt"),"Packaged survival Star Compass, first-layer natural site, whistle, three brush clicks, " +
                    "appraisal, synced stand, mailed two shards, all nineteen handbook pages, fauna and relic displays, " +
                    "natural VII dig and whistle, disk reload, collection, stand, gate, Overworld delivery.\n");
                Deepwell.LOG.info("[PLAYTEST] EXPEDITION PASS");
                stop=true;mc.scheduleStop();
            }
        }
    }

    private static <T extends MobEntity> void specimen(ServerWorld w, EntityType<T> type,double x,double y,double z,float yaw) {
        var e=type.create(w);
        require(e!=null,"Missing exhibit");
        e.refreshPositionAndAngles(x,y,z,yaw,0);
        e.setHeadYaw(yaw);e.setBodyYaw(yaw);
        e.setAiDisabled(true);e.setPersistent();
        w.spawnEntity(e);
    }
    private static void exhibit(ServerPlayerEntity player) {
        var w=player.getServerWorld();
        for(int x=-8;x<=8;x++)for(int z=-5;z<=9;z++) {
            w.setBlockState(new BlockPos(x,262,z),Math.abs(x)==8||z==-5?Catalog.ENGRAVED.getDefaultState():Blocks.MOSS_BLOCK.getDefaultState());
            if (z==-5 || (Math.abs(x)==8 && z<4)) {
                w.setBlockState(new BlockPos(x,263,z),Catalog.PRAYER.getDefaultState());
                if (x%3==0 || Math.abs(x)==8) {
                    w.setBlockState(new BlockPos(x,264,z),Catalog.LAMP.getDefaultState());
                    w.setBlockState(new BlockPos(x,265,z),Catalog.FLOWER.getDefaultState().with(CavePlant.RIPE,true));
                }
            }
        }
        specimen(w,Fauna.LEAFEAR,-2.3,263,.2f,-18);
        specimen(w,Fauna.SPINEBACK,.05,263,-.15f,17);
        specimen(w,Fauna.LANTERN_CLAW,2.7,263,-.25f,11);
        face(player,new Vec3d(.2,263.4,6),new Vec3d(0,263.8,0));
    }
    private void collection(ServerPlayerEntity player) {
        var w=player.getServerWorld();
        for (int i=0;i<14;i++) {
            var p=new BlockPos((i%5)*2-4,263+i/5,6-(i/5)*2);
            for(int dy=i/5;dy>0;dy--) w.setBlockState(p.down(dy),Catalog.TILE.getDefaultState());
            w.setBlockState(p,Catalog.STAND.getDefaultState());
            ((StandEntity)w.getBlockEntity(p)).set(new ItemStack(Catalog.relic(Relic.values()[i])));
        }
        face(player,new Vec3d(.5,266.3,12),new Vec3d(.5,265.1,4.5));
        player.getAbilities().flying=true;
        player.sendAbilitiesUpdate();
    }
}

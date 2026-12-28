package dev.matrix;

import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorEntity;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Folio;
import dev.deepwell.explore.Relic;
import dev.deepwell.world.Stratum;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;

/** Testing only. Never install this driver on an existing server. */
public final class LinkServer implements net.fabricmc.api.DedicatedServerModInitializer {
    @Override public void onInitializeServer(){
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    private static final Path ROOT=Path.of(System.getProperty("deepwell.link"));
    private static final int ROUND=Integer.getInteger("deepwell.round",0);
    private static final int WATER=-346;
    private static final boolean USE_ROPES=Boolean.getBoolean("deepwell.useRopes");
    private static final String[] NAMES={"RimAlpha","RimBeta"};
    private static final BlockPos[] HOME={new BlockPos(48,180,16),new BlockPos(127,180,-80)};
    private static final BlockPos[] BASE={new BlockPos(-26,-341,-9),new BlockPos(-22,-341,-9)};
    private final BlockPos[] drop=new BlockPos[2];
    private final int[] bands={0,0};
    private final double[] lastY={255,255};
    private final double[] startY={0,0};
    private final int[] steps={0,0};
    private final ServerPlayerEntity[] players=new ServerPlayerEntity[2];
    private int phase,age;
    private BlockPos gate;
    private boolean initialized,finished;

    private static void check(boolean ok,String label){
        if(!ok)throw new AssertionError(label);
    }
    private static Path cue(int i,String task,String ext){
        return ROOT.resolve(NAMES[i]+"-"+task+"."+ext);
    }
    private static boolean sent(int i,String task){return Files.exists(cue(i,task,"ack"));}
    private static boolean both(String task){return sent(0,task)&&sent(1,task);}
    private void issue(int i,String task)throws Exception{
        Files.createFile(cue(i,task,"go"));
    }
    private void next(int n){phase=n;age=0;}
    private void together(int n,String task)throws Exception{
        next(n);
        issue(0,task);
        issue(1,task);
    }
    private void finish(String outcome)throws Exception{
        Deepwell.LOG.info("[LINK] PASS round={} {}",ROUND,outcome);
        finished=true;
        Files.createFile(ROOT.resolve("done"));
    }
    private void tick(MinecraftServer server){
        if(finished)return;
        try {
            if(!initialized){
                check(ROUND==1||ROUND==2,"Unknown test round");
                check(Files.isDirectory(ROOT)&&Files.isRegularFile(ROOT.resolve("isolated")),"Not a disposable test");
                check(server.getOverworld().getSeed()==750714L,"Wrong seed");
                server.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,server);
                server.getGameRules().get(GameRules.NATURAL_REGENERATION).set(false,server);
                initialized=true;
            }
            if(++age>(phase==4&&USE_ROPES?8700:3700))throw new AssertionError("Stage timed out "+phase);
            for(int i=0;i<2;i++){
                var player=server.getPlayerManager().getPlayer(NAMES[i]);
                if(player==null){
                    check(phase==0,"Player unexpectedly disconnected "+i);
                    return;
                }
                check(player.isAlive()&&!player.isCreative()&&!player.isSpectator(),"Expected living survival player "+i);
                players[i]=player;
            }
            check(!players[0].getUuid().equals(players[1].getUuid()),"Merged identities");
            step(server);
        } catch(Throwable ex) {
            finished=true;
            ex.printStackTrace();
            Deepwell.LOG.error("[LINK] FAIL round={} phase={} {}",ROUND,phase,ex.toString());
            try{Files.writeString(ROOT.resolve("server.fail"),ex.toString());}catch(Exception ignored){}
        }
    }
    private static void place(ServerPlayerEntity p,ServerWorld w,BlockPos pos,float yaw,float pitch){
        p.teleport(w,pos.getX()+.5,pos.getY(),pos.getZ()+.5,yaw,pitch);
        p.setVelocity(Vec3d.ZERO);
        p.fallDistance=0;
        // Fixture moves run after the server tick. Set the starting point for
        // the next movement sample to the new platform, as vanilla does at tick start.
        p.networkHandler.syncWithPlayerPosition();
    }
    private static void pad(ServerWorld w,BlockPos pos){
        w.setBlockState(pos.down(),Blocks.SEA_LANTERN.getDefaultState());
        for(int h=0;h<=2;h++)w.setBlockState(pos.up(h),Blocks.AIR.getDefaultState());
    }
    private void start(ServerWorld ow)throws Exception{
        for(int i=0;i<2;i++){
            var p=players[i];
            check(p.getServerWorld()==ow,"First join in wrong world");
            var inv=p.getInventory();
            inv.setStack(0,new ItemStack(Catalog.relic(Relic.STAR_COMPASS)));
            inv.setStack(1,new ItemStack(Catalog.relic(Relic.IRON_SHEARS)));
            inv.setStack(2,new ItemStack(Catalog.relic(Relic.GHOST_SEEK)));
            inv.setStack(8,i==0?new ItemStack(Items.COPPER_INGOT,7):new ItemStack(Items.AMETHYST_SHARD,11));
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)pad(ow,HOME[i].add(x,0,z));
            place(p,ow,HOME[i],180,0);
            p.playerScreenHandler.sendContentUpdates();
        }
        next(1);
        issue(0,"enter");
    }
    private void pair(ServerWorld w,ReturnLedger ledger){
        for(int i=0;i<2;i++){
            var p=players[i];
            check(p.getServerWorld()==w&&gate!=null&&gate.equals(ledger.arrival(p.getUuid())),"Lost shared gate "+i);
            check(HOME[i].equals(ledger.origin(p.getUuid())),"Wrong departure "+i);
            var marker=p.getInventory().getStack(8);
            check(marker.isOf(i==0?Items.COPPER_INGOT:Items.AMETHYST_SHARD)&&marker.getCount()==(i==0?7:11),
                    "Inventory changed "+i);
            check(p.getInventory().getStack(0).isOf(Catalog.relic(Relic.STAR_COMPASS)),"Lost compass "+i);
        }
    }
    private void payment(Folio book,int a,int b,boolean spent7,boolean spent6){
        for(int i=0;i<2;i++){
            var p=players[i];
            check(book.pass(p.getUuid())==(i==0?a:b)&&!book.hollow(p.getUuid()),"Incorrect pass "+i);
            var inv=p.getInventory();
            check((spent7||i==0&&a==7)?inv.getStack(1).isEmpty():inv.getStack(1).isOf(Catalog.relic(Relic.IRON_SHEARS)),
                    "Incorrect VII price "+i);
            check(spent6?inv.getStack(2).isEmpty():inv.getStack(2).isOf(Catalog.relic(Relic.GHOST_SEEK)),
                    "Incorrect VI price "+i);
        }
    }
    private static void ladder(ServerWorld w,BlockPos base){
        w.setBlockState(base.down(),Blocks.SEA_LANTERN.getDefaultState());
        for(int dy=0;dy<=160;dy++){
            var p=base.up(dy);
            w.setBlockState(p.north(),(dy%8==2?Blocks.SEA_LANTERN:Blocks.GLASS).getDefaultState(),Block.NOTIFY_LISTENERS);
            w.setBlockState(p,Blocks.LADDER.getDefaultState().with(LadderBlock.FACING,Direction.SOUTH),Block.NOTIFY_LISTENERS);
        }
    }
    private static BlockPos clearShaft(ServerWorld w,BlockPos avoid){
        for(int dx=-8;dx<=8;dx++) for(int dz=-8;dz<=8;dz++){
            var p=new BlockPos(-24+dx,WATER,-9+dz);
            if(avoid!=null && avoid.getSquaredDistance(p)<16)continue;
            boolean clear=true;
            for(int y=WATER-3;y<=257&&clear;y++)clear=w.isAir(p.withY(y));
            for(int i=0;i<3&&clear;i++)for(Direction d:Direction.Type.HORIZONTAL)
                if(!w.isAir(p.down(i).offset(d)))clear=false;
            if(clear)return p;
        }
        throw new IllegalStateException("Test seed has no second clear shaft");
    }
    private static void pool(ServerWorld w,BlockPos p){
        w.setBlockState(p.down(3),Blocks.SEA_LANTERN.getDefaultState());
        for(int i=0;i<3;i++)for(Direction d:Direction.Type.HORIZONTAL)
            w.setBlockState(p.down(i).offset(d),Blocks.GLASS.getDefaultState());
        for(int i=2;i>=0;i--)w.setBlockState(p.down(i),Blocks.WATER.getDefaultState());
    }
    private static void hangRope(ServerWorld w,BlockPos column){
        w.setBlockState(column.withY(258),Blocks.SEA_LANTERN.getDefaultState());
        // The starting platform holds the bottom segment until the group is ready.
        for(int y=257;y>WATER;y--){
            if(y!=254)w.setBlockState(column.withY(y),Catalog.ROPE.getDefaultState());
        }
    }
    private void observeDrop(int i){
        var p=players[i];
        var col=drop[i];
        check(p.getBlockX()==col.getX()&&p.getBlockZ()==col.getZ()&&p.getHealth()==20,"Drop trajectory "+i);
        double y=p.getY();
        check(y<=lastY[i]+.25&&lastY[i]-y<45,"Drop discontinuity "+lastY[i]+" -> "+y);
        if(USE_ROPES && y>WATER+1 && y<254){
            check(p.isClimbing() && p.getServerWorld().getBlockState(p.getBlockPos()).isOf(Catalog.ROPE),
                    "Left cave rope "+i);
            check(lastY[i]-y<5,"Rope discontinuity "+i);
        }
        if(y<lastY[i])steps[i]++;
        lastY[i]=y;
        int layer=Stratum.at(p.getBlockY()).ordinal()+1;
        if(bands[i]!=layer){
            check(bands[i]+1==layer,"Layer skipped "+i);
            bands[i]=layer;
            Deepwell.LOG.info("[LINK] {} layer={} y={} health={}",NAMES[i],layer,y,p.getHealth());
        }
    }
    private void climb(int layer)throws Exception{
        for(int i=0;i<2;i++){
            steps[i]=0;
            startY[i]=lastY[i]=players[i].getY();
        }
        together(layer==7?22:24,"rise"+layer);
    }
    private void observeClimb(int layer){
        for(int i=0;i<2;i++){
            var p=players[i];
            double y=p.getY();
            check(p.getBlockX()==BASE[i].getX()&&p.getBlockZ()==BASE[i].getZ()&&p.isClimbing(),"Left ladder "+i);
            check(y>=lastY[i]-.35&&y-lastY[i]<6,"Climb discontinuity "+lastY[i]+" -> "+y);
            if(y>lastY[i])steps[i]++;
            lastY[i]=y;
            check(p.getHealth()==20,"Climb damage "+i);
        }
    }
    private void reportClimb(int layer){
        for(int i=0;i<2;i++){
            var p=players[i];
            check(Stratum.at(p.getBlockY()).ordinal()+1==layer-1,"Did not cross "+layer);
            check(steps[i]>=(layer==7?100:180),"Too few climbing steps");
            Deepwell.LOG.info("[LINK] {} ladder={} from={} to={} movement_samples={} health={}",
                    NAMES[i],layer,startY[i],p.getY(),steps[i],p.getHealth());
        }
    }
    private void returned(int i,ServerWorld ow,ReturnLedger ledger){
        var p=players[i];
        check(p.getServerWorld()==ow&&HOME[i].equals(p.getBlockPos()),"Wrong return "+i);
        check(ledger.arrival(p.getUuid())==null&&ledger.origin(p.getUuid())==null,"Old record survived "+i);
        check(ow.getBlockState(HOME[i].down()).isOf(Blocks.SEA_LANTERN),"Overworld altered");
        check(p.getInventory().getStack(0).isOf(Catalog.relic(Relic.STAR_COMPASS)),"Compass lost in transit");
    }
    private void step(MinecraftServer server)throws Exception{
        var a=players[0];
        var b=players[1];
        var ow=server.getOverworld();
        var w=server.getWorld(Deepwell.ABYSS);
        var ledger=ReturnLedger.get(w);
        var book=Folio.get(w);
        if(phase>=3&&phase<=24)pair(w,ledger);
        switch(phase){
            case 0 -> {
                if(ROUND==1){start(ow);return;}
                gate=ledger.arrival(a.getUuid());
                pair(w,ledger);
                payment(book,7,0,false,false);
                check(a.getBlockPos().equals(BASE[0])&&b.getBlockPos().equals(BASE[1]),"Lost positions on reload");
                check(w.getBlockEntity(gate) instanceof AnchorEntity e && e.compass() && e.partner()==null,"Lost landing");
                Deepwell.LOG.info("[LINK] restarted gate={} inventory=7/11 passes=7/0",gate);
                together(20,"reload");
            }
            case 1 -> {
                if(!sent(0,"enter")||a.getServerWorld()!=w)return;
                gate=ledger.arrival(a.getUuid());
                check(gate!=null&&gate.up().equals(a.getBlockPos())&&b.getServerWorld()==ow
                        &&ledger.arrival(b.getUuid())==null&&ledger.origin(b.getUuid())==null,"Solo entry failed");
                var view=gate.up().south(3);
                pad(w,view);
                place(a,w,view,180,5);
                issue(1,"enter");
                next(2);
            }
            case 2 -> {
                if(!sent(1,"enter")||b.getServerWorld()!=w)return;
                pair(w,ledger);
                check(b.getBlockPos().equals(gate.up())&&w.getBlockEntity(gate) instanceof AnchorEntity e
                        &&e.compass()&&e.partner()==null,"Unexpected landing block");
                Deepwell.LOG.info("[LINK] separate origins={} and {} same gate={}",HOME[0],HOME[1],gate);
                together(3,"together");
            }
            case 3 -> {
                if(!both("together"))return;
                drop[0]=clearShaft(w,null);
                drop[1]=clearShaft(w,drop[0]);
                for(int i=0;i<2;i++){
                    pool(w,drop[i]);
                    w.setBlockState(drop[i].withY(254),Blocks.GLASS.getDefaultState());
                    if(USE_ROPES)hangRope(w,drop[i]);
                    place(players[i],w,drop[i].withY(255),180,55);
                }
                together(31,"launch");
            }
            case 31 -> {
                pair(w,ledger);
                if(!both("launch"))return;
                for(int i=0;i<2;i++){
                    check(players[i].isOnGround() && players[i].getBlockPos().equals(drop[i].withY(255)),"Unsettled launch "+i);
                    var start=drop[i].withY(254);
                    if(USE_ROPES)check(w.setBlockState(start,Catalog.ROPE.getDefaultState()),"Missing launch rope");
                    else check(w.removeBlock(start,false),"Missing platform");
                }
                next(4);
            }
            case 4 -> {
                for(int i=0;i<2;i++)observeDrop(i);
                if(a.getY()>WATER-1 || b.getY()>WATER-1)return;
                for(int i=0;i<2;i++){
                    check(bands[i]==7&&steps[i]>(USE_ROPES?1200:80),"Incomplete descent");
                    ladder(w,BASE[i]);
                    place(players[i],w,BASE[i],180,-21);
                }
                Deepwell.LOG.info("[LINK] two survival {} 255 to water -346 samples={} and {}",
                        USE_ROPES?"rope descents":"drops",steps[0],steps[1]);
                together(5,"deep");
            }
            case 5 -> {
                if(!both("deep"))return;
                payment(book,0,0,false,false);
                issue(0,"pay7");
                next(6);
            }
            case 6 -> {
                if(!sent(0,"pay7")||book.pass(a.getUuid())!=7)return;
                payment(book,7,0,false,false);
                check(a.getBlockPos().equals(BASE[0])&&b.getBlockPos().equals(BASE[1]),"Moved before save");
                finish("two descents passes=7/0");
            }
            case 20 -> {
                if(!both("reload"))return;
                payment(book,7,0,false,false);
                issue(1,"pay7");
                next(21);
            }
            case 21 -> {
                if(!sent(1,"pay7")||book.pass(b.getUuid())!=7)return;
                payment(book,7,7,true,false);
                climb(7);
            }
            case 22 -> {
                observeClimb(7);
                if(!both("rise7"))return;
                reportClimb(7);
                payment(book,0,0,true,false);
                together(23,"pay6");
            }
            case 23 -> {
                if(!both("pay6")||book.pass(a.getUuid())!=6||book.pass(b.getUuid())!=6)return;
                payment(book,6,6,true,true);
                climb(6);
            }
            case 24 -> {
                observeClimb(6);
                if(!both("rise6"))return;
                reportClimb(6);
                payment(book,0,0,true,true);
                place(b,w,gate.up(),180,89);
                issue(1,"return");
                next(25);
            }
            case 25 -> {
                if(!sent(1,"return")||b.getServerWorld()!=ow)return;
                returned(1,ow,ledger);
                check(a.getServerWorld()==w&&HOME[0].equals(ledger.origin(a.getUuid()))
                        &&gate.equals(ledger.arrival(a.getUuid()))&&ledger.inUse(gate),"First return erased companion");
                issue(1,"home");
                place(a,w,gate.up(),180,89);
                issue(0,"return");
                next(26);
            }
            case 26 -> {
                if(!sent(0,"return")||a.getServerWorld()!=ow)return;
                returned(0,ow,ledger);
                issue(0,"home");
                next(27);
            }
            case 27 -> {
                if(!both("home"))return;
                returned(0,ow,ledger);returned(1,ow,ledger);
                payment(book,0,0,true,true);
                check(!ledger.inUse(gate),"Gate still reserved");
                Deepwell.LOG.info("[LINK] reverse returns {} then {}",b.getBlockPos(),a.getBlockPos());
                finish("two ladder crossings each, four payments, reverse returns");
            }
            default -> throw new AssertionError(phase);
        }
    }
}

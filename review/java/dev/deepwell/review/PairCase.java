package dev.deepwell.review;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorBlock;
import dev.deepwell.block.AnchorEntity;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Relic;
import dev.deepwell.world.Stratum;
import java.nio.file.Files;
import java.util.UUID;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;

import static dev.deepwell.review.Audit.*;

final class PairCase {
    private final Audit driver;
    int state;
    private int age,delay;
    private BlockPos bed,gate,hostDrop,guestDrop;
    private MinecraftServer firstServer;
    private ServerWorld abyss;
    private Guest guest;
    private int hostBand=-1,guestBand=-1, guestCorrections;
    private double speed,lastHostY,lastGuestY;
    private int hostHits,guestHits;
    private Bench bench;
    private final StringBuilder closing=new StringBuilder("stage,tick,total_ns,gap_ns,elapsed_ns\n");
    private long clicked,lastStart;
    private static final boolean SEAL=SCOPE.equals("seal");
    private static final int WATER=-346;
    private static final boolean COMPASS=SCOPE.equals("compass");
    private static final BlockPos HOME_A=new BlockPos(60,96,0);
    private static final BlockPos HOME_B=new BlockPos(-34,91,-24);

    private static void supply(ServerPlayerEntity p,boolean host) {
        p.setStackInHand(Hand.MAIN_HAND,COMPASS?new ItemStack(Catalog.relic(Relic.STAR_COMPASS)):ItemStack.EMPTY);
        p.setStackInHand(Hand.OFF_HAND,new ItemStack(Content.METER));
        p.getInventory().setStack(8,host?new ItemStack(Items.COPPER_INGOT,7):new ItemStack(Items.AMETHYST_SHARD,11));
        p.getInventory().setStack(6,new ItemStack(Catalog.relic(Relic.IRON_SHEARS)));
        p.getInventory().setStack(5,new ItemStack(Catalog.relic(Relic.GHOST_SEEK)));
        p.playerScreenHandler.sendContentUpdates();
    }

    /** Use one item in survival. Only the test harness moves players to the next staging platform. */
    private static void spend(ServerPlayerEntity p,int layer){
        var id=p.getUuid();
        var book=dev.deepwell.explore.Folio.get(p.getServerWorld());
        var item=Catalog.relic(layer==7?Relic.IRON_SHEARS:Relic.GHOST_SEEK);
        int slot=layer==7?6:5;
        verify(p.getMainHandStack().isEmpty() && p.getInventory().getStack(slot).isOf(item),"Missing offering");
        verify(!p.isCreative() && !p.isSpectator() && book.pass(id)==0 && !book.hollow(id),"Unexpected previous protection");
        p.setStackInHand(Hand.MAIN_HAND,p.getInventory().removeStack(slot));
        p.setSneaking(true);
        try {
            verify(p.interactionManager.interactItem(p,p.getServerWorld(),p.getMainHandStack(),Hand.MAIN_HAND).isAccepted(),
                    "The relic did not respond");
        } finally {
            p.setSneaking(false);
        }
        verify(p.getMainHandStack().isEmpty() && book.pass(id)==layer,"Personal offering not spent");
        p.playerScreenHandler.sendContentUpdates();
    }

    private static void keepCompass(ServerPlayerEntity p){
        verify(p.getMainHandStack().isOf(Catalog.relic(Relic.STAR_COMPASS)),"Compass lost");
        p.getInventory().setStack(7,p.getMainHandStack());
        p.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
        p.playerScreenHandler.sendContentUpdates();
    }


    PairCase(Audit driver){this.driver=driver;}
    private void go(int stage,int ticks){state=stage;age=0;delay=ticks;}
    private void joined(MinecraftServer server,ServerPlayerEntity host){
        guest=new Guest(server);
        verify(server.getPlayerManager().getCurrentPlayerCount()==2,"Expected two server players");
        verify(!guest.player.isCreative()&&!guest.player.isSpectator()&&!host.isCreative()&&!host.isSpectator(),"Must be survival");
        verify(!host.getUuid().equals(guest.player.getUuid()),"UUID collision");
        log("guest joined using EmbeddedChannel, distinct UUIDs, both survival, players={} registeredScan={}",
                server.getPlayerManager().getCurrentPlayerCount(),guest.receivesMap());
    }
    private void disconnect(){
        log("guest quits in {} after {} outbound packets",guest.player.getWorld().getRegistryKey().getValue(),guest.packets);
        guest.leave();
        guest=null;
    }
    static void place(ServerPlayerEntity p,ServerWorld w,BlockPos feet,float pitch){
        p.teleport(w,feet.getX()+.5,feet.getY(),feet.getZ()+.5,180,pitch);
        p.setVelocity(Vec3d.ZERO);p.fallDistance=0;
    }
    private void landing(ServerWorld w,BlockPos p){
        w.setBlockState(p.down(),Blocks.SEA_LANTERN.getDefaultState());
        w.setBlockState(p,Blocks.AIR.getDefaultState());
        w.setBlockState(p.up(),Blocks.AIR.getDefaultState());
    }
    void chunkEvent(WorldChunk c,boolean load){if(bench!=null)bench.onChunk(c,load);}

    private boolean seal(ServerPlayerEntity player){
        verify(player.getMainHandStack().isOf(Catalog.relic(Relic.STAR_COMPASS)),"Seal test needs a star compass");
        var hit=new BlockHitResult(Vec3d.ofCenter(bed).add(0,.5,0),Direction.UP,bed,false);
        boolean sneaking=player.isSneaking();
        player.setSneaking(true);
        try {
            return player.interactionManager.interactBlock(player,player.getServerWorld(),
                    player.getMainHandStack(),Hand.MAIN_HAND,hit).isAccepted();
        } finally {
            player.setSneaking(sneaking);
        }
    }
    private void record(String stage,long start){
        long t=System.nanoTime();
        closing.append(stage).append(',').append(age).append(',').append(t-start).append(',')
                .append(lastStart==0?0:start-lastStart).append(',').append(t-clicked).append('\n');
        lastStart=start;
    }

    void step(MinecraftServer server,UUID owner,long tickStart)throws Exception{
        if(state==99)return;
        var host=server.getPlayerManager().getPlayer(owner);
        if(guest!=null)guest.drain();
        if(delay>0){delay--;return;}
        if(++age>3200 && state!=20)throw new IllegalStateException("Timed out in pair stage "+state);
        if(host==null)return;
        var ow=server.getOverworld();
        var w=server.getWorld(Deepwell.ABYSS);
        verify(w!=null,"Missing abyss");
        var ledger=ReturnLedger.get(w);
        var other=guest==null?null:guest.player;
        switch(state){
            case 0 -> {
                firstServer=server;abyss=w;
                verify(host.getWorld()==ow,"Unexpected initial dimension");
                joined(server,host);
                if(COMPASS){
                    landing(ow,HOME_A);landing(ow,HOME_B);
                    place(host,ow,HOME_A,0);place(guest.player,ow,HOME_B,0);
                    supply(host,true);supply(guest.player,false);
                    go(50,45);
                    return;
                }
                var pos=new BlockPos(60,-59,0);
                while(pos.getY()>-64&&!ow.getBlockState(pos).isOf(Blocks.BEDROCK))pos=pos.down();
                bed=pos;
                verify(ow.getBlockState(bed).isOf(Blocks.BEDROCK),"No overworld bedrock");
                for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
                    if(x!=0||z!=0)ow.setBlockState(bed.add(x,0,z),Blocks.DEEPSLATE_TILES.getDefaultState());
                    for(int i=1;i<5;i++)ow.setBlockState(bed.add(x,i,z),Blocks.AIR.getDefaultState());
                }
                ow.setBlockState(bed.north(2),Blocks.SEA_LANTERN.getDefaultState());
                ow.setBlockState(bed.south(2),Blocks.SEA_LANTERN.getDefaultState());
                place(host,ow,bed.up().south(2),35);
                place(guest.player,ow,bed.up().north(2),35);
                supply(host,true);supply(guest.player,false);
                go(1,50);
            }
            case 50 -> {
                verify(host.getBlockPos().equals(HOME_A) && other.getBlockPos().equals(HOME_B),"Departures shifted");
                driver.useItem();
                go(51,16);
            }
            case 51 -> {
                if(host.getWorld()!=w)return;
                gate=ledger.arrival(owner);
                verify(HOME_A.equals(ledger.origin(owner)) && gate!=null && w.getBlockEntity(gate) instanceof AnchorEntity a
                        && a.compass() && a.partner()==null && host.getBlockPos().equals(gate.up()),"Host arrival or origin");
                verify(ledger.arrival(Guest.ID)==null && other.getWorld()==ow,"Guest travelled with the host");
                keepCompass(host);
                var look=gate.up().south(3);
                landing(w,look);
                place(host,w,look,14);
                guest.useItem();
                go(52,16);
            }
            case 52 -> {
                checkPair(host,other,ledger);
                verify(other.getBlockPos().equals(gate.up()),"Guest arrived away from the common gate");
                verify(HOME_A.equals(ledger.origin(owner)) && HOME_B.equals(ledger.origin(Guest.ID)),"Origins merged");
                keepCompass(other);
                verify(ow.getBlockState(HOME_A.down()).isOf(Blocks.SEA_LANTERN)
                        && ow.getBlockState(HOME_B.down()).isOf(Blocks.SEA_LANTERN),"Overworld platform modified");
                log("separate compass uses, different starting blocks, same return gate {}",gate);
                go(5,19);
            }
            case 1 -> {
                // This profile exercises retained legacy gates. Only an old
                // overworld entrance is staged; its partner must be generated.
                verify(ow.setBlockState(bed,Content.GATE.getDefaultState()),"Could not stage legacy entrance");
                verify(ow.getBlockEntity(bed) instanceof AnchorEntity,"Missing legacy gate entity");
                ((AnchorEntity)ow.getBlockEntity(bed)).pair(null,owner);
                go(2,14);
            }
            case 2 -> {
                if(!ow.getBlockState(bed).isOf(Content.GATE))return;
                var entrance=(AnchorEntity)ow.getBlockEntity(bed);
                verify(!entrance.compass() && entrance.partner()==null && owner.equals(entrance.driller()),"Legacy gate owner");
                log("staged legacy gate on bedrock {}. Both players present.",bed);
                driver.photo("01-entrance");
                host.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);host.playerScreenHandler.sendContentUpdates();
                go(3,12);
            }
            case 3 -> {driver.use(bed);go(4,26);}
            case 4 -> {
                if(host.getWorld()!=w)return;
                gate=ledger.arrival(owner);
                verify(gate!=null && bed.equals(((AnchorEntity)w.getBlockEntity(gate)).partner()),"Unpaired entrance");
                verify(ledger.arrival(Guest.ID)==null && other.getWorld()==ow,"Guest changed before using their own action");
                var view=gate.up().south(3);
                landing(w,view);
                for(int j=1;j<=2;j++)landing(w,gate.up().south(j));
                place(host,w,view,16);
                guest.use(bed);
                checkPair(host,other,ledger);
                log("both in same abyss, same paired door {}. Guest scan channel={}",gate,guest.receivesMap());
                go(5,45);
            }
            case 5 -> {
                driver.photo("02-together");
                go(SCOPE.equals("timing")?19:6,10);
            }
            case 6 -> {
                hostDrop=clearShaft(w,null);
                guestDrop=clearShaft(w,hostDrop);
                pool(w,hostDrop);pool(w,guestDrop);
                place(host,w,hostDrop.withY(255),52);
                place(other,w,guestDrop.withY(255),52);
                guest.drain();guestCorrections=guest.teleports;
                lastHostY=lastGuestY=255;
                log("two unobstructed natural columns {} and {}. Water at y={}",hostDrop,guestDrop,WATER);
                go(7,0);
            }
            case 7 -> {
                verify(abyss==w&&server==firstServer,"World object replaced during descent");
                checkPair(host,other,ledger);
                if(other.getY()>WATER-2){
                    speed=.98*(speed+.08);
                    guest.move(Math.max(WATER-2,other.getY()-speed),false);
                }
                verify(guest.teleports==guestCorrections,"Unexpected guest correction in shaft");
                lastGuestY=observe(other,guestDrop,lastGuestY,false);
                lastHostY=observe(host,hostDrop,lastHostY,true);
                if(host.getY()>WATER-1||other.getY()>WATER-1)return;
                verify(hostHits==7 && guestHits==7,"Did not see all strata");
                log("both players crossed all six layer boundaries with no dimension change, no guest correction and health 20");
                go(8,8);
            }
            case 8 -> {
                verify(host.getHealth()==20 && other.getHealth()==20,"Landing damage");
                var p=hostDrop.withY(-341);
                landing(w,p);landing(w,p.north(3));
                for(int i=1;i<=2;i++)landing(w,p.north(i));
                place(host,w,p,16);place(other,w,p.north(3),0);
                go(9,30);
            }
            case 9 -> {
                spend(host,7);
                verify(dev.deepwell.explore.Folio.get(w).pass(Guest.ID)==0,"Guest received host protection");
                driver.photo("03-layer-seven");
                checkPair(host,other,ledger);
                disconnect();
                verify(ledger.inUse(gate) && gate.equals(ledger.arrival(Guest.ID)),"Offline return erased");
                go(10,8);
            }
            case 10 -> {
                verify(host.getBlockY()==-341 && ledger.inUse(gate),"Host not ready to save");
                log("storing guest and host underground at separate positions, paired gate={}",gate);
                go(11,12);
                driver.reload();
            }
            case 11 -> {
                verify(server!=firstServer && w!=abyss,"Server was not fully restarted");
                firstServer=null;abyss=null;
                verify(host.getWorld()==w && host.getBlockPos().equals(hostDrop.withY(-341)),"Host location lost");
                verify(gate.equals(ledger.arrival(Guest.ID))&&gate.equals(ledger.arrival(owner)),"Waypoint lost during disk reload");
                joined(server,host);
                go(12,30);
            }
            case 12 -> {
                checkPair(host,other,ledger);
                verify(other.getBlockPos().equals(hostDrop.withY(-341).north(3)),"Wrong guest return coordinates");
                verify(host.getInventory().getStack(8).isOf(Items.COPPER_INGOT)&&host.getInventory().getStack(8).getCount()==7,"Host inventory changed");
                verify(other.getInventory().getStack(8).isOf(Items.AMETHYST_SHARD)&&other.getInventory().getStack(8).getCount()==11,"Guest inventory changed");
                verify(w.getBlockEntity(gate) instanceof AnchorEntity a && (COMPASS ? a.compass() && a.partner()==null
                                : bed.equals(a.partner())),"Pair lost during reload");
                log("new server loaded both independent inventories, distinct positions and both return records at y={}",host.getBlockY());
                go(53,3);
            }
            // Each person needs two independent activations, with the first player's
            // protection kept across the restart. The upward positions are test fixtures.
            case 53 -> {
                checkPair(host,other,ledger);
                var book=dev.deepwell.explore.Folio.get(w);
                verify(book.pass(owner)==7 && book.pass(Guest.ID)==0,"Offer shared or lost on restart");
                if(COMPASS)verify(HOME_A.equals(ledger.origin(owner)) && HOME_B.equals(ledger.origin(Guest.ID)),
                        "Personal origins lost on reload");
                spend(other,7);
                verify(book.pass(owner)==7 && book.pass(Guest.ID)==7,"Companion payment erased host");
                var staging=hostDrop.withY(-283);
                landing(w,staging);landing(w,staging.north(3));
                place(host,w,staging,0);place(other,w,staging.north(3),0);
                go(54,10);
            }
            case 54 -> {
                checkPair(host,other,ledger);
                var book=dev.deepwell.explore.Folio.get(w);
                verify(host.isAlive() && other.isAlive() && book.pass(owner)==0 && book.pass(Guest.ID)==0,
                        "First crossing did not spend both passes");
                spend(other,6);
                verify(book.pass(owner)==0,"Received another player's protection");
                spend(host,6);
                var staging=hostDrop.withY(-190);
                landing(w,staging);landing(w,staging.north(3));
                place(host,w,staging,0);place(other,w,staging.north(3),0);
                go(55,10);
            }
            case 55 -> {
                checkPair(host,other,ledger);
                var book=dev.deepwell.explore.Folio.get(w);
                for(var p:new ServerPlayerEntity[]{host,other}){
                    verify(p.isAlive() && !book.hollow(p.getUuid()) && book.pass(p.getUuid())==0,"Failed second crossing");
                    verify(p.getInventory().getStack(6).isEmpty() && p.getInventory().getStack(5).isEmpty(),"Refunded offering");
                    if(COMPASS)verify(p.getInventory().getStack(7).isOf(Catalog.relic(Relic.STAR_COMPASS)),"Lost compass");
                }
                log("two independent pairs of offerings spent at staged crossings, neither player hollow");
                place(host,w,gate.up(),88);
                go(13,28);
            }
            case 56 -> {
                verify(ledger.arrival(owner)==null && ledger.origin(owner)==null
                        && HOME_B.equals(ledger.origin(Guest.ID)) && gate.equals(ledger.arrival(Guest.ID)),"Guest lost while offline");
                joined(server,host);
                go(57,18);
            }
            case 57 -> {
                verify(other.getWorld()==w && HOME_B.equals(ledger.origin(Guest.ID)),"Rejoining guest lost personal exit");
                place(other,w,gate.up(),88);
                guest.use(gate);
                verify(other.getWorld()==ow && HOME_B.equals(other.getBlockPos()),"Guest returned to somebody else's home");
                verify(ledger.origin(Guest.ID)==null && ledger.arrival(Guest.ID)==null && !ledger.inUse(gate),"Left a stale return");
                go(58,20);
            }
            case 58 -> {
                verify(HOME_A.equals(host.getBlockPos()) && HOME_B.equals(other.getBlockPos()),"Return position changed");
                verify(w.getBlockEntity(gate) instanceof AnchorEntity a && a.compass(),"Shared landing did not persist");
                log("two separate homes restored, offline guest rejoined, both reservations cleared");
                driver.photo("04-own-home");
                go(59,8);
            }
            case 59 -> {
                disconnect();
                go(99,0);driver.finish();
            }
            case 13 -> {driver.use(gate);go(14,25);}
            case 14 -> {
                if(host.getWorld()!=ow)return;
                if(COMPASS){
                    verify(HOME_A.equals(host.getBlockPos()) && ledger.origin(owner)==null,"Host returned elsewhere");
                    verify(HOME_B.equals(ledger.origin(Guest.ID)) && gate.equals(ledger.arrival(Guest.ID)),"Returning erased guest");
                    disconnect();
                    go(56,15);
                    return;
                }
                verify(host.getBlockPos().equals(bed.up()),"Host returned elsewhere");
                verify(ledger.arrival(owner)==null && gate.equals(ledger.arrival(Guest.ID)),"Returning host erased guest");
                verify(!AnchorBlock.seal(ow,bed,host).isAccepted(),"Allowed closing guest's live gate");
                log("owner returned first. Online guest protected against seal.");
                disconnect();
                verify(!AnchorBlock.seal(ow,bed,host).isAccepted(),"Allowed closing offline guest gate");
                log("offline guest protected against seal.");
                place(host,ow,bed.up().south(2),35);
                go(15,12);
            }
            case 15 -> {joined(server,host);go(16,18);}
            case 16 -> {
                verify(other.getWorld()==w && gate.equals(ledger.arrival(Guest.ID)),"Second guest reconnect lost way home");
                place(other,w,gate.up(),88);
                guest.use(gate);
                verify(other.getWorld()==ow && bed.up().equals(other.getBlockPos()),"Guest returned elsewhere");
                verify(!ledger.inUse(gate),"Reservation leaked after both returned");
                if(!other.hasPermissionLevel(2))verify(!AnchorBlock.seal(ow,bed,other).isAccepted(),"Unauthorized seal");
                log("guest returned after rejoining. Both at original entrance, reservations released. Guest operator={}",other.hasPermissionLevel(2));
                go(SCOPE.equals("cold")||SEAL?24:17,18);
            }
            case 17 -> {
                guest.use(bed);
                go(28,0);
            }
            case 28 -> {
                if(other.getWorld()==ow && age<210)return;
                verify(other.getWorld()==w && ledger.arrival(owner)==null && gate.equals(ledger.arrival(Guest.ID)),"Guest-first re-entry");
                place(other,w,gate.up().south(3),0);
                driver.use(bed);go(18,30);
            }
            case 18 -> {
                if(host.getWorld()!=w)return;
                checkPair(host,other,ledger);
                log("reversed order: guest entered before host. Both have the same correct gate.");
                go(SCOPE.equals("pair")||SEAL?21:19,10);
            }
            case 19 -> {
                bench=new Bench(driver,gate,bed,guest);
                go(20,0);
            }
            case 20 -> {
                if(bench.step(server,host,tickStart))go(21,12);
            }
            case 21 -> {
                checkPair(host,other,ledger);
                place(other,w,gate.up(),88);
                guest.use(gate);
                verify(other.getWorld()==ow && bed.up().equals(other.getBlockPos()),"Guest exit on second trip");
                verify(ledger.arrival(Guest.ID)==null && gate.equals(ledger.arrival(owner)),"Guest exit erased host record");
                place(other,ow,bed.up().north(2),15);
                place(host,w,gate.up(),88);
                go(22,26);
            }
            case 22 -> {driver.use(gate);go(23,18);}
            case 23 -> {
                if(host.getWorld()!=ow)return;
                verify(host.getBlockPos().equals(bed.up()),"Second return location");
                verify(!ledger.inUse(gate),"Return registration leaked");
                place(host,ow,bed.up().south(2),35);
                host.setStackInHand(Hand.MAIN_HAND,new ItemStack(Catalog.relic(Relic.STAR_COMPASS)));
                host.playerScreenHandler.sendContentUpdates();
                go(SEAL?31:35,12);
            }
            case 24 -> {
                // The previous visit must be wholly unloaded, including the gate chunk.
                if(w.getChunkManager().getWorldChunk(gate.getX()>>4,gate.getZ()>>4)!=null)return;
                guest.use(bed);
                verify(other.getWorld()==ow && !ledger.inUse(gate),"Expected pending entry before logout");
                disconnect();
                go(25,3);
            }
            case 25 -> {
                joined(server,host);
                go(26,38);
            }
            case 26 -> {
                verify(other.getWorld()==ow && !ledger.inUse(gate),"Stale request after reconnect");
                if(w.getChunkManager().getWorldChunk(gate.getX()>>4,gate.getZ()>>4)!=null)return;
                log("cold request cancelled on disconnect, same UUID rejoined in overworld, no reservation");
                var far=bed.up().north(8);
                landing(ow,far);
                guest.use(bed);
                verify(other.getWorld()==ow && !ledger.inUse(gate),"Expected pending entry before leaving");
                place(other,ow,far,15);
                go(27,38);
            }
            case 27 -> {
                verify(other.getWorld()==ow && !ledger.inUse(gate),"Walk-away followed by stale teleport");
                if(w.getChunkManager().getWorldChunk(gate.getX()>>4,gate.getZ()>>4)!=null)return;
                log("cold request cancelled out of reach, no reservation and no persisting ticket");
                place(other,ow,bed.up().north(2),35);
                go(29,10);
            }
            case 29 -> {
                guest.use(bed);
                guest.use(bed);
                verify(other.getWorld()==ow && !ledger.inUse(gate),"Duplicate use forced entry");
                go(30,0);
            }
            case 30 -> {
                if(other.getWorld()==ow && age<210)return;
                verify(other.getWorld()==w && ledger.arrival(owner)==null && gate.equals(ledger.arrival(Guest.ID)),"Guest entry not completed");
                log("duplicate cold click resolved at original partner in {} ticks, owner still outside",age);
                place(other,w,gate.up().south(3),0);
                driver.use(bed);go(18,30);
            }
            case 31 -> {
                // Same tick: guest clicks first, owner requests closure second.
                if(w.getChunkManager().getWorldChunk(gate.getX()>>4,gate.getZ()>>4)!=null)return;
                clicked=System.nanoTime();lastStart=0;
                guest.use(bed);
                verify(seal(host),"Seal did not queue");
                verify(ow.getBlockState(bed).isOf(Content.GATE) && other.getWorld()==ow && !ledger.inUse(gate),"Synchronous race");
                record("guest_first",tickStart);
                go(32,0);
            }
            case 32 -> {
                verify(age<210,"Guest-first race timed out");
                verify(ow.getBlockState(bed).isOf(Content.GATE),"Premature seal while guest entering");
                record("guest_first",tickStart);
                if(other.getWorld()!=w)return;
                verify(gate.up().equals(other.getBlockPos()) && gate.equals(ledger.arrival(Guest.ID)),"Guest-first arrival");
                verify(!seal(host),"Occupied seal allowed");
                log("guest first, seal second in same tick: guest arrived and close refused after rechecking ledger");
                guest.use(gate);
                verify(other.getWorld()==ow && !ledger.inUse(gate),"Guest unable to return after seal race");
                place(other,ow,bed.up().north(2),15);
                go(33,28);
            }
            case 33 -> {
                if(w.getChunkManager().getWorldChunk(gate.getX()>>4,gate.getZ()>>4)!=null)return;
                verify(seal(host) && ow.getBlockState(bed).isOf(Content.GATE),"Cold close not deferred");
                host.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                host.playerScreenHandler.sendContentUpdates();
                go(34,35);
            }
            case 34 -> {
                verify(ow.getBlockState(bed).isOf(Content.GATE) && !ledger.inUse(gate),"Seal executed without a held compass");
                if(w.getChunkManager().getWorldChunk(gate.getX()>>4,gate.getZ()>>4)!=null)return;
                log("putting away the compass cancelled pending closure without a leaked ticket");
                host.setStackInHand(Hand.MAIN_HAND,new ItemStack(Catalog.relic(Relic.STAR_COMPASS)));
                host.playerScreenHandler.sendContentUpdates();
                go(35,10);
            }
            case 35 -> {
                if(w.getChunkManager().getWorldChunk(gate.getX()>>4,gate.getZ()>>4)!=null)return;
                clicked=System.nanoTime();lastStart=0;
                verify(seal(host),"Owner cannot close free gate");
                long closeTime=System.nanoTime()-clicked;
                verify(ow.getBlockState(bed).isOf(Content.GATE) && !ledger.inUse(gate),"Closure unexpectedly synchronous");
                if(SEAL)guest.use(bed);
                record("owner_first",tickStart);
                log("cold close handler ns={} guest acts later in same tick={}",closeTime,SEAL);
                go(36,0);
            }
            case 36 -> {
                verify(age<210,"Pending seal timed out");
                verify(other.getWorld()==ow && host.getWorld()==ow && !ledger.inUse(gate),"Traveller stranded during seal");
                record("owner_first",tickStart);
                if(!ow.getBlockState(bed).isOf(Blocks.BEDROCK))return;
                verify(w.getChunkManager().getWorldChunk(gate.getX()>>4,gate.getZ()>>4)!=null && w.isAir(gate),"Orphaned door");
                if(SEAL)log("owner first, guest second in same tick: closed after {} ticks, guest stayed outside",age);
                Files.writeString(OUT.resolve("seal.csv"),closing.toString());
                go(37,18);
            }
            case 37 -> {
                verify(other.getWorld()==ow && host.getWorld()==ow && !ledger.inUse(gate),"Stale request survived seal");
                verify(ow.getBlockState(bed).isOf(Blocks.BEDROCK),"Bedrock lost after seal");
                log("reverse-order return successful, owner sealed only after both left, bedrock restored");
                disconnect();
                go(99,0);driver.finish();
            }
            default -> throw new IllegalStateException("Unknown stage "+state);
        }
    }

    private void checkPair(ServerPlayerEntity host,ServerPlayerEntity other,ReturnLedger ledger){
        verify(host.getWorld()==other.getWorld() && Deepwell.inside(host.getWorld()),"Players in different dimensions");
        verify(gate.equals(ledger.arrival(host.getUuid())) && gate.equals(ledger.arrival(other.getUuid())),"Shared waypoint lost");
        verify(host.getServerWorld().getPlayers().containsAll(java.util.List.of(host,other)),"Server player collection mismatch");
    }
    private double observe(ServerPlayerEntity p,BlockPos col,double last,boolean host){
        int layer=Stratum.at(p.getBlockY()).ordinal(),old=host?hostBand:guestBand;
        verify(p.getBlockX()==col.getX() && p.getBlockZ()==col.getZ(),"Left test shaft");
        verify(p.getHealth()==20 && p.isAlive(),"Unexpected strain during descent");
        // Several client moves can arrive in one server tick when loading a chunk.
        verify(p.getY()<=last+.2 && last-p.getY()<32,"Discontinuous movement "+last+" to "+p.getY());
        if(layer!=old){
            verify(layer==old+1,"Layer skipped");
            if(host){hostBand=layer;hostHits++;}else{guestBand=layer;guestHits++;}
            log("{} crossed into {} y={} hp={}",host?"host":"guest",Stratum.at(p.getBlockY()).id,p.getY(),p.getHealth());
        }
        return p.getY();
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
}

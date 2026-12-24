package dev.deepwell.review;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorEntity;
import dev.deepwell.block.ReturnLedger;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Exercise the opposite (return) direction far outside loaded spawn chunks.
 * Paired test blocks are deliberately constructed here, independent of the
 * survival drilling/round-trip checks in the integrated server playthrough. */
public final class RemoteTests implements FabricGameTest {
    private static final class Fixture {
        final TestContext t;
        final ServerWorld upper, lower;
        final BlockPos exit, gate;
        final ReturnLedger ledger;
        final UUID owner=UUID.randomUUID();

        Fixture(TestContext ctx, int index) {
            t=ctx;
            upper=t.getWorld();
            lower=upper.getServer().getWorld(Deepwell.ABYSS);
            ledger=ReturnLedger.get(lower);
            gate=new BlockPos(8+index*16,252,8);
            BlockPos base=t.getAbsolutePos(BlockPos.ORIGIN).add(1536*(index+1),0,-1536);
            exit=new BlockPos((base.getX() & ~15)+8,72,(base.getZ() & ~15)+8);
            build(upper,exit,gate);
            build(lower,gate,exit);
            lower.setBlockState(gate.east(),Blocks.DEEPSLATE.getDefaultState());
            lower.setBlockState(gate.east().up(),Blocks.AIR.getDefaultState());
            lower.setBlockState(gate.east().up(2),Blocks.AIR.getDefaultState());
        }

        void build(ServerWorld where, BlockPos pos, BlockPos other) {
            where.setBlockState(pos,Content.GATE.getDefaultState(),Block.NOTIFY_ALL);
            where.setBlockState(pos.up(),Blocks.AIR.getDefaultState());
            where.setBlockState(pos.up(2),Blocks.AIR.getDefaultState());
            ((AnchorEntity)where.getBlockEntity(pos)).pair(other,owner);
        }

        ServerPlayerEntity guest(int offset) {
            var p=t.createMockCreativeServerPlayerInWorld();
            p.teleport(lower,gate.getX()+offset+.5,gate.getY()+1,gate.getZ()+.5,0,90);
            ledger.remember(p.getUuid(),gate);
            return p;
        }

        boolean upperLoaded() {
            return upper.getChunkManager().getWorldChunk(exit.getX()>>4,exit.getZ()>>4)!=null;
        }

        void use(ServerPlayerEntity p) {
            var hit=new BlockHitResult(Vec3d.ofCenter(gate),Direction.UP,gate,false);
            t.assertTrue(lower.getBlockState(gate).onUse(lower,p,Hand.MAIN_HAND,hit).isAccepted(),"Gate rejected click");
        }

        void pending(ServerPlayerEntity p) {
            t.assertTrue(p.getWorld()==lower && gate.equals(ledger.arrival(p.getUuid())),"Unexpected transfer or lost return reservation");
        }

        void arrived(ServerPlayerEntity p) {
            t.assertTrue(p.getWorld()==upper && ledger.arrival(p.getUuid())==null,"Missing return or stale reservation");
            t.assertTrue(p.getBlockPos().equals(exit.up()),"Unexpected coordinates at remote exit");
        }
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=450)
    public void simultaneousColdReturns(TestContext ctx) {
        var f=new Fixture(ctx,0);
        var a=f.guest(0);
        var b=f.guest(1);
        ctx.assertTrue(!a.getUuid().equals(b.getUuid()),"Expected independent players");
        ctx.runAtEveryTick(new Runnable(){
            boolean clicked;
            public void run() {
                if(!clicked) {
                    if(ctx.getTick()<24 || f.upperLoaded())return;
                    f.use(a);f.use(b);
                    f.pending(a);f.pending(b);
                    clicked=true;
                    return;
                }
                if(a.getWorld()!=f.upper || b.getWorld()!=f.upper)return;
                f.arrived(a);f.arrived(b);
                ctx.assertTrue(!f.ledger.inUse(f.gate),"Remote gate not released");
                Deepwell.LOG.info("[REMOTE] simultaneous returns to a previously unloaded overworld exit, both records cleared");
                ctx.complete();
            }
        });
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=450)
    public void replacedSourceCancelsReturn(TestContext ctx) {
        var f=new Fixture(ctx,1);
        var a=f.guest(0);
        ctx.runAtEveryTick(new Runnable(){
            long clicked=-1;
            boolean retried;
            public void run() {
                if(clicked<0) {
                    if(ctx.getTick()<24 || f.upperLoaded())return;
                    f.use(a);f.pending(a);
                    f.lower.setBlockState(f.gate,Blocks.STONE.getDefaultState(),Block.NOTIFY_ALL);
                    f.build(f.lower,f.gate,f.exit);
                    clicked=ctx.getTick();
                    return;
                }
                if(!retried) {
                    f.pending(a);
                    if(ctx.getTick()-clicked<40 || f.upperLoaded())return;
                    f.use(a);f.pending(a);
                    retried=true;
                    return;
                }
                if(a.getWorld()!=f.upper)return;
                f.arrived(a);
                Deepwell.LOG.info("[REMOTE] replacing the source cancelled a stale request, fresh interaction succeeded");
                ctx.complete();
            }
        });
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=450)
    public void blockedRemoteReturnDoesNotLoseReservation(TestContext ctx) {
        var f=new Fixture(ctx,2);
        var a=f.guest(0);
        // Cover every position in the five-block landing search. Keep the exit itself.
        for(var pos:BlockPos.iterate(f.exit.add(-5,-5,-5),f.exit.add(5,7,5)))
            if(!pos.equals(f.exit))f.upper.setBlockState(pos,Blocks.STONE.getDefaultState(),Block.FORCE_STATE);
        ctx.runAtEveryTick(new Runnable(){
            boolean clicked,seen;
            public void run() {
                if(!clicked) {
                    if(ctx.getTick()<24 || f.upperLoaded())return;
                    f.use(a);f.pending(a);
                    clicked=true;
                    return;
                }
                f.pending(a);
                if(f.upperLoaded()){seen=true;return;}
                if(!seen)return;
                // An ordinary blocked click did not move this player to spawn.
                f.upper.setBlockState(f.exit.up(),Blocks.AIR.getDefaultState());
                f.upper.setBlockState(f.exit.up(2),Blocks.AIR.getDefaultState());
                f.use(a);
                f.arrived(a);
                Deepwell.LOG.info("[REMOTE] blocked exit kept its reservation and a cleared landing allowed recovery");
                ctx.complete();
            }
        });
    }
}

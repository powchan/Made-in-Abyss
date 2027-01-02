package dev.deepwell.probe;

import dev.deepwell.Content;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.explore.*;
import dev.deepwell.world.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeType;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import static net.minecraft.item.Items.*;

/** One survival inventory, beginning with vanilla supplies only. Tests material
 * flow, not pathfinding. We position the player at actual generated outcrops,
 * skip brush and whistle cooldowns and look up recipes at a virtual table.
 * The bell and both paid crossings run across real server ticks. */
public final class SupplyTests implements FabricGameTest {
    private static final class Trip {
        final TestContext t;
        final Explorer e;
        final ServerWorld w;
        final long seed;
        final Landform land;
        final Landmark lip;
        final BlockPos bench;
        final BlockPos origin=new BlockPos(96,105,-137);
        final BlockPos dock;
        final java.util.UUID id;
        final Folio book;
        DivingBellEntity ride;
        BlockPos sixth;
        Runnable cleanup;
        boolean finished;
        int crafts,extractions;
        Trip(TestContext t,Explorer e){
            this.t=t;
            this.e=e;
            w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
            seed=dev.deepwell.ruins.Surveyor.seed(w);
            land=new Landform(seed);
            lip=Transect.frame(seed,land,Stratum.RIM);
            bench=lip.point(9,231,-65);
            dock=Transect.frame(seed,land,Stratum.SEA).point(0,-153,72);
            id=e.player.getUuid();
            book=Folio.get(w);
        }
        void add(Item item,int n){
            t.assertTrue(net.minecraft.registry.Registries.ITEM.getId(item).getNamespace().equals("minecraft"),"Vanilla inputs only");
            e.player.getInventory().offerOrDrop(new ItemStack(item,n));
        }
        ItemStack take(Item item){
            var inv=e.player.getInventory();
            for(int i=0;i<36;i++)if(inv.getStack(i).isOf(item))return inv.removeStack(i,1);
            throw new IllegalStateException("Route missing "+item);
        }
        void equip(Item main,Item off){
            for(Hand h:Hand.values()){
                var p=e.player;
                var stack=p.getStackInHand(h);
                if(!stack.isEmpty()){
                    p.setStackInHand(h,ItemStack.EMPTY);
                    // Reserve the selected slot until both hands are ready.
                    int slot=1;
                    while(slot<36&&!p.getInventory().getStack(slot).isEmpty())slot++;
                    t.assertTrue(slot<36,"Supply test ran out of bag space");
                    p.getInventory().setStack(slot,stack);
                }
            }
            if(main!=null)e.player.setStackInHand(Hand.MAIN_HAND,take(main));
            if(off!=null)e.player.setStackInHand(Hand.OFF_HAND,take(off));
        }
        void craft(Item output,Item... gridItems){
            var inv=e.player.getInventory();
            var grid=new CraftingInventory(new CraftingScreenHandler(0,inv),3,3);
            for(int i=0;i<gridItems.length;i++)if(gridItems[i]!=null)grid.setStack(i,take(gridItems[i]));
            var m=w.getRecipeManager().getFirstMatch(RecipeType.CRAFTING,grid,w);
            t.assertTrue(m.isPresent(),"No recipe for "+output);
            var stack=m.get().value().craft(grid,w.getRegistryManager());
            t.assertTrue(stack.isOf(output)&&stack.getCount()==1,"Unexpected craft "+stack);
            t.assertTrue(inv.insertStack(stack),"Bag full after "+output);
            crafts++;
        }
        void start(){
            e.player.getInventory().clear();
            e.player.getInventory().selectedSlot=0;
            add(COPPER_INGOT,8);add(GLASS,2);add(COMPASS,3);add(REDSTONE,3);add(PAPER,1);
            add(DIAMOND,1);add(STRING,1);add(AMETHYST_SHARD,1);add(OAK_PLANKS,2);
            add(CRAFTING_TABLE,1);add(BRUSH,1);add(IRON_PICKAXE,1);
            var star=Catalog.relic(Relic.STAR_COMPASS);
            craft(star,null,DIAMOND,null,COPPER_INGOT,COMPASS,COPPER_INGOT,null,REDSTONE);
            craft(Content.METER,null,GLASS,null,COPPER_INGOT,COMPASS,COPPER_INGOT,null,REDSTONE);
            craft(Catalog.WHISTLES.get(0),STRING,null,null,COPPER_INGOT,REDSTONE,null,COPPER_INGOT);
            craft(Catalog.BENCH.asItem(),COPPER_INGOT,GLASS,COPPER_INGOT,OAK_PLANKS,CRAFTING_TABLE,OAK_PLANKS);
            var home=t.getWorld();
            home.setBlockState(origin.down(),Blocks.STONE.getDefaultState());
            e.visit(home,origin);
            equip(star,null);
            t.assertTrue(e.use()&&e.player.getServerWorld()==w,"Crafted compass failed");
            e.player.onTeleportationDone();
            e.visit(w,lip.point(8,231,-65));
            t.assertTrue(w.isAir(bench),"First workbench position blocked");
            equip(Catalog.BENCH.asItem(),null);
            e.click(bench.down());
            t.assertTrue(w.getBlockState(bench).isOf(Catalog.BENCH),"Could not place bench");
        }
        void mine(BlockPos pos,Item drop){
            e.visit(w,pos.up());
            equip(IRON_PICKAXE,null);
            int before=e.count(drop);
            var block=drop==Content.ECHO?Content.ECHO_ORE:Content.PRISM_ORE;
            t.assertTrue(w.shouldTick(pos)&&w.getBlockState(pos).isOf(block),"Inactive or wrong ore at "+pos+" "+w.getBlockState(pos));
            t.assertTrue(e.player.getMainHandStack().isSuitableFor(w.getBlockState(pos)),"Wrong tool for "+pos);
            t.assertTrue(e.player.interactionManager.tryBreakBlock(pos),"Cannot mine "+pos);
            for(ItemEntity entity:w.getEntitiesByClass(ItemEntity.class,new Box(pos).expand(1),
                    i->i.getStack().isOf(drop))){
                entity.setPickupDelay(0);
                entity.onPlayerCollision(e.player);
            }
            t.assertTrue(e.count(drop)>before,"Mine did not yield "+drop+" at "+pos);
        }
        BlockPos findCrystal(){
            var pos=new BlockPos.Mutable();
            for(int ring=0;ring<=8;ring++)for(int x=-ring;x<=ring;x++)for(int z=-ring;z<=ring;z++){
                if(Math.max(Math.abs(x),Math.abs(z))!=ring)continue;
                var chunk=w.getChunk(x,z);
                for(int u=0;u<16;u++)for(int v=0;v<16;v++)
                    for(int h=Stratum.GOBLETS.top()-2;h>Stratum.GOBLETS.bottom();h--){
                        pos.set((x<<4)+u,h,(z<<4)+v);
                        if(chunk.getBlockState(pos).isOf(Content.PRISM_ORE)
                                &&w.isAir(pos.up())&&w.isAir(pos.up(2)))return pos.toImmutable();
                    }
            }
            throw new IllegalStateException("No exposed prism for black whistle");
        }
        BlockPos bed(Stratum s,boolean moon){
            if(s==Stratum.RIM)return Transect.starterBed(lip,seed,moon);
            for(int ring=0;ring<=12;ring++)for(int x=-ring;x<=ring;x++)for(int z=-ring;z<=ring;z++){
                if(Math.max(Math.abs(x),Math.abs(z))!=ring)continue;
                Prospect site=Prospect.plan(seed,land,x,z,s);
                // Target a bare seam for the complete, repeatable 14-relic route.
                // Camps, roots and ruins have separate fieldwork coverage.
                if(site==null||site.deposit(seed)!=0)continue;
                BlockPos p=new BlockPos(site.bedX(moon),site.y(),site.bedZ(moon));
                var state=w.getBlockState(p);
                if(state.isOf(Catalog.bed(s))&&state.get(DigBlock.MOON)==moon&&w.isAir(p.up())&&w.isAir(p.up(2)))
                    return p;
            }
            throw new IllegalStateException("Missing dig for "+s+" moon "+moon);
        }
        void extract(Stratum s,boolean moon,int rank){
            int before=e.count(Catalog.SEALED);
            var p=bed(s,moon);
            e.visit(w,p.up());
            var whistle=Catalog.WHISTLES.get(rank);
            equip(whistle,null);
            e.player.getItemCooldownManager().remove(whistle);
            t.assertTrue(e.use()&&p.equals(WhistleItem.nearest(w,p.up(),48)),"No local echo "+s);
            equip(BRUSH,null);
            for(int i=0;i<3;i++){
                e.player.getItemCooldownManager().remove(BRUSH);
                e.click(p);
            }
            extractions++;
            t.assertTrue(e.count(Catalog.SEALED)==before+1&&e.player.getMainHandStack().getDamage()==extractions,
                    "Not extracted "+p);
            Deepwell.LOG.info("[SUPPLY] {} {} {} yielded a sealed find and {}",s,moon?"crescent":"sun",p,DigBlock.byproduct(s));
        }
        void pair(Stratum layer,int rank) {
            extract(layer,false,rank);
            extract(layer,true,rank);
        }
        void identify(int count){
            // There is only one bench, placed by the explorer at the start.
            // The four deep finds stay sealed and travel home through both crossings.
            e.visit(w,lip.point(8,231,-65));
            for(int n=count;n>0;n--){
                equip(Catalog.SEALED,null);
                var stack=e.player.getMainHandStack();
                var key=FindItem.result(stack,false);
                var item=Catalog.relic(key);
                int old=e.count(item);
                t.assertTrue((book.known(id)&key.bit)==0,"Duplicate find "+key);
                e.click(bench);
                t.assertTrue(e.count(Catalog.SEALED)==n-1 && e.count(item)==old+1 && (book.known(id)&key.bit)!=0,
                        "Appraisal failed "+key+" ("+n+" still sealed)");
            }
        }
        void board(){
            var ws=Catalog.WHISTLES;
            craft(ws.get(3),ws.get(2),Content.PRISM,Catalog.SALT);
            equip(Catalog.relic(Relic.LIFE_STONE),ws.get(3));
            e.click(bench);
            equip(ws.get(4),null);
            t.assertTrue(WhistleItem.recognizes(e.player.getMainHandStack(),e.player)
                    &&e.count(ws.get(3))==1&&e.count(Catalog.relic(Relic.LIFE_STONE))==0,"Missing white whistle");
            t.assertTrue(e.count(Content.ECHO)==0&&e.count(Band.CHART)==1&&e.count(Content.METER)==1,"Chart and whistle cost");
            for(var key:new Relic[]{Relic.GHOST_SEEK,Relic.IRON_SHEARS})
                t.assertTrue(key.offering()&&e.count(Catalog.relic(key))==1,"Missing return relic "+key);
            e.visit(w,dock.up());
            e.click(dock);
            t.assertTrue(e.player.getVehicle() instanceof DivingBellEntity,"Crafted white whistle failed at altar");
            ride=(DivingBellEntity)e.player.getVehicle();
            Deepwell.LOG.info("[SUPPLY] {} crafts, {} actual natural finds, two echo ore, white whistle started bell with two offerings left",crafts,extractions);
        }
        void pay(Stratum from,Relic key){
            var player=e.player;
            var item=Catalog.relic(key);
            t.assertTrue(Stratum.at(player.getBlockY())==from&&book.pass(id)==0&&!book.hollow(id)
                    &&player.isAlive()&&!player.isCreative()&&e.count(item)==1,"Bad starting state for "+key);
            t.assertTrue(e.count(Catalog.SEALED)==4,"Missing finds before "+key);
            equip(item,null);
            player.setSneaking(true);
            try { t.assertTrue(e.use(),"Cannot offer "+key); }
            finally { player.setSneaking(false); }
            t.assertTrue(e.count(item)==0&&book.pass(id)==from.ordinal()+1,
                    "No actual consumption for "+key);
        }
        void home(){
            var ledger=ReturnLedger.get(w);
            t.assertTrue(e.player.isAlive()&&!book.hollow(id)&&book.pass(id)==0,"Not protected both ways");
            t.assertTrue((book.visited(id)&127)==127,"Missing layer visit "+book.visited(id));
            t.assertTrue(e.count(Catalog.SEALED)==4&&Relic.counted(book.known(id))==10,"Unidentified finds changed");
            identify(4);
            equip(Catalog.WHISTLES.get(4),null);
            t.assertTrue(WhistleItem.recognizes(e.player.getMainHandStack(),e.player)
                    &&extractions==14&&Relic.counted(book.known(id))==14,"Incomplete collection after payment");
            for(var key:Relic.JOURNAL){
                int expected=switch(key){
                    case IRON_SHEARS,GHOST_SEEK,LIFE_STONE -> 0;
                    case STAR_COMPASS -> 2;
                    default -> 1;
                };
                t.assertTrue(e.count(Catalog.relic(key))==expected,"Wrong inventory total for "+key);
            }
            BlockPos gate=ledger.arrival(id);
            t.assertTrue(gate!=null&&origin.equals(ledger.origin(id)),"Lost departure");
            equip(null,null);
            t.getWorld().getChunk(origin);
            e.visit(w,gate.up());
            e.click(gate);
            e.player.onTeleportationDone();
            t.assertTrue(e.player.getServerWorld()==t.getWorld()&&origin.equals(e.player.getBlockPos())
                    &&ledger.arrival(id)==null&&ledger.origin(id)==null,"Did not return to personal start");
            t.assertTrue(Relic.counted(Folio.get(t.getWorld()).known(id))==14,"Lost catalogue on return");
            Deepwell.LOG.info("[SUPPLY] Returned to {}. 7 visits, 14 distinct natural finds, 1 bound stone, 176 bell steps, 2 paid crossings, 14 retained records.",origin);
        }
        void close(){
            if(finished)return;
            finished=true;
            try{e.close();}finally{cleanup.run();}
        }
        void check(Runnable stage){
            try{stage.run();}catch(Throwable bad){close();throw bad;}
        }
        void route(BlockPos crystal,Runnable release){
            cleanup=release;
            var ws=Catalog.WHISTLES;
            check(()->{start();pair(Stratum.RIM,0);});
            t.createTimedTaskRunner().expectMinDurationAndRun(2,()->check(()->{
                identify(2);
                mine(lip.point(18,232,-66),Content.ECHO);
                mine(lip.point(18,231,-65),Content.ECHO);
                craft(Band.CHART,null,PAPER,null,Catalog.SHARD,COMPASS,Catalog.SHARD,null,Content.ECHO);
                pair(Stratum.FOREST,0);
            })).expectMinDurationAndRun(2,()->check(()->{
                identify(2);
                craft(ws.get(1),ws.get(0),Catalog.FLUFF,Content.ECHO);
                pair(Stratum.FAULT,1);
            })).expectMinDurationAndRun(2,()->check(()->{
                identify(2);
                craft(ws.get(2),ws.get(1),Catalog.SILK,AMETHYST_SHARD);
                pair(Stratum.GOBLETS,2);
            })).expectMinDurationAndRun(2,()->check(()->{
                identify(2);
                mine(crystal,Content.PRISM);
                pair(Stratum.SEA,2);
            })).expectMinDurationAndRun(2,()->check(()->{
                identify(2);
                board();
            })).expectMinDurationAndRun(DivingBellEntity.WAIT+DivingBellEntity.RUN+4,()->check(()->{
                t.assertTrue(!e.player.hasVehicle()&&ride.descent()==DivingBellEntity.RUN
                        &&Stratum.at(e.player.getBlockY())==Stratum.CITY,"Crafted whistle failed during dive");
                pair(Stratum.CITY,4);
                sixth=e.player.getBlockPos();
            })).expectMinDurationAndRun(2,()->check(()->pair(Stratum.VORTEX,4)))
                .expectMinDurationAndRun(2,()->check(()->{
                    pay(Stratum.VORTEX,Relic.IRON_SHEARS);
                    e.visit(w,sixth);
                })).expectMinDurationAndRun(2,()->check(()->{
                    pay(Stratum.CITY,Relic.GHOST_SEEK);
                    e.visit(w,dock.up());
                })).expectMinDurationAndRun(2,()->{
                    try{home();}finally{close();}
                    t.complete();
                });
        }
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="survival-supplies",tickLimit=1500)
    public void vanillaToWhiteWhistle(TestContext t){
        var e=new Explorer(t,"Pathfinder");
        var trip=new Trip(t,e);
        var crystal=trip.findCrystal();
        var d=trip.dock;
        Explorer.whenHeld(t,trip.w,release->trip.route(crystal,release),
                trip.lip.point(18,232,-66),trip.lip.point(18,231,-65),crystal,d,
                d.north(2).east(2),d.south(2).west(2),d.south(2).east(2),d.north(2).west(2));
    }
}

package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.*;
import dev.deepwell.probe.Explorer;
import dev.deepwell.fauna.Fauna;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.world.Difficulty;
import java.util.*;

public class WildTests implements FabricGameTest {
    private static final BlockPos ROOT=new BlockPos(73,249,71);
    private static ServerWorld stage(TestContext c,BlockPos p) {
        ServerWorld w=c.getWorld().getServer().getWorld(Deepwell.ABYSS);
        w.getChunk(p);
        w.getServer().setDifficulty(Difficulty.NORMAL,true);
        for(int x=-4;x<=4;x++)for(int z=-3;z<=3;z++)for(int y=-1;y<=4;y++)
            w.setBlockState(p.add(x,y,z),(y<0?Blocks.STONE:Blocks.AIR).getDefaultState(),Block.NOTIFY_LISTENERS);
        return w;
    }
    @GameTest(templateName=EMPTY_STRUCTURE)
    public void hamashiramaInkInWater(TestContext c) {
        var w=c.getWorld();
        var pos=c.getAbsolutePos(new BlockPos(1,2,2));
        var slow=net.minecraft.entity.effect.StatusEffects.SLOWNESS;
        var species=allSpecies().stream().filter(s->s.skill.equals("hamashirama")).findFirst().orElseThrow();
        try(var e=new Explorer(c,"IceFishing")) {
            for(boolean wet:new boolean[]{false,true}) {
                w.setBlockState(pos,(wet?Blocks.WATER:Blocks.AIR).getDefaultState(),Block.NOTIFY_LISTENERS);
                e.visit(w,pos);
                e.player.baseTick();
                c.assertTrue(e.player.isTouchingWater()==wet,"Expected wet feet: "+wet);
                for(int distance:new int[]{4,3}) {
                    e.player.clearStatusEffects();
                    var fish=species.type.create(w);
                    var p=pos.east(distance);
                    fish.refreshPositionAndAngles(p.getX()+.5,p.getY(),p.getZ()+.5,0,0);
                    c.assertTrue(w.spawnEntity(fish),"No hamashirama in test pool");
                    try {
                        c.assertTrue(fish.damage(w.getDamageSources().playerAttack(e.player),1),"Missed the fish");
                        var ink=e.player.getStatusEffect(slow);
                        c.assertTrue(wet&&distance<4 ? ink!=null&&ink.getDuration()==44 : ink==null,
                                "Ink effect at distance "+distance+", wet="+wet);
                    } finally {
                        fish.discard();
                    }
                }
            }
            w.setBlockState(pos,Blocks.AIR.getDefaultState(),Block.NOTIFY_LISTENERS);
        }
        c.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE)
    public void livingRegistryAndGifts(TestContext c) {
        var w=stage(c,ROOT);
        Set<String> all=new HashSet<>();
        try(Explorer e=new Explorer(c,"FieldBiologist")) {
            e.visit(w,ROOT.east(3));
            for(Species s:allSpecies()) {
                c.assertTrue(all.add(s.skill),"Duplicate species skill "+s.skill);
                var animal=s.type.create(w);
                c.assertTrue(animal.getMaxHealth()==s.data.health()&&animal.getArmor()==s.data.armor(),"Attributes "+s.skill);
                animal.refreshPositionAndAngles(ROOT.getX()+.5,ROOT.getY(),ROOT.getZ()+.5,0,0);
                c.assertTrue(w.spawnEntity(animal),"Spawn "+s.skill);
                if(s.swimmer)c.assertTrue(animal.canBreatheInWater(),"Drowning "+s.skill);
                c.assertTrue(s.hunter==(animal instanceof Hunter),"Classification "+s.skill);
                if(animal instanceof Resident r) {
                    e.player.clearStatusEffects();
                    e.player.getInventory().clear();
                    e.hands(s.food(),null);
                    e.player.getMainHandStack().increment(1);
                    int amount=s.skill.equals("weaver")?2:
                            !s.current() || s.trader || Set.of("hammerbeak","takeguma","yadone","rohana","inbyo","sakawatari","tidebird").contains(s.skill)?1:0;
                    c.assertTrue(r.interact(e.player,Hand.MAIN_HAND).isAccepted()&&e.count(s.reward())==amount&&e.count(s.food())==1,"Feeding or trading "+s.skill);
                    var tag=r.writeNbt(new NbtCompound());
                    var restored=(Resident)s.type.create(w);
                    restored.readNbt(tag);
                    restored.interact(e.player,Hand.MAIN_HAND);
                    c.assertTrue((s.trader||restored.isPersistent())&&e.count(s.reward())==amount&&e.count(s.food())==1,"Harvest or restock lock "+s.skill);
                }
                animal.discard();
            }
        }
        c.assertTrue(all.size()==Stratum.values().length*9+Species.SITE_COUNT,"Missing species");
        c.complete();
    }
    private static List<Species> allSpecies() {
        var result=new ArrayList<Species>();
        for(Stratum layer:Stratum.values())for(int i=0;i<9;i++)result.add(Species.get(Band.of(layer),i));
        for(int i=0;i<Species.SITE_COUNT;i++)result.add(Species.site(i));
        return result;
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=500)
    public void everyHunterTelegraph(TestContext c) {
        // The combat fixture belongs below the two protected layers. Exercise
        // the actual rim safeguards separately before checking every attack.
        var pos=ROOT.withY(58);
        var w=stage(c,pos);
        Explorer.whenReady(c,w,()->telegraphs(c,pos,w),pos);
    }
    private static void telegraphs(TestContext c,BlockPos pos,ServerWorld w) {
        try(Explorer e=new Explorer(c,"NightWatch")) {
            shallowEncounters(c,w,e);
            e.visit(w,pos.east(3));
            Set<Hunter.Move> attacks=new HashSet<>();
            for(Species s:allSpecies()){
                if(!s.hunter)continue;
                for(int q=0;q<12;q++)attacks.add(Hunter.pattern(s,q,q>=6));
                var a=(Hunter)s.type.create(w);
                a.refreshPositionAndAngles(pos.getX()+.5,pos.getY(),pos.getZ()+.5,-90,0);
                c.assertTrue(w.spawnEntity(a),"Spawn "+s.skill);
                a.setTarget(e.player);
                c.assertTrue(!a.interrupt(true),"Blind interruption "+s.skill);
                for(int n=0;n<41&&!a.charging();n++)a.mobTick();
                c.assertTrue(a.charging(),"No visible charge "+s.skill);
                if(a.currentMove().shape!=Hunter.Shape.SELF)c.assertTrue(a.touches(e.player.getPos()),"Centre missed "+s.skill);
                c.assertTrue(!a.touches(e.player.getPos().add(0,0,26)),"Hit outside telegraph "+s.skill);
                Fauna.call(e.player,3);
                c.assertTrue(a.staggered()&&!a.charging()&&!a.interrupt(true),"Stagger window "+s.skill);
                for(int n=0;n<40;n++)a.mobTick();
                c.assertTrue(!a.staggered(),"Permanent stun "+s.skill);
                a.discard();
            }
            c.assertTrue(attacks.size()==Hunter.Move.values().length,"Unreachable attack pattern");
        }
        c.complete();
    }
    private static void shallowEncounters(TestContext c,ServerWorld w,Explorer e) {
        var player=e.player;
        var high=ROOT.withY(230);
        var low=ROOT.withY(Stratum.RIM.bottom()+6);
        var forest=ROOT.withY(137);
        for(var pos:List.of(high,low,forest))stage(c,pos);
        e.visit(w,high.east(3));
        player.getInventory().clear();
        for(int tick=0;tick<65;tick++)player.tick();
        c.assertTrue(player.getArmor()==0&&!player.isCreative(),"Test needs an unarmoured explorer");
        for(var s:allSpecies())if(s.hunter){
            var old=(Hunter)s.type.create(w);
            old.refreshPositionAndAngles(high,0,0);
            old.setTarget(player);
            c.assertTrue(old.getTarget()==null&&!old.tryAttack(player),"Upper rim aggression: "+s.skill);
            c.assertTrue(s.spawn(w,high,SpawnReason.TRIGGERED)==null,"Rim trap spawned "+s.skill);
            old.discard();
        }
        for(var t:List.of(Fauna.SPINEBACK,Fauna.LANTERN_CLAW,Fauna.EMPEROR)){
            var shell=t.create(w);
            shell.refreshPositionAndAngles(high,0,0);
            shell.setTarget(player);
            c.assertTrue(shell.getTarget()==null&&!shell.tryAttack(player),"Legacy shell attacked at the rim");
            shell.discard();
        }
        c.assertTrue(!Shallows.clearOfLanding(w,high)&&Shallows.clearOfLanding(w,low),"Wrong roaming band");
        e.visit(w,low.east(3));
        player.setHealth(20);player.timeUntilRegen=0;
        var jaw=(Hunter)Species.site(6).type.create(w);
        jaw.refreshPositionAndAngles(low,0,0);
        jaw.setTarget(player);
        for(int n=0;n<70;n++){jaw.age++;jaw.mobTick();}
        c.assertTrue(jaw.getTarget()==null&&!jaw.charging()&&player.getHealth()==20,"A wanderer ambushed a bystander");
        c.assertTrue(jaw.damage(w.getDamageSources().playerAttack(player),1),"Could not provoke the wanderer");
        jaw.setTarget(player);
        for(int n=0;n<40&&!jaw.charging();n++)jaw.mobTick();
        c.assertTrue(jaw.charging(),"Wanderer never defended itself");
        for(int n=0;n<30;n++)jaw.mobTick();
        c.assertTrue(jaw.charging()&&player.getHealth()==20,"Rim warning too short");
        for(int n=0;n<10;n++)jaw.mobTick();
        c.assertTrue(player.getHealth()==18,"Unexpected unarmoured rim damage: "+player.getHealth());
        for(int n=0;n<100;n++)jaw.mobTick();
        c.assertTrue(!jaw.charging(),"Rim attack repeated immediately");
        player.equipStack(EquipmentSlot.HEAD,Items.NETHERITE_HELMET.getDefaultStack());
        player.equipStack(EquipmentSlot.CHEST,Items.NETHERITE_CHESTPLATE.getDefaultStack());
        player.equipStack(EquipmentSlot.LEGS,Items.NETHERITE_LEGGINGS.getDefaultStack());
        player.equipStack(EquipmentSlot.FEET,Items.NETHERITE_BOOTS.getDefaultStack());
        player.playerTick();
        c.assertTrue(player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ARMOR_TOUGHNESS)==12 && player.getArmor()==20,"Netherite set not equipped");
        player.setHealth(20);player.timeUntilRegen=0;
        jaw.timeUntilRegen=0;
        jaw.damage(w.getDamageSources().playerAttack(player),1);
        jaw.setTarget(player);
        for(int n=0;n<220 && player.getHealth()>=20;n++){jaw.age++;jaw.mobTick();}
        c.assertTrue(player.getHealth()>=19 && player.getHealth()<20,"Netherite damage: "+player.getHealth());
        c.assertTrue(player.getEquippedStack(EquipmentSlot.CHEST).getDamage()>0,"No durability loss");
        System.out.println("RIM armour=20 remaining="+player.getHealth()+" unarmoured=18.0");
        e.visit(w,forest.east(3));
        jaw.mobTick();
        c.assertTrue(jaw.getTarget()==null,"Wanderer followed the player into the forest");
        jaw.discard();
        var bird=(Hunter)Species.site(0).type.create(w);
        bird.refreshPositionAndAngles(forest.west(10),0,0);
        bird.setTarget(player);
        c.assertTrue(bird.getTarget()==null,"Long-range forest ambush");
        bird.refreshPositionAndAngles(forest,0,0);
        bird.setTarget(player);
        c.assertTrue(bird.getTarget()==player&&!bird.tryAttack(player),"Bird used an unmarked melee attack");
        for(int n=0;n<40&&!bird.charging();n++)bird.mobTick();
        c.assertTrue(bird.charging(),"Forest bird failed to warn");
        e.visit(w,low.east(3));
        bird.mobTick();
        c.assertTrue(!bird.charging()&&bird.getTarget()==null,"Bird followed through the layer boundary");
        bird.discard();
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=900)
    public void formerVillagesOnlyProtectSurvivingMarkers(TestContext c) {
        var w=c.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=dev.deepwell.ruins.Surveyor.seed(w);
        var land=new dev.deepwell.world.Landform(seed);
        for(var layer:Stratum.values()){
            dev.deepwell.world.Landmark old=null;
            for(int x=2;x<4;x++)for(int z=-2;z<0;z++){
                var v=dev.deepwell.world.Landmark.historical(seed,land,x,z,layer);
                if(v.present())old=v;
            }
            c.assertTrue(old!=null,"Missing historical fixture");
            var pos=old.marker();
            w.getChunk(pos);
            var state=w.getBlockState(pos);
            var marker=Band.of(layer).block("landmark");
            c.assertTrue(!state.isOf(marker),"Duplicate landmark "+layer);
            if(layer!=Stratum.CITY && layer!=Stratum.GOBLETS)continue;
            var hunt=new HuntingGround(w,pos);
            for(boolean exists:new boolean[]{false,true,false}) {
                w.setBlockState(pos,exists?marker.getDefaultState():state,Block.NOTIFY_LISTENERS);
                c.assertTrue(dev.deepwell.ruins.SiteUse.shelters(w,pos,0).isEmpty()!=exists,"Historical shelter "+layer);
                if(layer==Stratum.CITY)c.assertTrue(hunt.inside(w,pos)==exists,"Stale village airspace");
            }
        }
        c.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE)
    public void noHitThroughWall(TestContext c) {
        var pos=ROOT.withY(31);
        var w=stage(c,pos);
        try(Explorer e=new Explorer(c,"DodgeTest")) {
            e.visit(w,pos.east(3));
            for(int tick=0;tick<65;tick++)e.player.tick(); // Spawn protection must actually expire.
            for(int n=0;n<3;n++) {
                var a=(Hunter)Species.get(Band.of(Stratum.RIM),4).type.create(w);
                a.refreshPositionAndAngles(pos.getX()+.5,pos.getY(),pos.getZ()+.5,-90,0);
                a.setTarget(e.player);w.spawnEntity(a);
                e.player.refreshPositionAndAngles(pos.east(3),0,0);
                e.player.setHealth(20);e.player.timeUntilRegen=0;
                for(int t=0;t<35&&!a.charging();t++)a.mobTick();
                c.assertTrue(a.charging(),"Ram idle");
                if(n==0)e.player.refreshPositionAndAngles(pos.south(3),0,0);
                if(n==1)for(int y=0;y<3;y++)w.setBlockState(pos.east().up(y),Blocks.STONE.getDefaultState());
                for(int t=0;t<35&&a.charging();t++)a.mobTick();
                c.assertTrue((e.player.getHealth()<20)==(n==2),"Expected dodge, wall, hit in order. Stage "+n);
                if(n==1)for(int y=0;y<3;y++)w.setBlockState(pos.east().up(y),Blocks.AIR.getDefaultState());
                a.discard();
            }
        }
        c.complete();
    }
}

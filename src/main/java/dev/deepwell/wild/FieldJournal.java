package dev.deepwell.wild;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Folio;
import dev.deepwell.fauna.Fauna;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.world.Stratum;
import java.util.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** Stable indices 0..62 for the seven bands, 63..66 for the older cavern creatures,
 * 67..97 for the expedition species. New observations never shift existing bits.
 * The book has no ownership tag. Every copy reads the holder's own server ledger.
 */
public final class FieldJournal extends ExplorerItem {
    public record Profile(int index,EntityType<? extends MobEntity> type,String role,String habitat,
                          int hp,int armor,int damage,Item food,Item product,Item seal) {
        public Text notes(){return text("note."+Registries.ENTITY_TYPE.getId(type).getPath());}
        public boolean friendly(){return food!=null;}
        public boolean elder(){return seal!=null;}
        public boolean archived(){return JournalIndex.archived(index);}
    }
    public static final int COUNT=67+Species.SITE_COUNT;
    private static final Profile[] PAGES=new Profile[COUNT];
    private static final Map<EntityType<?>,Profile> TYPES=new IdentityHashMap<>();
    public static FieldJournal BOOK;
    private FieldJournal(){super(new Settings().maxCount(1).rarity(Rarity.UNCOMMON));}
    public static Profile page(int i){return PAGES[i];}
    private static void register(Profile p){PAGES[p.index]=p;TYPES.put(p.type,p);}
    public static Text text(String k,Object... args){return Text.translatable("deepwell.journal."+k,args);}
    public static void init(){
        BOOK=Catalog.item("field_journal",new FieldJournal());
        for(int i=0;i<63;i++){
            var b=Band.at(i/9);var s=Species.get(b,i%9);var d=s.data;
            register(new Profile(i,s.type,s.boss?"boss":s.hunter?"hostile":d.damage()>0?"neutral":"friend",
                    d.motion(),d.health(),d.armor(),d.damage(),s.hunter?null:s.food(),s.reward(),s.boss?b.item("token"):null));
        }
        register(new Profile(63,Fauna.LEAFEAR,"friend","ground",12,0,0,Catalog.BERRY,Catalog.FLUFF,null));
        register(new Profile(64,Fauna.SPINEBACK,"hostile","ground",30,3,5,null,Catalog.SPINE,null));
        register(new Profile(65,Fauna.LANTERN_CLAW,"hostile","ground",44,8,7,null,Catalog.SHELL,null));
        register(new Profile(66,Fauna.EMPEROR,"boss","ground",180,10,9,null,Catalog.HEART,Content.STAR));
        for(int i=0;i<Species.SITE_COUNT;i++){
            var s=Species.site(i);
            var d=s.data;
            register(new Profile(67+i,s.type,s.trader?"trader":s.hunter?"hostile":d.damage()>0?"neutral":"friend",d.motion(),d.health(),d.armor(),d.damage(),
                    s.hunter?null:s.food(),s.reward(),null));
        }
        ServerLivingEntityEvents.AFTER_DEATH.register((victim,source)->{
            if(victim instanceof ServerPlayerEntity guest){
                dev.deepwell.explore.Reparation.injury(guest,source,true);
                FieldPractice.onDeath(guest);
            }
            if(source.getAttacker() instanceof ServerPlayerEntity p&&victim instanceof net.minecraft.entity.mob.HostileEntity)
                study(p,victim);
        });
    }
    public static void study(PlayerEntity player,LivingEntity entity) {
        var profile=TYPES.get(entity.getType());
        if(profile!=null&&player instanceof ServerPlayerEntity p&&!p.isSpectator())
            Folio.get(p.getServerWorld()).observe(p.getUuid(),profile.index,true);
    }
    private record View(MobEntity animal,Profile entry,boolean known,double distance){}
    /** The stand is aimed over the lip of the balcony. Start at the exit pupil,
     * never at a player's feet. Do not force terrain between two loaded areas. */
    public static void watch(ServerPlayerEntity p,BlockPos pos,Direction facing,boolean write,boolean survey){
        if(p.hasStatusEffect(Catalog.NUMB)||p.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS)){
            p.sendMessage(Text.translatable("deepwell.power.numb"),true);
            return;
        }
        var w=p.getServerWorld();
        var origin=Vec3d.ofCenter(pos).add(.501*facing.getOffsetX(),.125,.501*facing.getOffsetZ());
        var book=Folio.get(w);
        var known=book.sightings(p.getUuid());
        List<View> lens=new ArrayList<>();
        for(var animal:w.getEntitiesByClass(MobEntity.class,new Box(pos).expand(64,44,64),
                e->e.isAlive()&&!e.isInvisible()&&TYPES.containsKey(e.getType()))){
            var entry=TYPES.get(animal.getType());
            if(entry.archived())continue;
            Vec3d offset=animal.getEyePos().subtract(origin);
            double d=offset.lengthSquared();
            double forward=offset.x*facing.getOffsetX()+offset.z*facing.getOffsetZ();
            if(forward<=0||forward*forward<d*.5||d>64*64)continue;
            lens.add(new View(animal,entry,known.get(entry.index),d));
        }
        lens.sort(Comparator.comparing(View::known).thenComparingDouble(View::distance));
        int budget=12;
        var noted=new BitSet(COUNT);
        for(var view:lens){
            if(noted.get(view.entry.index))continue;
            if(budget--==0)break;
            var to=view.animal.getBlockPos();
            if(!loaded(w,pos,to))continue;
            var ray=new RaycastContext(origin,view.animal.getEyePos(),RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,p);
            if(w.raycast(ray).getType()!=net.minecraft.util.hit.HitResult.Type.MISS)continue;
            if(write)book.observe(p.getUuid(),view.entry.index,false);
            p.sendMessage(text(!write?"scope_peek":view.known?"scope_known":"scope_new",
                    view.animal.getType().getName(),Math.round(Math.sqrt(view.distance))),!survey);
            if(!survey)return;
            noted.set(view.entry.index);
            if(noted.cardinality()==3)break;
        }
        if(noted.isEmpty())p.sendMessage(text("scope_empty"),true);
        else p.sendMessage(text("sweep",noted.cardinality()),true);
    }
    private static boolean loaded(ServerWorld w,BlockPos a,BlockPos b){
        for(int x=Math.min(a.getX(),b.getX())>>4;x<=(Math.max(a.getX(),b.getX())>>4);x++)
            for(int z=Math.min(a.getZ(),b.getZ())>>4;z<=(Math.max(a.getZ(),b.getZ())>>4);z++)
                if(w.getChunkManager().getWorldChunk(x,z)==null)return false;
        return true;
    }
    /** Five samples at five-tick intervals. The target, the line of sight
     * and the observation record are all evaluated on the server. */
    public static final class Focus {
        private int selected=-1, samples;
        private void clear(){selected=-1;samples=0;}
        public void tick(ServerPlayerEntity player){
            if(!player.isUsingItem()||!player.getActiveItem().isOf(Items.SPYGLASS)
                    ||!player.getOffHandStack().isOf(Catalog.LENS)||player.isSpectator()
                    ||player.hasStatusEffect(Catalog.NUMB)||player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS)){
                if(selected!=-1)clear();
                return;
            }
            int time=player.getItemUseTime();
            if(time<5&&time!=0)clear();
            if(time%5==0)sample(player);
        }
        void sample(ServerPlayerEntity player){
            var w=player.getServerWorld();
            var from=player.getEyePos();
            var dir=player.getRotationVector().multiply(64);
            var ray=ProjectileUtil.getEntityCollision(w,player,from,from.add(dir),
                    player.getBoundingBox().stretch(dir).expand(1),e->e.isAlive()&&!e.isSpectator()&&!e.isInvisible(),.05f);
            if(ray==null||!(ray.getEntity() instanceof MobEntity mob)){
                clear();return;
            }
            // Some targets return an entity-only hit at the creature's feet.
            // Trace to the point actually under the crosshair, including when
            // the animal is behind a low sill or under an overhang.
            var point=mob.getBoundingBox().expand(.05).raycast(from,from.add(dir)).orElse(ray.getPos());
            var page=TYPES.get(mob.getType());
            if(page==null||page.archived()||!loaded(w,player.getBlockPos(),mob.getBlockPos())
                    ||w.raycast(new RaycastContext(from,point,RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,player)).getType()!=net.minecraft.util.hit.HitResult.Type.MISS){
                clear();return;
            }
            if(selected!=mob.getId()){selected=mob.getId();samples=0;}
            if(samples>=5)return;
            var name=mob.getType().getName();
            if(++samples==1)player.sendMessage(text("hold_lens",name),true);
            if(samples==5){
                boolean write=player.getInventory().count(BOOK)>0;
                boolean fresh=write&&Folio.get(w).observe(player.getUuid(),page.index,false);
                player.sendMessage(text(!write?"lens_only":fresh?"scope_new":"scope_known",name,Math.round(from.distanceTo(mob.getEyePos()))),true);
            }
        }
    }
    static MobEntity target(PlayerEntity p) {
        var a=p.getEyePos();var v=p.getRotationVector().multiply(32);
        var end=p.getWorld().raycast(new RaycastContext(a,a.add(v),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p)).getPos();
        var hit=ProjectileUtil.getEntityCollision(p.getWorld(),p,a,end,p.getBoundingBox().stretch(v).expand(1),
                e->e.isAlive()&&TYPES.containsKey(e.getType()),.16f);
        return hit==null?null:(MobEntity)hit.getEntity();
    }
    private void useBook(ServerPlayerEntity p,LivingEntity subject) {
        if(p.isSpectator()||p.getItemCooldownManager().isCoolingDown(this))return;
        var w=p.getServerWorld();
        var book=Folio.get(w);var id=p.getUuid();
        p.getItemCooldownManager().set(this,6);
        if(p.isSneaking()||subject!=null){
            var animal=subject==null?target(p):subject;
            var meta=animal==null?null:TYPES.get(animal.getType());
            if(meta==null||!animal.isAlive()||p.squaredDistanceTo(animal)>33*33||!p.canSee(animal)){
                p.sendMessage(text("none"),true);return;
            }
            boolean fresh=book.observe(id,meta.index,false);
            p.sendMessage(text(fresh?"seen":"known",animal.getType().getName()),true);
            if(fresh)w.playSound(null,p.getBlockPos(),SoundEvents.ITEM_BOOK_PAGE_TURN,SoundCategory.PLAYERS,.55f,1.4f);
            return;
        }
        if(ServerPlayNetworking.canSend(p,Deepwell.JOURNAL)){
            var buf=PacketByteBufs.create();
            buf.writeByte(Deepwell.inside(w)?Stratum.at(p.getBlockY()).ordinal():0);
            buf.writeLongArray(book.sightings(id).toLongArray());buf.writeLongArray(book.studies(id).toLongArray());
            ServerPlayNetworking.send(p,Deepwell.JOURNAL,buf);
        }
    }
    @Override public TypedActionResult<ItemStack> use(World w,PlayerEntity p,Hand h){
        if(p instanceof ServerPlayerEntity server)useBook(server,null);
        return TypedActionResult.success(p.getStackInHand(h),w.isClient);
    }
    @Override public ActionResult useOnBlock(ItemUsageContext ctx){
        if(ctx.getPlayer() instanceof ServerPlayerEntity p)useBook(p,null);
        return ActionResult.success(ctx.getWorld().isClient);
    }
    @Override public ActionResult useOnEntity(ItemStack stack,PlayerEntity user,LivingEntity e,Hand hand) {
        if(!TYPES.containsKey(e.getType()))return ActionResult.PASS;
        if(user instanceof ServerPlayerEntity p)useBook(p,e);
        return ActionResult.success(user.getWorld().isClient);
    }
}

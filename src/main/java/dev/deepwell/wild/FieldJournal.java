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
import net.minecraft.world.*;

/** Stable indices 0..62 for the seven bands, 63..66 for the older cavern creatures,
 * 67..74 for the expedition species. New observations never shift existing bits.
 * The book has no ownership tag. Every copy reads the holder's own server ledger.
 */
public final class FieldJournal extends ExplorerItem {
    public record Profile(int index,EntityType<? extends MobEntity> type,String role,String habitat,
                          int hp,int armor,int damage,Item food,Item product,Item seal) {
        public Text notes(){return text("note."+Registries.ENTITY_TYPE.getId(type).getPath());}
        public boolean friendly(){return food!=null;}
        public boolean elder(){return seal!=null;}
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
            register(new Profile(67+i,s.type,s.trader?"trader":"hostile",d.motion(),d.health(),d.armor(),d.damage(),
                    s.trader?s.food():null,s.reward(),null));
        }
        ServerLivingEntityEvents.AFTER_DEATH.register((victim,source)->{
            if(source.getAttacker() instanceof ServerPlayerEntity p&&victim instanceof net.minecraft.entity.mob.HostileEntity)
                study(p,victim);
        });
    }
    public static void study(PlayerEntity player,LivingEntity entity) {
        var profile=TYPES.get(entity.getType());
        if(profile!=null&&player instanceof ServerPlayerEntity p&&!p.isSpectator())
            Folio.get(p.getServerWorld()).observe(p.getUuid(),profile.index,true);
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

package dev.deepwell.depth;

import com.google.gson.*;
import dev.deepwell.Deepwell;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.wild.Hunter;
import dev.deepwell.world.Stratum;
import java.util.*;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.*;
import net.minecraft.recipe.Ingredient;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

public final class Gear implements ToolMaterial {
    private static final int[] WEAR={11,16,15,13};
    private record Stats(int tier,int uses,float speed,float attack,int enchant,int factor,int[] defense,float toughness,float knockback){}
    private final Stats s;
    public final Band band;
    private final String skin;
    Gear(Band band,JsonObject info){this(band,info,band.layer.id);}
    Gear(Band band,JsonObject info,String skin){
        this.band=band;this.skin=skin;
        s=new Gson().fromJson(info,Stats.class);
    }
    @Override public int getDurability(){return s.uses;}
    @Override public int getMiningLevel(){return s.tier;}
    @Override public float getMiningSpeedMultiplier(){return s.speed;}
    @Override public float getAttackDamage(){return s.attack;}
    @Override public int getEnchantability(){return s.enchant;}
    @Override public Ingredient getRepairIngredient(){return Ingredient.ofItems(band.item("ingot"));}
    // ToolMaterial and ArmorMaterial share source method names, but have separate
    // intermediary IDs. Keep them on distinct owners through the production remap.
    private final Protective armor=new Protective();
    private final class Protective implements ArmorMaterial {
        Gear material(){return Gear.this;}
        @Override public int getEnchantability(){return s.enchant;}
        @Override public Ingredient getRepairIngredient(){return Gear.this.getRepairIngredient();}
        @Override public int getDurability(ArmorItem.Type type){return WEAR[type.ordinal()]*s.factor;}
        @Override public int getProtection(ArmorItem.Type type){return s.defense[type.ordinal()];}
        @Override public SoundEvent getEquipSound(){return SoundEvents.ITEM_ARMOR_EQUIP_IRON;}
        @Override public String getName(){return Deepwell.ID+":"+skin;}
        @Override public float getToughness(){return s.toughness;}
        @Override public float getKnockbackResistance(){return s.knockback;}
    }
    private static void describe(Item item,List<Text> lines){
        lines.add(Text.translatable(item.getTranslationKey()+".tip").formatted(Formatting.AQUA));
    }
    private net.minecraft.util.Identifier gearId(String k){
        return skin.equals(band.layer.id)?band.id(k):Deepwell.id(skin);
    }
    Item make(String k) {
        var settings=new Item.Settings();
        return switch(k) {
            case "helmet","chestplate","leggings","boots" -> new Piece(this,ArmorItem.Type.valueOf(k.toUpperCase(Locale.ROOT)),settings);
            case "sword" -> new Blade(this,settings);
            case "axe" -> new AxeItem(this,6,-3.1f,settings);
            case "shovel" -> new ShovelItem(this,1.5f,-3f,settings);
            case "pickaxe" -> new PickaxeItem(this,1,-2.8f,settings);
            case "hoe" -> new HoeItem(this,-(int)s.attack,-.5f,settings);
            case "ration" -> new ExplorerItem(settings.food(new FoodComponent.Builder().hunger(5).saturationModifier(.6f).snack().build()));
            case "meal" -> new ExplorerItem(settings.food(new FoodComponent.Builder().hunger(9).saturationModifier(.75f).build()));
            default -> throw new IllegalArgumentException(k);
        };
    }
    private static final class Piece extends ArmorItem {
        Piece(Gear m,Type t,Settings s){super(m.armor,t,s);}
        @Override public void appendTooltip(ItemStack stack,World w,List<Text> lines,TooltipContext c){describe(this,lines);}
    }
    private static final class Blade extends SwordItem {
        private final Stratum layer;
        Blade(Gear m,Settings s){super(m,3,-2.4f,s);layer=m.band.layer;}
        @Override public void appendTooltip(ItemStack stack,World w,List<Text> lines,TooltipContext c){describe(this,lines);}
        @Override public boolean postHit(ItemStack stack,LivingEntity target,LivingEntity attacker){
            if(!target.getWorld().isClient&&target.isAlive()&&target instanceof HostileEntity){
                switch(layer){
                    case RIM,GOBLETS,SEA,CITY,VORTEX -> { /* Ordinary, enchantable blades. */ }
                    case FOREST->{if(target instanceof Hunter h&&!h.kind().boss)h.interrupt(false);}
                    case FAULT->{
                        if(!attacker.isOnGround()&&!attacker.isTouchingWater())
                            target.takeKnockback(.85,attacker.getX()-target.getX(),attacker.getZ()-target.getZ());
                    }
                }
            }
            return super.postHit(stack,target,attacker);
        }
    }
    public static Stratum worn(LivingEntity p){
        var chest=p.getEquippedStack(EquipmentSlot.CHEST).getItem();
        if(!(chest instanceof Piece part)||!(part.getMaterial() instanceof Protective g))return null;
        var b=g.material().band;
        var head=p.getEquippedStack(EquipmentSlot.HEAD);
        return (head.isOf(b.item("helmet"))||b.layer==Stratum.RIM&&head.isOf(Band.LAMP_HAT))
                &&p.getEquippedStack(EquipmentSlot.LEGS).isOf(b.item("leggings"))
                &&p.getEquippedStack(EquipmentSlot.FEET).isOf(b.item("boots"))?b.layer:null;
    }
    /** A lining reduces exposure at the source. It never dispels an active
     * effect, replenishes air or issues a new potion every few ticks. */
    public static int venomTicks(LivingEntity wearer,int duration) {
        return worn(wearer)==Stratum.GOBLETS?(duration+1)/2:duration;
    }
    public static float ironDamage(LivingEntity wearer) {
        return worn(wearer)==Stratum.CITY?1.5f:3f;
    }
    public static int echoTicks(LivingEntity wearer) {
        return worn(wearer)==Stratum.VORTEX?48:96;
    }
    public static void tick(ServerPlayerEntity p){
        if(p.getFrozenTicks()>0&&worn(p)==Stratum.SEA)
            p.setFrozenTicks(Math.max(0,p.getFrozenTicks()-4));
    }
}

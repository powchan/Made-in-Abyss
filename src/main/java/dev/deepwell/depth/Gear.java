package dev.deepwell.depth;

import com.google.gson.*;
import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.wild.Hunter;
import dev.deepwell.world.Stratum;
import java.util.*;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.*;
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
    Gear(Band band,JsonObject info){
        this.band=band;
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
        @Override public String getName(){return Deepwell.ID+":"+band.layer.id;}
        @Override public float getToughness(){return s.toughness;}
        @Override public float getKnockbackResistance(){return s.knockback;}
    }
    private static void describe(Item item,List<Text> lines){
        lines.add(Text.translatable(item.getTranslationKey()+".tip").formatted(Formatting.AQUA));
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
            case "meal" -> new ExplorerItem(settings.food(new FoodComponent.Builder().hunger(9).saturationModifier(.75f)
                    .alwaysEdible().statusEffect(meal(),1).build()));
            default -> throw new IllegalArgumentException(k);
        };
    }
    private StatusEffectInstance meal(){
        return switch(band.layer){
            case RIM -> new StatusEffectInstance(StatusEffects.SPEED,900);
            case FOREST -> new StatusEffectInstance(StatusEffects.NIGHT_VISION,1800);
            case FAULT -> new StatusEffectInstance(StatusEffects.JUMP_BOOST,900,1);
            case GOBLETS -> new StatusEffectInstance(StatusEffects.REGENERATION,160,1);
            case SEA -> new StatusEffectInstance(StatusEffects.DOLPHINS_GRACE,900);
            case CITY -> new StatusEffectInstance(StatusEffects.ABSORPTION,1800,1);
            case VORTEX -> new StatusEffectInstance(StatusEffects.RESISTANCE,900);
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
                    case RIM->target.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING,120));
                    case FOREST->{if(target instanceof Hunter h&&!h.kind().boss)h.interrupt(false);}
                    case FAULT->{
                        if(!attacker.isOnGround()&&!attacker.isTouchingWater())
                            target.takeKnockback(.85,attacker.getX()-target.getX(),attacker.getZ()-target.getZ());
                    }
                    case GOBLETS->target.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON,80));
                    case SEA->{
                        target.setFrozenTicks(Math.min(230,target.getFrozenTicks()+70));
                        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,40));
                    }
                    case CITY->target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS,60));
                    case VORTEX->{
                        if(!(target instanceof Hunter h&&h.kind().boss)&&!target.hasStatusEffect(StatusEffects.LEVITATION))
                            target.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION,22));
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
        return p.getEquippedStack(EquipmentSlot.HEAD).isOf(b.item("helmet"))
                &&p.getEquippedStack(EquipmentSlot.LEGS).isOf(b.item("leggings"))
                &&p.getEquippedStack(EquipmentSlot.FEET).isOf(b.item("boots"))?b.layer:null;
    }
    private static void aid(ServerPlayerEntity p,StatusEffect effect,int duration,int power){
        var old=p.getStatusEffect(effect);
        if(old==null||old.getAmplifier()<power||old.getAmplifier()==power&&old.getDuration()<duration/2)
            p.addStatusEffect(new StatusEffectInstance(effect,duration,power,true,false,true));
    }
    /** Called by the existing Abyss tracker only. At most four equipment lookups, no area scans. */
    public static void tick(ServerPlayerEntity p){
        var layer=worn(p);
        if(layer==null)return;
        switch(layer){
            case RIM->{if(p.isOnGround()&&p.getHungerManager().getFoodLevel()>=14)aid(p,StatusEffects.SPEED,44,0);}
            case FOREST->{} // Read only when a wild hunter chooses a target.
            case FAULT->{if(p.isSneaking()&&p.getVelocity().y<-.2)aid(p,StatusEffects.SLOW_FALLING,22,0);}
            case GOBLETS->{if(p.age%20==0)p.removeStatusEffect(StatusEffects.POISON);}
            case SEA->{
                if(p.isSubmergedInWater()&&p.getAir()<p.getMaxAir()-10)p.setAir(p.getMaxAir());
                if(p.getFrozenTicks()>0)p.setFrozenTicks(Math.max(0,p.getFrozenTicks()-4));
            }
            case CITY->{if(p.getOffHandStack().isOf(Catalog.PEARL))aid(p,StatusEffects.HASTE,44,1);}
            case VORTEX->{
                if(p.isSneaking()){
                    p.removeStatusEffect(StatusEffects.LEVITATION);
                    if(p.getVelocity().y<-.6)aid(p,StatusEffects.SLOW_FALLING,16,0);
                }
            }
        }
    }
}

package dev.deepwell.explore;

import dev.deepwell.item.ExplorerItem;
import dev.deepwell.world.Stratum;
import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.CampfireBlock;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;
import net.minecraft.world.World;

public final class FindItem extends ExplorerItem {
    public FindItem() { super(new Settings().maxCount(16).rarity(Rarity.UNCOMMON)); }

    public static ItemStack seal(Stratum layer, boolean second) {
        return seal(layer,second,0);
    }
    public static ItemStack seal(Stratum layer, boolean second, int profile) {
        ItemStack stack = new ItemStack(Catalog.SEALED);
        if(profile>=1&&profile<=3)stack.getOrCreateNbt().putInt("Deposit",profile);
        stack.getOrCreateNbt().putInt("Stratum", layer.ordinal());
        stack.getOrCreateNbt().putBoolean("Reverse", second);
        return stack;
    }

    public static Stratum layer(ItemStack stack) {
        int n = stack.hasNbt() ? stack.getNbt().getInt("Stratum") : 0;
        return Stratum.values()[Math.max(0, Math.min(6, n))];
    }

    public static boolean reverse(ItemStack stack) {
        return stack.hasNbt() && stack.getNbt().getBoolean("Reverse");
    }

    public static int deposit(ItemStack stack){
        int n=stack.hasNbt()?stack.getNbt().getInt("Deposit"):0;
        return n>=0&&n<=3?n:0;
    }
    public static Relic result(ItemStack stack,boolean invert){
        return Relic.find(layer(stack),reverse(stack)^invert,deposit(stack));
    }
    public static int tests(ItemStack stack){
        return stack.hasNbt()?stack.getNbt().getInt("Assay")&7:0;
    }
    private static Text note(Relic r,int bit){
        return Text.translatable("deepwell.assay."+bit,Text.translatable("deepwell.assay."+r.id+"."+bit));
    }
    private static Text name(Relic r){
        return Text.translatable(Catalog.relic(r).getTranslationKey());
    }
    private static Text conclusion(ItemStack stack){
        return Text.translatable("deepwell.assay.both",name(result(stack,false)),name(result(stack,true)));
    }
    private static boolean fire(ServerPlayerEntity p){
        var w=p.getServerWorld();
        for(var at:BlockPos.iterateOutwards(p.getBlockPos(),2,1,2)){
            if(!w.isChunkLoaded(at))continue;
            var state=w.getBlockState(at);
            if(state.getBlock() instanceof CampfireBlock&&state.get(CampfireBlock.LIT))return true;
        }
        return false;
    }
    @Override public TypedActionResult<ItemStack> use(World level,PlayerEntity user,Hand hand){
        var stack=user.getStackInHand(hand);
        if(hand!=Hand.MAIN_HAND)return TypedActionResult.pass(stack);
        if(!(user instanceof ServerPlayerEntity p))return TypedActionResult.success(stack,true);
        if(p.isSpectator()||p.getItemCooldownManager().isCoolingDown(this))return TypedActionResult.fail(stack);
        int bit;
        var off=p.getOffHandStack();
        if(off.getItem() instanceof WhistleItem whistle){
            if(VillageLives.mute(p))return TypedActionResult.fail(stack);
            if(whistle.rank==4&&!WhistleItem.recognizes(off,p)){
                p.sendMessage(Text.translatable("deepwell.whistle.stranger"),true);
                return TypedActionResult.fail(stack);
            }
            bit=4;
        }else if(off.isOf(Items.TORCH)||off.isOf(Items.SOUL_TORCH))bit=2;
        else if(off.isOf(Items.WATER_BUCKET)||p.isTouchingWater())bit=1;
        else if(p.isSneaking()&&p.isOnGround())bit=4;
        else if(fire(p))bit=2;
        else{
            p.sendMessage(Text.translatable("deepwell.assay.start"),false);
            return TypedActionResult.consume(stack);
        }
        int old=tests(stack),now=old|bit;
        if(now!=old)stack.getOrCreateNbt().putInt("Assay",now);
        var world=p.getServerWorld();
        if(bit==4&&off.getItem() instanceof WhistleItem&&dev.deepwell.Deepwell.inside(world))VibrationLamp.ring(world,p);
        var relic=result(stack,false);
        var point=p.getEyePos().add(p.getRotationVec(1).multiply(.7)).add(0,-.26,0);
        world.spawnParticles(bit==1?ParticleTypes.SPLASH:bit==2?ParticleTypes.FLAME:ParticleTypes.END_ROD,
                point.x,point.y,point.z,5,.07,.05,.07,.01);
        world.playSound(null,p.getBlockPos(),bit==1?SoundEvents.ITEM_BUCKET_FILL:bit==2?
                SoundEvents.BLOCK_FIRE_EXTINGUISH:SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                SoundCategory.PLAYERS,.48f,.92f+relic.grade*.08f);
        p.getItemCooldownManager().set(this,10);
        p.sendMessage(note(relic,bit).copy().formatted(Formatting.AQUA),false);
        if(now==7)p.sendMessage(conclusion(stack).copy().formatted(Formatting.GOLD),false);
        else if(now!=old&&Integer.bitCount(now)>=2)
            p.sendMessage(Text.translatable("deepwell.assay.estimate",Text.translatable("deepwell.grade."+relic.grade)),false);
        return TypedActionResult.consume(stack);
    }
    @Override public void appendTooltip(ItemStack stack, World world, List<Text> lines, TooltipContext context) {
        lines.add(Text.translatable(layer(stack).key()).styled(style -> style.withColor(layer(stack).color)));
        lines.add(Text.translatable("deepwell.find." + (reverse(stack) ? "moon" : "sun")).formatted(Formatting.GOLD));
        lines.add(Text.translatable("deepwell.assay.ground."+deposit(stack)).formatted(Formatting.GRAY));
        var r=result(stack,false);
        int bits=tests(stack);
        for(int i=1;i<=4;i<<=1)if((bits&i)!=0)lines.add(note(r,i).copy().formatted(Formatting.AQUA));
        if(Integer.bitCount(bits)>=2)lines.add(Text.translatable("deepwell.assay.estimate",
                Text.translatable("deepwell.grade."+r.grade)).formatted(Formatting.YELLOW));
        if(bits==7)lines.add(conclusion(stack).copy().formatted(Formatting.GOLD));
        else lines.add(Text.translatable("deepwell.assay.hint").formatted(Formatting.DARK_AQUA));
        super.appendTooltip(stack, world, lines, context);
    }
}

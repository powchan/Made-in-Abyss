package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.world.AbyssGenerator;
import dev.deepwell.world.Prospect;
import dev.deepwell.world.Stratum;
import dev.deepwell.world.Transect;
import dev.deepwell.world.Landform;
import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import dev.deepwell.ExpeditionSounds;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class WhistleItem extends ExplorerItem {
    private static final int[] RANGES = {48,64,80,96,112};
    public final int rank;

    public WhistleItem(int rank) {
        super(new Settings().maxCount(1).rarity(rank == 4 ? Rarity.EPIC : rank > 1 ? Rarity.RARE : Rarity.UNCOMMON));
        this.rank = rank;
    }
    /** A stone is already formed when found. Appraisal identifies the
     * explorer it answers. No living entity is consumed by this recipe. */
    public static ItemStack stone(PlayerEntity player) {
        var result=new ItemStack(Catalog.relic(Relic.LIFE_STONE));
        result.getOrCreateNbt().putUuid("Keeper", VillageBook.identity(player));
        result.getOrCreateNbt().putString("Inscription", player.getName().getString());
        return result;
    }
    public static boolean answers(ItemStack stack,PlayerEntity player) {
        // Old saves can have uninscribed stones. Bind once when carved.
        return stack.isOf(Catalog.relic(Relic.LIFE_STONE)) && (!stack.hasNbt() ||
                !stack.getNbt().containsUuid("Keeper") || stack.getNbt().getUuid("Keeper").equals(VillageBook.identity(player)));
    }
    public static void signature(ItemStack stack,List<Text> lines) {
        if(stack.hasNbt() && stack.getNbt().containsUuid("Keeper"))
            lines.add(Text.translatable("deepwell.whistle.inscription",stack.getNbt().getString("Inscription")).formatted(Formatting.AQUA));
    }
    public static ItemStack attune(PlayerEntity player) {
        var result = new ItemStack(Catalog.WHISTLES.get(4));
        result.getOrCreateNbt().putUuid("Keeper", VillageBook.identity(player));
        result.getOrCreateNbt().putString("Inscription", player.getName().getString());
        return result;
    }
    public static boolean polished(ItemStack stack,PlayerEntity player){
        return recognizes(stack,player)&&stack.getNbt().getBoolean("Polished");
    }
    public static void polish(ItemStack stack,PlayerEntity player){
        if(recognizes(stack,player))stack.getOrCreateNbt().putBoolean("Polished",true);
    }
    public static boolean recognizes(ItemStack stack, PlayerEntity player) {
        return stack.isOf(Catalog.WHISTLES.get(4)) && stack.hasNbt() && stack.getNbt().containsUuid("Keeper")
                && stack.getNbt().getUuid("Keeper").equals(VillageBook.identity(player));
    }
    @Override public void appendTooltip(ItemStack stack, World world, List<Text> lines, TooltipContext context) {
        lines.add(Text.translatable("deepwell.whistle.range", RANGES[rank]).formatted(Formatting.GOLD));
        super.appendTooltip(stack,world,lines,context);
        if (rank == 4) {
            if (stack.hasNbt() && stack.getNbt().containsUuid("Keeper"))
                lines.add(Text.translatable("deepwell.whistle.inscription", stack.getNbt().getString("Inscription")).formatted(Formatting.AQUA));
            else lines.add(Text.translatable("deepwell.whistle.blank").formatted(Formatting.RED));
            if(stack.hasNbt() && stack.getNbt().getBoolean("Polished"))
                lines.add(Text.translatable("deepwell.whistle.polished").formatted(Formatting.GOLD));
        }
    }

    /** Consult the live bed blocks to exclude excavated sites and chunks from earlier releases. */
    public static BlockPos nearest(ServerWorld world, BlockPos from, int radius) {
        long seed = AbyssGenerator.seed(world.getChunkManager().getNoiseConfig());
        Stratum layer = Stratum.at(from.getY());
        var cursor=new BlockPos.Mutable();
        var wanted=Catalog.bed(layer);
        BlockPos result = null;
        double best = (double)radius * radius;
        // The first outcrop and the fossil canopy flank the Orth hoist. As with all other
        // prospects, a used or absent bed in an old chunk must give no echo.
        if(layer==Stratum.RIM) {
            var rim=Transect.frame(seed,new Landform(seed),layer);
            for(int i=0;i<4;i++) {
                var bed=i<2?Transect.starterBed(rim,seed,i==1):Transect.fossilBed(rim,i==3);
                double dist=bed.getSquaredDistance(from);
                if(dist>best)continue;
                var chunk=world.getChunkManager().getWorldChunk(bed.getX()>>4,bed.getZ()>>4);
                if(chunk!=null && chunk.getBlockState(bed).isOf(wanted)) {
                    result=bed;best=dist;
                }
            }
        }
        for (int cx=(from.getX()-radius)>>4; cx<=(from.getX()+radius)>>4; cx++) {
            for (int cz=(from.getZ()-radius)>>4; cz<=(from.getZ()+radius)>>4; cz++) {
                var chunk = world.getChunkManager().getWorldChunk(cx,cz);
                if (chunk == null) continue;
                // The old terrain chose from these same three column pairs.
                // Read live blocks at their original heights without generating
                // absent chunks or relying on a second, repeating terrain model.
                for(int i=0;i<3;i++){
                    var plan=Prospect.columns(seed,cx,cz,layer,i);
                    if(plan==null)break;
                    for(int n=0;n<2;n++){
                        int x=plan.bedX(n==1), z=plan.bedZ(n==1);
                        int dx=x-from.getX(), dz=z-from.getZ(), h=dx*dx+dz*dz;
                        if(h>best)continue;
                        int limit=(int)Math.sqrt(best-h);
                        int lo=Math.max(layer.bottom()+3,from.getY()-limit);
                        int hi=Math.min(layer.top()-8,from.getY()+limit);
                        for(int y=lo;y<=hi;y++){
                            int dy=y-from.getY(), dist=h+dy*dy;
                            if(dist>best || !chunk.getBlockState(cursor.set(x,y,z)).isOf(wanted))continue;
                            best=dist;
                            result=cursor.toImmutable();
                        }
                    }
                }
            }
        }
        return result;
    }

    public static boolean ringing(ItemStack cap,long now){
        if(!cap.hasNbt())return false;
        long left=cap.getNbt().getLong("StoneResonance")-now;
        return left>0&&left<=1820L;
    }
    @Override public TypedActionResult<ItemStack> use(World level, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!(user instanceof ServerPlayerEntity player)) return TypedActionResult.success(stack,true);
        if (VillageLives.mute(player)) return TypedActionResult.fail(stack);
        if (!Deepwell.inside(level)) {
            player.sendMessage(Text.translatable("deepwell.outside"),true);
            return TypedActionResult.fail(stack);
        }
        if (rank == 4 && !recognizes(stack,player)) {
            if (player.isCreative() && (!stack.hasNbt() || !stack.getNbt().containsUuid("Keeper"))) stack.setNbt(attune(player).getNbt());
            else {
                player.sendMessage(Text.translatable("deepwell.whistle.stranger"),true);
                return TypedActionResult.fail(stack);
            }
        }
        ServerWorld world = player.getServerWorld();
        var origin = player.getBlockPos();
        ItemTrail.sounded(player,stack);
        for (var whistle : Catalog.WHISTLES) player.getItemCooldownManager().set(whistle,100);
        boolean group=rank>=1&&player.isSneaking();
        world.playSound(null,origin,group?ExpeditionSounds.SIGNAL:ExpeditionSounds.PEEP,
                SoundCategory.PLAYERS,group?1.35f:.84f,1.12f-.096f*rank);
        VibrationLamp.ring(world,player);
        var cap=player.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD);
        if(cap.isOf(dev.deepwell.depth.Band.LAMP_HAT))
            cap.getOrCreateNbt().putLong("StoneResonance",world.getTime()+1800L);
        if (group) {
            var signal = Text.translatable("deepwell.whistle.signal",player.getName(),origin.getX(),origin.getY(),origin.getZ());
            for (var listener : world.getPlayers()) {
                if (listener.squaredDistanceTo(player) <= 128*128 && (player == listener || player.getScoreboardTeam() == null
                        || player.isTeammate(listener))) {
                    listener.sendMessage(signal,false);
                    dev.deepwell.field.Expeditions.bearing(player,listener);
                }
            }
            world.spawnParticles(ParticleTypes.FIREWORK,player.getX(),player.getEyeY(),player.getZ(),24,.5,.5,.5,.2);
        } else {
            var bed = nearest(world, origin, RANGES[rank]);
            if (bed == null) player.sendMessage(Text.translatable("deepwell.whistle.silent"),true);
            else {
                Vec3d start = player.getEyePos();
                Vec3d target = bed.toCenterPos();
                int distance = (int)Math.ceil(start.distanceTo(target));
                Vec3d dir = target.subtract(start).normalize();
                for (int i=1; i<=Math.min(24, distance*2); i++) {
                    var p = start.add(dir.multiply(i*.5));
                    world.spawnParticles(ParticleTypes.END_ROD,p.x,p.y,p.z,1,0,0,0,0);
                }
                var note=Text.translatable("deepwell.whistle.echo",distance,bed.getX(),bed.getY(),bed.getZ());
                player.sendMessage(note,true);
            }
        }
        return TypedActionResult.consume(stack);
    }
}

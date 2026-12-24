package dev.deepwell.ruins;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.explore.*;
import dev.deepwell.world.*;
import net.minecraft.block.BlockState;
import net.minecraft.item.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.*;
import static dev.deepwell.ruins.Mechanism.*;
import static dev.deepwell.ruins.TrialLedger.Entry;

/** Only entry points are interactions at the actual stele, rune or vault. */
public final class Trial {
    private static final String[] NUM={"Ⅰ","Ⅱ","Ⅲ"};
    private Trial(){}
    public static int weight(int bits){
        return (bits&1)*2+((bits>>1)&1)*3+((bits>>2)&1)*5;
    }
    public static int spin(int bits,int i,boolean reverse){
        for(int j=i;j<=Math.min(2,i+1);j++){
            int shift=2*j;
            int next=(((bits>>shift)&3)+(reverse?-1:1))&3;
            bits=(bits&~(3<<shift))|(next<<shift);
        }
        return bits;
    }
    public static int target(Hall h){
        return h.target(0)|(h.target(1)<<2)|(h.target(2)<<4);
    }
    private static String rings(int bits) {
        return "["+(bits&3)+" · "+((bits>>2)&3)+" · "+((bits>>4)&3)+"]";
    }
    private static String scales(int bits) {
        return "["+((bits&1)>0?"2":"–")+" · "+((bits&2)>0?"3":"–")+" · "+((bits&4)>0?"5":"–")+"]";
    }
    private static void show(ServerPlayerEntity p,Hall h,Entry e,long now) {
        int n=e.bits();
        switch(h.layer()){
            case RIM -> {
                tell(p,"order",NUM[h.pitch(0)],NUM[h.pitch(1)],NUM[h.pitch(2)]);
                tell(p,"count",n);
            }
            case FAULT -> tell(p,"time",Integer.bitCount(n),e.deadline()==0?90:Math.max(0,(e.deadline()-now+19)/20));
            case CITY -> tell(p,"weigh",scales(n),weight(n),h.balance());
            case VORTEX -> tell(p,"orbit",rings(n),rings(target(h)));
            case GOBLETS,SEA -> tell(p,"count",Integer.bitCount(n));
            case FOREST -> {}
        }
    }
    private static void sound(ServerWorld w,BlockPos point,boolean yes,int number){
        w.playSound(null,point,yes?SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value():SoundEvents.ENTITY_CAT_HISS,
                SoundCategory.BLOCKS,.95f,yes?.8f+number*.35f:1f);
        w.spawnParticles(yes?ParticleTypes.HAPPY_VILLAGER:ParticleTypes.SMOKE,
                point.getX()+.5,point.getY()+1.05,point.getZ()+.5,12,.25,.24,.25,.01);
    }
    static void use(Band b,String kind,BlockState state,ServerWorld w,BlockPos pos,ServerPlayerEntity p){
        if(!Deepwell.inside(w)||Stratum.at(pos.getY())!=b.layer){tell(p,"lost");return;}
        Hall h=Surveyor.plan(w,pos);
        boolean guide=kind.equals("guide"),vault=kind.equals("vault");
        int i=guide||vault?-1:state.get(MARK);
        if(!pos.equals(guide?h.sign():vault?h.vault():h.node(i))){tell(p,"lost");return;}
        var stack=p.getMainHandStack();
        if(!stack.isEmpty()&&(guide||vault||b.layer!=Stratum.FOREST&&b.layer!=Stratum.GOBLETS)){tell(p,"free");return;}
        var book=TrialLedger.get(w);
        var player=p.getUuid();long site=h.vault().asLong(),now=w.getTime();
        Entry e=book.read(player,site);
        if(e.expired(now)){
            e=Entry.EMPTY;book.put(player,site,e);tell(p,"late");
        }
        if(guide) {
            p.sendMessage(Text.translatable("deepwell.rule."+b.layer.id).formatted(Formatting.GOLD),false);
            tell(p,"where",Text.translatable("deepwell.hall."+b.layer.id),h.node(0).toShortString(),h.node(1).toShortString(),h.node(2).toShortString());
            tell(p,"end",h.vault().toShortString(),h.altar().toShortString());
            if(!e.solved()){show(p,h,e,now);return;}
        }
        if(e.claimed()){tell(p,"taken");return;}
        if(vault){
            if(!e.solved()){tell(p,"retry");return;}
            book.put(player,site,e.reward());
            p.getInventory().offerOrDrop(b.stack("prize",1));
            p.getInventory().offerOrDrop(b.stack("token",1));
            tell(p,"obtained",b.item("prize").getName());
            w.playSound(null,pos,SoundEvents.ENTITY_PLAYER_LEVELUP,SoundCategory.BLOCKS,1f,.85f);
            w.spawnParticles(ParticleTypes.FIREWORK,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,23,.35,.2,.35,.05);
            return;
        }
        if(e.solved()){tell(p,"ready",h.vault().toShortString());return;}
        int n=e.bits();
        long end=e.deadline();
        boolean solved;
        switch(b.layer) {
            case RIM -> {
                if(h.pitch(n)!=i){
                    sound(w,pos,false,i);tell(p,"bad",NUM[h.pitch(0)]);
                    book.put(player,site,Entry.EMPTY);
                    return;
                }
                solved=++n==3;
            }
            case FOREST -> {
                boolean real=h.real()==i;
                if(p.isSneaking()&&stack.isEmpty()){
                    sound(w,pos,real,2);tell(p,real?"real":"false");return;
                }
                if(!(stack.getItem() instanceof WhistleItem flute)||flute.rank==4&&!WhistleItem.recognizes(stack,p)
                   ||p.getItemCooldownManager().isCoolingDown(flute)){tell(p,"whistle");return;}
                for(var whistle:Catalog.WHISTLES)p.getItemCooldownManager().set(whistle,100);
                w.playSound(null,pos,SoundEvents.GOAT_HORN_SOUNDS.get(2).value(),SoundCategory.PLAYERS,.62f,1.5f-flute.rank*.18f);
                if(!real) {
                    sound(w,pos,false,i);tell(p,"decoy");alert(w,p,pos,b);return;
                }
                solved=true;
            }
            case FAULT,GOBLETS,SEA -> {
                if((n&(1<<i))!=0){tell(p,"done");return;}
                if(b.layer==Stratum.FAULT&&end==0)end=now+1800;
                if(b.layer==Stratum.SEA&&!p.isSubmergedInWater()){tell(p,"dive");return;}
                if(b.layer==Stratum.GOBLETS){
                    var need=switch(i){case 0->Items.WATER_BUCKET;case 1->b.item("leaf");default->Catalog.DEW;};
                    if(!stack.isOf(need)){tell(p,"need",need.getName());return;}
                    if(!p.isCreative()){
                        stack.decrement(1);
                        if(i==0)p.getInventory().offerOrDrop(new ItemStack(Items.BUCKET));
                    }
                }
                n|=1<<i;solved=n==7;
            }
            case CITY -> {n^=1<<i;solved=weight(n)==h.balance();}
            case VORTEX -> {n=spin(n,i,p.isSneaking());solved=n==target(h);}
            default -> throw new IllegalStateException();
        }
        var next=new Entry(n,solved?0:end,solved,false);
        book.put(player,site,next);
        sound(w,pos,true,i);
        if(solved){
            tell(p,"ready",h.vault().toShortString());Surveyor.trace(p,h.vault());
        } else show(p,h,next,now);
    }
}

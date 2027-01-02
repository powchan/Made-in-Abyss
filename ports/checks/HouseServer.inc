    private boolean offlineDelivery(int i){
        return i==0&&ROUND==1&&(phase==34||phase==35||phase==36||phase==37||phase==32);
    }
    private void send(int phase,int i,String task)throws Exception{
        issue(i,task);next(phase);
    }
    private void at(int i,ServerWorld w,BlockPos feet,BlockPos focus){
        var p=players[i];var v=Vec3d.ofCenter(focus).subtract(Vec3d.ofBottomCenter(feet).add(0,1.62,0));
        place(p,w,feet,(float)Math.toDegrees(Math.atan2(-v.x,v.z)),(float)-Math.toDegrees(Math.atan2(v.y,Math.hypot(v.x,v.z))));
        p.playerScreenHandler.sendContentUpdates();
    }
    private boolean aim(int i,ServerWorld w,dev.deepwell.wild.Resident person,String task)throws Exception{
        var centre=person.getBlockPos();
        for(var candidate:BlockPos.iterateOutwards(centre,4,1,4)){
            var delta=Vec3d.ofBottomCenter(candidate).add(0,1.62,0).distanceTo(person.getEyePos());
            if(delta<2.2||delta>3.55||!dev.deepwell.block.AnchorBlock.safe(w,candidate)
                ||!dev.deepwell.explore.VillageLives.inside(w,candidate))continue;
            var ray=new net.minecraft.world.RaycastContext(Vec3d.ofBottomCenter(candidate).add(0,1.62,0),person.getEyePos(),
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER,net.minecraft.world.RaycastContext.FluidHandling.NONE,players[i]);
            if(w.raycast(ray).getType()!=net.minecraft.util.hit.HitResult.Type.MISS)continue;
            at(i,w,candidate,centre.up());
            Files.writeString(cue(i,task,"target"),Integer.toString(person.getId()));
            return true;
        }
        return false;
    }
    private static boolean wearing(ServerPlayerEntity p){
        var effect=p.getStatusEffect(Catalog.PLEDGE);
        return effect!=null&&effect.getAmplifier()==10;
    }
    private void note(int i,String action,BlockPos point)throws Exception{
        Files.writeString(cue(i,action,"target"),Long.toString(point.asLong()));
    }
    private void house(MinecraftServer server)throws Exception{
        var a=players[0];var b=players[1];var w=server.getWorld(Deepwell.ABYSS);var ow=server.getOverworld();
        var ledger=ReturnLedger.get(w);var town=dev.deepwell.explore.VillageLives.village(w);
        var book=dev.deepwell.explore.VillageBook.get(w);var id=a.getUuid();
        var alive=book.life(id);var old=book.former(id);var order=book.errands.find(id);
        var eye=town.point(8,-9,9);var cot=town.point(-16,1,-11);
        if(ROUND==1&&phase<3){step(server);return;}
        switch(phase){
            case 0 -> {
                if(age<35)return;
                check(b.getServerWorld()==w&&ledger.arrival(b.getUuid())!=null&&ledger.origin(b.getUuid())!=null,
                    "Lost guest return route");
                check(ledger.arrival(id)==null&&ledger.origin(id)==null,"Inherited the closed route");
                check(b.getInventory().count(Items.IRON_AXE)==1&&b.getInventory().count(Catalog.SILK)==0,"Wrong courier inventory after reload");
                check(book.accounts.credit(id)==5&&book.accounts.owed(b.getUuid())==0,"Payment lost across restart");
                if(ROUND==2){
                    check(a.getServerWorld()==w&&alive.resident()&&wearing(a)&&old==null,"Lost permanent body");
                    check(order!=null&&order.delivered()&&order.parcel().isOf(Catalog.SILK)&&book.errands.waiting()==0,"Lost package");
                    check(a.getInventory().count(Catalog.SILK)==0&&a.getInventory().count(Items.IRON_AXE)==0,"Second delivery");
                    at(0,w,town.point(-16,1,-9),cot);
                    note(0,"h-receive",cot);send(40,0,"h-receive");
                }else{
                    check(a.getServerWorld()==ow&&a.getInventory().isEmpty()&&a.totalExperience==0&&!wearing(a),"Retired property returned");
                    check(!alive.id().equals(id)&&alive.generation()==2&&!alive.resident()&&old!=null&&old.name().equals(NAMES[0])
                        &&book.archive().size()==1&&order==null,"Bad succession");
                    check(old.token().isOf(Catalog.SILK)&&old.hat().isOf(Items.GOLDEN_HELMET)&&old.wish()==5,"Lost old belongings");
                    var home=HOME[0].add(19,0,0);pad(ow,home);
                    a.getInventory().setStack(0,new ItemStack(Catalog.relic(Relic.STAR_COMPASS)));
                    place(a,ow,home,180,0);a.playerScreenHandler.sendContentUpdates();
                    send(50,0,"enter");
                }
            }
            case 3 -> {
                if(!both("together"))return;
                for(int i=-32;i<=32;i+=16)for(int k=-32;k<=32;k+=16)w.getChunk(town.marker().add(i,0,k));
                a.getInventory().clear();b.getInventory().clear();
                at(0,w,town.point(8,-9,11),eye);
                at(1,w,town.point(8,-9,13),eye);
                note(0,"h-vow",eye);send(30,0,"h-vow");
            }
            case 30 -> {
                if(!sent(0,"h-vow")||!alive.resident()||!wearing(a))return;
                check(alive.shape()==5&&ledger.arrival(id)==null&&ledger.arrival(b.getUuid())!=null,"Mixed resident and guest");
                var reward=new ItemStack(Items.IRON_AXE);reward.setDamage(81);
                dev.deepwell.explore.ItemTrail.inscribe(a,reward);
                a.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,reward);
                b.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,new ItemStack(Catalog.SILK));
                at(0,w,town.point(-16,1,-9),cot);
                at(1,w,town.point(-14,1,-10),a.getBlockPos().up());
                w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(true,server);
                note(0,"h-post",cot);issue(0,"h-post");send(31,1,"h-witness");
            }
            case 31 -> {
                if(!sent(0,"h-post")||!sent(1,"h-witness")||order==null||age<50)return;
                check(!order.delivered()&&order.want()==8&&order.parcel().getDamage()==81&&book.errands.waiting()==1
                    &&a.getInventory().count(Items.IRON_AXE)==0,"Escrow failure");
                Files.writeString(cue(1,"h-hit","target"),Integer.toString(a.getId()));
                send(33,1,"h-hit");
            }
            case 33 -> {
                if(!sent(1,"h-hit")||book.accounts.owed(b.getUuid())==0)return;
                check(book.accounts.owed(b.getUuid())==5&&book.accounts.credit(id)==0,
                    "One attack must be billed once, without creating money");
                Files.createFile(ROOT.resolve(NAMES[0]+".exit"));
                next(34);
            }
            case 34 -> {
                if(server.getPlayerManager().getPlayer(NAMES[0])!=null)return;
                check(server.getPlayerManager().getCurrentPlayerCount()==1&&order!=null&&!order.delivered(),"Not offline");
                check(book.accounts.owed(b.getUuid())==5&&book.accounts.credit(id)==0,"Signoff cleared a debt");
                Deepwell.LOG.info("[LINK] Off duty before first payment and delivery");
                at(1,w,town.point(8,-9,11),eye);
                check(b.getMainHandStack().isOf(Catalog.SILK)&&b.getInventory().getStack(8).isEmpty(),"Lost parcel");
                b.getInventory().setStack(8,b.getMainHandStack().copy());
                b.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,new ItemStack(Catalog.PEARL,2));
                b.playerScreenHandler.sendContentUpdates();
                note(1,"h-first",eye);send(35,1,"h-first");
            }
            case 35 -> {
                if(!sent(1,"h-first")||book.accounts.credit(id)==0)return;
                check(book.accounts.owed(b.getUuid())==3&&book.accounts.credit(id)==2&&b.getMainHandStack().isEmpty(),
                    "Partial payment credited in full");
                Deepwell.LOG.info("[LINK] Part paid received=2 due=3");
                b.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,new ItemStack(Catalog.PEARL,3));
                b.playerScreenHandler.sendContentUpdates();
                note(1,"h-rest",eye);send(36,1,"h-rest");
            }
            case 36 -> {
                if(!sent(1,"h-rest")||book.accounts.owed(b.getUuid())!=0)return;
                check(book.accounts.credit(id)==5&&b.getMainHandStack().isEmpty()&&b.getInventory().getStack(8).isOf(Catalog.SILK),
                    "Final payment or cargo lost");
                Deepwell.LOG.info("[LINK] Debt paid received=5 due=0");
                b.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,b.getInventory().removeStack(8));
                at(1,w,town.point(-14,1,-10),cot);
                next(37);
            }
            case 37 -> {
                if(age<25)return;
                dev.deepwell.wild.Town.visit(b);
                var list=w.getEntitiesByClass(dev.deepwell.wild.Resident.class,new net.minecraft.util.math.Box(town.marker()).expand(37),
                    x->x.shape()==10&&x.isAlive());
                if(list.isEmpty())return;
                check(list.size()==1,"Duplicate kitchen");
                if(!aim(1,w,list.get(0),"h-deliver"))return;
                w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,server);
                send(32,1,"h-deliver");
            }
            case 32 -> {
                if(!sent(1,"h-deliver")||order==null||!order.delivered())return;
                check(order.parcel().isOf(Catalog.SILK)&&server.getPlayerManager().getPlayer(NAMES[0])==null
                    &&b.getInventory().count(Items.IRON_AXE)==1&&b.getInventory().count(Catalog.SILK)==0,"Lost payment or cargo");
                check(alive.resident()&&!wearing(b)&&!book.life(b.getUuid()).resident(),"Pledge contaminated courier");
                finish("one resident, guest retains route, a deposited axe paid for one silk, parcel unclaimed");
            }
            case 40 -> {
                if(!sent(0,"h-receive")||order!=null||a.getInventory().count(Catalog.SILK)!=1)return;
                check(a.getMainHandStack().isOf(Catalog.SILK),"Silk must be in main hand");
                a.equipStack(net.minecraft.entity.EquipmentSlot.HEAD,new ItemStack(Items.GOLDEN_HELMET));
                a.addExperience(509);
                a.playerScreenHandler.sendContentUpdates();
                note(0,"h-retire",cot);send(41,0,"h-retire");
            }
            case 41 -> {
                if(!sent(0,"h-retire")||a.getServerWorld()!=ow||old==null)return;
                check(a.getInventory().isEmpty()&&!wearing(a)&&a.totalExperience==0&&alive.generation()==2,
                    "Resident inventory or state leaked");
                check(ledger.origin(id)==null&&ledger.origin(b.getUuid())!=null,"Other player's route erased");
                dev.deepwell.wild.Town.visit(b);
                if(!(w.getEntity(dev.deepwell.wild.Town.body(id)) instanceof dev.deepwell.wild.Resident npc))return;
                if(!aim(1,w,npc,"h-meet"))return;
                send(42,1,"h-meet");
            }
            case 42 -> {
                if(!sent(1,"h-meet"))return;
                check(old.account().equals(id)&&old.token().isOf(Catalog.SILK)&&old.hat().isOf(Items.GOLDEN_HELMET),"Commissioned silk lost");
                finish("real delivery claimed, permanent succession, previous explorer met by courier");
            }
            case 50 -> {
                if(!sent(0,"enter")||a.getServerWorld()!=w)return;
                check(ledger.arrival(id)!=null&&ledger.arrival(id).equals(ledger.arrival(b.getUuid()))
                    &&!ledger.origin(id).equals(ledger.origin(b.getUuid())),"Re-entry merged homes");
                at(0,w,town.point(0,1,-5),town.point(-16,1,-9));
                a.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,new ItemStack(Catalog.FRUIT));
                a.playerScreenHandler.sendContentUpdates();
                next(51);
            }
            case 51 -> {
                if(age<35)return;
                dev.deepwell.wild.Town.visit(a);
                if(!(w.getEntity(dev.deepwell.wild.Town.body(id)) instanceof dev.deepwell.wild.Resident npc))return;
                check(npc.former().equals(id)&&npc.shape()==5&&npc.appearance()>15,"Lost identity or attire after restart");
                if(!aim(0,w,npc,"h-reunion"))return;
                send(52,0,"h-reunion");
            }
            case 52 -> {
                if(!sent(0,"h-reunion")||book.shelf(-1-old.seat()).isEmpty())return;
                var npc=(dev.deepwell.wild.Resident)w.getEntity(dev.deepwell.wild.Town.body(id));
                if(npc==null||!aim(1,w,npc,"h-remember"))return;
                send(53,1,"h-remember");
            }
            case 53 -> {
                if(!sent(1,"h-remember"))return;
                var shelf=book.shelf(-1-old.seat());
                check(a.getInventory().count(Catalog.FRUIT)==0&&shelf.size()==1&&shelf.get(0).isOf(Catalog.FRUIT)
                    &&book.archive().size()==1&&book.errands.find(id)==null,"Duplicate exhibit");
                check(w.getEntitiesByClass(dev.deepwell.wild.Resident.class,new net.minecraft.util.math.Box(town.marker()).expand(37),
                    n->n.isAlive()&&id.equals(n.former())).size()==1,"Two identical people");
                check(book.accounts.credit(id)==5&&a.getInventory().count(Catalog.PEARL)==0,"Credit transferred as items");
                at(0,w,town.point(8,-9,11),eye);
                note(0,"h-collect",eye);send(54,0,"h-collect");
            }
            case 54 -> {
                if(!sent(0,"h-collect")||book.accounts.credit(id)!=0||age<40)return;
                check(a.getInventory().count(Catalog.PEARL)==5&&book.accounts.collect(a)==0
                    &&b.getInventory().count(Catalog.PEARL)==0,"Credit misdirected or claimed twice");
                finish("one successor gift, distinct routes, one resident, 5 pearls after two offline payments");
            }
            default -> throw new AssertionError(phase);
        }
    }

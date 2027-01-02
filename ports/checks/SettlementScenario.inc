    // Fabric 1.20.4 only. Do not log these visitors into the PlayerManager.
    // The second server checks the disposable world's ledgers with fresh entities.
    private static final class Visitor implements AutoCloseable {
        final net.minecraft.network.ClientConnection connection=
                new net.minecraft.network.ClientConnection(net.minecraft.network.NetworkSide.SERVERBOUND);
        final io.netty.channel.embedded.EmbeddedChannel channel=new io.netty.channel.embedded.EmbeddedChannel(connection);
        final net.minecraft.server.network.ServerPlayerEntity player;
        Visitor(ServerWorld w,int number) {
            var id=new UUID(0x644576559ef54c30L,0xb7d7778f08a40000L+number);
            var data=net.minecraft.server.network.ConnectedClientData.createDefault(
                    new com.mojang.authlib.GameProfile(id,"MarketProbe"+number));
            player=new net.minecraft.server.network.ServerPlayerEntity(w.getServer(),w,data.gameProfile(),data.syncedOptions());
            channel.attr(net.minecraft.network.ClientConnection.SERVERBOUND_PROTOCOL_KEY)
                    .set(net.minecraft.network.NetworkState.PLAY.getHandler(net.minecraft.network.NetworkSide.SERVERBOUND));
            channel.attr(net.minecraft.network.ClientConnection.CLIENTBOUND_PROTOCOL_KEY)
                    .set(net.minecraft.network.NetworkState.PLAY.getHandler(net.minecraft.network.NetworkSide.CLIENTBOUND));
            new net.minecraft.server.network.ServerPlayNetworkHandler(w.getServer(),connection,player,data);
            check(player.networkHandler!=null && !player.isCreative() && !player.isSpectator()
                    && player.canModifyBlocks(),"Survival settlement profile");
        }
        void equip(ItemStack main,ItemStack off) {
            player.getInventory().clear();
            player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,main);
            player.setStackInHand(net.minecraft.util.Hand.OFF_HAND,off);
        }
        void pay(net.minecraft.item.Item item,int n) { equip(new ItemStack(item,n),ItemStack.EMPTY); }
        int count(net.minecraft.item.Item item){return player.getInventory().count(item);}
        void near(BlockPos pos){
            player.refreshPositionAndAngles(pos.getX()+.5,pos.getY(),pos.getZ()-.5,0,0);
        }
        void talk(dev.deepwell.wild.Resident vendor){
            near(vendor.getBlockPos());
            check(vendor.interact(player,net.minecraft.util.Hand.MAIN_HAND).isAccepted(),"Merchant interaction");
        }
        void use(BlockPos pos) {
            near(pos);
            var hit=new net.minecraft.util.hit.BlockHitResult(pos.toCenterPos(),Direction.NORTH,pos,false);
            var result=player.interactionManager.interactBlock(player,player.getServerWorld(),
                    player.getMainHandStack(),net.minecraft.util.Hand.MAIN_HAND,hit);
            check(result.isAccepted(),"Landmark interaction rejected at "+pos);
        }
        @Override public void close() {
            player.getTextStream().onDisconnect();
            channel.finishAndReleaseAll();
        }
    }

    private static dev.deepwell.world.Landmark settlementSite(ServerWorld w,Stratum layer){
        long seed=dev.deepwell.ruins.Surveyor.seed(w);
        var site=dev.deepwell.world.Landmark.forCell(seed,new dev.deepwell.world.Landform(seed),0,0,layer);
        check(site.present(),"No origin landmark "+layer);
        w.getChunk(site.marker());
        check(w.getBlockState(site.marker()).isOf(Band.of(layer).block("landmark")),"Missing generated landmark "+layer);
        return site;
    }
    private static dev.deepwell.wild.Resident stallResident(ServerWorld w,dev.deepwell.world.Landmark city,int side) {
        var species=dev.deepwell.wild.Species.site(side<0?3:4);
        BlockPos spot=city.point(5*side,1,-2);
        w.getChunk(spot);
        var vendor=species.spawn(w,spot,net.minecraft.entity.SpawnReason.NATURAL);
        check(vendor instanceof dev.deepwell.wild.Resident && vendor.isAlive(),"Cannot spawn stall vendor at "+spot);
        return (dev.deepwell.wild.Resident)vendor;
    }
    // Use two live specimens and the actual inventory for the entire trade.
    // This checks the route from food to payment, not random spawn frequency.
    private static void tailLightTrade(ServerWorld w,Visitor buyer,dev.deepwell.wild.Resident weaver) {
        var species=dev.deepwell.wild.Species.site(11);
        var sugar=net.minecraft.item.Items.SUGAR;
        var waterway=settlementSite(w,Stratum.FOREST).marker().up(2);
        buyer.pay(sugar,2);
        int collected=0;
        for(BlockPos pos:BlockPos.iterateOutwards(waterway,3,2,3)) {
            var mob=species.spawn(w,pos.toImmutable(),net.minecraft.entity.SpawnReason.NATURAL);
            if(!(mob instanceof dev.deepwell.wild.Resident skimmer))continue;
            try {
                buyer.talk(skimmer);
                ++collected;
                check(buyer.count(Catalog.PLUME)==collected&&buyer.count(sugar)==2-collected,
                        "One tail light per sugar");
                if(collected==2)break;
                buyer.talk(skimmer);
                check(buyer.count(Catalog.PLUME)==1&&buyer.count(sugar)==1,"Meal cooldown ignored");
            } finally {skimmer.discard();}
        }
        check(collected==2&&buyer.count(Catalog.PEARL)==0,"Need two Rohanas");
        var inv=buyer.player.getInventory();
        for(int slot=0;slot<9;slot++)if(inv.getStack(slot).isOf(Catalog.PLUME))inv.selectedSlot=slot;
        check(buyer.player.getMainHandStack().isOf(Catalog.PLUME)
                &&buyer.player.getMainHandStack().getCount()==2,"Did not collect both tail lights");
        buyer.talk(weaver);
        check(buyer.count(Catalog.PLUME)==0&&buyer.count(Catalog.PEARL)==1,"Weaver did not buy tail lights");
        Deepwell.LOG.info("MATRIX Rohana sugar=2 lights=2 pearl=1 cooldown=checked");
    }
    // Called at the end of each round. The two UUIDs survive a full JVM restart,
    // but the Visitor objects and their inventories do not.
    private static void verifyAscentRecords(ServerWorld w,int run,Visitor a,Visitor b) {
        var journal=Folio.get(w);
        UUID first=a.player.getUuid(),second=b.player.getUuid();
        check(!first.equals(second),"Duplicate visitor identity");
        var payment=Catalog.relic(dev.deepwell.explore.Relic.IRON_SHEARS);
        a.near(new BlockPos(4,Stratum.CITY.bottom()+48,4));
        b.near(new BlockPos(4,Stratum.VORTEX.bottom()+48,4));
        if(run==1) {
            check(!journal.hollow(first) && !journal.hollow(second)
                    && journal.pass(first)==0 && journal.pass(second)==0,"New ascent records not empty");
            // Seed the irreversible change directly. Pay both passes through
            // the normal main-hand action and check each debit independently.
            journal.hollow(first,true);
            a.pay(payment,1);
            check(dev.deepwell.field.Expeditions.offer(a.player,a.player.getMainHandStack())
                    && a.count(payment)==0 && journal.pass(first)==6 && journal.pass(second)==0
                    && !journal.hollow(second),"Layer VI payment crossed player records");
            b.pay(payment,1);
            check(dev.deepwell.field.Expeditions.offer(b.player,b.player.getMainHandStack())
                    && b.count(payment)==0,"Layer VII payment not debited");
        }
        try {
            check(journal.hollow(first) && !journal.hollow(second)
                    && journal.pass(first)==6 && journal.pass(second)==7,"Hollow or pass not isolated on round "+run);
            if(run==2) {
                // Repeat payment in the *same* layer must not consume an item.
                a.pay(payment,1);b.pay(payment,1);
                check(dev.deepwell.field.Expeditions.offer(a.player,a.player.getMainHandStack())
                        && dev.deepwell.field.Expeditions.offer(b.player,b.player.getMainHandStack())
                        && a.count(payment)==1 && b.count(payment)==1,"Reload lost duplicate payment guard");
                journal.pass(first,0);
                check(journal.pass(first)==0 && journal.hollow(first)
                        && journal.pass(second)==7 && !journal.hollow(second),"Clearing VI changed other saved flags");
                journal.hollow(first,false);
                check(!journal.hollow(first) && journal.pass(second)==7,"Hollow reset lost VII pass");
            }
        } finally {
            if(run==2) {
                journal.hollow(first,false);journal.hollow(second,false);
                journal.pass(first,0);journal.pass(second,0);
            }
        }
        if(run==2)check(!journal.hollow(first) && !journal.hollow(second)
                && journal.pass(first)==0 && journal.pass(second)==0,"Ascent fixture not restored");
        Deepwell.LOG.info("MATRIX ascent round={} players=2 hollow=1+0 pass=6+7 {}",run,
                run==1?"paid+saved-flags":"reload+duplicate+clear");
    }

    // Recreate the six paths in the wiki's blue whistle example. These
    // survival visitors are in the abyss throughout. No trade is committed.
    private static void checkWhistleOffers(ServerWorld w,Visitor a,Visitor b,BlockPos counter){
        var blue=Catalog.WHISTLES.get(1);
        var atSeven=new BlockPos(4,Stratum.VORTEX.bottom()+48,4);
        int[][] prices={{0,0,0,9},{0,0,0,12},{18,0,20,12}};
        var result=new java.util.StringJoiner(" ");
        for(int scene=0;scene<3;scene++){
            a.near(counter);b.near(counter);
            a.pay(blue,1);
            var whistle=a.player.getMainHandStack();
            dev.deepwell.explore.ItemTrail.touch(a.player,whistle);
            if(scene>0){
                a.near(atSeven);
                dev.deepwell.explore.ItemTrail.touch(a.player,whistle);
                if(scene==2){
                    a.player.setSneaking(true);
                    var played=whistle.use(w,a.player,net.minecraft.util.Hand.MAIN_HAND);
                    a.player.setSneaking(false);
                    check(played.getResult().isAccepted(),"Blue whistle did not play in VII");
                }
                a.near(counter);
                dev.deepwell.explore.ItemTrail.touch(a.player,whistle);
            }
            var seal=dev.deepwell.explore.ItemTrail.seal(whistle);
            var line=new java.util.StringJoiner("+");
            for(int hand=0;hand<2;hand++){
                if(hand==1){
                    a.equip(ItemStack.EMPTY,ItemStack.EMPTY);
                    b.equip(whistle,ItemStack.EMPTY);
                    dev.deepwell.explore.ItemTrail.touch(b.player,whistle);
                    check(seal!=null&&seal.equals(dev.deepwell.explore.ItemTrail.seal(whistle)),
                            "Transfer replaced the whistle history");
                }
                int musician=dev.deepwell.explore.ItemTrail.offer(3,whistle);
                int cook=dev.deepwell.explore.ItemTrail.offer(4,whistle);
                check(musician==prices[scene][hand*2]&&cook==prices[scene][hand*2+1],
                        "Whistle offer "+scene+"/"+hand+" was "+musician+"/"+cook);
                check(dev.deepwell.explore.ItemTrail.desires(3,whistle)==(scene==2),
                        "Unsuitable whistle accepted as the former explorer's gift");
                line.add(musician+"/"+cook);
            }
            result.add(new String[]{"VI","VII","sang"}[scene]+"="+line);
        }
        Deepwell.LOG.info("MATRIX keepsake blue_whistle {}",result.toString());
    }

    private static void verifySettlement(ServerWorld w,int run) {
        var city=settlementSite(w,Stratum.CITY);
        var scale=city.marker();
        var cot=city.point(-16,1,-11);
        var lap=city.point(17,4,9);
        var eye=city.point(8,-9,9);
        w.getChunk(cot);w.getChunk(lap);w.getChunk(eye);
        check(w.getBlockState(cot).isOf(Catalog.COCOON)&&w.getBlockState(lap).isOf(Catalog.LAP)
                &&w.getBlockState(eye).isOf(Catalog.DARK_EYE),"Village rooms missing");
        check(new dev.deepwell.field.Survey(w,eye,0).read(eye).clear()
                &&!new dev.deepwell.field.Survey(w,eye.down(6),0).read(eye.down(6)).clear(),"Wrong field boundary");
        var journal=Folio.get(w);
        try(var a=new Visitor(w,1);var b=new Visitor(w,2)){
            var pa=a.player;
            var pb=b.player;
            var weaver=stallResident(w,city,-1);
            var cook=stallResident(w,city,1);
            try {
                check(dev.deepwell.ruins.SiteUse.settled(pb),"Second visitor owes nothing");
                if(run==1) {
                    check(dev.deepwell.ruins.SiteUse.settled(pa),"Initial debt should be clear");
                    a.pay(Catalog.SALT,1);a.talk(cook);
                    check(a.count(Catalog.SALT)==1&&a.count(Catalog.PEARL)==0,"Partial offer accepted");
                    a.pay(Catalog.SALT,2);a.talk(cook);
                    check(a.count(Catalog.SALT)==0&&a.count(Catalog.PEARL)==1,"Cook did not buy salt");
                    check(journal.studies(pa.getUuid()).get(71)&&journal.sightings(pa.getUuid()).get(71),
                            "Cook not added to legacy journal slot 71");
                    a.pay(Catalog.SALT,2);a.talk(cook);
                    check(a.count(Catalog.SALT)==2&&a.count(Catalog.PEARL)==0,"Merchant cooldown bypass");

                    // Inscribe with in-game materials, then try polishing a borrowed whistle.
                    var stone=Catalog.relic(dev.deepwell.explore.Relic.LIFE_STONE);
                    var bound=dev.deepwell.explore.WhistleItem.stone(pa);
                    b.equip(bound.copy(),new ItemStack(Catalog.WHISTLES.get(3)));
                    b.use(scale);
                    check(b.count(stone)==1&&b.count(Catalog.WHISTLES.get(4))==0,"Borrowed stone carved by stranger");
                    a.equip(bound,new ItemStack(Catalog.WHISTLES.get(3)));
                    a.use(scale);
                    check(a.count(stone)==0&&a.count(Catalog.WHISTLES.get(3))==1&&a.count(Catalog.WHISTLES.get(4))==1,
                            "Village inscription inputs or product");
                    ItemStack whistle=ItemStack.EMPTY;
                    for(int i=0;i<pa.getInventory().size();i++){
                        var stack=pa.getInventory().getStack(i);
                        if(stack.isOf(Catalog.WHISTLES.get(4)))whistle=stack.copy();
                    }
                    check(dev.deepwell.explore.WhistleItem.recognizes(whistle,pa)
                            &&!dev.deepwell.explore.WhistleItem.recognizes(whistle,pb),"Whistle ownership");
                    b.equip(whistle.copy(),new ItemStack(Catalog.PEARL));b.use(lap);
                    check(!dev.deepwell.explore.WhistleItem.polished(pb.getMainHandStack(),pa)&&b.count(Catalog.PEARL)==1,"Borrowed whistle polished");
                    // Advance the item cooldown, leaving world and settlement ledgers alone.
                    for(int i=0;i<13;i++)pa.getItemCooldownManager().update();
                    a.equip(whistle,new ItemStack(Catalog.PEARL));a.use(lap);
                    check(dev.deepwell.explore.WhistleItem.polished(pa.getMainHandStack(),pa)&&a.count(Catalog.PEARL)==0
                            &&a.count(Catalog.WHISTLES.get(4))==1,"Owner polish");

                    for(int i=0;i<41;i++)pa.getItemCooldownManager().update();
                    a.equip(whistle,new ItemStack(Catalog.PEARL));a.use(scale);
                    check(a.count(Catalog.PEARL)==1,"Already polished twice");
                    a.near(cook.getBlockPos());
                    check(cook.damage(pa.getDamageSources().playerAttack(pa),2f),"Merchant damage was ignored");
                    check(dev.deepwell.ruins.SiteUse.balance(pa)==2&&dev.deepwell.ruins.SiteUse.settled(pb),"Liability isolation");
                    a.pay(Catalog.FRUIT,3);a.use(scale);
                    check(a.count(Catalog.FRUIT)==0&&dev.deepwell.ruins.SiteUse.balance(pa)==1,"Partial fruit payment");
                    a.near(weaver.getBlockPos());
                    check(weaver.damage(pa.getDamageSources().playerAttack(pa),5f),"Weaver damage ignored");
                    check(dev.deepwell.ruins.SiteUse.balance(pa)==4,"Second injury accumulated incorrectly");
                    a.pay(Catalog.PEARL,1);a.talk(weaver);
                    check(a.count(Catalog.PEARL)==1&&a.count(Catalog.SILK)==0,"Other merchant traded with debtor");
                    b.pay(Catalog.PEARL,1);b.talk(weaver);
                    check(b.count(Catalog.PEARL)==0&&b.count(Catalog.SILK)==2,"Innocent visitor trade blocked");
                    var aid=settlementSite(w,Stratum.GOBLETS).marker();
                    var leaf=Band.of(Stratum.GOBLETS).item("leaf");
                    pb.setHealth(8);
                    pb.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.POISON,100));
                    pb.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.NAUSEA,100));
                    check(pb.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON)
                            &&pb.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.NAUSEA),"Clinic setup");
                    b.pay(leaf,1);b.use(aid);
                    check(b.count(leaf)==0&&pb.getHealth()==14f
                            &&!pb.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON)
                            &&!pb.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.NAUSEA)
                            &&pb.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.REGENERATION),"Clinic treatment");
                }
                check(dev.deepwell.ruins.SiteUse.balance(pa)==4&&dev.deepwell.ruins.SiteUse.settled(pb),
                        "Liability missing after save/reload");
                check(journal.studies(pa.getUuid()).get(71)&&!journal.studies(pa.getUuid()).get(70)
                        &&journal.studies(pb.getUuid()).get(70)&&!journal.studies(pb.getUuid()).get(71),
                        "Saved journal slots 70 and 71 not isolated");
                if(run==2){
                    a.pay(Catalog.PEARL,1);a.talk(cook);
                    check(a.count(Catalog.PEARL)==1&&a.count(Catalog.HERB_SOUP)==0,"Blocked trade restored too early");
                    pa.setHealth(9);pb.setHealth(9);
                    a.use(cot);
                    b.pay(Catalog.PEARL,1);b.use(cot);
                    check(pa.getHealth()==9&&a.count(Catalog.PEARL)==1
                            &&pb.getHealth()==15&&b.count(Catalog.PEARL)==0,"Inn after restart");
                    a.use(eye);
                    check(a.count(Catalog.PEARL)==0&&dev.deepwell.ruins.SiteUse.balance(pa)==3,"Pearl partial payment");
                    for(int i=0;i<13;i++)pa.getItemCooldownManager().update();
                    a.pay(Catalog.CURED,2);a.use(scale);
                    check(a.count(Catalog.CURED)==0&&a.count(Catalog.PEARL)==1&&dev.deepwell.ruins.SiteUse.settled(pa),
                            "Reparation or change failed");
                    a.pay(Catalog.EGG,1);a.talk(cook);
                    check(a.count(Catalog.PEARL)==2&&a.count(Catalog.EGG)==0,"Cook trade not restored");
                    tailLightTrade(w,b,weaver);
                }
                var local=dev.deepwell.wild.Species.site(28);
                var resident=city.point(14,1,-10);
                w.getChunk(resident);
                var passer=(dev.deepwell.wild.Resident)local.spawn(w,resident,net.minecraft.entity.SpawnReason.NATURAL);
                check(passer!=null,"No street vendor");
                try {
                    if(run==1){
                        b.pay(Catalog.PEARL,1);b.talk(passer);
                        check(b.count(Catalog.ROAST_EGG)==1,"No baked egg at market");
                    }
                    check(!journal.studies(pa.getUuid()).get(95)&&journal.studies(pb.getUuid()).get(95),
                            "New resident study was not personal or not restored");
                } finally {passer.discard();}
                Deepwell.LOG.info("MATRIX rooms round={} lap+cot+eye study=95 debt=isolated",run);
                verifyAscentRecords(w,run,a,b);
                if(run==2)checkWhistleOffers(w,a,b,city.point(0,1,-6));
                Deepwell.LOG.info("MATRIX village round={} vendors=2 journal=70+71 {}",run,
                        run==1?"trade+clinic+whistle+debt":"debt-reload+reparation+trade");
            } finally {
                weaver.discard();cook.discard();
            }
        }
    }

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
    private static void verifySettlement(ServerWorld w,int run) {
        var city=settlementSite(w,Stratum.CITY);
        var scale=city.marker();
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
                            "Cook not added to last journal slot");
                    a.pay(Catalog.SALT,2);a.talk(cook);
                    check(a.count(Catalog.SALT)==2&&a.count(Catalog.PEARL)==0,"Merchant cooldown bypass");

                    // Inscribe with in-game materials, then try polishing a borrowed whistle.
                    var stone=Catalog.relic(dev.deepwell.explore.Relic.LIFE_STONE);
                    a.equip(new ItemStack(stone),new ItemStack(Catalog.WHISTLES.get(3)));
                    a.use(scale);
                    check(a.count(stone)==0&&a.count(Catalog.WHISTLES.get(3))==0&&a.count(Catalog.WHISTLES.get(4))==1,
                            "Village inscription inputs or product");
                    ItemStack whistle=ItemStack.EMPTY;
                    for(int i=0;i<pa.getInventory().size();i++){
                        var stack=pa.getInventory().getStack(i);
                        if(stack.isOf(Catalog.WHISTLES.get(4)))whistle=stack.copy();
                    }
                    check(dev.deepwell.explore.WhistleItem.recognizes(whistle,pa)
                            &&!dev.deepwell.explore.WhistleItem.recognizes(whistle,pb),"Whistle ownership");
                    b.equip(whistle.copy(),new ItemStack(Catalog.PEARL));b.use(scale);
                    check(!pb.hasStatusEffect(Catalog.BLESSING)&&b.count(Catalog.PEARL)==1,"Borrowed whistle polished");
                    // Advance the item cooldown, leaving world and settlement ledgers alone.
                    for(int i=0;i<13;i++)pa.getItemCooldownManager().update();
                    a.equip(whistle,new ItemStack(Catalog.PEARL));a.use(scale);
                    check(pa.hasStatusEffect(Catalog.BLESSING)&&a.count(Catalog.PEARL)==0
                            &&a.count(Catalog.WHISTLES.get(4))==1,"Owner polish");

                    a.near(cook.getBlockPos());
                    check(cook.damage(pa.getDamageSources().playerAttack(pa),2f),"Merchant damage was ignored");
                    check(!dev.deepwell.ruins.SiteUse.settled(pa)&&dev.deepwell.ruins.SiteUse.settled(pb),"Liability isolation");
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
                check(!dev.deepwell.ruins.SiteUse.settled(pa)&&dev.deepwell.ruins.SiteUse.settled(pb),
                        "Liability missing after save/reload");
                check(journal.studies(pa.getUuid()).get(71)&&!journal.studies(pa.getUuid()).get(70)
                        &&journal.studies(pb.getUuid()).get(70)&&!journal.studies(pb.getUuid()).get(71),
                        "Saved journal slots 70 and 71 not isolated");
                if(run==2){
                    a.pay(Catalog.PEARL,1);a.talk(cook);
                    check(a.count(Catalog.PEARL)==1&&a.count(Catalog.HERB_SOUP)==0,"Blocked trade restored too early");
                    a.use(scale);
                    check(a.count(Catalog.PEARL)==1&&!dev.deepwell.ruins.SiteUse.settled(pa),"Underpayment cleared debt");
                    a.pay(Catalog.PEARL,2);a.use(scale);
                    check(a.count(Catalog.PEARL)==0&&dev.deepwell.ruins.SiteUse.settled(pa),"Reparation failed");
                    a.pay(Catalog.PEARL,1);a.talk(cook);
                    check(a.count(Catalog.PEARL)==0&&a.count(Catalog.HERB_SOUP)==1,"Cook trade not restored");
                    b.pay(Catalog.FLUFF,4);b.talk(weaver);
                    check(b.count(Catalog.FLUFF)==0&&b.count(Catalog.PEARL)==1,"Weaver did not buy fluff");
                }
                Deepwell.LOG.info("MATRIX village round={} vendors=2 journal=70+71 {}",run,
                        run==1?"trade+clinic+whistle+debt":"debt-reload+reparation+trade");
            } finally {
                weaver.discard();cook.discard();
            }
        }
    }

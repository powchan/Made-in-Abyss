            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    var f=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.FOREST);
                    var start=f.point(-3,23,-18);
                    var branch=f.point(-20,19,-55);
                    w.getChunk(start);w.getChunk(branch);
                    var critter=dev.deepwell.wild.Species.site(dev.deepwell.wild.Ecology.MONKEY).type.create(w);
                    critter.setAiDisabled(true);
                    critter.setPersistent();
                    critter.refreshPositionAndAngles(branch.getX()+.5,branch.getY(),branch.getZ()+.5,
                            (float)Math.toDegrees(Math.atan2(start.getX()-branch.getX(),branch.getZ()-start.getZ())),0);
                    require(w.spawnEntity(critter),"Could not place subject");
                    subject=critter.getId();
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.getInventory().clear();
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(net.minecraft.item.Items.SPYGLASS));
                    player.setStackInHand(Hand.OFF_HAND,new ItemStack(dev.deepwell.explore.Catalog.LENS));
                    player.getInventory().offerOrDrop(new ItemStack(dev.deepwell.wild.FieldJournal.BOOK));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(85);
            }
            case 6 -> {
                if(!ready)return;
                var e=world.getEntityById(subject);
                if(e==null)return;
                require(p.distanceTo(e)>33,"Expected distant animal");
                var diff=e.getEyePos().subtract(p.getEyePos());
                p.setYaw((float)Math.toDegrees(Math.atan2(-diff.x,diff.z)));
                p.setPitch((float)-Math.toDegrees(Math.atan2(diff.y,Math.hypot(diff.x,diff.z))));
                next(19);
            }
            case 7 -> {
                if(!ready)return;
                photo(mc,"lens-wide");
                mc.options.useKey.setPressed(true);
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(14);
            }
            case 8 -> {
                if(!ready)return;
                require(p.isUsingItem(),"Not using spyglass");
                photo(mc,"lens-hold");
                next(20);
            }
            case 9 -> {
                if(!ready)return;
                photo(mc,"lens-logged");
                mc.options.useKey.setPressed(false);
                mc.interactionManager.stopUsingItem(p);
                server(mc,player->{
                    var book=dev.deepwell.explore.Folio.get(player.getServerWorld());
                    var ix=67+dev.deepwell.wild.Ecology.MONKEY;
                    require(book.sightings(player.getUuid()).get(ix)&&!book.studies(player.getUuid()).get(ix),
                        "Focus did not record only a sighting");
                    Deepwell.LOG.info("[PLAYTEST] Spyglass recorded distant Inbyo through adjustment lens");
                });
                next(19);
            }
            case 10 -> {
                if(!ready)return;
                require(!p.isUsingItem(),"Spyglass stuck");
                Files.writeString(results.resolve("PASS.txt"),"Seeker Camp focusing lens and field journal");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile int subject;
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}

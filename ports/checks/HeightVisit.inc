            case 1, 9 -> {
                if (!ready || p.getHealth() != 20) return;
                mc.options.hudHidden = true;
                trial = phase == 9;
                server(mc, player -> prepare(player, trial ? "tall" : "control"));
                next(140);
            }
            case 2, 10 -> {
                if (!onMark(ready, mc, edges[2] - 2)) return;
                photo(mc, label() + "-1-down");
                server(mc, player -> stand(player, edges[3] + 2, -79));
                next(140);
            }
            case 3, 11 -> {
                if (!onMark(ready, mc, edges[3] + 2)) return;
                photo(mc, label() + "-2-up");
                server(mc, player -> stand(player, edges[4] + 2, -79));
                next(140);
            }
            case 4, 12 -> {
                if (!onMark(ready, mc, edges[4] + 2)) return;
                photo(mc, label() + "-3-cup");
                server(mc, player -> stand(player, START, 83));
                next(140);
            }
            case 5, 13 -> {
                if (!onMark(ready, mc, START)) return;
                require(!p.isCreative() && !p.isSpectator() && p.isOnGround(), "Need a settled survival player");
                photo(mc, label() + "-4-start");
                continuousWorld = world;
                depth = -1;
                previousY = p.getY();
                largestStep = 0;
                ticks = 0;
                trace = new StringBuilder("client_tick,y,band,delta,health,in_water\n");
                server(mc, player -> {
                    var w = player.getServerWorld();
                    for (int y : new int[]{edges[2]-2, edges[3]+2, edges[4]+2, START}) {
                        require(w.getBlockState(pool.withY(y-1)).isOf(Blocks.GLASS), "Lost camera footing");
                        w.removeBlock(pool.withY(y-1), false);
                    }
                    for (int y = START; y > pool.getY(); y--) require(w.isAir(pool.withY(y)), "Blocked drop at " + y);
                    require(player.getHealth() == 20 && player.isOnGround() && player.getBlockY() == START, "Server not settled");
                });
                next(0);
            }
            case 6, 14 -> {
                require(ready && world == continuousWorld, "Level or screen changed during descent");
                require(!p.isCreative() && !p.isSpectator() && p.getHealth() == 20, "Creative or injured");
                require(p.getBlockX() == pool.getX() && p.getBlockZ() == pool.getZ(), "Displaced");
                double dy = previousY - p.getY();
                if (ticks == 0 && dy == 0) return; // exclude block update delay
                require(dy >= -.001 && dy < 4.1, "Abnormal fall step " + dy);
                largestStep = Math.max(largestStep, dy);
                previousY = p.getY();
                int band = 0;
                while (band < 6 && p.getY() < edges[band + 1]) band++;
                if (band != depth) {
                    require(band == depth + 1, "Skipped layer " + depth + " to " + band);
                    depth++;
                    Deepwell.LOG.info("[PLAYTEST] height={} entering={} tick={} Y={}", world.getHeight(), depth + 1, ticks + 1, previousY);
                }
                trace.append(++ticks).append(',').append(previousY).append(',').append(depth + 1).append(',')
                     .append(dy).append(',').append(p.getHealth()).append(',').append(p.isTouchingWater()).append('\n');
                if (!p.isTouchingWater()) return;
                require(depth == 6 && previousY <= pool.getY() + 2, "Landed early");
                Files.writeString(results.resolve(label() + ".csv"), trace);
                Deepwell.LOG.info("[PLAYTEST] descent height={} steps={} max={} landing={}", world.getHeight(), ticks, largestStep, pool);
                next(8);
            }
            case 7, 15 -> {
                require(ready && world == continuousWorld && p.isTouchingWater() && p.getHealth() == 20, "Unsafe landing");
                photo(mc, label() + "-5-pool");
                server(mc, player -> {
                    var w = player.getServerWorld();
                    require(w.getRegistryKey().getValue().getPath().equals(trial ? "tall" : "control"), "Wrong destination");
                    require(player.getHealth() == 20 && player.isTouchingWater() && player.getBlockPos().isWithinDistance(pool,4),
                            "Server failed to confirm pool landing");
                });
                next(0);
            }
            case 8 -> next(0);
            case 16 -> {
                Files.writeString(results.resolve("PASS.txt"), "Two dedicated profiles, six uninterrupted boundaries per fall, both pool landings confirmed.");
                stop = true;
                mc.scheduleStop();
            }
            default -> throw new IllegalStateException("Unknown stage");
        }
    }

    private static final int START = 273;
    private int[] edges;
    private boolean trial;
    private int ticks;
    private StringBuilder trace;
    private String label() { return trial ? "tall" : "control"; }

    private boolean onMark(boolean ready, MinecraftClient mc, int y) {
        if (!ready || mc.world.getHeight() != 288 - edges[7] || Math.abs(mc.player.getY() - y) >= 0.01
            || !mc.player.isOnGround() || !mc.world.getBlockState(pool.withY(y-1)).isOf(Blocks.GLASS)) return false;
        // Give the sections above or below the eye time to finish meshing.
        // The side ruler is solid all along this line. No active chunk requests.
        int dir = (y == START || y == edges[2] - 2) ? -1 : 1;
        int distance = mc.options.getViewDistance().getValue();
        for (int i = 0; i <= (distance == 10 ? 112 : 48); i += 16)
            if (!mc.worldRenderer.isRenderingReady(pool.add(3,0,5).withY(y + dir*i))) return false;
        Deepwell.LOG.info("[PLAYTEST] distance={} profile={} mark={} rendered={}", distance, label(), y, mc.worldRenderer.getCompletedChunkCount());
        return true;
    }
    private void stand(ServerPlayerEntity player, int y, int pitch) {
        var w = player.getServerWorld();
        player.teleport(w, cx + .5, y, cz + .5, 0, pitch);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;
    }

    private void prepare(ServerPlayerEntity player, String profile) {
        var key = net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.WORLD,
                new net.minecraft.util.Identifier("deepwell_probe", profile));
        var w = player.getServer().getWorld(key);
        edges = trial ? new int[]{288,192,80,-208,-528,-592,-752,-864} : new int[]{288,192,96,0,-96,-192,-288,-384};
        require(w != null && w.getBottomY() == edges[7] && w.getTopY() == 288, "Missing test profile " + profile);
        long seed = dev.deepwell.world.AbyssGenerator.seed(w.getChunkManager().getNoiseConfig());
        if (trial) {
            require(seed == terrainSeed, "Seed differs across profiles");
        } else {
            terrainSeed = seed;
            var shape = new Landform(seed);
            double nearest = Double.POSITIVE_INFINITY;
            for (int x=-41;x<=41;x++) for (int z=-41;z<=41;z++) {
                double distance = shape.column(x,z).radius;
                if (distance < nearest) { nearest = distance; cx = x; cz = z; }
            }
        }
        pool = new BlockPos(cx, edges[7] + 38, cz);
        for (int y = pool.getY()-3; y <= START+2; y++) require(w.isAir(pool.withY(y)), "Natural shaft blocked at " + y);
        // One three-block test pool and four temporary camera perches. All four
        // perches are removed before the run. A side ruler and six bridges at
        // equal offsets make the scale visible without carving the shaft.
        w.setBlockState(pool.down(3), Blocks.SEA_LANTERN.getDefaultState());
        for (int i=0;i<3;i++) for (Direction d:Direction.Type.HORIZONTAL)
            w.setBlockState(pool.down(i).offset(d), Blocks.GLASS.getDefaultState());
        for (int i=2;i>=0;i--) w.setBlockState(pool.down(i), Blocks.WATER.getDefaultState());
        for (int y=pool.getY()-3;y<=START;y++) {
            var mark = pool.add(3,0,5).withY(y);
            w.setBlockState(mark, (y%16==0?Blocks.SEA_LANTERN:Blocks.COPPER_BLOCK).getDefaultState(),2);
        }
        for (int i=1;i<=6;i++) for (int x=-12;x<=12;x++) {
            var bridge = pool.add(x,0,5).withY(edges[i]);
            if (w.isAir(bridge)) w.setBlockState(bridge,
                    (x%4==0 ? Blocks.OCHRE_FROGLIGHT : Blocks.CUT_COPPER).getDefaultState(),2);
        }
        for (int y : new int[]{edges[2]-2, edges[3]+2, edges[4]+2, START})
            w.setBlockState(pool.withY(y-1), Blocks.GLASS.getDefaultState());
        player.teleport(w, cx + .5, edges[2] - 2, cz + .5, 0, 79);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;
        Deepwell.LOG.info("[PLAYTEST] profile={} x={} z={} pool={} start={}", profile, cx, cz, pool.getY(), START);
    }
    private long terrainSeed;
}

package mrkartoshki.rawlands.world.feature;

import com.mojang.serialization.MapCodec;
import mrkartoshki.rawlands.block.AbyssalBlocks;
import mrkartoshki.rawlands.world.Geology;
import mrkartoshki.rawlands.world.biome.ModBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.Fluids;

public final class CoralReefFeature implements Feature {
    public static final MapCodec<CoralReefFeature> CODEC = MapCodec.unit(CoralReefFeature::new);

    private static final int COLONY_SPACING = 9;
    private static final int COLONY_RADIUS = 6;
    private static final Direction[] BRANCH_DIRECTIONS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final Species[] SPECIES = {
        new Species(Blocks.TUBE_CORAL_BLOCK, Blocks.DEAD_TUBE_CORAL_BLOCK, Blocks.TUBE_CORAL_FAN, Blocks.TUBE_CORAL),
        new Species(Blocks.BRAIN_CORAL_BLOCK, Blocks.DEAD_BRAIN_CORAL_BLOCK, Blocks.BRAIN_CORAL_FAN, Blocks.BRAIN_CORAL),
        new Species(Blocks.BUBBLE_CORAL_BLOCK, Blocks.DEAD_BUBBLE_CORAL_BLOCK, Blocks.BUBBLE_CORAL_FAN, Blocks.BUBBLE_CORAL),
        new Species(Blocks.FIRE_CORAL_BLOCK, Blocks.DEAD_FIRE_CORAL_BLOCK, Blocks.FIRE_CORAL_FAN, Blocks.FIRE_CORAL),
        new Species(Blocks.HORN_CORAL_BLOCK, Blocks.DEAD_HORN_CORAL_BLOCK, Blocks.HORN_CORAL_FAN, Blocks.HORN_CORAL)
    };

    private record Species(Block living, Block dead, Block fan, Block plant) {}

    @Override
    public MapCodec<CoralReefFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int chunkX = origin.getX() & ~15;
        int chunkZ = origin.getZ() & ~15;
        int sea = generator.getSeaLevel();
        var pos = new BlockPos.MutableBlockPos();
        boolean[] reef = new boolean[256];
        boolean any = false;
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                boolean matches = level.getBiome(pos.set(chunkX + x, sea - 3, chunkZ + z)).is(ModBiomes.CORAL_FOREST);
                reef[z * 16 + x] = matches;
                any |= matches;
            }
        }
        if (!any) return false;

        var randomState = level.getLevel().getChunkSource().randomState();
        var biomes = generator.getBiomeSource().createUncachedResolver(randomState);
        long seed = Geology.seed(randomState.getOrCreateRandomFactory(Geology.REGION));
        var chunk = new ReefChunk(level, chunkX, chunkZ, sea, reef);
        for (int cz = Math.floorDiv(chunkZ - COLONY_RADIUS, COLONY_SPACING);
             cz <= Math.floorDiv(chunkZ + 15 + COLONY_RADIUS, COLONY_SPACING); cz++) {
            for (int cx = Math.floorDiv(chunkX - COLONY_RADIUS, COLONY_SPACING);
                 cx <= Math.floorDiv(chunkX + 15 + COLONY_RADIUS, COLONY_SPACING); cx++) {
                long colonySeed = Geology.hash(seed ^ 5149, cx, cz);
                int x = cx * COLONY_SPACING + 2 + (int) ((colonySeed >>> 7) % 5);
                int z = cz * COLONY_SPACING + 2 + (int) ((colonySeed >>> 17) % 5);
                if (x + COLONY_RADIUS < chunkX || x - COLONY_RADIUS > chunkX + 15
                    || z + COLONY_RADIUS < chunkZ || z - COLONY_RADIUS > chunkZ + 15) continue;
                if (!biomes.getNoiseBiome(x >> 2, (sea - 3) >> 2, z >> 2).is(ModBiomes.CORAL_FOREST)) continue;
                double ridge = Geology.reef(seed, x, z);
                double cover = Geology.noise(seed ^ 205, x / 43.0, z / 43.0) + ridge * 0.60;
                if (ridge < -0.07 || Geology.unit(colonySeed, x, z) > Math.clamp(0.49 + cover, 0.04, 0.91)) continue;

                int y = generator.getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
                if (y < 18 || y > sea - 8) continue;
                double stress = Geology.noise(seed ^ 819, x / 37.0, z / 37.0);
                boolean recovering = stress >= -0.48 && stress < -0.28;
                boolean dead = stress < -0.48 || recovering && (colonySeed & 3) == 0;
                RandomSource shape = RandomSource.create(colonySeed);
                int height = Math.min(sea - 4 - y, 3 + shape.nextInt(recovering ? 2 : 5));
                grow(chunk, new BlockPos(x, y, z), height, speciesAt(seed, x, z), dead, recovering, shape);
            }
        }

        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                if (!reef[z * 16 + x]) continue;
                populateLedge(chunk, pos, seed, chunkX + x, chunkZ + z);
                scatterCoral(chunk, pos, seed, chunkX + x, chunkZ + z);
            }
        }
        return chunk.placed;
    }

    private static void grow(ReefChunk chunk, BlockPos root, int height, Species species,
                             boolean dead, boolean recovering, RandomSource random) {
        BlockState coral = (dead ? species.dead() : species.living()).defaultBlockState();
        for (int y = -1; y < height; y++) chunk.put(root.above(y), coral);
        if (!dead && height >= 4 && random.nextBoolean()) {
            int radius = 3 + random.nextInt(2);
            long shape = random.nextLong();
            for (int z = -radius; z <= radius; z++) {
                for (int x = -radius; x <= radius; x++) {
                    double rim = radius - 0.4 + Geology.noise(shape, x / 2.0, z / 2.0);
                    if (Math.hypot(x, z * 1.15) <= rim) {
                        BlockPos tile = root.offset(x, height - 1, z);
                        chunk.put(tile, coral);
                        if (Geology.unit(shape ^ 872, x, z) < 0.13) chunk.fan(tile.above(), species.fan(), species.living());
                    }
                }
            }
            return;
        }

        if (dead && recovering) chunk.fan(root.above(height), species.fan(), species.dead());
        int turn = random.nextInt(4);
        for (int i = 0; i < (dead ? 3 : 4); i++) {
            Direction direction = BRANCH_DIRECTIONS[(i + turn) & 3];
            BlockPos tip = root.above(Math.max(1, height - 2 - random.nextInt(2)));
            int length = (dead ? 1 : 2) + random.nextInt(3);
            for (int step = 0; step < length; step++) {
                tip = tip.relative(direction);
                chunk.put(tip, coral);
                if ((step & 1) == 0) {
                    tip = tip.above();
                    chunk.put(tip, coral);
                }
            }
            if (!dead) {
                chunk.fan(tip.above(), species.fan(), species.living());
                BlockPos fork = tip.relative(direction.getClockWise());
                chunk.put(fork, coral);
                chunk.put(fork.above(), coral);
            }
        }
    }

    private static Species speciesAt(long seed, int x, int z) {
        double field = Geology.noise(seed ^ 339, x / 50.0, z / 50.0);
        return SPECIES[Math.clamp(Mth.floor((field + 1) * 2.5), 0, SPECIES.length - 1)];
    }

    private static void scatterCoral(ReefChunk chunk, BlockPos.MutableBlockPos pos, long seed, int x, int z) {
        double chance = Geology.unit(seed ^ 0xC047L, x, z);
        if (chance >= 0.19) return;
        double ridge = Geology.reef(seed, x, z);
        if (ridge < -0.46 || chance >= 0.09 && ridge < -0.06) return;
        int y = chunk.level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
        if (y < 18 || y >= chunk.sea - 3) return;
        pos.set(x, y, z);
        if (!chunk.level.getBlockState(pos).is(Blocks.WATER)) return;

        Species species = speciesAt(seed, x, z);
        BlockState coral = (chance < 0.06 ? species.fan() : species.plant()).defaultBlockState()
            .setValue(BlockStateProperties.WATERLOGGED, true);
        if (coral.canSurvive(chunk.level, pos)) chunk.put(pos, coral);
    }

    private static void populateLedge(ReefChunk chunk, BlockPos.MutableBlockPos pos, long seed, int x, int z) {
        double chance = Geology.unit(seed ^ 621, x, z);
        if (chance > 0.065 || Geology.habitat(seed, x, z) < -0.27) return;
        int top = Math.min(chunk.sea - 8, chunk.level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z));
        for (int y = top; y >= Math.max(12, top - 18); y--) {
            pos.set(x, y, z);
            if (!chunk.level.getFluidState(pos).isSourceOfType(Fluids.WATER)) continue;
            boolean sheltered = y < top - 4;
            if (y > 37 && !sheltered) continue;
            var ground = chunk.level.getBlockState(pos.below());
            if (!sheltered && y > 29 && ground.is(Blocks.SAND)) continue;
            BlockState organism = (chance < 0.009 && (sheltered || y < 28) ? AbyssalBlocks.LUMINOUS_ANEMONE
                : Geology.unit(seed ^ 0xD33F, x, z) < 0.5 ? AbyssalBlocks.GLASS_SPONGE : AbyssalBlocks.DEEP_SEA_FAN).defaultBlockState();
            if (organism.canSurvive(chunk.level, pos) && chunk.put(pos, organism)) return;
        }
    }

    private static final class ReefChunk {
        private final WorldGenLevel level;
        private final int x;
        private final int z;
        private final int sea;
        private final boolean[] reef;
        private boolean placed;

        private ReefChunk(WorldGenLevel level, int x, int z, int sea, boolean[] reef) {
            this.level = level;
            this.x = x;
            this.z = z;
            this.sea = sea;
            this.reef = reef;
        }

        private boolean contains(BlockPos pos) {
            int dx = pos.getX() - x;
            int dz = pos.getZ() - z;
            return dx >= 0 && dx < 16 && dz >= 0 && dz < 16 && reef[dz * 16 + dx];
        }

        private boolean put(BlockPos pos, BlockState state) {
            if (!contains(pos) || pos.getY() >= sea - 2 || !level.getBlockState(pos).is(Blocks.WATER)) return false;
            boolean changed = level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            placed |= changed;
            return changed;
        }

        private void fan(BlockPos pos, Block fan, Block support) {
            if (contains(pos) && level.getBlockState(pos.below()).is(support)) {
                put(pos, fan.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
            }
        }
    }
}

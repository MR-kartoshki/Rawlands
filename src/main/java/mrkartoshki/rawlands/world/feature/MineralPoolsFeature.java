package mrkartoshki.rawlands.world.feature;

import com.mojang.serialization.MapCodec;
import mrkartoshki.rawlands.block.ExpansionBlocks;
import mrkartoshki.rawlands.block.ModBlocks;
import mrkartoshki.rawlands.world.Geology;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record MineralPoolsFeature(Kind kind) implements Feature {
    public static final MapCodec<MineralPoolsFeature> CODEC = StringRepresentable.fromEnum(Kind::values)
        .fieldOf("kind").xmap(MineralPoolsFeature::new, MineralPoolsFeature::kind);

    @Override
    public MapCodec<MineralPoolsFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        return switch (kind) {
            case TERRACES -> terraces(level, origin, random);
            case BASIN -> surfaceLake(level, origin, random);
            case CAVERN -> cavernLake(level, origin, random);
        };
    }

    private boolean terraces(WorldGenLevel level, BlockPos origin, RandomSource random) {
        if (origin.getY() < 89 || origin.getY() > 166) return false;
        Direction downhill = downhill(level, origin);
        if (downhill == null) return false;

        long seed = random.nextLong();
        int steps = 2 + random.nextInt(4);
        List<Pool> pools = new ArrayList<>();
        BlockPos center = origin.immutable();
        int lastRim = origin.getY() + 1;
        for (int i = 0; i < steps; i++) {
            if (!FeatureBounds.canWrite(level, center)) break;
            int a = 3 + random.nextInt(3);
            int b = 3 + random.nextInt(2);
            int rim = i == 0 ? lastRim : Math.min(lastRim - 1, height(level, center) + 1);
            if (rim < lastRim - 6 || rim < 65) break;
            int depth = 1 + random.nextInt(2);
            long shapeSeed = seed ^ (i * 193L);
            Pool pool = plan(level, center.atY(rim), a, b, depth, shapeSeed, false);
            if (pool == null) {
                a = Math.max(2, a - 1);
                b = Math.max(2, b - 1);
                pool = plan(level, center.atY(rim), a, b, 1, shapeSeed, false);
            }
            if (pool == null) break;
            pools.add(pool);
            center = center.relative(downhill, (downhill.getAxis() == Direction.Axis.X ? a : b) + 5)
                .relative(downhill.getClockWise(), random.nextInt(3) - 1);
            lastRim = rim;
        }
        if (pools.size() < 2) return false;

        // Lay lower rims first so they can act as foundations beside the higher pools.
        for (int i = pools.size() - 1; i >= 0; i--) {
            fill(level, pools.get(i), seed + i);
        }
        return true;
    }

    private boolean surfaceLake(WorldGenLevel level, BlockPos origin, RandomSource random) {
        if (origin.getY() < 64 || origin.getY() > 81) return false;
        int size = 8 + random.nextInt(12);
        long seed = random.nextLong();
        Pool pool = plan(level, origin, size, Math.max(7, size - random.nextInt(5)), 1 + random.nextInt(3), seed, false);
        if (pool == null && size > 10) pool = plan(level, origin, 9, 7, 1, seed, false);
        if (pool == null) return false;
        fill(level, pool, random.nextLong());
        return true;
    }

    private boolean cavernLake(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockPos floor = origin;
        int steps = 0;
        while (steps++ < 15 && level.getBlockState(floor.below()).isAir()) floor = floor.below();
        if (!level.getBlockState(floor).isAir() || !natural(level.getBlockState(floor.below()))) return false;
        int size = random.nextInt(6) == 0 ? 8 + random.nextInt(7) : 3 + random.nextInt(5);
        long seed = random.nextLong();
        Pool pool = plan(level, floor, size, Math.max(3, size - random.nextInt(4)), 1 + random.nextInt(2), seed, true);
        if (pool == null && size > 3) pool = plan(level, floor, Math.max(3, size / 2), 3, 1, seed, true);
        if (pool == null) return false;
        fill(level, pool, random.nextLong());
        return true;
    }

    private Pool plan(WorldGenLevel level, BlockPos center, int rx, int rz, int depth, long seed, boolean cave) {
        int padX = rx + rx / 3 + 2;
        int padZ = rz + rz / 3 + 2;
        if (!FeatureBounds.canWrite(level, center.offset(-padX, -depth - 4, -padZ))
            || !FeatureBounds.canWrite(level, center.offset(padX, 2, padZ))) return null;

        Set<BlockPos> basin = new HashSet<>();
        for (int dz = -padZ; dz <= padZ; dz++) {
            for (int dx = -padX; dx <= padX; dx++) {
                double distance = Mth.square(dx / (double) rx) + Mth.square(dz / (double) rz);
                double edge = 1 + 0.30 * Geology.noise(seed, (center.getX() + dx) / 4.3, (center.getZ() + dz) / 4.3);
                if (distance < edge) basin.add(center.offset(dx, 0, dz));
            }
        }
        Set<BlockPos> rim = new HashSet<>();
        for (BlockPos cell : basin) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos border = cell.relative(side);
                if (!basin.contains(border)) rim.add(border);
            }
        }
        int foundations = switch (kind) { case TERRACES -> 7; case CAVERN -> 4; case BASIN -> 2; };
        for (BlockPos pos : basin) {
            if (!supports(level, pos, depth, foundations, cave)) return null;
        }
        for (BlockPos pos : rim) {
            if (!supports(level, pos, depth, foundations, cave)) return null;
        }
        return new Pool(basin, rim, depth, foundations);
    }

    private static boolean supports(WorldGenLevel level, BlockPos pos, int depth, int foundations, boolean cave) {
        if (cave && !level.getBlockState(pos.above()).isAir()) return false;
        if (!cave && Math.abs(height(level, pos) - pos.getY()) > foundations) return false;
        boolean supported = false;
        for (int dy = 1; dy >= -depth - foundations; dy--) {
            BlockState state = level.getBlockState(pos.above(dy));
            if (dy <= -depth - 1 && natural(state)) supported = true;
            if (dy >= -depth - 1 && !state.isAir() && !natural(state)) return false;
        }
        return supported;
    }

    private void fill(WorldGenLevel level, Pool pool, long seed) {
        boolean travertine = kind == Kind.TERRACES;
        Block rim = travertine ? ExpansionBlocks.TRAVERTINE : ExpansionBlocks.BRINE_CRUST;
        Block floor = travertine ? ExpansionBlocks.CALCITE_CRUST : ModBlocks.FINE_SALT;
        Block foot = travertine ? ExpansionBlocks.MOSSY_LIMESTONE : ExpansionBlocks.LAYERED_SALT;
        for (BlockPos pos : pool.rim) {
            for (int dy = -pool.depth - 1; dy <= 0; dy++) {
                Block block = dy == 0 ? rim : foot;
                setBlock(level, pos.above(dy), block.defaultBlockState());
            }
            shoreSupport(level, pos.below(pool.depth + 1), pool.foundations, foot);
            if (travertine && Geology.unit(seed, pos.getX(), pos.getZ()) < 0.14 &&
                level.getBlockState(pos.above()).isAir() && ExpansionBlocks.STONECROP.defaultBlockState().canSurvive(level, pos.above())) {
                setBlock(level, pos.above(), ExpansionBlocks.STONECROP.defaultBlockState());
            }
        }
        for (BlockPos pos : pool.basin) {
            BlockPos bed = pos.below(pool.depth + 1);
            boolean pink = switch (kind) {
                case TERRACES -> false;
                case BASIN -> Geology.noise(seed, pos.getX() / 8.0, pos.getZ() / 8.0) > 0.14;
                case CAVERN -> Geology.unit(seed, pos.getX(), pos.getZ()) >= 0.86;
            };
            Block floorBlock = pink ? ExpansionBlocks.PINK_SALT : floor;
            setBlock(level, bed, floorBlock.defaultBlockState());
            shoreSupport(level, bed, pool.foundations, foot);
            if (natural(level.getBlockState(pos))) setBlock(level, pos, Blocks.AIR.defaultBlockState());
            for (int dy = 1; dy <= pool.depth; dy++) {
                setBlock(level, pos.below(dy), Blocks.WATER.defaultBlockState());
            }
        }
    }

    private void shoreSupport(WorldGenLevel level, BlockPos bed, int limit, Block foot) {
        for (int i = 1; i <= limit && level.getBlockState(bed.below(i)).isAir(); i++) {
            setBlock(level, bed.below(i), foot.defaultBlockState());
        }
    }

    private static Direction downhill(WorldGenLevel level, BlockPos pos) {
        int lowest = pos.getY() - 2;
        Direction best = null;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos sample = pos.relative(side, 7);
            int next = height(level, sample);
            if (next < lowest && next >= pos.getY() - 13) {
                best = side;
                lowest = next;
            }
        }
        return best;
    }

    private static int height(WorldGenLevel level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, pos.getX(), pos.getZ());
    }

    private static boolean natural(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(ExpansionBlocks.ROCK_GROWTH)
            || state.is(ModBlocks.SALT_BLOCK) || state.is(ModBlocks.COARSE_SALT) || state.is(ModBlocks.FINE_SALT)
            || state.is(ExpansionBlocks.PINK_SALT) || state.is(ExpansionBlocks.LAYERED_SALT)
            || state.is(ExpansionBlocks.HALITE) || state.is(ExpansionBlocks.BRINE_CRUST)
            || state.is(ExpansionBlocks.SALT_DRIPSTONE_BLOCK);
    }

    private record Pool(Set<BlockPos> basin, Set<BlockPos> rim, int depth, int foundations) {}

    public enum Kind implements StringRepresentable {
        TERRACES("terraces"), BASIN("basin"), CAVERN("cavern");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}

package mrkartoshki.rawlands.world.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import mrkartoshki.rawlands.block.ExpansionBlocks;
import mrkartoshki.rawlands.block.ModBlocks;
import mrkartoshki.rawlands.world.Geology;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

public record MineralFormationsFeature(boolean salt) implements Feature {
    public static final MapCodec<MineralFormationsFeature> CODEC = Codec.BOOL.fieldOf("salt")
        .xmap(MineralFormationsFeature::new, MineralFormationsFeature::salt);

    @Override
    public MapCodec<MineralFormationsFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos cavity = salt ? origin : belowSurface(level, origin);
        if (cavity == null || !open(level.getBlockState(cavity))) return false;

        int height = roomHeight(level, cavity);
        if (height >= 12 && random.nextInt(salt ? 11 : 17) == 0 && generateColumn(level, cavity, random)) {
            if (salt) crystalColony(level, cavity, random, 28);
            return true;
        }

        boolean placed = false;
        int formations = salt ? 9 : 6;
        for (int i = 0; i < formations; i++) {
            BlockPos center = i == 0 ? cavity : cavity.offset(random.nextInt(13) - 6, 0, random.nextInt(13) - 6);
            if (!FeatureBounds.canWrite(level, center) || !open(level.getBlockState(center))) continue;
            BlockPos floor = wall(level, center, Direction.DOWN, 26);
            BlockPos roof = wall(level, center, Direction.UP, 26);
            if (floor != null || roof != null) {
                placed |= growSpeleothems(level, random, floor, roof);
            }
        }
        if (salt) placed |= crystalColony(level, cavity, random, 42);
        return placed;
    }

    private boolean growSpeleothems(WorldGenLevel level, RandomSource random, BlockPos floor, BlockPos roof) {
        int openHeight = floor != null && roof != null ? roof.getY() - floor.getY() - 1 : 12;
        if (openHeight < 2) return false;
        boolean merge = openHeight >= 3 && openHeight <= 8 && floor != null && roof != null &&
            natural(level.getBlockState(floor)) && natural(level.getBlockState(roof)) && random.nextInt(5) == 0;
        int limit = Math.min(7, openHeight - 1);
        int down = roof == null ? 0 : 1 + random.nextInt(Math.max(1, Math.min(limit, openHeight / 2 + 1)));
        int up = floor == null ? 0 : 1 + random.nextInt(Math.max(1, Math.min(limit, openHeight - down)));
        if (merge) {
            down = openHeight / 2;
            up = openHeight - down;
        } else if (up + down >= openHeight && up + down > 1) {
            if (down > up) down--; else up--;
        }
        boolean placed = false;
        if (down > 0) placed = speleothem(level, roof, Direction.DOWN, down, merge);
        if (up > 0) placed |= speleothem(level, floor, Direction.UP, up, merge);
        return placed;
    }

    private boolean speleothem(WorldGenLevel level, BlockPos support, Direction tip, int length, boolean merged) {
        BlockState host = level.getBlockState(support);
        if (!natural(host)) return false;
        BlockPos first = support.relative(tip);
        for (int i = 0; i < length; i++) {
            BlockPos pos = first.relative(tip, i);
            if (!FeatureBounds.canWrite(level, pos) || !open(level.getBlockState(pos))) return false;
        }

        Block material = salt ? ExpansionBlocks.SALT_DRIPSTONE_BLOCK : ExpansionBlocks.LIMESTONE_DRIPSTONE_BLOCK;
        Block pointed = salt ? ExpansionBlocks.POINTED_SALT : ExpansionBlocks.POINTED_LIMESTONE;
        setBlock(level, support, material.defaultBlockState());
        for (int i = 0; i < length; i++) {
            BlockPos pos = first.relative(tip, i);
            SpeleothemThickness thickness;
            if (i == length - 1) thickness = merged ? SpeleothemThickness.TIP_MERGE : SpeleothemThickness.TIP;
            else if (i == length - 2) thickness = SpeleothemThickness.FRUSTUM;
            else if (i == 0) thickness = SpeleothemThickness.BASE;
            else thickness = SpeleothemThickness.MIDDLE;
            level.setBlock(pos, pointed.defaultBlockState().setValue(SpeleothemBlock.TIP_DIRECTION, tip)
                .setValue(SpeleothemBlock.THICKNESS, thickness)
                .setValue(SpeleothemBlock.WATERLOGGED, level.getFluidState(pos).is(FluidTags.WATER)), Block.UPDATE_KNOWN_SHAPE);
        }
        return true;
    }

    private boolean generateColumn(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockPos floor = wall(level, origin, Direction.DOWN, 28);
        BlockPos roof = wall(level, origin, Direction.UP, 28);
        if (roof == null || floor == null) return false;
        int height = roof.getY() - floor.getY() - 1;
        if (height < 10 || height > 39 || !natural(level.getBlockState(floor)) || !natural(level.getBlockState(roof))) return false;

        double radius = Math.clamp(height / 6.0 + random.nextDouble(), 2.4, salt ? 6.5 : 4.7);
        int bound = Mth.ceil(radius + 2.5);
        if (!FeatureBounds.canWrite(level, floor.offset(-bound, 0, -bound))
            || !FeatureBounds.canWrite(level, roof.offset(bound, 0, bound))) return false;

        Block stone = salt ? ExpansionBlocks.SALT_DRIPSTONE_BLOCK : ExpansionBlocks.LIMESTONE_DRIPSTONE_BLOCK;
        Block layers = salt ? ExpansionBlocks.LAYERED_SALT : ExpansionBlocks.LAYERED_LIMESTONE;
        long seed = random.nextLong();
        int broadEnds = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(floor.relative(side)).isSolid() && level.getBlockState(roof.relative(side)).isSolid()) broadEnds++;
        }
        if (broadEnds < 3) return false;

        var pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int dy = 1; dy <= height; dy++) {
            double t = (dy - 1.0) / (height - 1.0);
            double crossSection = radius * (0.32 + 0.68 * Math.pow(Math.abs(2 * t - 1), 1.5));
            double leanX = 1.35 * Math.sin(Math.PI * t);
            double leanZ = 0.9 * Math.sin(2 * Math.PI * t);
            int y = floor.getY() + dy;
            for (int dz = -bound; dz <= bound; dz++) {
                for (int dx = -bound; dx <= bound; dx++) {
                    int x = origin.getX() + dx;
                    int z = origin.getZ() + dz;
                    double radiusAt = Math.max(1.65, crossSection + 0.82 * Geology.noise(seed, x / 3.6, y / 4.0, z / 3.6));
                    if (Mth.square(dx - leanX) + Mth.square(dz - leanZ) > radiusAt * radiusAt) continue;
                    pos.set(x, y, z);
                    if (!open(level.getBlockState(pos))) continue;
                    int strata = Math.floorMod(y + Mth.floor(3 * Geology.noise(seed, x / 9.0, z / 9.0)), 9);
                    Block material = strata < 3 ? layers : stone;
                    if (salt && strata >= 7 && Geology.noise(seed ^ 13L, x / 7.0, z / 7.0) > 0.16) material = ExpansionBlocks.HALITE;
                    setBlock(level, pos, material.defaultBlockState());
                    placed = true;
                }
            }
        }
        return placed;
    }

    private boolean crystalColony(WorldGenLevel level, BlockPos center, RandomSource random, int attempts) {
        boolean placed = false;
        var pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < attempts; i++) {
            pos.setWithOffset(center, random.nextInt(19) - 9, random.nextInt(17) - 8, random.nextInt(19) - 9);
            if (!FeatureBounds.canWrite(level, pos) || !open(level.getBlockState(pos))) continue;
            Direction face = switch (i % 4) {
                case 0 -> Direction.UP;
                case 1 -> Direction.DOWN;
                default -> Direction.Plane.HORIZONTAL.getRandomDirection(random);
            };
            Direction inward = face.getOpposite();
            BlockState host = null;
            for (int step = 0; step <= 7; step++) {
                BlockPos next = pos.relative(inward);
                if (!FeatureBounds.canWrite(level, next)) break;
                BlockState neighbor = level.getBlockState(next);
                if (!open(neighbor)) {
                    host = neighbor;
                    break;
                }
                pos.move(inward);
            }
            if (host == null || !saltStone(host)) continue;
            boolean vein = host.is(ExpansionBlocks.HALITE);
            if (!vein && random.nextInt(3) != 0) continue;
            int roll = random.nextInt(8);
            Block cluster = roll < 1 || (vein && roll < 3) ? ExpansionBlocks.LARGE_SALT_CLUSTER
                : roll < 4 ? ExpansionBlocks.MEDIUM_SALT_CLUSTER : ExpansionBlocks.SMALL_SALT_CLUSTER;
            BlockState crystal = cluster.defaultBlockState().setValue(AmethystClusterBlock.FACING, face)
                .setValue(AmethystClusterBlock.WATERLOGGED, level.getFluidState(pos).is(FluidTags.WATER));
            if (crystal.canSurvive(level, pos)) {
                setBlock(level, pos, crystal);
                placed = true;
            }
        }
        return placed;
    }

    private static BlockPos belowSurface(WorldGenLevel level, BlockPos origin) {
        var pos = origin.below(7).mutable();
        for (int i = 0; i < 53 && pos.getY() > level.getMinY() + 4; i++) {
            if (level.getBlockState(pos).isAir() && open(level.getBlockState(pos.below()))
                && natural(level.getBlockState(pos.above()))) return pos.immutable();
            pos.move(Direction.DOWN);
        }
        return null;
    }

    private static int roomHeight(WorldGenLevel level, BlockPos center) {
        BlockPos floor = wall(level, center, Direction.DOWN, 26);
        BlockPos roof = wall(level, center, Direction.UP, 26);
        return floor != null && roof != null ? roof.getY() - floor.getY() - 1 : 0;
    }

    private static BlockPos wall(WorldGenLevel level, BlockPos center, Direction direction, int limit) {
        var pos = center.mutable();
        for (int step = 1; step <= limit; step++) {
            pos.move(direction);
            if (level.isOutsideBuildHeight(pos)) return null;
            BlockState state = level.getBlockState(pos);
            if (!open(state)) return state.isSolid() ? pos.immutable() : null;
        }
        return null;
    }

    private static boolean open(BlockState state) {
        return state.isAir() || state.is(net.minecraft.world.level.block.Blocks.WATER);
    }

    private static boolean natural(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(ExpansionBlocks.ROCK_GROWTH)
            || state.is(ExpansionBlocks.LIMESTONE_DRIPSTONE_BLOCK) || saltStone(state);
    }

    private static boolean saltStone(BlockState state) {
        return state.is(ExpansionBlocks.HALITE) || state.is(ExpansionBlocks.LAYERED_SALT) || state.is(ExpansionBlocks.PINK_SALT)
            || state.is(ExpansionBlocks.SALT_DRIPSTONE_BLOCK) || state.is(ModBlocks.SALT_BLOCK);
    }
}

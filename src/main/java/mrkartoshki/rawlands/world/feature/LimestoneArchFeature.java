package mrkartoshki.rawlands.world.feature;

import com.mojang.serialization.MapCodec;
import mrkartoshki.rawlands.block.ExpansionBlocks;
import mrkartoshki.rawlands.world.Geology;
import mrkartoshki.rawlands.world.biome.ModBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

public final class LimestoneArchFeature implements Feature {
    public static final MapCodec<LimestoneArchFeature> CODEC = MapCodec.unit(LimestoneArchFeature::new);

    @Override
    public MapCodec<LimestoneArchFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (origin.getY() < 83 || origin.getY() > 198) return false;
        for (int attempt = 0; attempt < 3; attempt++) {
            if (tryArch(level, random, origin)) return true;
        }
        return false;
    }

    private boolean tryArch(WorldGenLevel level, RandomSource random, BlockPos origin) {
        double angle = random.nextDouble() * Math.PI;
        double ux = Math.cos(angle);
        double uz = Math.sin(angle);
        double width = 12 + random.nextInt(13);
        double rise = 7 + random.nextInt(8);
        double thickness = 1.8 + random.nextDouble() * 1.5;
        long seed = random.nextLong();
        boolean doubleArch = width >= 19 && random.nextInt(9) == 0;
        Set<BlockPos> rock = new HashSet<>();
        if (doubleArch) {
            if (!span(level, origin, -width * 0.65, 0, ux, uz, rise * 0.83, thickness, seed, rock) ||
                !span(level, origin, 0, width * 0.51, ux, uz, rise, thickness, seed ^ 73L, rock)) {
                return false;
            }
        } else if (!span(level, origin, -width * 0.5, width * 0.5, ux, uz, rise, thickness, seed, rock)) {
            return false;
        }
        if (rock.isEmpty()) return false;
        for (BlockPos pos : rock) {
            int band = Math.floorMod(pos.getY() + (int) (4 * Geology.noise(seed, pos.getX() / 20.0, pos.getZ() / 20.0)), 15);
            BlockState stone = (band < 4 ? ExpansionBlocks.WEATHERED_LIMESTONE
                : band < 10 ? ExpansionBlocks.LAYERED_LIMESTONE : ExpansionBlocks.LIMESTONE).defaultBlockState();
            setBlock(level, pos, stone);
        }
        return true;
    }

    private static boolean span(WorldGenLevel level, BlockPos origin, double start, double end,
                               double ux, double uz, double rise, double thickness, long seed, Set<BlockPos> result) {
        BlockPos a = project(origin, start, 0, ux, uz);
        BlockPos b = project(origin, end, 0, ux, uz);
        if (!FeatureBounds.canWrite(level, a) || !FeatureBounds.canWrite(level, b)) return false;
        int ya = height(level, a);
        int yb = height(level, b);
        if (Math.min(ya, yb) < 80 || Math.abs(ya - yb) > 12) return false;
        BlockPos footA = a.atY(ya);
        BlockPos footB = b.atY(yb);
        if (!grounded(level, footA) || !grounded(level, footB)) return false;

        int pad = Mth.ceil(thickness + 4);
        int minX = Math.min(a.getX(), b.getX()) - pad;
        int maxX = Math.max(a.getX(), b.getX()) + pad;
        int minZ = Math.min(a.getZ(), b.getZ()) - pad;
        int maxZ = Math.max(a.getZ(), b.getZ()) + pad;
        int minY = Math.min(ya, yb) - 5;
        int maxY = Math.max(ya, yb) + Mth.ceil(rise + thickness + 3);
        if (!FeatureBounds.canWrite(level, new BlockPos(minX, minY, minZ))
            || !FeatureBounds.canWrite(level, new BlockPos(maxX, maxY, maxZ))) return false;

        Set<BlockPos> solid = new HashSet<>();
        double width = end - start;
        var pos = new BlockPos.MutableBlockPos();
        for (int z = minZ; z <= maxZ; z++) {
            for (int x = minX; x <= maxX; x++) {
                double dx = x - origin.getX();
                double dz = z - origin.getZ();
                double along = dx * ux + dz * uz;
                double u = Math.clamp((along - start) / width, 0.0, 1.0);
                double excess = along - Mth.lerp(u, start, end);
                double t = 2 * u - 1;
                double vault = Math.pow(Math.sin(Math.PI * u), 0.72);
                double crown = Mth.lerp(u, ya, yb) - 0.5 + rise * vault;
                double rock = thickness * (1 + 0.28 * t + 0.36 * (1 - vault));
                double cross = dz * ux - dx * uz - 2.2 * (1 - t * t) * (t + 0.48);
                double horizontal = Mth.square(excess / rock) + Mth.square(cross / (rock + 0.6));
                double pierBase = u < 0.5 ? ya : yb;
                double fromFoot = Math.min(Math.abs(along - start), Math.abs(along - end));
                double pierRadius = thickness + 0.6;
                double pier = Mth.square(fromFoot / pierRadius) + Mth.square(cross / (pierRadius + 0.4));
                if (horizontal > 1.21 && pier > 1.21) continue;
                int low = pier < 1.21 ? (int) pierBase - 3 : Mth.floor(crown - rock - 2);
                for (int y = Math.max(minY, low); y <= Math.min(maxY, crown + rock + 2); y++) {
                    double erosion = 0.19 * Geology.noise(seed, x / 3.9, y / 3.4, z / 3.9);
                    boolean inPier = y <= pierBase + 0.43 * rise && pier < 1 + erosion;
                    if (!inPier && horizontal + Mth.square((y - crown) / rock) > 1 + erosion) continue;
                    pos.set(x, y, z);
                    if (level.getBlockState(pos).isAir()) solid.add(pos.immutable());
                }
            }
        }

        if (!solid.contains(footA) || !solid.contains(footB)) return false;
        var connected = new HashSet<BlockPos>();
        var queue = new ArrayDeque<BlockPos>();
        connected.add(footA);
        queue.add(footA);
        while (!queue.isEmpty()) {
            BlockPos point = queue.removeFirst();
            for (Direction side : Direction.values()) {
                BlockPos next = point.relative(side);
                if (solid.contains(next) && connected.add(next)) queue.add(next);
            }
        }
        if (!connected.contains(footB)) return false;

        if (!traversable(level, origin, (start + end) * 0.5, ux, uz, connected)) return false;
        result.addAll(connected);
        return true;
    }

    private static boolean traversable(WorldGenLevel level, BlockPos origin, double middle, double ux, double uz,
                                       Set<BlockPos> rock) {
        Set<BlockPos> approaches = Set.of();
        for (int across = -6; across <= 6; across++) {
            Set<BlockPos> next = new HashSet<>();
            for (int shift = -3; shift <= 3; shift++) {
                BlockPos ground = project(origin, middle + shift, across, ux, uz);
                int y = height(level, ground);
                BlockPos foot = ground.atY(y);
                if (!level.getBlockState(foot.below()).isSolid() || rock.contains(foot) || rock.contains(foot.above())
                    || !level.getBlockState(foot).isAir() || !level.getBlockState(foot.above()).isAir()) continue;
                if (across == -6 || connects(approaches, foot)) {
                    next.add(foot);
                }
            }
            if (next.isEmpty()) return false;
            approaches = next;
        }
        return true;
    }

    private static boolean connects(Set<BlockPos> approaches, BlockPos foot) {
        for (BlockPos prev : approaches) {
            if (Math.abs(prev.getX() - foot.getX()) <= 1 && Math.abs(prev.getZ() - foot.getZ()) <= 1
                && Math.abs(prev.getY() - foot.getY()) <= 1) return true;
        }
        return false;
    }

    private static boolean grounded(WorldGenLevel level, BlockPos foot) {
        return FeatureBounds.canWrite(level, foot) && level.getBiome(foot).is(ModBiomes.KARST_HIGHLANDS)
            && level.getBlockState(foot.below()).isSolid() && level.getBlockState(foot).isAir();
    }

    private static int height(WorldGenLevel level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, pos.getX(), pos.getZ());
    }

    private static BlockPos project(BlockPos origin, double along, double cross, double ux, double uz) {
        return origin.offset((int) Math.round(along * ux - cross * uz), 0, (int) Math.round(along * uz + cross * ux));
    }
}

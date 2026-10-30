package mrkartoshki.rawlands.world.feature;

import com.mojang.serialization.MapCodec;
import mrkartoshki.rawlands.block.ExpansionBlocks;
import mrkartoshki.rawlands.block.ModBlocks;
import mrkartoshki.rawlands.world.Geology;
import mrkartoshki.rawlands.world.biome.ModBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.util.ArrayList;
import java.util.List;

public final class SaltCollapseFeature implements Feature {
    public static final MapCodec<SaltCollapseFeature> CODEC = MapCodec.unit(SaltCollapseFeature::new);

    @Override
    public MapCodec<SaltCollapseFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int opening = -1;
        for (int depth = 8; depth <= 27; depth++) {
            BlockPos p = origin.below(depth);
            if (level.getBlockState(p).isAir() && level.getBlockState(p.below()).isAir()
                && level.getBiome(p).is(ModBiomes.SALT_CAVERNS)) {
                opening = depth;
                break;
            }
        }
        if (opening < 0 || !FeatureBounds.canWrite(level, origin.offset(-6, -opening, -6))
            || !FeatureBounds.canWrite(level, origin.offset(6, 1, 6))) return false;

        List<BlockPos> collapse = new ArrayList<>();
        long seed = random.nextLong();
        for (int dz = -6; dz <= 6; dz++) {
            for (int dx = -6; dx <= 6; dx++) {
                double curve = Math.hypot(dx, dz) / (5 + Geology.noise(seed, dx / 3.0, dz / 3.0));
                if (curve >= 1) continue;
                int depth = Mth.ceil(opening * (1 - curve) * (1 - 0.36 * curve));
                for (int dy = 1; dy <= depth; dy++) {
                    BlockPos p = origin.offset(dx, -dy, dz);
                    BlockState state = level.getBlockState(p);
                    if (state.isAir()) continue;
                    if (!openable(state)) return false;
                    collapse.add(p);
                }
            }
        }
        if (collapse.isEmpty()) return false;
        for (BlockPos p : collapse) setBlock(level, p, Blocks.AIR.defaultBlockState());
        return true;
    }

    private static boolean openable(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(ModBlocks.SALT_BLOCK) ||
            state.is(ModBlocks.COARSE_SALT) || state.is(ModBlocks.FINE_SALT) ||
            state.is(ExpansionBlocks.LAYERED_SALT) || state.is(ExpansionBlocks.PINK_SALT) ||
            state.is(ExpansionBlocks.BRINE_CRUST) || state.is(ExpansionBlocks.HALITE) ||
            state.is(ExpansionBlocks.SALT_DRIPSTONE_BLOCK);
    }
}

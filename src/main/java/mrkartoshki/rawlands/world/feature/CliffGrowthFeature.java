package mrkartoshki.rawlands.world.feature;

import com.mojang.serialization.MapCodec;
import mrkartoshki.rawlands.block.ExpansionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

public final class CliffGrowthFeature implements Feature {
    public static final MapCodec<CliffGrowthFeature> CODEC = MapCodec.unit(CliffGrowthFeature::new);

    @Override
    public MapCodec<CliffGrowthFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        boolean placed = false;
        var pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 18; i++) {
            pos.setWithOffset(origin, random.nextInt(13) - 6, random.nextInt(10) - 8, random.nextInt(13) - 6);
            if (!FeatureBounds.canWrite(level, pos) || !level.getBlockState(pos).isAir()) continue;
            Direction support = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos wall = pos.relative(support);
            if (!FeatureBounds.canWrite(level, wall) || !level.getBlockState(wall).is(ExpansionBlocks.ROCK_GROWTH)) continue;

            if (random.nextInt(3) == 0) {
                BlockState vine = ExpansionBlocks.CLIFF_VINES.defaultBlockState()
                    .setValue(VineBlock.getPropertyForFace(support), true);
                int length = 2 + random.nextInt(5);
                for (int step = 0; step < length && level.getBlockState(pos).isAir() && vine.canSurvive(level, pos); step++) {
                    setBlock(level, pos, vine);
                    placed = true;
                    pos.move(Direction.DOWN);
                }
            } else {
                MultifaceBlock lichen = (MultifaceBlock) ExpansionBlocks.PALE_LICHEN;
                BlockState attached = lichen.getStateForPlacement(lichen.defaultBlockState(), level, pos, support);
                if (attached != null) {
                    setBlock(level, pos, attached);
                    placed = true;
                }
            }
        }
        return placed;
    }
}

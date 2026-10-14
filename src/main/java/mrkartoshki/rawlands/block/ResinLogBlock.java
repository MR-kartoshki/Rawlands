package mrkartoshki.rawlands.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

final class ResinLogBlock extends RotatedPillarBlock {
    ResinLogBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(48) != 0) return;
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos target = pos.relative(side);
        if (!level.hasChunkAt(target) || !level.isEmptyBlock(target)) return;
        int clumps = 0;
        var probe = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= 1; dy++) {
            for (Direction face : Direction.Plane.HORIZONTAL) {
                probe.setWithOffset(pos, face.getStepX(), dy, face.getStepZ());
                if (level.hasChunkAt(probe) && level.getBlockState(probe).is(ExpansionBlocks.DRAGONBLOOD_RESIN_CLUMP)) {
                    clumps++;
                }
            }
        }
        if (clumps >= 2) return;
        MultifaceBlock clump = (MultifaceBlock) ExpansionBlocks.DRAGONBLOOD_RESIN_CLUMP;
        BlockState attached = clump.getStateForPlacement(clump.defaultBlockState(), level, target, side.getOpposite());
        if (attached != null) {
            level.setBlock(target, attached, UPDATE_ALL);
        }
    }
}

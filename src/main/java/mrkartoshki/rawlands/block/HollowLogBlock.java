package mrkartoshki.rawlands.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class HollowLogBlock extends RotatedPillarBlock {
    private static final VoxelShape X = Shapes.or(box(0, 0, 0, 16, 16, 2), box(0, 0, 14, 16, 16, 16),
        box(0, 0, 2, 16, 2, 14), box(0, 14, 2, 16, 16, 14));
    private static final VoxelShape Y = Shapes.or(box(0, 0, 0, 2, 16, 16), box(14, 0, 0, 16, 16, 16),
        box(2, 0, 0, 14, 16, 2), box(2, 0, 14, 14, 16, 16));
    private static final VoxelShape Z = Shapes.or(box(0, 0, 0, 16, 2, 16), box(0, 14, 0, 16, 16, 16),
        box(0, 2, 0, 2, 14, 16), box(14, 2, 0, 16, 14, 16));

    public HollowLogBlock(Properties properties) {
        super(properties);
    }
    private static VoxelShape shell(BlockState state) {
        return switch (state.getValue(AXIS)) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shell(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shell(state);
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return shell(state);
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shell(state);
    }
}

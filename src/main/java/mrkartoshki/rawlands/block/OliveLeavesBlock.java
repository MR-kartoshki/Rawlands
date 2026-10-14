package mrkartoshki.rawlands.block;

import mrkartoshki.rawlands.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

final class OliveLeavesBlock extends TintedParticleLeavesBlock {
    private final Stage stage;

    OliveLeavesBlock(Stage stage, Properties properties) {
        super(0.01f, properties);
        this.stage = stage;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return stage != Stage.FRUITING || super.isRandomlyTicking(state);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (decaying(state)) {
            super.randomTick(state, level, pos, random);
            return;
        }
        if (stage == Stage.FRUITING || state.getValue(DISTANCE) == DECAY_DISTANCE ||
                state.getValue(WATERLOGGED) || random.nextInt(64) != 0 || !level.isBrightOutside()) {
            return;
        }
        BlockState next = stage == Stage.NORMAL
            ? ModBlocks.FLOWERING_OLIVE_LEAVES.defaultBlockState()
            : ModBlocks.FRUITING_OLIVE_LEAVES.defaultBlockState();
        level.setBlock(pos, copyState(state, next), UPDATE_ALL);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (stage != Stage.FRUITING) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            popResourceFromFace(serverLevel, pos, hit.getDirection(), new ItemStack(ModItems.OLIVE, 1 + serverLevel.getRandom().nextInt(2)));
            serverLevel.setBlock(pos, copyState(state, ModBlocks.OLIVE_LEAVES.defaultBlockState()), UPDATE_ALL);
        }
        return InteractionResult.SUCCESS;
    }

    private static BlockState copyState(BlockState from, BlockState to) {
        return to.setValue(DISTANCE, from.getValue(DISTANCE))
            .setValue(PERSISTENT, from.getValue(PERSISTENT))
            .setValue(WATERLOGGED, from.getValue(WATERLOGGED));
    }

    enum Stage { NORMAL, FLOWERING, FRUITING }
}

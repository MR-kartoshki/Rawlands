package mrkartoshki.rawlands.mixin;

import mrkartoshki.rawlands.block.AbyssalBlocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class TallTubeWormStateMixin {
    @Inject(method = "hasBlockEntity", at = @At("RETURN"), cancellable = true)
    private void rawlands$onlyLowerColonyOwnsRenderer(CallbackInfoReturnable<Boolean> result) {
        BlockState state = (BlockState) (Object) this;
        if (result.getReturnValue() && state.getBlock() instanceof AbyssalBlocks.TallTubeWormColonyBlock
            && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            result.setReturnValue(false);
        }
    }
}

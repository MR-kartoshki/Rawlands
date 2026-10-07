package mrkartoshki.rawlands.mixin;

import mrkartoshki.rawlands.Rawlands;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockTransformer.class)
abstract class AxeTransformerMixin {
    @Unique
    private static final ResourceKey<BlockTransformer> RAWLANDS_AXE = ResourceKey.create(
        Registries.BLOCK_TRANSFORMER, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "axe"));

    @Inject(method = "transformBlock", at = @At("RETURN"), cancellable = true)
    private void rawlands$stripLogs(UseOnContext context, CallbackInfoReturnable<InteractionResult> result) {
        if (result.getReturnValue() != InteractionResult.PASS) {
            return;
        }
        var registry = context.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK_TRANSFORMER);
        if (registry.getValue(BlockTransformers.AXE) == (Object) this) {
            BlockTransformer transformer = registry.getValue(RAWLANDS_AXE);
            if (transformer != null) {
                result.setReturnValue(transformer.transformBlock(context));
            }
        }
    }
}

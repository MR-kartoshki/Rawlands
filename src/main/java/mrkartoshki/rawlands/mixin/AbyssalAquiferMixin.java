package mrkartoshki.rawlands.mixin;

import mrkartoshki.rawlands.world.biome.ModBiomes;
import mrkartoshki.rawlands.world.densityfunction.AbyssalTerrainFunction;
import mrkartoshki.rawlands.world.densityfunction.BiomeGateDensityFunction;
import net.minecraft.SharedConstants;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Aquifer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.level.levelgen.Aquifer$NoiseBasedAquifer")
abstract class AbyssalAquiferMixin {
    @Shadow @Final private Aquifer.FluidPicker globalFluidPicker;
    @Shadow private boolean shouldScheduleFluidUpdate;

    @Inject(method = "computeSubstance", at = @At("HEAD"), cancellable = true)
    private void rawlands$fillOceanPassages(int x, int y, int z, double density, CallbackInfoReturnable<BlockState> cir) {
        if (density != AbyssalTerrainFunction.OCEAN_WATER_DENSITY || SharedConstants.DEBUG_DISABLE_FLUID_GENERATION) return;
        BlockState ocean = globalFluidPicker.computeFluid(x, y, z).at(y);
        if (!ocean.is(Blocks.WATER)) return;
        shouldScheduleFluidUpdate = false;
        cir.setReturnValue(ocean);
    }

    @Inject(method = "computeSubstance", at = @At("RETURN"), cancellable = true)
    private void rawlands$keepTrenchCavesFlooded(int x, int y, int z, double density, CallbackInfoReturnable<BlockState> cir) {
        BlockState carved = cir.getReturnValue();
        // Both noise caves and the carving mask resolve fluids through this aquifer.
        if (y < -52 || carved == null || !carved.is(Blocks.LAVA)
            || !BiomeGateDensityFunction.isSurfaceBiome(ModBiomes.ABYSSAL_TRENCHES, x, z)) return;

        BlockState ocean = globalFluidPicker.computeFluid(x, y, z).at(y);
        if (ocean.is(Blocks.WATER)) cir.setReturnValue(ocean);
    }
}

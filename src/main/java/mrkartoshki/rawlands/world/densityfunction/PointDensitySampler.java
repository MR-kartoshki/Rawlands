package mrkartoshki.rawlands.world.densityfunction;

import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

@FunctionalInterface
interface PointDensitySampler extends DensitySampler {
    @Override
    default void sampleVolume(SamplerContext context, DensityBuffer output, DensityVolume volume) {
        DensitySampler.sampleVolumeNaive(context, output, volume, this);
    }
}

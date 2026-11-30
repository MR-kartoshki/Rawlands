package mrkartoshki.rawlands.world.densityfunction;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mrkartoshki.rawlands.world.Geology;
import net.minecraft.util.Interval;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

public record AbyssalTerrainFunction(DensityFunction base, DensityFunction mask,
                                     DensityFunction surface) implements DensityFunction {
    // The aquifer reads this reserved final density as an ocean-connected void.
    public static final float OCEAN_WATER_DENSITY = -256;

    public static final MapCodec<AbyssalTerrainFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        DensityFunction.CODEC.fieldOf("base").forGetter(AbyssalTerrainFunction::base),
        DensityFunction.CODEC.fieldOf("mask").forGetter(AbyssalTerrainFunction::mask),
        DensityFunction.CODEC.fieldOf("surface").forGetter(AbyssalTerrainFunction::surface)
    ).apply(instance, AbyssalTerrainFunction::new));

    @Override
    public DensitySampler compileSampler(CompileContext context) {
        long seed = Geology.seed(context.createRandom(Geology.REGION).forkPositional());
        return new Sampler(seed, base.compileSampler(context), mask.compileSampler(context), surface.compileSampler(context), DensityFunctions.blendAlpha().compileSampler(context),
            DensityFunctions.beardifier().compileSampler(context));
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        return new AbyssalTerrainFunction(rule.rewrite(base), rule.rewrite(mask), rule.rewrite(surface));
    }

    @Override
    public Interval range() {
        return Interval.encapsulating(base.range(), Interval.of(OCEAN_WATER_DENSITY, 1));
    }

    @Override
    public int domainAxes() {
        return ALL_AXES;
    }

    @Override
    public MapCodec<AbyssalTerrainFunction> codec() {
        return CODEC;
    }

    private record Sampler(long seed, DensitySampler base, DensitySampler mask, DensitySampler surface,
                           DensitySampler blend, DensitySampler beardifier)
        implements DensitySampler {
        @Override
        public float sampleValue(SamplerContext context, int x, int y, int z) {
            float density = base.sampleValue(context, x, y, z);
            if (y < -52 || y > 59) return density;
            Column column = column(context, x, z);
            return column == null ? density : carve(context, column, x, y, z, density);
        }

        @Override
        public void sampleVolume(SamplerContext context, DensityBuffer output, DensityVolume volume) {
            base.sampleVolume(context, output, volume);
            if (volume.maxBlockY() < -52 || volume.minBlockY() > 59) return;
            int first = Math.max(0, Mth.positiveCeilDiv(-52 - volume.minBlockY(), volume.stepBlockY()));
            int last = Math.min(volume.sizeY() - 1, Math.floorDiv(59 - volume.minBlockY(), volume.stepBlockY()));
            for (int iz = 0; iz < volume.sizeZ(); iz++) {
                for (int ix = 0; ix < volume.sizeX(); ix++) {
                    int x = volume.blockX(ix);
                    int z = volume.blockZ(iz);
                    Column column = column(context, x, z);
                    if (column == null) continue;
                    for (int iy = first; iy <= last; iy++) {
                        int index = volume.indexUnchecked(ix, iy, iz);
                        output.set(index, carve(context, column, x, volume.blockY(iy), z, output.get(index)));
                    }
                }
            }
        }

        private float carve(SamplerContext context, Column column, int x, int y, int z, float density) {
            if (column.carveAt(y) <= 0) return density;
            if (Math.abs(beardifier.sampleValue(context, x, y, z)) > 0.015f) return density;
            return OCEAN_WATER_DENSITY;
        }

        private Column column(SamplerContext context, int x, int z) {
            float weight = mask.sampleValue(context, x, 0, z);
            if (weight <= 0.02) return null;
            weight *= blend.sampleValue(context, x, 0, z);
            double seabed = surface.sampleValue(context, x, 0, z);
            if (seabed > 49) return null;

            double wx = x + 34 * Geology.noise(seed ^ 812, x / 104.0, z / 104.0);
            double wz = z + 34 * Geology.noise(seed ^ 913, x / 104.0, z / 104.0);
            double fault = Geology.noise(seed ^ 141, wx / 250, wz / 194);
            double activity = Geology.noise(seed ^ 538, x / 240.0, z / 240.0);
            double width = (0.13 + 0.045 * activity) * (fault < 0 ? 0.72 : 1.24);
            double distance = Math.abs(fault) / width;
            double edge = Geology.noise(seed ^ 22, x / 21.0, z / 21.0);
            double major = Geology.smooth((1.13 - distance + 0.16 * edge) / 0.8);
            double fork = Math.abs(fault + 0.17 * Geology.noise(seed ^ 88, wx / 76, wz / 76));
            double minor = Geology.smooth((0.045 - fork) / 0.037);
            double depth = Math.max(major * (59 + 18 * activity), minor * 22);
            double strength = Geology.smooth(weight) * Geology.smooth((activity + 0.75) / 0.52);
            double floor = Math.max(-50, seabed - depth * strength);
            if (strength < 0.18 || distance > 1.68 && depth < 1) return null;

            // Grottoes swell outside the open fault and meet it through narrower mouths.
            double pocket = Geology.noise(seed ^ 541, wx / 39, wz / 39) + 0.16 * edge;
            double cave = Math.min((pocket - 0.37) * 33, (1.67 - distance) * 24);
            cave = Math.min(cave, (distance - 0.22) * 32);
            double caveY = Math.max(-39, seabed - 28 + 7 * edge);

            // Retain a short, rounded rib across the channel, anchored in both scarps.
            double rib = Geology.noise(seed ^ 402, wx / 43, wz / 43);
            double prominence = Geology.noise(seed ^ 304, x / 91.0, z / 91.0);
            boolean arch = strength > 0.65 && prominence > 0.26 && major > 0.03 && rib > 0.50;
            double archY = seabed - 10 - 13 * Math.min(1, distance * distance) + 2.5 * edge;
            double archThickness = Math.min(4.6, (rib - 0.50) * 22);
            return new Column(seabed, floor, depth * strength, caveY, cave * strength,
                arch, archY, archThickness);
        }
    }

    private record Column(double seabed, double floor, double incision, double caveY, double caveSize,
                          boolean arch, double archY, double archThickness) {
        double carveAt(int y) {
            double carve = incision > 0.6
                ? Math.min(y - floor, Math.min(59 - y, seabed + 18 - y)) : -1;
            if (caveSize > 0 && y > -48 && y < seabed - 3) {
                carve = Math.max(carve, caveSize - Math.abs(y - caveY) * 1.35);
            }
            if (arch && carve > 0) carve = Math.min(carve, Math.abs(y - archY) - archThickness);
            return carve;
        }
    }
}

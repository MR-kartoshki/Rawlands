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
                                     DensityFunction surface, DensityFunction reefMask) implements DensityFunction {
    // The aquifer reads this reserved final density as an ocean-connected void.
    public static final float OCEAN_WATER_DENSITY = -256;

    public static final MapCodec<AbyssalTerrainFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        DensityFunction.CODEC.fieldOf("base").forGetter(AbyssalTerrainFunction::base),
        DensityFunction.CODEC.fieldOf("mask").forGetter(AbyssalTerrainFunction::mask),
        DensityFunction.CODEC.fieldOf("surface").forGetter(AbyssalTerrainFunction::surface),
        DensityFunction.CODEC.optionalFieldOf("reef_mask", DensityFunctions.zero()).forGetter(AbyssalTerrainFunction::reefMask)
    ).apply(instance, AbyssalTerrainFunction::new));

    @Override
    public DensitySampler compileSampler(CompileContext context) {
        long seed = Geology.seed(context.createRandom(Geology.REGION).forkPositional());
        return new Sampler(seed, base.compileSampler(context), mask.compileSampler(context), surface.compileSampler(context),
            reefMask.compileSampler(context), DensityFunctions.blendAlpha().compileSampler(context),
            DensityFunctions.beardifier().compileSampler(context));
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        return new AbyssalTerrainFunction(rule.rewrite(base), rule.rewrite(mask), rule.rewrite(surface), rule.rewrite(reefMask));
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
                           DensitySampler reefMask, DensitySampler blend, DensitySampler beardifier)
        implements DensitySampler {
        @Override
        public float sampleValue(SamplerContext context, int x, int y, int z) {
            float density = base.sampleValue(context, x, y, z);
            if (y < -52 || y > 59) return density;
            Column column = column(context, x, z);
            if (column != null) return carve(context, column, x, y, z, density);
            if (y < 14 || y > 55) return density;
            Reef reef = reef(context, x, z);
            return reef == null ? density : shapeReef(context, reef, x, y, z, density);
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
                    Reef reef = column == null && volume.maxBlockY() >= 14 && volume.minBlockY() <= 55
                        ? reef(context, x, z) : null;
                    if (column == null && reef == null) continue;
                    for (int iy = first; iy <= last; iy++) {
                        int index = volume.indexUnchecked(ix, iy, iz);
                        int y = volume.blockY(iy);
                        float density = output.get(index);
                        output.set(index, column != null ? carve(context, column, x, y, z, density)
                            : shapeReef(context, reef, x, y, z, density));
                    }
                }
            }
        }

        private float carve(SamplerContext context, Column column, int x, int y, int z, float density) {
            if (column.carveAt(y) <= 0) return density;
            if (Math.abs(beardifier.sampleValue(context, x, y, z)) > 0.015f) return density;
            return OCEAN_WATER_DENSITY;
        }

        private Reef reef(SamplerContext context, int x, int z) {
            double weight = reefMask.sampleValue(context, x, 0, z);
            if (weight < 0.08) return null;
            weight = Geology.smooth(weight * blend.sampleValue(context, x, 0, z));
            double seabed = surface.sampleValue(context, x, 0, z);
            if (seabed < 24 || seabed > 54) return null;
            double ridge = Geology.reef(seed, x, z);
            double bench = Geology.smooth((ridge - 0.10) / 0.36);
            double basin = Geology.smooth((-ridge - 0.08) / 0.40);
            double relief = Geology.noise(seed ^ 708, x / 31.0, z / 31.0);
            double crest = Math.min(54, seabed - 5 + weight * bench * (11 + 4 * relief));
            double channel = seabed - 6 - 7 * basin * weight;

            // Narrow cuts across the reef leave a roof where the crest is thick enough.
            double slot = Geology.noise(seed ^ 220, x / 36.0, z / 36.0);
            double throat = Geology.noise(seed ^ 704, x / 54.0, z / 54.0);
            double arch = weight > 0.74 ? Math.min((0.115 - Math.abs(slot)) * 37, (throat - 0.30) * 15) : 0;
            double pocket = weight > 0.68 ? Math.min((relief - 0.32) * 13, (0.50 - Math.abs(ridge - 0.10)) * 12) : 0;
            return new Reef(seabed, crest, channel, basin * weight, bench * weight, arch, pocket);
        }

        private float shapeReef(SamplerContext context, Reef reef, int x, int y, int z, float density) {
            if (y < 14 || y > 55 || y < reef.seabed() - 22 || y > Math.max(reef.seabed() + 5, reef.crest())) return density;
            double bed = Math.min(reef.crest() - y, y - (reef.seabed() - 22)) * reef.shelf();
            double passage = reef.arch() - Math.abs(y - (reef.seabed() - 4.5)) * 1.15;
            double grotto = reef.pocket() - Math.abs(y - (reef.seabed() - 9)) * 1.35;
            boolean flooded = reef.basin() > 0.38 && y > reef.channel()
                || reef.shelf() > 0.55 && y < reef.crest() - 2 && passage > 0
                || reef.shelf() < 0.68 && y < reef.seabed() - 3 && grotto > 0;
            if (!flooded && bed <= 0.4) return density;
            if (Math.abs(beardifier.sampleValue(context, x, y, z)) > 0.015f) return density;
            return flooded ? OCEAN_WATER_DENSITY : Math.max(density, (float) Math.min(1, bed / 8));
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
            double secondaryFault = Math.abs(Geology.noise(seed ^ 81245, wx / 80, wz / 96));
            double secondaryZone = Geology.smooth((Geology.noise(seed ^ 81513, x / 140.0, z / 140.0) + 0.28) / 0.55);
            double secondary = Geology.smooth((0.075 - secondaryFault) / 0.055) * secondaryZone;
            double depth = Math.max(Math.max(major * (59 + 18 * activity), minor * 22), secondary * 17);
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

    private record Reef(double seabed, double crest, double channel, double basin, double shelf,
                        double arch, double pocket) {}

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

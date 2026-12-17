package mrkartoshki.rawlands.world.densityfunction;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mrkartoshki.rawlands.world.Geology;
import net.minecraft.util.Interval;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

public record RegionalFormationsFunction(DensityFunction base, DensityFunction cavernMask, DensityFunction archMask,
                                         DensityFunction surface) implements DensityFunction {
    public static final MapCodec<RegionalFormationsFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        DensityFunction.CODEC.fieldOf("base").forGetter(RegionalFormationsFunction::base),
        DensityFunction.CODEC.fieldOf("cavern_mask").forGetter(RegionalFormationsFunction::cavernMask),
        DensityFunction.CODEC.fieldOf("arch_mask").forGetter(RegionalFormationsFunction::archMask),
        DensityFunction.CODEC.fieldOf("surface").forGetter(RegionalFormationsFunction::surface)
    ).apply(instance, RegionalFormationsFunction::new));

    @Override
    public DensitySampler compileSampler(CompileContext context) {
        long seed = Geology.seed(context.createRandom(Geology.REGION).forkPositional());
        return new FormationsSampler(seed, base.compileSampler(context), cavernMask.compileSampler(context),
            archMask.compileSampler(context), surface.compileSampler(context));
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        return new RegionalFormationsFunction(rule.rewrite(base), rule.rewrite(cavernMask),
            rule.rewrite(archMask), rule.rewrite(surface));
    }

    @Override
    public Interval range() {
        return Interval.encapsulating(base.range(), Interval.of(-1, 1));
    }

    @Override
    public int domainAxes() {
        return ALL_AXES;
    }

    @Override
    public MapCodec<RegionalFormationsFunction> codec() {
        return CODEC;
    }

    private record FormationsSampler(long seed, DensitySampler base, DensitySampler cavernMask, DensitySampler archMask,
                                     DensitySampler surface) implements DensitySampler {
        private static final int CAVE_BOTTOM = -35;
        private static final int CAVE_TOP = 53;
        private static final int ARCH_BOTTOM = 72;
        private static final int ARCH_TOP = 226;
        private static final int ARCH_SPACING = 88;

        @Override
        public float sampleValue(SamplerContext context, int x, int y, int z) {
            float density = base.sampleValue(context, x, y, z);
            if (y >= CAVE_BOTTOM && y <= CAVE_TOP && density > -0.75f) {
                float weight = cavernMask.sampleValue(context, x, 0, z);
                if (weight > 0) {
                    var column = new CavityColumn();
                    column.populate(seed, x, z);
                    return Math.min(density, column.density(seed, x, y, z, weight));
                }
            } else if (y >= ARCH_BOTTOM && y <= ARCH_TOP && density < 0.7f) {
                ArchPlan plan = planArch(context, Math.floorDiv(x, ARCH_SPACING), Math.floorDiv(z, ARCH_SPACING));
                ArchSection arch = plan == null ? null : plan.sectionAt(x, z);
                if (arch != null) return Math.max(density, arch.density(seed, x, y, z));
            }
            return density;
        }

        @Override
        public void sampleVolume(SamplerContext context, DensityBuffer output, DensityVolume volume) {
            base.sampleVolume(context, output, volume);
            boolean canCarve = volume.minBlockY() <= CAVE_TOP && volume.maxBlockY() >= CAVE_BOTTOM;
            boolean canBuild = volume.minBlockY() <= ARCH_TOP && volume.maxBlockY() >= ARCH_BOTTOM;
            if (!canCarve && !canBuild) return;

            CavityColumn cavity = new CavityColumn();
            int firstCave = Math.max(0, Mth.positiveCeilDiv(CAVE_BOTTOM - volume.minBlockY(), volume.stepBlockY()));
            int lastCave = Math.min(volume.sizeY() - 1, Math.floorDiv(CAVE_TOP - volume.minBlockY(), volume.stepBlockY()));
            int firstArch = Math.max(0, Mth.positiveCeilDiv(ARCH_BOTTOM - volume.minBlockY(), volume.stepBlockY()));
            int lastArch = Math.min(volume.sizeY() - 1, Math.floorDiv(ARCH_TOP - volume.minBlockY(), volume.stepBlockY()));
            int firstCellX = Math.floorDiv(volume.minBlockX(), ARCH_SPACING);
            int firstCellZ = Math.floorDiv(volume.minBlockZ(), ARCH_SPACING);
            int cellsX = Math.floorDiv(volume.maxBlockX(), ARCH_SPACING) - firstCellX + 1;
            int cellsZ = Math.floorDiv(volume.maxBlockZ(), ARCH_SPACING) - firstCellZ + 1;
            ArchPlan[] arches = canBuild ? new ArchPlan[cellsX * cellsZ] : null;
            if (arches != null) {
                for (int rz = 0; rz < cellsZ; rz++) {
                    for (int rx = 0; rx < cellsX; rx++) {
                        arches[rz * cellsX + rx] = planArch(context, firstCellX + rx, firstCellZ + rz);
                    }
                }
            }
            for (int iz = 0; iz < volume.sizeZ(); iz++) {
                int z = volume.blockZ(iz);
                int archRow = (Math.floorDiv(z, ARCH_SPACING) - firstCellZ) * cellsX;
                for (int ix = 0; ix < volume.sizeX(); ix++) {
                    int x = volume.blockX(ix);
                    if (canCarve) {
                        float weight = cavernMask.sampleValue(context, x, 0, z);
                        if (weight > 0) {
                            cavity.populate(seed, x, z);
                            if (cavity.size > 0) {
                                for (int iy = firstCave; iy <= lastCave; iy++) {
                                    int index = volume.indexUnchecked(ix, iy, iz);
                                    float density = output.get(index);
                                    if (density > -0.75f) {
                                        output.set(index, Math.min(density, cavity.density(seed, x, volume.blockY(iy), z, weight)));
                                    }
                                }
                            }
                        }
                    }
                    if (arches != null) {
                        ArchPlan plan = arches[archRow + Math.floorDiv(x, ARCH_SPACING) - firstCellX];
                        ArchSection arch = plan == null ? null : plan.sectionAt(x, z);
                        if (arch != null) {
                            for (int iy = firstArch; iy <= lastArch; iy++) {
                                int index = volume.indexUnchecked(ix, iy, iz);
                                output.set(index, Math.max(output.get(index), arch.density(seed, x, volume.blockY(iy), z)));
                            }
                        }
                    }
                }
            }
        }

        private ArchPlan planArch(SamplerContext context, int regionX, int regionZ) {
            long region = Geology.hash(seed ^ 0x593E3AD2L, regionX, regionZ);
            if ((region & 7) >= 5) return null;
            for (int attempt = 0; attempt < 6; attempt++) {
                long anchor = attempt == 0 ? region : Geology.hash(region, attempt, 0);
                int x = regionX * ARCH_SPACING + 28 + (int) (anchor >>> 12 & 31);
                int z = regionZ * ARCH_SPACING + 28 + (int) (anchor >>> 17 & 31);
                if (archMask.sampleValue(context, x, 0, z) < 0.72f) continue;
                float middle = surface.sampleValue(context, x, 0, z);
                for (int turn = 0; turn < 3; turn++) {
                    var plan = orientArch(context, x, z, middle, anchor, turn);
                    if (plan != null) return plan;
                }
            }
            return null;
        }

        private ArchPlan orientArch(SamplerContext context, int centerX, int centerZ, float middle, long anchor, int turn) {
            double angle = ((anchor >>> 22 & 31) + turn * 6) * Math.PI / 16;
            double ux = Math.cos(angle);
            double uz = Math.sin(angle);
            double half = 16.5 + (anchor >>> 27 & 7) * 0.79;

            int footDx = (int) Math.round(ux * half);
            int footDz = (int) Math.round(uz * half);
            if (archMask.sampleValue(context, centerX - footDx, 0, centerZ - footDz) < 0.54f ||
                archMask.sampleValue(context, centerX + footDx, 0, centerZ + footDz) < 0.54f) return null;
            float left = surface.sampleValue(context, centerX - footDx, 0, centerZ - footDz);
            float right = surface.sampleValue(context, centerX + footDx, 0, centerZ + footDz);
            double rise = 17 + (anchor >>> 32 & 7);
            if (Math.abs(left - right) > 26 || middle > (left + right) * 0.5 + rise - 13 ||
                Math.min(left, right) < 80 || Math.max(left, right) + rise > ARCH_TOP - 3) return null;

            int pathDx = (int) Math.round(uz * 8);
            int pathDz = (int) Math.round(ux * 8);
            float front = surface.sampleValue(context, centerX - pathDx, 0, centerZ + pathDz);
            float back = surface.sampleValue(context, centerX + pathDx, 0, centerZ - pathDz);
            if (Math.abs(front - middle) > 7 || Math.abs(back - middle) > 7) return null;
            return new ArchPlan(centerX, centerZ, ux, uz, half, rise, left, right);
        }
    }

    private record ArchPlan(int x, int z, double ux, double uz, double half, double rise, float left, float right) {
        ArchSection sectionAt(int blockX, int blockZ) {
            int dx = blockX - x;
            int dz = blockZ - z;
            if (Math.abs(dx) > 28 || Math.abs(dz) > 28) return null;
            double along = dx * ux + dz * uz;
            double cross = dz * ux - dx * uz;
            if (Math.abs(along) > half + 6.3 || Math.abs(cross) > 9) return null;

            double t = Math.clamp(along / half, -1.0, 1.0);
            double curve = Math.sqrt(1 - t * t);
            double base = Mth.lerp((t + 1) * 0.5, left, right);
            double crown = base - 2.5 + rise * curve + 2.2 * t * curve;
            double thickness = 3.9 + 1.35 * (1 - curve) + 0.8 * Math.sin(t * 3);
            double shoulder = cross - 2.8 * (1 - t * t) * (t + 0.36);
            double footDistance = Mth.square((Math.abs(along) - half) / 5.3) + Mth.square(cross / 6.2);
            return new ArchSection(crown, thickness, shoulder, Math.max(0, Math.abs(along) - half),
                along < 0 ? left : right, footDistance);
        }
    }

    private record ArchSection(double crown, double thickness, double cross, double end,
                               double footHeight, double footDistance) {
        float density(long seed, int x, int y, int z) {
            boolean inFooting = footDistance < 1.24 && y >= footHeight - 22 && y < footHeight + 5;
            if (!inFooting && Math.abs(y - crown) > thickness + 1.1) return Float.NEGATIVE_INFINITY;
            double distance = Mth.square((y - crown) / thickness) + Mth.square(cross / (thickness + 1.35))
                + Mth.square(end / thickness);
            if (inFooting) {
                double taper = Math.max(0, (y - footHeight) * 0.052);
                distance = Math.min(distance, footDistance + taper);
            }
            double erosion = 0.24 * Geology.noise(seed ^ 0xA7C39L, x / 4.3, y / 3.0, z / 4.3);
            double rock = 1 - distance + erosion;
            return rock > 0 ? (float) (0.36 * rock) : Float.NEGATIVE_INFINITY;
        }
    }

    private static final class CavityColumn {
        private static final int SPACING = 67;
        private final double[] horizontal = new double[12];
        private final double[] center = new double[12];
        private final double[] height = new double[12];
        private int size;
        private double bridgeY;

        void populate(long seed, int x, int z) {
            size = 0;
            bridgeY = Double.POSITIVE_INFINITY;
            double px = x + 5.2 * Geology.noise(seed ^ 1019L, x / 35.0, z / 35.0);
            double pz = z + 5.2 * Geology.noise(seed ^ 1201L, x / 35.0, z / 35.0);
            int gridX = Math.floorDiv(x, SPACING);
            int gridZ = Math.floorDiv(z, SPACING);
            for (int oz = -1; oz <= 1; oz++) {
                for (int ox = -1; ox <= 1; ox++) {
                    int ix = gridX + ox;
                    int iz = gridZ + oz;
                    long anchor = Geology.hash(seed ^ 46193L, ix, iz);
                    int kind = (int) (anchor & 15);
                    if (kind >= 12) continue;
                    double dx = px - (ix * SPACING + 23 + (anchor >>> 14 & 23));
                    double dz = pz - (iz * SPACING + 23 + (anchor >>> 22 & 23));
                    if (Math.abs(dx) > 44 || Math.abs(dz) > 44) continue;
                    double y = kind == 2 ? 11 + (anchor >>> 28 & 7) : -12 + (anchor >>> 33 & 31);
                    double major;
                    double minor;
                    double halfHeight;
                    if (kind == 0) {
                        major = 26 + (anchor >>> 37 & 7);
                        minor = major * 0.87;
                        halfHeight = 10 + (anchor >>> 40 & 3);
                    } else if (kind <= 3) {
                        major = 19 + (anchor >>> 37 & 7);
                        minor = major * 0.66;
                        halfHeight = kind == 2 ? 4.7 : 9.2;
                    } else {
                        major = 9 + (anchor >>> 37 & 7);
                        minor = major * 0.77;
                        halfHeight = 5 + (anchor >>> 40 & 3);
                    }

                    double angle = (anchor >>> 45 & 15) * Math.PI / 8;
                    double ux = Math.cos(angle);
                    double uz = Math.sin(angle);
                    double along = dx * ux + dz * uz;
                    double cross = dz * ux - dx * uz;
                    double distance = Mth.square(along / major) + Mth.square(cross / minor);
                    add(distance, y - along * 0.06, halfHeight);
                    if (kind == 2 && (anchor >>> 53 & 3) == 0 && distance < 1.18
                        && Math.abs(cross - 2 * Math.sin(along / 11)) < 1.7 + 0.6 * Math.abs(along / major)) {
                        bridgeY = y - 1.4 - 0.045 * along;
                    }

                    // Sloping galleries overlap the main cavity and reach toward ordinary caves.
                    double gallery = Mth.square(along / (major + 14)) + Mth.square((cross - 3) / (3.4 + (kind % 3)));
                    if (size < horizontal.length) add(gallery, y + along * 0.19 - 1, 3.0 + kind % 2);
                }
            }
        }

        private void add(double distance, double y, double radius) {
            if (distance > 1.55 || size == horizontal.length) return;
            horizontal[size] = distance;
            center[size] = y;
            height[size] = radius;
            size++;
        }

        float density(long seed, int x, int y, int z, float weight) {
            if (size == 0 || Math.abs(y - bridgeY) < 1.15) return Float.POSITIVE_INFINITY;
            double field = Double.POSITIVE_INFINITY;
            for (int i = 0; i < size; i++) {
                field = Math.min(field, horizontal[i] + Mth.square((y - center[i]) / height[i]));
            }
            if (field > 1.5) return Float.POSITIVE_INFINITY;

            double rock = 0.23 * Geology.noise(seed ^ 979L, x / 11.0, y / 7.0, z / 11.0)
                + 0.12 * Geology.noise(seed ^ 2017L, x / 5.0, y / 3.5, z / 5.0);
            double edge = (1 - weight) * 1.5
                + 0.7 * (1 - Geology.smooth(Math.min(y + 35, 53 - y) / 9.0));
            double cut = field - 1 + rock + edge;
            return cut >= 0.0 ? Float.POSITIVE_INFINITY : (float) (cut * 0.49);
        }
    }
}

package mrkartoshki.rawlands.world.densityfunction;

import com.mojang.serialization.MapCodec;
import mrkartoshki.rawlands.world.Geology;
import net.minecraft.util.Interval;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;

public record RegionalHeightFunction(Form form) implements DensityFunction {
    public static final MapCodec<RegionalHeightFunction> CODEC = StringRepresentable.fromEnum(Form::values)
        .fieldOf("form").xmap(RegionalHeightFunction::new, RegionalHeightFunction::form);

    @Override
    public DensitySampler compileSampler(CompileContext context) {
        long seed = Geology.seed(context.createRandom(Geology.REGION).forkPositional());
        return (PointDensitySampler) (samplerContext, x, y, z) -> {
            double offset = switch (form) {
                case KARST -> karstHeight(seed, x, z) - 128;
                case DRAGONBLOOD -> dragonbloodHeight(seed, x, z) - 128;
                case SALT_BASIN -> saltHeight(seed, x, z) - 128;
                case MEDITERRANEAN_GULLY -> gully(seed, x, z);
            };
            return (float) (offset / 128.0);
        };
    }

    private static double karstHeight(long seed, int x, int z) {
        double province = Geology.noise(seed, x / 340.0, z / 340.0);
        double slope = Geology.noise(seed ^ 7L, x / 92.0, z / 92.0);
        double warpX = x + 23 * Geology.noise(seed ^ 41L, x / 118.0, z / 118.0);
        double warpZ = z + 23 * Geology.noise(seed ^ 79L, x / 118.0, z / 118.0);
        double ridges = 1 - Math.abs(Geology.noise(seed ^ 103L, warpX / 52.0, warpZ / 52.0));
        double ridgeHeight = 24 * Geology.smooth((ridges - 0.43) / 0.52);
        double pinnacles = province > -0.5
            ? 29 * Geology.smooth((Geology.noise(seed ^ 167L, warpX / 13.0, warpZ / 15.0) - 0.37) / 0.48)
                * Geology.smooth((ridges - 0.5) / 0.38)
            : 0;
        double fissureNoise = Math.abs(Geology.noise(seed ^ 23L, warpX / 19.0, warpZ / 44.0));
        double fissures = 19 * Geology.smooth((0.075 - fissureNoise) / 0.075)
            * Geology.smooth((slope - 0.1) / 0.55);
        return 111 + province * 26 + slope * 13 + ridgeHeight + pinnacles - fissures - sinkhole(seed, x, z);
    }

    private static double sinkhole(long seed, int x, int z) {
        int spacing = 45;
        int cellX = Math.floorDiv(x, spacing);
        int cellZ = Math.floorDiv(z, spacing);
        long anchor = Geology.hash(seed ^ 37L, cellX, cellZ);
        if ((anchor & 7) >= 3) return 0;
        double dx = x - (cellX * spacing + 15 + (anchor >>> 12 & 15));
        double dz = z - (cellZ * spacing + 15 + (anchor >>> 16 & 15));
        double radius = 4.5 + (anchor >>> 20 & 7) * 1.5;
        double stretch = 0.72 + (anchor >>> 24 & 7) * 0.05;
        double distortion = 1 + 0.23 * Geology.noise(seed ^ 61L, x / 6.5, z / 6.5);
        double distance = Math.sqrt(dx * dx + dz * dz / (stretch * stretch)) / (radius * distortion);
        return (5 + (anchor >>> 28 & 15)) * Geology.smooth(1 - distance * distance);
    }

    private static double dragonbloodHeight(long seed, int x, int z) {
        double upland = Geology.noise(seed ^ 1307L, x / 230.0, z / 230.0);
        double ridge = Geology.noise(seed ^ 1373L, x / 55.0, z / 55.0);
        double terrace = Geology.smooth((upland + 0.10) / 0.50);
        return 91 + upland * 14 + terrace * 23 + ridge * (6 + terrace * 9)
            + 3 * Geology.noise(seed ^ 1217L, x / 18.0, z / 18.0);
    }

    private static double gully(long seed, int x, int z) {
        double warp = 16 * Geology.noise(seed ^ 503L, x / 63.0, z / 63.0);
        double line = Math.abs(Geology.noise(seed ^ 757L, (x + warp) / 44.0, (z - warp) / 71.0));
        double ridge = Geology.smooth((-Geology.habitat(seed, x, z) - 0.32) / 0.46);
        double rollingHill = Geology.noise(seed ^ 5249L, x / 120.0, z / 120.0);
        return 14 + 8 * rollingHill - 9 * ridge * Geology.smooth((0.115 - line) / 0.115);
    }

    private static double saltHeight(long seed, int x, int z) {
        double region = Geology.noise(seed ^ 883L, x / 700.0, z / 700.0);
        double bands = (region + 1) * 2.8;
        double base = 65 + 2.65 * (Math.floor(bands) + Geology.smooth((bands % 1 - 0.38) / 0.24));
        double small = Geology.noise(seed ^ 877L, x / 94.0, z / 94.0);
        double pan = Geology.noise(seed ^ 997L, x / 29.0, z / 29.0);
        double basin = -2.7 * Geology.smooth((-pan - 0.30) / 0.52);
        double island = 12 * Geology.smooth((pan - 0.54) / 0.39) * Geology.smooth((small - 0.21) / 0.35);
        return base + small * 0.8 + basin + island;
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        return this;
    }

    @Override
    public Interval range() {
        return Interval.of(-0.75f, 0.61f);
    }

    @Override
    public int domainAxes() {
        return AXIS_X | AXIS_Z;
    }

    @Override
    public MapCodec<RegionalHeightFunction> codec() {
        return CODEC;
    }

    public enum Form implements StringRepresentable {
        KARST("karst"), DRAGONBLOOD("dragonblood"), SALT_BASIN("salt_basin"), MEDITERRANEAN_GULLY("mediterranean_gully");

        private final String name;

        Form(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}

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
                case FJORDS -> fjordHeight(seed, x, z) - 128;
                case DRAGONBLOOD -> dragonbloodHeight(seed, x, z) - 128;
                case FLOODED_FOREST -> floodedForestHeight(seed, x, z) - 128;
                case SALT_BASIN -> saltHeight(seed, x, z) - 128;
                case MEDITERRANEAN_GULLY -> gully(seed, x, z);
                case MIST_COAST -> 62 + 5 * Geology.habitat(seed, x, z) - 8 * channel(seed, x, z, 28, 72) - 128;
                case FLOODED_DELTA, GLACIAL_FLATS, GRAVEL_FLATS, PRAIRIE, AMBER_STEPPE, MONSOON, TEAK_WOODLAND -> regionalRelief(form, seed, x, z);
            };
            return (float) (offset / 128.0);
        };
    }

    private static double regionalRelief(Form form, long seed, int x, int z) {
        double bench = Geology.noise(seed ^ 3983L, x / 62.0, z / 62.0);
        return switch (form) {
            case MONSOON -> -12 * Geology.smooth((-Geology.habitat(seed, x, z) - 0.22) / 0.68)
                * channel(seed, x, z, 45, 98) + 2.5 * bench;
            case TEAK_WOODLAND -> 4.5 * bench + 5.5 * Geology.smooth((bench - 0.28) / 0.50);
            case FLOODED_DELTA -> -12 * channel(seed, x, z, 41, 98) + 3 * bench;
            case GLACIAL_FLATS -> 9 * Geology.smooth((bench - 0.05) / 0.48) - 7 * channel(seed, z, x, 32, 113);
            case GRAVEL_FLATS -> 5 * (1 - channel(seed, x, z, 24, 84)) - 3;
            case PRAIRIE -> 5 * bench - 4 * channel(seed, x, z, 43, 107);
            case AMBER_STEPPE -> 10 * Geology.smooth((bench + 0.15) / 0.35) - 5 - 8 * channel(seed, z, x, 41, 78);
            default -> throw new IllegalArgumentException("Expected a regional relief form: " + form);
        };
    }

    private static double floodedForestHeight(long seed, int x, int z) {
        double basin = Geology.floodedForestBasin(seed, x, z);
        double island = Geology.smooth((basin - 0.02) / 0.44);
        double pond = Geology.smooth((-basin - 0.28) / 0.55);
        return 62.4 + 7.5 * island - 2 * pond - 4.1 * channel(seed, x, z, 39, 93);
    }

    private static double channel(long seed, int x, int z, double width, double length) {
        double warp = 18 * Geology.noise(seed ^ 4381L, x / 61.0, z / 61.0);
        double line = Math.abs(Geology.noise(seed ^ 4297L, (x + warp) / width, z / length));
        return Geology.smooth((0.23 - line) / 0.23);
    }

    private static double fjordHeight(long seed, int x, int z) {
        double along = 0.6 * x + 0.8 * z;
        double across = 0.8 * x - 0.6 * z;
        across += 48 * Geology.noise(seed ^ 381L, along / 184, across / 415)
            + 13 * Geology.noise(seed ^ 431L, along / 61, across / 92);

        double channel = Math.abs(across - 208 * Math.floor(across / 208 + 0.5));
        double headlands = Geology.noise(seed ^ 461L, along / 69, across / 83);
        double width = 25 + 13 * Geology.noise(seed ^ 503L, along / 145, across / 208) - 8 * headlands;
        double shoulder = Geology.smooth((channel - width + 8) / 22);
        double mountain = Geology.smooth((channel - width - 8) / 46);
        double ridge = Geology.noise(seed ^ 541L, along / 94, across / 49);
        double floor = 27 + 8 * headlands;
        double skerries = Geology.smooth((Geology.noise(seed ^ 577L, along / 39, across / 16) - 0.46) / 0.42);
        double shelf = Geology.smooth((channel - 7) / 15) * (1 - shoulder);
        return floor + 74 * shelf * skerries + 34 * shoulder + (43 + 22 * ridge) * mountain;
    }

    private static double karstHeight(long seed, int x, int z) {
        double province = Geology.noise(seed, x / 270.0, z / 270.0);
        double bench = Geology.noise(seed ^ 7L, x / 86.0, z / 86.0);
        double warpX = x + 31 * Geology.noise(seed ^ 41L, x / 96.0, z / 96.0);
        double warpZ = z + 31 * Geology.noise(seed ^ 79L, x / 96.0, z / 96.0);

        double ridge = 1 - Math.abs(Geology.noise(seed ^ 103L, warpX / 68.0, warpZ / 47.0));
        double scarp = 38 * Geology.smooth((ridge - 0.47) / 0.26);
        double gorgeLine = Math.abs(Geology.noise(seed ^ 23L, warpX / 43.0, warpZ / 61.0));
        double gorge = Geology.smooth((0.19 - gorgeLine) / 0.18);
        double gorgeDepth = gorge * (19 + 8 * bench);

        double cluster = Geology.noise(seed ^ 167L, warpX / 89.0, warpZ / 89.0) + 0.34 * ridge;
        double tower = karstTower(seed, warpX, warpZ) * Geology.smooth((cluster - 0.04) / 0.55) * (1 - 0.92 * gorge);
        return 120 + province * 17 + bench * 10 + scarp + tower - gorgeDepth - sinkhole(seed, x, z);
    }

    private static double karstTower(long seed, double x, double z) {
        int spacing = 23;
        int cellX = Mth.floor(x / spacing);
        int cellZ = Mth.floor(z / spacing);
        long anchor = Geology.hash(seed ^ 349L, cellX, cellZ);
        if ((anchor & 7) == 0) return 0;

        // Keep each footprint inside its warped cell so towers never have a seam.
        double dx = x - (cellX * spacing + 10 + (anchor >>> 12 & 3));
        double dz = z - (cellZ * spacing + 10 + (anchor >>> 14 & 3));
        double radius = 6 + (anchor >>> 17 & 7) * 0.47;
        double stretch = 0.71 + (anchor >>> 20 & 7) * 0.04;
        double distance = Math.sqrt(dx * dx + dz * dz / (stretch * stretch)) / radius;
        double apron = Geology.smooth((1 - distance) / 0.26);
        double summit = Geology.smooth((0.79 - distance) / 0.47);
        return (23 + (anchor >>> 26 & 31) * 0.9) * (0.25 * apron + 0.75 * summit);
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
        return (8 + (anchor >>> 28 & 15)) * Geology.smooth((1 - distance) / 0.65);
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
        double pan = Geology.saltPan(seed, x, z);
        double basin = -2.7 * Geology.smooth((-pan - 0.30) / 0.52);
        double crustRidge = 1.8 * (1 - Geology.smooth(Geology.cellBoundary(seed, x, z) / 1.7));
        return base + small * 0.8 + basin + crustRidge + Geology.saltIslandHeight(seed, x, z, pan);
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        return this;
    }

    @Override
    public Interval range() {
        if (form == Form.FJORDS) return Interval.of(-0.86f, 0.06f);
        return form == Form.KARST ? Interval.of(-0.89f, 0.85f) : Interval.of(-0.75f, 0.61f);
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
        FJORDS("fjords"), KARST("karst"), DRAGONBLOOD("dragonblood"), SALT_BASIN("salt_basin"), MEDITERRANEAN_GULLY("mediterranean_gully"),
        FLOODED_FOREST("flooded_forest"), MONSOON("monsoon"), TEAK_WOODLAND("teak_woodland"),
        FLOODED_DELTA("flooded_delta"), GLACIAL_FLATS("glacial_flats"), MIST_COAST("mist_coast"), GRAVEL_FLATS("gravel_flats"), PRAIRIE("prairie"), AMBER_STEPPE("amber_steppe");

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

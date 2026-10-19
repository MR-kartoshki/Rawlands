package mrkartoshki.rawlands.world;

import net.minecraft.util.Mth;

public final class Geology {
    public static final long HABITAT = 0x645F714F15E37C51L;
    public static final long STRATA = 0x3089BAE6A3AA26D3L;

    private Geology() {}

    public static double habitat(long seed, int x, int z) {
        return noise(seed ^ HABITAT, x / 120.0, z / 120.0)
            + 0.26 * noise(seed ^ (HABITAT >>> 1), x / 29.0, z / 29.0);
    }

    public static double noise(long seed, double x, double z) {
        int ix = Mth.floor(x);
        int iz = Mth.floor(z);
        double dx = smooth(x - ix);
        double dz = smooth(z - iz);
        return Mth.lerp(dz,
            Mth.lerp(dx, value(seed, ix, iz), value(seed, ix + 1, iz)),
            Mth.lerp(dx, value(seed, ix, iz + 1), value(seed, ix + 1, iz + 1)));
    }

    public static double noise(long seed, double x, double y, double z) {
        int iy = Mth.floor(y);
        return Mth.lerp(smooth(y - iy),
            noise(seed ^ (iy * 0xD6E8FEB86659FD93L), x, z),
            noise(seed ^ ((iy + 1) * 0xD6E8FEB86659FD93L), x, z));
    }

    public static double smooth(double value) {
        double t = Mth.clamp(value, 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    public static double unit(long seed, int x, int z) {
        return (hash(seed, x, z) >>> 11) * 0x1.0p-53;
    }

    public static long hash(long seed, int x, int z) {
        long value = seed ^ x * 0x9E3779B97F4A7C15L ^ z * 0xD1B54A32D192ED03L;
        value = (value ^ value >>> 30) * 0xBF58476D1CE4E5B9L;
        value = (value ^ value >>> 27) * 0x94D049BB133111EBL;
        return value ^ value >>> 31;
    }

    private static double value(long seed, int x, int z) {
        return 2.0 * unit(seed, x, z) - 1.0;
    }
}

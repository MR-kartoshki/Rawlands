package mrkartoshki.rawlands.world;

import net.minecraft.util.Mth;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import mrkartoshki.rawlands.Rawlands;

public final class Geology {
    public static final Identifier REGION = Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "regional_geology");
    public static final long HABITAT = 0x645F714F15E37C51L;
    public static final long STRATA = 0x3089BAE6A3AA26D3L;

    private Geology() {}

    public static long seed(PositionalRandomFactory factory) {
        return factory.fromHashOf(REGION).nextLong();
    }

    public static double cellBoundary(long seed, int x, int z) {
        double scale = 10.1 + 1.8 * noise(seed ^ 17L, x / 210.0, z / 210.0);
        double px = (x + 2.8 * noise(seed ^ 83L, x / 26.0, z / 26.0)) / 10.1;
        double pz = (z + 2.8 * noise(seed ^ 97L, x / 26.0, z / 26.0)) / 10.1;
        int cellX = Mth.floor(px);
        int cellZ = Mth.floor(pz);
        double first = Double.POSITIVE_INFINITY;
        double second = Double.POSITIVE_INFINITY;
        double nearestX = 0;
        double nearestZ = 0;
        double otherX = 0;
        double otherZ = 0;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int ix = cellX + dx;
                int iz = cellZ + dz;
                double sx = ix + 0.15 + 0.7 * unit(seed ^ 19L, ix, iz);
                double sz = iz + 0.15 + 0.7 * unit(seed ^ 23L, ix, iz);
                double distance = Mth.square(px - sx) + Mth.square(pz - sz);
                if (distance < first) {
                    second = first;
                    otherX = nearestX;
                    otherZ = nearestZ;
                    first = distance;
                    nearestX = sx;
                    nearestZ = sz;
                } else if (distance < second) {
                    second = distance;
                    otherX = sx;
                    otherZ = sz;
                }
            }
        }
        return scale * (second - first) / (2 * Math.hypot(nearestX - otherX, nearestZ - otherZ));
    }

    public static double habitat(long seed, int x, int z) {
        return noise(seed ^ HABITAT, x / 120.0, z / 120.0)
            + 0.26 * noise(seed ^ (HABITAT >>> 1), x / 29.0, z / 29.0);
    }

    public static double floodedForestBasin(long seed, int x, int z) {
        return 0.62 * noise(seed ^ 98, x / 79.0, z / 79.0)
            + 0.38 * noise(seed ^ 244, x / 28.0, z / 28.0);
    }

    public static double reef(long seed, int x, int z) {
        double wx = x + 17 * noise(seed ^ 317L, x / 59.0, z / 59.0);
        double wz = z + 17 * noise(seed ^ 613L, x / 59.0, z / 59.0);
        return 0.63 - 2.2 * Math.abs(noise(seed ^ 931L, wx / 94.0, wz / 72.0))
            + 0.26 * noise(seed ^ 43L, x / 21.0, z / 21.0);
    }

    public static double saltPan(long seed, int x, int z) {
        return noise(seed ^ 997L, x / 29.0, z / 29.0);
    }

    public static double saltIslandHeight(long seed, int x, int z, double pan) {
        if (pan <= 0.39) return 0;
        double upland = noise(seed ^ 877L, x / 94.0, z / 94.0);
        return 12 * smooth((pan - 0.39) / 0.43) * smooth((upland - 0.03) / 0.38);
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
        double t = Math.clamp(value, 0.0, 1.0);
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

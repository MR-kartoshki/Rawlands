package mrkartoshki.rawlands.world.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;

public final class FeatureBounds {
    private FeatureBounds() {}

    public static boolean canWrite(WorldGenLevel level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos)) return false;
        if (level instanceof WorldGenRegion region) {
            return region.isWithinWriteZone(pos) && region.ensureCanWrite(pos);
        }
        return level.hasChunkAt(pos) && level.ensureCanWrite(pos);
    }

    public static boolean canWriteWithMargin(WorldGenLevel level, BlockPos pos, int margin) {
        if (!canWrite(level, pos)) return false;
        return !(level instanceof WorldGenRegion region)
            || region.isWithinWriteZone(pos.offset(-margin, 0, -margin))
                && region.isWithinWriteZone(pos.offset(margin, 0, margin));
    }
}

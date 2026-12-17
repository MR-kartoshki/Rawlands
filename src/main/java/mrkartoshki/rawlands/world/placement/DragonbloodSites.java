package mrkartoshki.rawlands.world.placement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mrkartoshki.rawlands.Rawlands;
import mrkartoshki.rawlands.world.Geology;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

import java.util.function.Consumer;

public record DragonbloodSites(int start, int end) implements PlacementModifier {
    private static final MapCodec<DragonbloodSites> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.intRange(0, 99).fieldOf("start").forGetter(DragonbloodSites::start),
        Codec.intRange(1, 100).fieldOf("end").forGetter(DragonbloodSites::end)
    ).apply(instance, DragonbloodSites::new));

    public static void register() {
        Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "dragonblood_sites"), CODEC);
    }

    @Override
    public void modify(PlacementContext context, RandomSource random, BlockPos pos, Consumer<BlockPos> output) {
        long seed = context.level().getSeed() ^ 0xD6A60BL;
        for (int x = pos.getX(); x < pos.getX() + 16; x += 8) {
            for (int z = pos.getZ(); z < pos.getZ() + 16; z += 8) {
                double roll = Geology.unit(seed ^ 31, x, z) * 100;
                if (roll < start || roll >= end) continue;
                BlockPos site = candidate(seed, x, pos.getY(), z);
                if (hasSpace(seed, x, z, site) && gentleSlope(context, site)) output.accept(site);
            }
        }
    }

    private static boolean gentleSlope(PlacementContext context, BlockPos site) {
        int center = context.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, site.getX(), site.getZ());
        int low = center;
        int high = center;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                int height = context.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, site.getX() + dx, site.getZ() + dz);
                if (Math.abs(height - center) > Math.max(Math.abs(dx), Math.abs(dz))) return false;
                low = Math.min(low, height);
                high = Math.max(high, height);
                if (high - low > 2) return false;
            }
        }
        return true;
    }

    private static BlockPos candidate(long seed, int x, int y, int z) {
        return new BlockPos(x + 1 + (int) (6 * Geology.unit(seed ^ 17, x, z)), y,
            z + 1 + (int) (6 * Geology.unit(seed ^ 23, x, z)));
    }

    // Resolve conflicts from the seed so adjacent chunks agree before either tree grows.
    private static boolean hasSpace(long seed, int x, int z, BlockPos site) {
        long priority = Geology.hash(seed, x, z);
        for (int dx = -8; dx <= 8; dx += 8) {
            for (int dz = -8; dz <= 8; dz += 8) {
                if (Geology.hash(seed, x + dx, z + dz) <= priority) continue;
                if (site.distSqr(candidate(seed, x + dx, site.getY(), z + dz)) < 64) return false;
            }
        }
        return true;
    }

    @Override
    public InclusiveRange<Integer> modifyXzDomain(InclusiveRange<Integer> domain) {
        return new InclusiveRange<>(domain.minInclusive(), domain.maxInclusive() + 16);
    }

    @Override
    public MapCodec<DragonbloodSites> codec() {
        return CODEC;
    }
}

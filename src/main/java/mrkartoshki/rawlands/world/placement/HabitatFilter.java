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
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;

public record HabitatFilter(float min, float max, float edge, boolean bambooCorridors) implements PlacementFilter {
    private static final MapCodec<HabitatFilter> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.FLOAT.fieldOf("min").forGetter(HabitatFilter::min),
        Codec.FLOAT.fieldOf("max").forGetter(HabitatFilter::max),
        Codec.floatRange(0, 1).optionalFieldOf("edge", 0.12f).forGetter(HabitatFilter::edge),
        Codec.BOOL.optionalFieldOf("bamboo_corridors", false).forGetter(HabitatFilter::bambooCorridors)
    ).apply(instance, HabitatFilter::new));

    public static void register() {
        Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "habitat"), CODEC);
    }

    @Override
    public boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        var randomState = context.getLevel().getLevel().getChunkSource().randomState();
        long seed = Geology.seed(randomState.getOrCreateRandomFactory(Geology.REGION));
        double value = Geology.habitat(seed, pos.getX(), pos.getZ());
        if (bambooCorridors) {
            double x = pos.getX();
            double z = pos.getZ();
            double sway = 11 * Geology.noise(seed ^ 461, x / 43, z / 43);
            double corridor = Math.abs(Geology.noise(seed ^ 978, (x + sway) / 58, z / 90));
            if (corridor < 0.095) return false;
            value += 0.32 * Geology.noise(seed ^ 751, x / 26, z / 26);
        }
        double depth = Math.min(value - min, max - value);
        return depth > 0 && (depth >= edge || random.nextDouble() < Geology.smooth(depth / edge));
    }

    @Override
    public MapCodec<HabitatFilter> codec() {
        return CODEC;
    }
}

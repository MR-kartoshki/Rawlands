package mrkartoshki.rawlands.world.placement;

import com.mojang.serialization.MapCodec;
import mrkartoshki.rawlands.Rawlands;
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

public enum TropicalTreeGround implements PlacementModifier {
    INSTANCE;

    private static final MapCodec<TropicalTreeGround> CODEC = MapCodec.unit(INSTANCE);

    public static void register() {
        Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "tropical_tree_ground"), CODEC);
    }

    @Override
    public void modify(PlacementContext context, RandomSource random, BlockPos pos, Consumer<BlockPos> output) {
        var level = context.level();
        var randomState = level.getLevel().getChunkSource().randomState();
        // The live heightmap can include canopy and roots from earlier tree placements.
        int y = context.generator().getFirstFreeHeight(pos.getX(), pos.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
        if (y > context.getMinY() && y < level.getMaxY()) output.accept(pos.atY(y));
    }

    @Override
    public InclusiveRange<Integer> modifyXzDomain(InclusiveRange<Integer> domain) {
        return domain;
    }

    @Override
    public MapCodec<TropicalTreeGround> codec() {
        return CODEC;
    }
}

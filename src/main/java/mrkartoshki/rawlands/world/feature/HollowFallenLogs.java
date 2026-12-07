package mrkartoshki.rawlands.world.feature;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import mrkartoshki.rawlands.block.HollowLogs;
import mrkartoshki.rawlands.entity.ModEntityTypes;
import mrkartoshki.rawlands.world.biome.ModBiomes;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;

public final class HollowFallenLogs {
    private HollowFallenLogs() {}

    public static void registerFeatures() {
        addFallenTree("fallen_acacia_log", Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        addFallenTree("fallen_cherry_log", Biomes.CHERRY_GROVE);
        addFallenTree("fallen_mangrove_log", Biomes.MANGROVE_SWAMP);
        addFallenTree("fallen_pale_oak_log", Biomes.PALE_GARDEN);
        addFallenTree("fallen_bottle_tree_log", ModBiomes.DRAGONBLOOD_WOODLAND);
        addFallenTree("fallen_crimson_stem", Biomes.CRIMSON_FOREST);
        addFallenTree("fallen_warped_stem", Biomes.WARPED_FOREST);
    }

    @SafeVarargs
    private static void addFallenTree(String name, ResourceKey<Biome>... biomes) {
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(biomes), GenerationStep.Decoration.VEGETAL_DECORATION,
            ResourceKey.create(Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath("rawlands", name)));
    }

    public static void convert(WorldGenLevel level, RandomSource random, Set<BlockPos> fallen, Direction direction) {
        if (fallen.isEmpty() || random.nextFloat() >= 0.4F) return;
        List<BlockPos> hollow = new ArrayList<>();
        for (BlockPos pos : fallen) {
            if (!level.ensureCanWrite(pos)) continue;
            var state = level.getBlockState(pos);
            var variant = HollowLogs.variant(state.getBlock());
            if (variant == null) continue;
            if (level.setBlock(pos, variant.defaultBlockState().setValue(RotatedPillarBlock.AXIS, direction.getAxis()), 19)) {
                hollow.add(pos);
            }
        }
        hollow.sort(Comparator.comparingLong(BlockPos::asLong));
        spawnBeetles(level, random, hollow, direction);
    }

    static void spawnBeetles(WorldGenLevel level, RandomSource random, List<BlockPos> hollow, Direction direction) {
        if (hollow.isEmpty() || level.getLevel().dimension() == Level.NETHER) return;
        int roll = random.nextInt(10);
        int beetles = roll < 7 ? 1 : roll < 9 ? 2 : 3;
        for (int i = 0; i < beetles; i++) {
            BlockPos segment = hollow.get(i * hollow.size() / beetles);
            var beetle = ModEntityTypes.STAG_BEETLE.create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
            if (beetle == null) continue;
            double offset = (i - (beetles - 1) / 2.0) * 0.24;
            beetle.setPos(segment.getX() + 0.5 + direction.getStepX() * offset, segment.getY() + 0.125,
                segment.getZ() + 0.5 + direction.getStepZ() * offset);
            beetle.setPersistenceRequired();
            level.addFreshEntity(beetle);
        }
    }
}

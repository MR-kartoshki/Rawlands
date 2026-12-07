package mrkartoshki.rawlands.entity;

import mrkartoshki.rawlands.Rawlands;
import mrkartoshki.rawlands.item.ModItems;
import mrkartoshki.rawlands.world.biome.ModBiomes;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;

public final class ModEntityTypes {

    public static final EntityType<Boat> SEQUOIA_BOAT = registerBoat("sequoia", () -> ModItems.SEQUOIA_BOAT);
    public static final EntityType<ChestBoat> SEQUOIA_CHEST_BOAT = registerChestBoat("sequoia", () -> ModItems.SEQUOIA_CHEST_BOAT);
    public static final EntityType<Boat> OLIVE_BOAT = registerBoat("olive", () -> ModItems.OLIVE_BOAT);
    public static final EntityType<ChestBoat> OLIVE_CHEST_BOAT = registerChestBoat("olive", () -> ModItems.OLIVE_CHEST_BOAT);
    public static final EntityType<Boat> DRAGONBLOOD_BOAT = registerBoat("dragonblood", () -> ModItems.DRAGONBLOOD_BOAT);
    public static final EntityType<ChestBoat> DRAGONBLOOD_CHEST_BOAT = registerChestBoat("dragonblood", () -> ModItems.DRAGONBLOOD_CHEST_BOAT);
    public static final EntityType<Boat> BOTTLE_TREE_BOAT = registerBoat("bottle_tree", () -> ModItems.BOTTLE_TREE_BOAT);
    public static final EntityType<Boat> TEAK_BOAT = registerBoat("teak", () -> ModItems.TEAK_BOAT);
    public static final EntityType<Boat> BANYAN_BOAT = registerBoat("banyan", () -> ModItems.BANYAN_BOAT);
    public static final EntityType<ChestBoat> BOTTLE_TREE_CHEST_BOAT = registerChestBoat("bottle_tree", () -> ModItems.BOTTLE_TREE_CHEST_BOAT);
    public static final EntityType<ChestBoat> TEAK_CHEST_BOAT = registerChestBoat("teak", () -> ModItems.TEAK_CHEST_BOAT);
    public static final EntityType<ChestBoat> BANYAN_CHEST_BOAT = registerChestBoat("banyan", () -> ModItems.BANYAN_CHEST_BOAT);

    public static final EntityType<ForestSnail> FOREST_SNAIL = register("forest_snail",
        EntityType.Builder.of(ForestSnail::new, MobCategory.CREATURE)
            .noLootTable().sized(0.72F, 0.55F).eyeHeight(0.34F).clientTrackingRange(6));

    public static final EntityType<Jerboa> JERBOA = register("jerboa",
        EntityType.Builder.of(Jerboa::new, MobCategory.CREATURE)
            .noLootTable().sized(0.30F, 0.43F).eyeHeight(0.31F).clientTrackingRange(6));

    public static final EntityType<Raven> RAVEN = register("raven",
        EntityType.Builder.of(Raven::new, MobCategory.CREATURE)
            .noLootTable().sized(0.48F, 0.68F).eyeHeight(0.53F).clientTrackingRange(10));

    public static final EntityType<StagBeetle> STAG_BEETLE = register("stag_beetle",
        EntityType.Builder.of(StagBeetle::new, MobCategory.CREATURE)
            .noLootTable().sized(0.158F, 0.158F).eyeHeight(0.085F).clientTrackingRange(5).updateInterval(1));

    private ModEntityTypes() {}

    private static EntityType<Boat> registerBoat(String wood, Supplier<Item> item) {
        return registerVehicle(wood + "_boat", (type, level) -> new Boat(type, level, item));
    }

    private static EntityType<ChestBoat> registerChestBoat(String wood, Supplier<Item> item) {
        return registerVehicle(wood + "_chest_boat", (type, level) -> new ChestBoat(type, level, item));
    }

    private static <T extends Entity> EntityType<T> registerVehicle(String name, EntityType.EntityFactory<T> factory) {
        return register(name, EntityType.Builder.of(factory, MobCategory.MISC)
            .noLootTable().sized(1.375F, 0.5625F).eyeHeight(0.5625F).clientTrackingRange(10));
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(FOREST_SNAIL, ForestSnail.attributes());
        SpawnPlacements.register(FOREST_SNAIL, SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ForestSnail::canSpawn);
        FabricDefaultAttributeRegistry.register(JERBOA, Jerboa.attributes());
        SpawnPlacements.register(JERBOA, SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Jerboa::canSpawn);
        FabricDefaultAttributeRegistry.register(STAG_BEETLE, StagBeetle.attributes());
        SpawnPlacements.register(STAG_BEETLE, SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, StagBeetle::canSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(ModBiomes.DEAD_FOREST),
            MobCategory.CREATURE, STAG_BEETLE, 8, 1, 2);
        FabricDefaultAttributeRegistry.register(RAVEN, Raven.attributes());
        SpawnPlacements.register(RAVEN, SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Raven::canSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(ModBiomes.DEAD_FOREST),
            MobCategory.CREATURE, RAVEN, 8, 1, 3);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(ModBiomes.ALPINE_FOREST, ModBiomes.FJORDS,
            Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA), MobCategory.CREATURE, RAVEN, 3, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.DESERT), MobCategory.CREATURE, JERBOA, 4, 1, 2);
    }

    private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        Identifier id = Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, name);
        ResourceKey<EntityType<?>> key = ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, id);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, id, builder.build(key));
    }
}

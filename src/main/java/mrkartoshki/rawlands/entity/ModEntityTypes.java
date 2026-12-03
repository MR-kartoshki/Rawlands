package mrkartoshki.rawlands.entity;

import mrkartoshki.rawlands.Rawlands;
import mrkartoshki.rawlands.item.ModItems;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;
import net.minecraft.world.entity.MobCategory;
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
        // No-op: referencing this class triggers the static field initializers above.
    }

    private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        Identifier id = Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, name);
        ResourceKey<EntityType<?>> key = ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, id);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, id, builder.build(key));
    }
}

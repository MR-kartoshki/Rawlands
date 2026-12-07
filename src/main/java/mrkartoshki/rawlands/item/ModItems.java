package mrkartoshki.rawlands.item;

import java.util.ArrayList;
import java.util.List;

import mrkartoshki.rawlands.Rawlands;
import mrkartoshki.rawlands.entity.ModEntityTypes;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.Consumable;

public final class ModItems {
	private static final List<Item> REGISTERED_ITEMS = new ArrayList<>();

	public static final Item SEQUOIA_BOAT = boat("sequoia_boat", ModEntityTypes.SEQUOIA_BOAT);
	public static final Item SEQUOIA_CHEST_BOAT = boat("sequoia_chest_boat", ModEntityTypes.SEQUOIA_CHEST_BOAT);
	public static final Item OLIVE_BOAT = boat("olive_boat", ModEntityTypes.OLIVE_BOAT);
	public static final Item OLIVE_CHEST_BOAT = boat("olive_chest_boat", ModEntityTypes.OLIVE_CHEST_BOAT);
	public static final Item DRAGONBLOOD_BOAT = boat("dragonblood_boat", ModEntityTypes.DRAGONBLOOD_BOAT);
	public static final Item DRAGONBLOOD_CHEST_BOAT = boat("dragonblood_chest_boat", ModEntityTypes.DRAGONBLOOD_CHEST_BOAT);
	public static final Item BOTTLE_TREE_BOAT = boat("bottle_tree_boat", ModEntityTypes.BOTTLE_TREE_BOAT);
	public static final Item TEAK_BOAT = boat("teak_boat", ModEntityTypes.TEAK_BOAT);
	public static final Item BANYAN_BOAT = boat("banyan_boat", ModEntityTypes.BANYAN_BOAT);
	public static final Item BOTTLE_TREE_CHEST_BOAT = boat("bottle_tree_chest_boat", ModEntityTypes.BOTTLE_TREE_CHEST_BOAT);
	public static final Item TEAK_CHEST_BOAT = boat("teak_chest_boat", ModEntityTypes.TEAK_CHEST_BOAT);
	public static final Item BANYAN_CHEST_BOAT = boat("banyan_chest_boat", ModEntityTypes.BANYAN_CHEST_BOAT);

	public static final Item OLIVE = register(
			"olive",
			new Item(new Item.Properties()
					.setId(ResourceKey.create(Registries.ITEM, id("olive")))
					.food(new FoodProperties.Builder()
							.nutrition(2)
							.saturationModifier(0.3f)
							.build())
					.component(net.minecraft.core.component.DataComponents.CONSUMABLE,
							net.minecraft.world.item.component.Consumable.builder()
									.consumeSeconds(0.4f) // fast eating
									.build()
					)
			)
	);

	public static final Item SALT = material("salt");
	public static final Item HALITE_SHARD = material("halite_shard");
	public static final Item DRAGONBLOOD_RESIN_BRICK = material("dragonblood_resin_brick");
	public static final Item DRAGONBLOOD_RESIN = register("dragonblood_resin", new Item(new Item.Properties()
			.setId(ResourceKey.create(Registries.ITEM, id("dragonblood_resin")))
			.trimMaterial(ResourceKey.create(Registries.TRIM_MATERIAL, id("dragonblood_resin")))));

	public static final Item FOREST_SNAIL_SPAWN_EGG = register("forest_snail_spawn_egg",
        new SpawnEggItem(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id("forest_snail_spawn_egg")))
            .spawnEgg(ModEntityTypes.FOREST_SNAIL)));

    public static final Item JERBOA_SPAWN_EGG = register("jerboa_spawn_egg",
        new SpawnEggItem(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id("jerboa_spawn_egg")))
            .spawnEgg(ModEntityTypes.JERBOA)));

    public static final Item RAVEN_SPAWN_EGG = register("raven_spawn_egg",
        new SpawnEggItem(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id("raven_spawn_egg")))
            .spawnEgg(ModEntityTypes.RAVEN)));

    public static final Item STAG_BEETLE_SPAWN_EGG = register("stag_beetle_spawn_egg",
        new SpawnEggItem(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id("stag_beetle_spawn_egg")))
            .spawnEgg(ModEntityTypes.STAG_BEETLE)));

	private ModItems() {
	}

	public static void initialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> {
            output.accept(FOREST_SNAIL_SPAWN_EGG);
            output.accept(JERBOA_SPAWN_EGG);
            output.accept(RAVEN_SPAWN_EGG);
            output.accept(STAG_BEETLE_SPAWN_EGG);
        });
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output ->
			output.insertAfter(Items.BAMBOO_CHEST_RAFT, SEQUOIA_BOAT, SEQUOIA_CHEST_BOAT,
				OLIVE_BOAT, OLIVE_CHEST_BOAT, DRAGONBLOOD_BOAT,
				DRAGONBLOOD_CHEST_BOAT, BOTTLE_TREE_BOAT, BOTTLE_TREE_CHEST_BOAT,
				TEAK_BOAT, TEAK_CHEST_BOAT, BANYAN_BOAT, BANYAN_CHEST_BOAT));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(output ->
			output.insertAfter(Items.APPLE, OLIVE));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output -> {
			output.insertAfter(Items.AMETHYST_SHARD, SALT, HALITE_SHARD);
			output.insertAfter(Items.RESIN_BRICK, DRAGONBLOOD_RESIN, DRAGONBLOOD_RESIN_BRICK);
		});
	}

	public static List<Item> allItems() {
		return List.copyOf(REGISTERED_ITEMS);
	}

	private static Item material(String name) {
		return register(name, new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)))));
	}

	private static Item boat(String name, EntityType<? extends AbstractBoat> type) {
		return register(name, new BoatItem(type, new Item.Properties()
				.setId(ResourceKey.create(Registries.ITEM, id(name)))
				.stacksTo(1).cookingFuel(ContextIntProviders.COOKING_TIME_BOATS)));
	}

	private static Item register(String name, Item item) {
		Identifier id = id(name);
		Item registeredItem = Registry.register(BuiltInRegistries.ITEM, id, item);
		REGISTERED_ITEMS.add(registeredItem);
		return registeredItem;
	}

	private static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, name);
	}
}

package mrkartoshki.rawlands.block;

import java.util.List;

import mrkartoshki.rawlands.Rawlands;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.type.BlockSetTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import static mrkartoshki.rawlands.block.ModBlocks.registerBlockOnly;

public final class WoodFamily {
    public static final WoodFamily OLIVE = new WoodFamily("olive", MapColor.TERRACOTTA_LIGHT_GREEN);
    public static final WoodFamily DRAGONBLOOD = new WoodFamily("dragonblood", MapColor.TERRACOTTA_RED);
    public static final WoodFamily BOTTLE_TREE = new WoodFamily("bottle_tree", MapColor.TERRACOTTA_ORANGE);

    private static final List<WoodFamily> ALL = List.of(OLIVE, DRAGONBLOOD, BOTTLE_TREE);

    public final Block log;
    public final Block sign;
    public final Block wallSign;
    public final Block hangingSign;
    public final Block wallHangingSign;
    public final Block shelf;

    private WoodFamily(String name, MapColor color) {
        Identifier id = Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, name);
        var set = new BlockSetTypeBuilder().register(id);
        var type = new WoodTypeBuilder().register(id, set);
        log = register(name + "_log", new RotatedPillarBlock(copy(name + "_log", Blocks.OAK_LOG, color)));
        Block wood = register(name + "_wood", new RotatedPillarBlock(copy(name + "_wood", Blocks.OAK_WOOD, color)));
        Block strippedLog = register("stripped_" + name + "_log",
            new RotatedPillarBlock(copy("stripped_" + name + "_log", Blocks.STRIPPED_OAK_LOG, color)));
        Block strippedWood = register("stripped_" + name + "_wood",
            new RotatedPillarBlock(copy("stripped_" + name + "_wood", Blocks.STRIPPED_OAK_WOOD, color)));
        Block planks = register(name + "_planks", new Block(copy(name + "_planks", Blocks.OAK_PLANKS, color)));
        Block stairs = register(name + "_stairs",
            new StairBlock(planks.defaultBlockState(), copy(name + "_stairs", Blocks.OAK_STAIRS, color)));
        Block slab = register(name + "_slab", new SlabBlock(copy(name + "_slab", Blocks.OAK_SLAB, color)));
        Block fence = register(name + "_fence", new FenceBlock(copy(name + "_fence", Blocks.OAK_FENCE, color)));
        Block gate = register(name + "_fence_gate",
            new FenceGateBlock(type, copy(name + "_fence_gate", Blocks.OAK_FENCE_GATE, color)));
        Block trapdoor = register(name + "_trapdoor",
            new TrapDoorBlock(set, copy(name + "_trapdoor", Blocks.OAK_TRAPDOOR, color)));
        Block button = register(name + "_button", new ButtonBlock(set, 30, copy(name + "_button", Blocks.OAK_BUTTON, color)));
        Block plate = register(name + "_pressure_plate",
            new PressurePlateBlock(set, copy(name + "_pressure_plate", Blocks.OAK_PRESSURE_PLATE, color)));

        Block door = registerBlockOnly(name + "_door", new DoorBlock(set, copy(name + "_door", Blocks.OAK_DOOR, color)));
        sign = registerBlockOnly(name + "_sign", new StandingSignBlock(type, copy(name + "_sign", Blocks.OAK_SIGN, color)));
        wallSign = registerBlockOnly(name + "_wall_sign", new WallSignBlock(type,
            copy(name + "_wall_sign", Blocks.OAK_WALL_SIGN, color)
                .overrideLootTable(sign.getLootTable()).overrideDescription(sign.getDescriptionId())));
        hangingSign = registerBlockOnly(name + "_hanging_sign", new CeilingHangingSignBlock(type,
            copy(name + "_hanging_sign", Blocks.OAK_HANGING_SIGN, color)));
        wallHangingSign = registerBlockOnly(name + "_wall_hanging_sign", new WallHangingSignBlock(type,
            copy(name + "_wall_hanging_sign", Blocks.OAK_WALL_HANGING_SIGN, color)
                .overrideLootTable(hangingSign.getLootTable()).overrideDescription(hangingSign.getDescriptionId())));
        shelf = registerBlockOnly(name + "_shelf", new ShelfBlock(copy(name + "_shelf", Blocks.OAK_SHELF, color)));

        registerItem(name + "_door", new DoubleHighBlockItem(door, fuel(name + "_door", ContextIntProviders.COOKING_TIME_WOOD_ITEMS_SMALL)));
        registerItem(name + "_sign", new StandingAndWallBlockItem(sign, wallSign, Direction.DOWN,
            fuel(name + "_sign", ContextIntProviders.COOKING_TIME_WOOD_ITEMS_SMALL).signText().stacksTo(16)));
        registerItem(name + "_hanging_sign", new HangingSignItem(hangingSign, wallHangingSign,
            itemProperties(name + "_hanging_sign").signText().stacksTo(16)
                .cookingFuel(ContextIntProviders.COOKING_TIME_HANGING_SIGNS)));
        registerItem(name + "_shelf", new BlockItem(shelf, fuel(name + "_shelf", ContextIntProviders.COOKING_TIME_WOOD_BLOCKS)
            .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)));

        var flammables = FlammableBlockRegistry.getDefaultInstance();
        List.of(log, wood, strippedLog, strippedWood).forEach(block -> flammables.add(block, 5, 5));
        List.of(planks, stairs, slab, fence, gate, door, trapdoor, sign, wallSign, hangingSign, wallHangingSign, shelf)
            .forEach(block -> flammables.add(block, 5, 20));
        var blocks = List.of(log, wood, strippedLog, strippedWood, planks, stairs, slab, fence, gate,
            door, trapdoor, button, plate, sign, hangingSign, shelf);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS)
            .register(output -> blocks.forEach(output::accept));
    }

    private static Block register(String name, Block block) {
        Block registered = registerBlockOnly(name, block);
        ResourceKey<ContextIntProvider> burnTime;
        if (block instanceof SlabBlock) {
            burnTime = ContextIntProviders.COOKING_TIME_WOOD_SLABS;
        } else if (block instanceof ButtonBlock) {
            burnTime = ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL;
        } else {
            burnTime = ContextIntProviders.COOKING_TIME_WOOD_BLOCKS;
        }
        registerItem(name, new BlockItem(registered, fuel(name, burnTime)));
        return registered;
    }

    private static Item.Properties fuel(String name, ResourceKey<ContextIntProvider> time) {
        return itemProperties(name).cookingFuel(time);
    }

    private static BlockBehaviour.Properties copy(String name, Block template, MapColor color) {
        return BlockBehaviour.Properties.ofFullCopy(template).mapColor(color)
            .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, name)));
    }

    private static Item.Properties itemProperties(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, name))).useBlockDescriptionPrefix();
    }

    private static void registerItem(String name, Item item) {
        Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, name), item);
    }

    public static List<WoodFamily> all() {
        return ALL;
    }
}

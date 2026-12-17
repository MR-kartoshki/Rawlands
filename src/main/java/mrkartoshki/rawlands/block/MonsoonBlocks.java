package mrkartoshki.rawlands.block;

import mrkartoshki.rawlands.Rawlands;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HangingRootsBlock;
import net.minecraft.world.level.block.MangroveRootsBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.TallFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.List;

public final class MonsoonBlocks {
    public static final Block TEAK_LEAVES = ExpansionBlocks.leaves("teak_leaves");
    public static final Block BANYAN_LEAVES = ExpansionBlocks.leaves("banyan_leaves");
    public static final Block TEAK_SAPLING = ExpansionBlocks.sapling("teak_sapling", "teak_tree");
    public static final Block BANYAN_SAPLING = ExpansionBlocks.sapling("banyan_sapling",
        WeightedList.<ResourceKey<Feature>>builder()
            .add(ResourceKey.create(Registries.FEATURE, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "mature_banyan_tree")), 3)
            .add(ResourceKey.create(Registries.FEATURE, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "monumental_banyan_tree")), 1)
            .build(), "banyan_tree");

    public static final Block BANYAN_AERIAL_ROOTS = aerialRoots("banyan_aerial_roots");
    public static final Block BANYAN_AERIAL_ROOTS_DENSE = aerialRoots("banyan_aerial_roots_dense");
    public static final Block BANYAN_ROOT_TANGLE = roots("banyan_root_tangle", MapColor.WOOD);
    public static final Block MUDDY_BANYAN_ROOTS = roots("muddy_banyan_roots", MapColor.DIRT);

    public static final Block ELEPHANT_EAR = ModBlocks.registerBlockOnly("elephant_ear",
        new TallFlowerBlock(ExpansionBlocks.plantProperties("elephant_ear")));
    public static final Block WILD_GINGER = ExpansionBlocks.plant("wild_ginger");
    public static final Block MONSOON_FERN = ExpansionBlocks.plant("monsoon_fern");
    public static final MultifaceBlock EPIPHYTIC_ORCHID = epiphyte("epiphytic_orchid");
    public static final MultifaceBlock EPIPHYTIC_ORCHID_WHITE = epiphyte("epiphytic_orchid_white");
    public static final MultifaceBlock BIRDS_NEST_FERN = epiphyte("birds_nest_fern");
    public static final MultifaceBlock CLIMBING_FIG = epiphyte("climbing_fig");
    public static final Block TROPICAL_LEAF_LITTER = ExpansionBlocks.litter("tropical_leaf_litter");
    public static final Block WET_TROPICAL_LEAF_LITTER = ExpansionBlocks.litter("wet_tropical_leaf_litter");

    private MonsoonBlocks() {}

    public static void register() {
        var id = BuiltInRegistries.BLOCK.getKey(ELEPHANT_EAR);
        Registry.register(BuiltInRegistries.ITEM, id, new DoubleHighBlockItem(ELEPHANT_EAR,
            new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()
                .compostable(ContextIntProviders.COMPOSTABLE_MEDIUM)));
        var fire = FlammableBlockRegistry.getDefaultInstance();
        List.of(TEAK_LEAVES, BANYAN_LEAVES).forEach(block -> fire.add(block, 30, 60));
        List.of(BANYAN_AERIAL_ROOTS, BANYAN_AERIAL_ROOTS_DENSE, BANYAN_ROOT_TANGLE).forEach(block -> fire.add(block, 5, 20));

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(output -> {
            output.insertAfter(Items.HANGING_ROOTS, BANYAN_AERIAL_ROOTS, BANYAN_AERIAL_ROOTS_DENSE,
                BANYAN_ROOT_TANGLE, MUDDY_BANYAN_ROOTS);
            output.insertAfter(Items.LARGE_FERN, ELEPHANT_EAR, MONSOON_FERN, WILD_GINGER,
                BIRDS_NEST_FERN, EPIPHYTIC_ORCHID, EPIPHYTIC_ORCHID_WHITE, CLIMBING_FIG);
            output.insertAfter(Items.LEAF_LITTER, TROPICAL_LEAF_LITTER, WET_TROPICAL_LEAF_LITTER);
        });
    }

    private static Block aerialRoots(String name) {
        return ModBlocks.register(name, new HangingRootsBlock(ExpansionBlocks.plantProperties(name).noOcclusion()) {
            @Override
            protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
                BlockState above = level.getBlockState(pos.above());
                return above.is(BANYAN_AERIAL_ROOTS) || above.is(BANYAN_AERIAL_ROOTS_DENSE)
                    || super.canSurvive(state, level, pos);
            }

            @Override
            protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                             Direction direction, BlockPos neighbor, BlockState adjacent, RandomSource random) {
                BlockState updated = super.updateShape(state, level, ticks, pos, direction, neighbor, adjacent, random);
                return updated.isAir() && state.getValue(BlockStateProperties.WATERLOGGED)
                    ? Blocks.WATER.defaultBlockState() : updated;
            }
        }, ContextIntProviders.COMPOSTABLE_LOW);
    }

    private static Block roots(String name, MapColor color) {
        return ModBlocks.register(name, new MangroveRootsBlock(ModBlocks.properties(name).mapColor(color)
            .strength(0.7f).noOcclusion().sound(BlockSoundSets.WOOD)) {});
    }

    private static MultifaceBlock epiphyte(String name) {
        var plant = new MultifaceBlock(ExpansionBlocks.plantProperties(name).noOcclusion()) {
            @Override
            public boolean isValidStateForPlacement(BlockGetter level, BlockState state, BlockPos pos, Direction face) {
                return level.getBlockState(pos.relative(face)).is(BlockTags.LOGS)
                    && super.isValidStateForPlacement(level, state, pos, face);
            }

            @Override
            protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                             Direction direction, BlockPos neighbor, BlockState adjacent, RandomSource random) {
                if (hasFace(state, direction) && !adjacent.is(BlockTags.LOGS)) {
                    state = state.setValue(getFaceProperty(direction), false);
                }
                BlockState updated = super.updateShape(state, level, ticks, pos, direction, neighbor, adjacent, random);
                return updated.isAir() && state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : updated;
            }
        };
        ModBlocks.register(name, plant, ContextIntProviders.COMPOSTABLE_MEDIUM);
        return plant;
    }
}

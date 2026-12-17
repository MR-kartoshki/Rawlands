package mrkartoshki.rawlands.block;

import java.util.List;

import mrkartoshki.rawlands.Rawlands;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PlaceOnFluidBlockItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeafLitterBlock;
import net.minecraft.world.level.block.LilyPadBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.TallFlowerBlock;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.Feature;

import static mrkartoshki.rawlands.block.ModBlocks.properties;
import static mrkartoshki.rawlands.block.ModBlocks.register;
import static mrkartoshki.rawlands.block.ModBlocks.registerBlockOnly;

public final class ExpansionBlocks {
    public static final TagKey<Block> ROCK_GROWTH = TagKey.create(Registries.BLOCK, id("rock_growth"));

    public static final Block OLIVE_LEAF_LITTER = litter("olive_leaf_litter");
    public static final Block DRY_LEAF_LITTER = litter("dry_leaf_litter");

    public static final Block LIMESTONE = stone("limestone");
    public static final Block LAYERED_LIMESTONE = stone("layered_limestone");
    public static final Block WEATHERED_LIMESTONE = stone("weathered_limestone");
    public static final Block LIMESTONE_RUBBLE = stone("limestone_rubble");
    public static final Block MOSSY_LIMESTONE = stone("mossy_limestone");
    public static final Block LIMESTONE_DRIPSTONE_BLOCK = stone("limestone_dripstone_block");
    public static final Block LIMESTONE_BRICKS = stone("limestone_bricks");
    public static final Block CRACKED_LIMESTONE_BRICKS = stone("cracked_limestone_bricks");
    public static final Block MOSSY_LIMESTONE_BRICKS = stone("mossy_limestone_bricks");
    public static final Block LIMESTONE_TILES = stone("limestone_tiles");
    public static final Block CHISELED_LIMESTONE = stone("chiseled_limestone");
    public static final Block CUT_LIMESTONE = stone("cut_limestone");
    public static final Block POLISHED_LIMESTONE = stone("polished_limestone");
    public static final Block LIMESTONE_PILLAR = mineralPillar("limestone_pillar");
    public static final Block TRAVERTINE = stone("travertine");
    public static final Block TRAVERTINE_BRICKS = stone("travertine_bricks");
    public static final Block CRACKED_TRAVERTINE_BRICKS = stone("cracked_travertine_bricks");
    public static final Block TRAVERTINE_TILES = stone("travertine_tiles");
    public static final Block CHISELED_TRAVERTINE = stone("chiseled_travertine");
    public static final Block CUT_TRAVERTINE = stone("cut_travertine");
    public static final Block POLISHED_TRAVERTINE = stone("polished_travertine");
    public static final Block TRAVERTINE_PILLAR = mineralPillar("travertine_pillar");
    public static final Block CALCITE_CRUST = stone("calcite_crust");
    public static final Block ROCKY_SOIL = soil("rocky_soil", MapColor.TERRACOTTA_BROWN);
    public static final Block KARST_GRASS = soil("karst_grass_block", MapColor.GRASS);
    public static final Block CLIFF_FERN = plant("cliff_fern");
    public static final Block LARGE_CLIFF_FERN = tallPlant("large_cliff_fern");
    public static final Block KARST_SHRUB = plant("karst_shrub");
    public static final Block ROCK_ORCHID = plant("rock_orchid");
    public static final Block STONECROP = plant("stonecrop");
    public static final Block CLIFF_VINES = register("cliff_vines", new VineBlock(plantProperties("cliff_vines")));
    public static final Block PALE_LICHEN = register("pale_lichen", new MultifaceBlock(plantProperties("pale_lichen")));
    public static final Block POINTED_LIMESTONE = dripstone("pointed_limestone_dripstone", LIMESTONE_DRIPSTONE_BLOCK);

    public static final Block RED_SOIL = soil("red_soil", MapColor.TERRACOTTA_RED);
    public static final Block ROOTED_RED_SOIL = soil("rooted_red_soil", MapColor.TERRACOTTA_RED);
    public static final Block ROCKY_RED_SOIL = soil("rocky_red_soil", MapColor.TERRACOTTA_RED);
    public static final Block DRY_GRASS = soil("dry_grass_block", MapColor.TERRACOTTA_YELLOW);
    public static final Block ROCKY_PLATEAU = stone("rocky_plateau");
    public static final Block LIMESTONE_SCATTER = soil("limestone_scatter", MapColor.TERRACOTTA_RED);
    public static final Block DRAGONBLOOD_ROOT = root("dragonblood_root");
    public static final Block BOTTLE_TREE_ROOT = root("bottle_tree_root");
    public static final Block DRAGONBLOOD_LEAVES = leaves("dragonblood_leaves");
    public static final Block FLOWERING_DRAGONBLOOD_LEAVES = leaves("flowering_dragonblood_leaves");
    public static final Block BOTTLE_TREE_LEAVES = leaves("bottle_tree_leaves");
    public static final Block FLOWERING_BOTTLE_TREE_LEAVES = leaves("flowering_bottle_tree_leaves");
    public static final Block DRAGONBLOOD_SAPLING = sapling("dragonblood_sapling", "dragonblood_young", "dragonblood_mature");
    public static final Block FLOWERING_DRAGONBLOOD_SAPLING = sapling("flowering_dragonblood_sapling", "flowering_dragonblood_tree");
    public static final Block BOTTLE_TREE_SAPLING = sapling("bottle_tree_sapling", "bottle_tree_young", "bottle_tree_mature");
    public static final Block FLOWERING_BOTTLE_TREE_SAPLING = sapling("flowering_bottle_tree_sapling", "flowering_bottle_tree");
    public static final Block ALOE = plant("aloe");
    public static final Block TALL_ALOE = tallPlant("tall_aloe");
    public static final Block ROCK_SUCCULENT = plant("rock_succulent");
    public static final Block THORN_SHRUB = plant("thorn_shrub");
    public static final Block SILVERLEAF_SHRUB = plant("silverleaf_shrub");
    public static final Block DESERT_ROSE = plant("desert_rose");
    public static final Block BLOOMING_DESERT_ROSE = plant("blooming_desert_rose_bush");
    public static final Block DESERT_LILY = plant("desert_lily");
    public static final Block SOCOTRAN_VIOLET = plant("socotran_violet");
    public static final Block DRAGONBLOOD_RESIN_BLOCK = resin("dragonblood_resin_block");
    public static final Block DRAGONBLOOD_RESIN_BRICKS = resin("dragonblood_resin_bricks");
    public static final Block POLISHED_DRAGONBLOOD_RESIN = resin("polished_dragonblood_resin");
    public static final Block CHISELED_DRAGONBLOOD_RESIN = resin("chiseled_dragonblood_resin");
    public static final Block DRAGONBLOOD_RESIN_CLUMP = register("dragonblood_resin_clump",
        new MultifaceBlock(plantProperties("dragonblood_resin_clump").sound(BlockSoundSets.RESIN)));
    public static final Block RESIN_COATED_DRAGONBLOOD_LOG = register("resin_coated_dragonblood_log",
        new ResinLogBlock(properties("resin_coated_dragonblood_log").mapColor(MapColor.TERRACOTTA_RED)
            .strength(2).sound(BlockSoundSets.WOOD).ignitedByLava().randomTicks()));

    public static final Block LAYERED_SALT = salt("layered_salt");
    public static final Block PINK_SALT = salt("pink_salt");
    public static final Block BRINE_CRUST = salt("brine_crust");
    public static final Block HALITE = salt("halite_block");
    public static final Block SALT_DRIPSTONE_BLOCK = salt("salt_dripstone_block");
    public static final Block SALT_BRICKS = salt("salt_bricks");
    public static final Block CRACKED_SALT_BRICKS = salt("cracked_salt_bricks");
    public static final Block SALT_TILES = salt("salt_tiles");
    public static final Block CHISELED_SALT = salt("chiseled_salt");
    public static final Block POLISHED_SALT = salt("polished_salt");
    public static final Block SALT_PILLAR = mineralPillar("salt_pillar");
    public static final Block POINTED_SALT = dripstone("pointed_salt_dripstone", SALT_DRIPSTONE_BLOCK);
    public static final Block SMALL_SALT_CLUSTER = cluster("salt_cluster_small", 3, 5);
    public static final Block MEDIUM_SALT_CLUSTER = cluster("salt_cluster_medium", 4, 4);
    public static final Block LARGE_SALT_CLUSTER = cluster("salt_cluster_large", 7, 3);

    public static final Block GNEISS = stone("gneiss");
    public static final Block BANDED_GNEISS = stone("banded_gneiss");
    public static final Block CRACKED_GNEISS_BRICKS = stone("cracked_gneiss_bricks");
    public static final Block GNEISS_BRICKS = stone("gneiss_bricks");
    public static final Block POLISHED_GNEISS = stone("polished_gneiss");
    public static final Block WEATHERED_GNEISS = stone("weathered_gneiss");
    public static final Block FROST_CRACKED_GNEISS = stone("frost_cracked_gneiss");
    public static final Block WAVE_WORN_SHALE = stone("wave_worn_shale");
    public static final Block CROSS_BEDDED_SANDSTONE = stone("cross_bedded_sandstone");
    public static final Block SILT = soil("silt", MapColor.DIRT);
    public static final Block WET_SILT = soil("wet_silt", MapColor.DIRT);
    public static final Block GLACIAL_TILL = soil("glacial_till", MapColor.DIRT);
    public static final Block ROUNDED_RIVER_GRAVEL = soil("rounded_river_gravel", MapColor.DIRT);
    public static final Block WIND_RIPPLED_SAND = soil("wind_rippled_sand", MapColor.SAND);
    public static final Block OASIS_SEDGE = plant("oasis_sedge");
    public static final Block DUCKWEED = registerBlockOnly("duckweed", new LilyPadBlock(plantProperties("duckweed")));
    public static final Block REED_CLUMP = plant("reed_clump");
    public static final Block COTTONGRASS = plant("cottongrass");
    public static final Block SEA_ASTER = plant("sea_aster");
    public static final Block SEA_THRIFT = plant("sea_thrift");
    public static final Block FEATHER_GRASS = plant("feather_grass");
    public static final Block PRAIRIE_CONEFLOWER = plant("prairie_coneflower");
    public static final Block TALL_BUNCHGRASS = tallPlant("tall_bunchgrass");

    public static final Block DEAD_FERN = plant("dead_fern");
    public static final Block TALL_DEAD_FERN = registerBlockOnly("tall_dead_fern",
        new DoublePlantBlock(plantProperties("tall_dead_fern")));
    public static final Block DEAD_BRAMBLE = plant("dead_bramble");
    public static final Block WITHERED_WILDFLOWERS = plant("withered_wildflowers");

    private ExpansionBlocks() {}

    public static void registerAll() {
        var fernId = id("tall_dead_fern");
        Registry.register(BuiltInRegistries.ITEM, fernId, new DoubleHighBlockItem(TALL_DEAD_FERN,
            new Item.Properties().setId(ResourceKey.create(Registries.ITEM, fernId)).useBlockDescriptionPrefix()
                .compostable(ContextIntProviders.COMPOSTABLE_MEDIUM)));
        Registry.register(BuiltInRegistries.ITEM, id("duckweed"), new PlaceOnFluidBlockItem(DUCKWEED,
            new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id("duckweed"))).useBlockDescriptionPrefix()));
        var limestone = masonry("limestone", LIMESTONE);
        var limestoneBricks = masonry("limestone_brick", LIMESTONE_BRICKS);
        var travertine = masonry("travertine", TRAVERTINE);
        var travertineBricks = masonry("travertine_brick", TRAVERTINE_BRICKS);
        var saltBricks = masonry("salt_brick", SALT_BRICKS);
        var resinBricks = masonry("dragonblood_resin_brick", DRAGONBLOOD_RESIN_BRICKS);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(output -> {
            output.insertAfter(Items.POLISHED_ANDESITE_SLAB, GNEISS, BANDED_GNEISS, WEATHERED_GNEISS,
                FROST_CRACKED_GNEISS, POLISHED_GNEISS, GNEISS_BRICKS, CRACKED_GNEISS_BRICKS, WAVE_WORN_SHALE,
                LIMESTONE, limestone.stairs(), limestone.slab(), limestone.wall(), LAYERED_LIMESTONE,
                WEATHERED_LIMESTONE, LIMESTONE_RUBBLE, MOSSY_LIMESTONE, POLISHED_LIMESTONE, CUT_LIMESTONE,
                CHISELED_LIMESTONE, LIMESTONE_PILLAR, LIMESTONE_BRICKS,
                limestoneBricks.stairs(), limestoneBricks.slab(), limestoneBricks.wall(),
                CRACKED_LIMESTONE_BRICKS, MOSSY_LIMESTONE_BRICKS, LIMESTONE_TILES,
                TRAVERTINE, travertine.stairs(), travertine.slab(), travertine.wall(), POLISHED_TRAVERTINE,
                CUT_TRAVERTINE, CHISELED_TRAVERTINE, TRAVERTINE_PILLAR, TRAVERTINE_BRICKS,
                travertineBricks.stairs(), travertineBricks.slab(), travertineBricks.wall(),
                CRACKED_TRAVERTINE_BRICKS, TRAVERTINE_TILES);
            output.insertAfter(Items.CUT_RED_SANDSTONE_SLAB, CROSS_BEDDED_SANDSTONE);
            output.insertAfter(Items.SMOOTH_QUARTZ_SLAB, ModBlocks.SALT_BLOCK, LAYERED_SALT, PINK_SALT,
                POLISHED_SALT, CHISELED_SALT, SALT_PILLAR, SALT_BRICKS,
                saltBricks.stairs(), saltBricks.slab(), saltBricks.wall(), CRACKED_SALT_BRICKS, SALT_TILES);
            output.insertAfter(Items.CHISELED_RESIN_BRICKS, DRAGONBLOOD_RESIN_BLOCK, POLISHED_DRAGONBLOOD_RESIN,
                DRAGONBLOOD_RESIN_BRICKS, resinBricks.stairs(), resinBricks.slab(), resinBricks.wall(),
                CHISELED_DRAGONBLOOD_RESIN);
        });
        var flammables = FlammableBlockRegistry.getDefaultInstance();
        List.of(DRAGONBLOOD_LEAVES, FLOWERING_DRAGONBLOOD_LEAVES, BOTTLE_TREE_LEAVES, FLOWERING_BOTTLE_TREE_LEAVES)
            .forEach(block -> flammables.add(block, 30, 60));
        List.of(DRAGONBLOOD_ROOT, BOTTLE_TREE_ROOT, RESIN_COATED_DRAGONBLOOD_LOG)
            .forEach(block -> flammables.add(block, 5, 5));
    }

    private record Masonry(Block stairs, Block slab, Block wall) {}

    private static Masonry masonry(String name, Block base) {
        return new Masonry(
            register(name + "_stairs", new StairBlock(base.defaultBlockState(), stoneProperties(name + "_stairs"))),
            register(name + "_slab", new SlabBlock(stoneProperties(name + "_slab"))),
            register(name + "_wall", new WallBlock(stoneProperties(name + "_wall"))));
    }

    private static Block stone(String name) {
        return register(name, new Block(stoneProperties(name)));
    }

    private static Block mineralPillar(String name) {
        return register(name, new RotatedPillarBlock(stoneProperties(name)));
    }

    private static BlockBehaviour.Properties stoneProperties(String name) {
        return properties(name).mapColor(MapColor.TERRACOTTA_WHITE).strength(1.5f, 4.5f)
            .sound(BlockSoundSets.CALCITE).requiresCorrectToolForDrops();
    }

    private static Block salt(String name) {
        return register(name, new Block(properties(name).mapColor(MapColor.QUARTZ).strength(0.7f)
            .sound(BlockSoundSets.CALCITE)));
    }

    private static Block resin(String name) {
        return register(name, new Block(properties(name).mapColor(MapColor.TERRACOTTA_RED)
            .strength(0.8f).sound(BlockSoundSets.RESIN)));
    }

    private static Block soil(String name, MapColor color) {
        return register(name, new Block(properties(name).mapColor(color).strength(0.6f).sound(BlockSoundSets.GRAVEL)));
    }

    private static Block root(String name) {
        return register(name, new RotatedPillarBlock(properties(name).mapColor(MapColor.WOOD)
            .strength(2).sound(BlockSoundSets.WOOD).ignitedByLava()));
    }

    static Block litter(String name) {
        return register(name, new LeafLitterBlock(plantProperties(name).replaceable()), ContextIntProviders.COMPOSTABLE_LOW);
    }

    static Block leaves(String name) {
        return register(name, new TintedParticleLeavesBlock(0.0f, properties(name).mapColor(MapColor.PLANT)
            .strength(0.2f).randomTicks().sound(BlockSoundSets.GRASS).noOcclusion().ignitedByLava()),
            ContextIntProviders.COMPOSTABLE_LOW);
    }

    static Block sapling(String name, String... features) {
        return sapling(name, WeightedList.of(), features);
    }

    static Block sapling(String name, WeightedList<ResourceKey<Feature>> megaTrees, String... features) {
        var trees = WeightedList.of(java.util.Arrays.stream(features)
            .map(feature -> ResourceKey.create(Registries.FEATURE, id(feature)))
            .map(key -> new net.minecraft.util.random.Weighted<>(key, 1)).toList());
        var grow = new TreeGrower(trees, megaTrees, WeightedList.of(), null);
        return register(name, new SaplingBlock(grow, plantProperties(name).randomTicks()) {
            @Override
            protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
                return super.mayPlaceOn(state, level, pos) || state.is(ROCK_GROWTH);
            }
        }, ContextIntProviders.COMPOSTABLE_LOW);
    }

    static Block plant(String name) {
        return register(name, new VegetationBlock(plantProperties(name)) {
            @Override
            protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
                return super.mayPlaceOn(state, level, pos) || state.is(ROCK_GROWTH);
            }
        }, ContextIntProviders.COMPOSTABLE_MEDIUM);
    }

    private static Block tallPlant(String name) {
        return register(name, new TallFlowerBlock(plantProperties(name)) {
            @Override
            protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
                return super.mayPlaceOn(state, level, pos) || state.is(ROCK_GROWTH);
            }
        }, ContextIntProviders.COMPOSTABLE_MEDIUM);
    }

    static BlockBehaviour.Properties plantProperties(String name) {
        return properties(name).mapColor(MapColor.PLANT).noCollision().instabreak().sound(BlockSoundSets.GRASS);
    }

    private static Block dripstone(String name, Block base) {
        return register(name, new PointedDripstoneBlock(base.defaultBlockState(), properties(name)
            .mapColor(MapColor.TERRACOTTA_WHITE).strength(1.5f).noOcclusion()
            .sound(BlockSoundSets.POINTED_DRIPSTONE).dynamicShape().offsetType(BlockBehaviour.OffsetType.XZ)));
    }

    private static Block cluster(String name, int height, int inset) {
        return register(name, new AmethystClusterBlock(height, inset, properties(name).noOcclusion()
            .mapColor(MapColor.QUARTZ).strength(1.1f).sound(BlockSoundSets.AMETHYST_CLUSTER).requiresCorrectToolForDrops()));
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, name);
    }
}

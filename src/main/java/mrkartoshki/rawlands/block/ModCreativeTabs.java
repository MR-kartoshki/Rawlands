package mrkartoshki.rawlands.block;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import static mrkartoshki.rawlands.block.ExpansionBlocks.*;
import static mrkartoshki.rawlands.block.ModBlocks.*;

public final class ModCreativeTabs {
    private ModCreativeTabs() {}

    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(output -> {
            output.insertAfter(Items.OAK_LOG, HOLLOW_OAK_LOG);
            output.insertAfter(Items.DARK_OAK_LOG, HOLLOW_DARK_OAK_LOG);
            output.insertAfter(HOLLOW_DARK_OAK_LOG, HollowLogs.additionalVariants());
            List<ItemLike> wood = new ArrayList<>(List.of(SEQUOIA_LOG, SEQUOIA_WOOD, STRIPPED_SEQUOIA_LOG,
                STRIPPED_SEQUOIA_WOOD, SEQUOIA_PLANKS, SEQUOIA_STAIRS, SEQUOIA_SLAB, SEQUOIA_FENCE,
                SEQUOIA_FENCE_GATE, SEQUOIA_DOOR, SEQUOIA_TRAPDOOR, SEQUOIA_PRESSURE_PLATE, SEQUOIA_BUTTON));
            WoodFamily.all().forEach(family -> wood.addAll(family.buildingBlocks));
            output.insertAfter(Items.WARPED_BUTTON, wood.toArray(ItemLike[]::new));
        });

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(output -> {
            output.insertAfter(Items.OAK_LOG, HOLLOW_OAK_LOG);
            output.insertAfter(Items.DARK_OAK_LOG, HOLLOW_DARK_OAK_LOG);
            output.insertAfter(HOLLOW_DARK_OAK_LOG, HollowLogs.additionalVariants());
            output.insertAfter(Items.ROOTED_DIRT, KARST_GRASS, ROCKY_SOIL, RED_SOIL, ROOTED_RED_SOIL, ROCKY_RED_SOIL);
            output.insertAfter(Items.CLAY, SILT, WET_SILT);
            output.insertAfter(Items.GRAVEL, ROUNDED_RIVER_GRAVEL, GLACIAL_TILL, LIMESTONE_RUBBLE);
            output.insertAfter(Items.RED_SANDSTONE, WIND_RIPPLED_SAND, CROSS_BEDDED_SANDSTONE,
                SALT_BLOCK, COARSE_SALT, FINE_SALT, LAYERED_SALT, PINK_SALT, BRINE_CRUST);
            output.insertAfter(Items.TUFF, GNEISS, BANDED_GNEISS, WEATHERED_GNEISS, FROST_CRACKED_GNEISS,
                WAVE_WORN_SHALE, LIMESTONE, LAYERED_LIMESTONE, WEATHERED_LIMESTONE, MOSSY_LIMESTONE,
                ROCKY_PLATEAU, LIMESTONE_SCATTER, TRAVERTINE, CALCITE_CRUST);
            output.insertAfter(Items.POINTED_DRIPSTONE, LIMESTONE_DRIPSTONE_BLOCK, POINTED_LIMESTONE,
                SALT_DRIPSTONE_BLOCK, POINTED_SALT);
            output.insertAfter(Items.AMETHYST_CLUSTER, HALITE, SMALL_SALT_CLUSTER, MEDIUM_SALT_CLUSTER, LARGE_SALT_CLUSTER);
            output.insertAfter(Items.POPLAR_LOG, SEQUOIA_LOG, WoodFamily.OLIVE.log, WoodFamily.DRAGONBLOOD.log,
                RESIN_COATED_DRAGONBLOOD_LOG, DRAGONBLOOD_ROOT, WoodFamily.BOTTLE_TREE.log, BOTTLE_TREE_ROOT,
                WoodFamily.TEAK.log, WoodFamily.BANYAN.log);
            output.insertAfter(Items.YELLOW_POPLAR_LEAVES, SEQUOIA_LEAVES, OLIVE_LEAVES, FLOWERING_OLIVE_LEAVES,
                FRUITING_OLIVE_LEAVES, DRAGONBLOOD_LEAVES, FLOWERING_DRAGONBLOOD_LEAVES, BOTTLE_TREE_LEAVES,
                FLOWERING_BOTTLE_TREE_LEAVES, MonsoonBlocks.TEAK_LEAVES, MonsoonBlocks.BANYAN_LEAVES);
            output.insertAfter(Items.POPLAR_SAPLING, SEQUOIA_SAPLING, OLIVE_SAPLING, DRAGONBLOOD_SAPLING,
                FLOWERING_DRAGONBLOOD_SAPLING, BOTTLE_TREE_SAPLING, FLOWERING_BOTTLE_TREE_SAPLING, MonsoonBlocks.TEAK_SAPLING, MonsoonBlocks.BANYAN_SAPLING);
            output.insertAfter(Items.DEAD_BUSH, DEAD_FERN, TALL_DEAD_FERN, DEAD_BRAMBLE, WITHERED_WILDFLOWERS,
                DRY_SCRUB, KARST_SHRUB, THORN_SHRUB, SILVERLEAF_SHRUB,
                DRY_GRASS, FEATHER_GRASS, CLIFF_FERN, STONECROP, NIGHTSHADE);
            output.insertAfter(Items.WITHER_ROSE, BROADLEAF_LUPINE, ROCK_ORCHID, DESERT_ROSE, BLOOMING_DESERT_ROSE,
                DESERT_LILY, SOCOTRAN_VIOLET, SEA_ASTER, SEA_THRIFT, PRAIRIE_CONEFLOWER);
            output.insertAfter(Items.LEAF_LITTER, OLIVE_LEAF_LITTER, DRY_LEAF_LITTER);
            output.insertAfter(Items.CACTUS, ALOE, TALL_ALOE, ROCK_SUCCULENT);
            output.insertAfter(Items.VINE, CLIFF_VINES);
            output.insertAfter(Items.GLOW_LICHEN, PALE_LICHEN);
            output.insertAfter(Items.DRY_TALL_GRASS, LARGE_CLIFF_FERN, TALL_BUNCHGRASS, COTTONGRASS,
                OASIS_SEDGE, REED_CLUMP, SHORT_CATTAIL, TALL_CATTAIL);
            output.insertAfter(Items.LILY_PAD, DELTA_LILY, DUCKWEED);
            output.insertAfter(Items.RESIN_BLOCK, DRAGONBLOOD_RESIN_BLOCK, DRAGONBLOOD_RESIN_CLUMP);
        });

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
            output.insertAfter(Items.WARPED_SHELF, SEQUOIA_SHELF, WoodFamily.OLIVE.shelf, WoodFamily.DRAGONBLOOD.shelf,
                WoodFamily.BOTTLE_TREE.shelf, WoodFamily.TEAK.shelf, WoodFamily.BANYAN.shelf);
            output.insertAfter(Items.WARPED_HANGING_SIGN, SEQUOIA_SIGN, SEQUOIA_HANGING_SIGN,
                WoodFamily.OLIVE.sign, WoodFamily.OLIVE.hangingSign, WoodFamily.DRAGONBLOOD.sign,
                WoodFamily.DRAGONBLOOD.hangingSign, WoodFamily.BOTTLE_TREE.sign, WoodFamily.BOTTLE_TREE.hangingSign,
                WoodFamily.TEAK.sign, WoodFamily.TEAK.hangingSign, WoodFamily.BANYAN.sign, WoodFamily.BANYAN.hangingSign);
        });
    }
}

package mrkartoshki.rawlands.world.feature;

import mrkartoshki.rawlands.Rawlands;
import mrkartoshki.rawlands.world.tree.SculptedTrunkPlacer;
import mrkartoshki.rawlands.world.tree.ClusterFoliagePlacer;
import mrkartoshki.rawlands.world.placement.DragonbloodSites;
import mrkartoshki.rawlands.world.placement.HabitatFilter;
import mrkartoshki.rawlands.world.placement.TropicalTreeGround;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;

public class ModFeatures {

    public static final Feature DEAD_CORAL_TREE =
        new DeadCoralTreeFeature();

    public static final Feature DEAD_OAK_TREE =
        new DeadOakFeature();

    public static final Feature DEAD_DARK_OAK_TREE =
        new DeadDarkOakFeature();

    public static final Feature DEAD_STUMP =
        new DeadStumpFeature();

    public static final Feature FALLEN_DEAD_LOG =
        new FallenDeadLogFeature();

    public static final Feature DEAD_THICK_DARK_OAK_TREE =
        new DeadThickDarkOakFeature();

    public static final Feature ALPINE_FOREST_OAK_TREE =
        new ProceduralTreeFeature(
            Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState(),
            5, 3, 0.32, 3, 3, 0.0, 0.0
        );

    public static final Feature MOSSWOOD_FOREST_OAK_TREE =
        new ProceduralTreeFeature(
            Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState(),
            5, 4, 0.32, 4, 3, 0.0, 0.05
        );

    public static final Feature AZALEA_TREE =
        new SmallAzaleaTreeFeature();

    public static final Feature TALL_AZALEA_TREE =
        new TallAzaleaTreeFeature();

    public static final Feature GIANT_MUSHROOM =
        new GiantMushroomFeature();

    public static final Feature SEQUOIA_TREE =
        new SequoiaTreeFeature();

    public static void register() {
        SculptedTrunkPlacer.register();
        ClusterFoliagePlacer.register();
        DragonbloodSites.register();
        HabitatFilter.register();
        TropicalTreeGround.register();
        Registry.register(BuiltInRegistries.FEATURE_TYPE, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "abyssal_ecosystem"), AbyssalEcosystemFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "coral_reef"), CoralReefFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "limestone_arch"), LimestoneArchFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "mineral_pools"), MineralPoolsFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "mineral_formations"), MineralFormationsFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "cliff_growth"), CliffGrowthFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "salt_collapse"), SaltCollapseFeature.CODEC);
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "dead_coral_tree"),
            DEAD_CORAL_TREE.codec()
        );
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "larger_block_blob"),
            LargerBlockBlobFeature.CODEC
        );
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "dead_oak_tree"),
            DEAD_OAK_TREE.codec()
        );
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "dead_dark_oak_tree"),
            DEAD_DARK_OAK_TREE.codec()
        );
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "dead_stump"),
            DEAD_STUMP.codec()
        );
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "fallen_dead_log"),
            FALLEN_DEAD_LOG.codec()
        );
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "dead_thick_dark_oak_tree"),
            DEAD_THICK_DARK_OAK_TREE.codec()
        );
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "alpine_forest_oak_tree"),
            ALPINE_FOREST_OAK_TREE.codec()
        );
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "mosswood_forest_oak_tree"),
            MOSSWOOD_FOREST_OAK_TREE.codec()
        );
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "azalea_tree"),
            AZALEA_TREE.codec()
        );
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "tall_azalea_tree"),
            TALL_AZALEA_TREE.codec()
        );
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "giant_mushroom"),
            GIANT_MUSHROOM.codec()
        );
        Registry.register(
            BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "sequoia_tree"),
            SEQUOIA_TREE.codec()
        );
    }
}

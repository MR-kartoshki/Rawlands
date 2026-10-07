package mrkartoshki.rawlands.block;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;

import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.levelgen.feature.Feature;

public class OliveSaplingBlock extends SaplingBlock {
    public OliveSaplingBlock(TreeGrower treeGrower, Properties properties) {
        super(treeGrower, properties);
    }
    public static final TreeGrower OLIVE_TREE = new TreeGrower(
            "olive",
            WeightedList.of(
                    new Weighted<>(ResourceKey.<Feature>create(Registries.FEATURE, Identifier.fromNamespaceAndPath("rawlands", "olive_tree")), 3),
                    new Weighted<>(ResourceKey.<Feature>create(Registries.FEATURE, Identifier.fromNamespaceAndPath("rawlands", "olive_tree_alt")), 2)),
            WeightedList.of(), WeightedList.of(), null
    );
}

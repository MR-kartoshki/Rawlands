package mrkartoshki.rawlands.block;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class HollowLogs {
    private static final String[] SOURCES = {
        "minecraft:acacia_log", "minecraft:birch_log", "minecraft:jungle_log", "minecraft:spruce_log",
        "minecraft:cherry_log", "minecraft:mangrove_log", "minecraft:pale_oak_log", "rawlands:sequoia_log",
        "rawlands:banyan_log", "rawlands:bottle_tree_log", "rawlands:olive_log", "rawlands:teak_log",
        "minecraft:poplar_log", "rawlands:dragonblood_log", "minecraft:crimson_stem", "minecraft:warped_stem"
    };
    private static final Map<Block, Block> VARIANTS = new LinkedHashMap<>();

    private HollowLogs() {}

    public static void register() {
        VARIANTS.put(Blocks.OAK_LOG, ModBlocks.HOLLOW_OAK_LOG);
        VARIANTS.put(Blocks.DARK_OAK_LOG, ModBlocks.HOLLOW_DARK_OAK_LOG);
        for (String sourceName : SOURCES) {
            Identifier sourceId = Identifier.parse(sourceName);
            Block source = BuiltInRegistries.BLOCK.getOptional(sourceId).orElseThrow();
            String name = "hollow_" + sourceId.getPath();
            var properties = BlockBehaviour.Properties.ofFullCopy(source)
                .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("rawlands", name)))
                .overrideDescription("block.rawlands." + name)
                .overrideLootTable(Optional.of(ResourceKey.create(Registries.LOOT_TABLE,
                    Identifier.fromNamespaceAndPath("rawlands", "blocks/" + name))));
            VARIANTS.put(source, ModBlocks.register(name, new HollowLogBlock(properties)));
        }
    }

    public static Block variant(Block source) {
        return VARIANTS.get(source);
    }

    public static Block[] additionalVariants() {
        return VARIANTS.values().stream().skip(2).toArray(Block[]::new);
    }
}

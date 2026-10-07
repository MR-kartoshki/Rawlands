package mrkartoshki.rawlands.client.datagen;

import mrkartoshki.rawlands.block.ModBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.concurrent.CompletableFuture;

public final class RawlandsBlockLootProvider extends FabricBlockLootSubProvider {
	public RawlandsBlockLootProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, registriesFuture);
	}

	@Override
	public void generate() {
		dropSelf(ModBlocks.SALT_BLOCK);
		dropSelf(ModBlocks.COARSE_SALT);
		dropSelf(ModBlocks.FINE_SALT);
		add(ModBlocks.DRY_SCRUB, createShearsDispatchTable(ModBlocks.DRY_SCRUB,
				applyExplosionDecay(ModBlocks.DRY_SCRUB,
						LootItem.lootTableItem(Items.STICK)
								.apply(SetItemCountFunction.setCount(ContextIntProviders.between(0, 2))))));
		add(ModBlocks.OLIVE_LEAVES, createShearsOnlyDrop(ModBlocks.OLIVE_LEAVES));
		add(ModBlocks.BROADLEAF_LUPINE, block -> createSinglePropConditionTable(block, DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
		dropSelf(ModBlocks.SHORT_CATTAIL);
		dropSelf(ModBlocks.TALL_CATTAIL);
		dropSelf(ModBlocks.DELTA_LILY);
	}
}

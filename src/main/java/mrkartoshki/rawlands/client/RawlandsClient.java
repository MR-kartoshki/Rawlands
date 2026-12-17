package mrkartoshki.rawlands.client;

import mrkartoshki.rawlands.Rawlands;
import mrkartoshki.rawlands.block.ModBlocks;
import mrkartoshki.rawlands.block.TubeWormBlockEntity;
import mrkartoshki.rawlands.block.DeepSeaFanBlockEntity;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import mrkartoshki.rawlands.block.MonsoonBlocks;
import mrkartoshki.rawlands.client.entity.AnimalGeoRenderer;
import mrkartoshki.rawlands.client.entity.JerboaRenderer;
import mrkartoshki.rawlands.client.entity.RavenRenderer;
import mrkartoshki.rawlands.client.entity.StagBeetleRenderer;
import mrkartoshki.rawlands.client.particle.BioluminescentAlgaeParticle;
import mrkartoshki.rawlands.entity.ModEntityTypes;
import mrkartoshki.rawlands.particle.ModParticles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

import java.util.List;

public class RawlandsClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		DragonbloodTrimModels.register();
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
            BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(TubeWormBlockEntity.TYPE),
            (BlockEntityRendererProvider<TubeWormBlockEntity, BlockEntityRenderState>) TubeWormRenderer::new);
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
            BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(DeepSeaFanBlockEntity.TYPE),
            (BlockEntityRendererProvider<DeepSeaFanBlockEntity, BlockEntityRenderState>) DeepSeaFanRenderer::new);
        registerRenderer(ModEntityTypes.FOREST_SNAIL, context ->
            new AnimalGeoRenderer<>(context, ModEntityTypes.FOREST_SNAIL, 0.19F, 0.75F));
        registerRenderer(ModEntityTypes.JERBOA, JerboaRenderer::new);
        registerRenderer(ModEntityTypes.RAVEN, RavenRenderer::new);
        registerRenderer(ModEntityTypes.STAG_BEETLE, StagBeetleRenderer::new);
		BlockColorRegistry.register(
			List.of(BlockTintSources.constant(0xFFA8B49B)),
			ModBlocks.OLIVE_LEAVES, ModBlocks.FLOWERING_OLIVE_LEAVES, ModBlocks.FRUITING_OLIVE_LEAVES
		);
		BlockColorRegistry.register(List.of(BlockTintSources.foliage()), ModBlocks.SEQUOIA_LEAVES);
		BlockColorRegistry.register(List.of(BlockTintSources.constant(0xFFA4C665)), MonsoonBlocks.TEAK_LEAVES);
		BlockColorRegistry.register(List.of(BlockTintSources.constant(0xFF78B460)), MonsoonBlocks.BANYAN_LEAVES);
		ParticleProviderRegistry.getInstance().register(
			ModParticles.BIOLUMINESCENT_ALGAE,
			BioluminescentAlgaeParticle.Factory::new
		);

		registerBoat("sequoia", ModEntityTypes.SEQUOIA_BOAT, ModEntityTypes.SEQUOIA_CHEST_BOAT);
		registerBoat("olive", ModEntityTypes.OLIVE_BOAT, ModEntityTypes.OLIVE_CHEST_BOAT);
		registerBoat("dragonblood", ModEntityTypes.DRAGONBLOOD_BOAT, ModEntityTypes.DRAGONBLOOD_CHEST_BOAT);
		registerBoat("bottle_tree", ModEntityTypes.BOTTLE_TREE_BOAT, ModEntityTypes.BOTTLE_TREE_CHEST_BOAT);
		registerBoat("teak", ModEntityTypes.TEAK_BOAT, ModEntityTypes.TEAK_CHEST_BOAT);
		registerBoat("banyan", ModEntityTypes.BANYAN_BOAT, ModEntityTypes.BANYAN_CHEST_BOAT);
	}

    private static <T extends net.minecraft.world.entity.Entity> void registerRenderer(
            EntityType<? extends T> type, EntityRendererProvider<T> provider) {
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
    }

	private static void registerBoat(String wood, EntityType<? extends AbstractBoat> boat,
									 EntityType<? extends AbstractBoat> chestBoat) {
		var boatLayer = new ModelLayerLocation(Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "boat/" + wood), "main");
		var chestLayer = new ModelLayerLocation(Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "chest_boat/" + wood), "main");
		ModelLayerRegistry.registerModelLayer(boatLayer, BoatModel::createBoatModel);
		ModelLayerRegistry.registerModelLayer(chestLayer, BoatModel::createChestBoatModel);
		registerRenderer(boat, context -> new BoatRenderer(context, boatLayer));
		registerRenderer(chestBoat, context -> new BoatRenderer(context, chestLayer));
	}
}

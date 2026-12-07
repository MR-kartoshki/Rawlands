package mrkartoshki.rawlands;

import mrkartoshki.rawlands.block.ModBlocks;
import mrkartoshki.rawlands.block.HollowLogs;
import mrkartoshki.rawlands.block.MonsoonBlocks;
import mrkartoshki.rawlands.block.AbyssalBlocks;
import mrkartoshki.rawlands.block.VentFormations;
import mrkartoshki.rawlands.block.TubeWormBlockEntity;
import mrkartoshki.rawlands.block.DeepSeaFanBlockEntity;
import mrkartoshki.rawlands.block.ExpansionBlocks;
import mrkartoshki.rawlands.block.ModCreativeTabs;
import mrkartoshki.rawlands.entity.ModEntityTypes;
import mrkartoshki.rawlands.item.ModItems;
import mrkartoshki.rawlands.sound.ModSounds;
import mrkartoshki.rawlands.particle.ModParticles;
import mrkartoshki.rawlands.world.biome.RawlandsRegion;
import mrkartoshki.rawlands.world.densityfunction.BiomeGateDensityFunction;
import mrkartoshki.rawlands.world.densityfunction.RawlandsDensityFunctionTypes;
import mrkartoshki.rawlands.world.feature.ModFeatures;
import mrkartoshki.rawlands.world.feature.HollowFallenLogs;
import mrkartoshki.rawlands.world.surface.BiomeKeyRuleSource;
import mrkartoshki.rawlands.world.surface.GeologySurfaceRule;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.RandomState;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Rawlands implements ModInitializer {
	public static final String MOD_ID = "rawlands";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModEntityTypes.register();
		ModBlocks.initialize();
		ExpansionBlocks.registerAll();
		AbyssalBlocks.register();
        VentFormations.register();
		TubeWormBlockEntity.register();
        DeepSeaFanBlockEntity.register();
		MonsoonBlocks.register();
		HollowLogs.register();
		ModItems.initialize();
		ModCreativeTabs.register();
		ModSounds.init();
		ModParticles.register();
		ModFeatures.register();
		HollowFallenLogs.registerFeatures();
		BiomeKeyRuleSource.register();
		GeologySurfaceRule.register();
		RawlandsDensityFunctionTypes.register();

		ServerLevelEvents.LOAD.register((server, world) -> {
			if (world.dimension() == Level.OVERWORLD) {
				RandomState randomState = world.getChunkSource().randomState();
				Climate.Sampler real = randomState.createClimateSampler(SamplerContext.EMPTY_UNCACHED);
				// The actual depth graph uses the surface biome gate to calculate terrain height.
				BiomeGateDensityFunction.setContext(world.getChunkSource().getGenerator().getBiomeSource(),
						withDepth(randomState, real, RawlandsRegion.SURFACE_SAMPLE_DEPTH), withDepth(randomState, real, 0.52f));
			}
		});
		ServerLevelEvents.UNLOAD.register((server, world) -> {
			if (world.dimension() == Level.OVERWORLD) {
				BiomeGateDensityFunction.clearContext();
			}
		});

		LOGGER.info("Rawlands initializing.");
	}

	private static Climate.Sampler withDepth(RandomState state, Climate.Sampler climate, float depth) {
		return new Climate.Sampler(climate.temperature(), climate.humidity(), climate.continentalness(), climate.erosion(),
				state.getSampler(DensityFunctions.constant(depth)).bind(SamplerContext.EMPTY_UNCACHED), climate.weirdness());
	}
}
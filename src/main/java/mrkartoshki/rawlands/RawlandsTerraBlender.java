package mrkartoshki.rawlands;

import mrkartoshki.rawlands.block.ModBlocks;
import mrkartoshki.rawlands.block.ExpansionBlocks;
import mrkartoshki.rawlands.world.biome.ModBiomes;
import mrkartoshki.rawlands.world.biome.RawlandsRegion;
import mrkartoshki.rawlands.world.surface.BiomeKeyRuleSource;
import mrkartoshki.rawlands.world.surface.GeologySurfaceRule;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.material.MaterialRules;
import net.minecraft.world.level.levelgen.placement.CaveSurface;
import net.minecraft.world.level.levelgen.material.condition.MaterialCondition;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import terrablender.api.Regions;
import terrablender.api.MaterialRuleManager;
import terrablender.api.TerraBlenderApi;

public class RawlandsTerraBlender implements TerraBlenderApi {
    private static final MaterialCondition ON_FLOOR = MaterialRules.stoneDepthCheck(0, false, CaveSurface.FLOOR);
    private static final MaterialCondition UNDER_FLOOR = MaterialRules.stoneDepthCheck(0, true, CaveSurface.FLOOR);
    private static final MaterialCondition DEEP_UNDER_FLOOR = MaterialRules.stoneDepthCheck(0, true, 6, CaveSurface.FLOOR);


    @Override
    public void onTerraBlenderInitialized() {
        Regions.register(
                new RawlandsRegion(
                        Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "overworld")
                )
        );

        MaterialRuleManager.addRules(
                MaterialRuleManager.RuleCategory.OVERWORLD,
                Rawlands.MOD_ID,
                registries -> MaterialRules.sequence(
                        new BiomeKeyRuleSource(ModBiomes.FJORDS, new GeologySurfaceRule(GeologySurfaceRule.Kind.FJORDS)),
                        new BiomeKeyRuleSource(ModBiomes.GLACIAL_FLATS, new GeologySurfaceRule(GeologySurfaceRule.Kind.GLACIAL_FLATS)),
                        new BiomeKeyRuleSource(ModBiomes.FLOODED_DELTA, new GeologySurfaceRule(GeologySurfaceRule.Kind.FLOODED_DELTA)),
                        new BiomeKeyRuleSource(ModBiomes.MIST_COAST, new GeologySurfaceRule(GeologySurfaceRule.Kind.MIST_COAST)),
                        new BiomeKeyRuleSource(ModBiomes.DUNE_SEA, new GeologySurfaceRule(GeologySurfaceRule.Kind.DUNE_SEA)),
                        new BiomeKeyRuleSource(ModBiomes.GRAVEL_FLATS, new GeologySurfaceRule(GeologySurfaceRule.Kind.GRAVEL_FLATS)),
                        new BiomeKeyRuleSource(ModBiomes.PRAIRIE, new GeologySurfaceRule(GeologySurfaceRule.Kind.PRAIRIE)),
                        new BiomeKeyRuleSource(ModBiomes.AMBER_STEPPE, new GeologySurfaceRule(GeologySurfaceRule.Kind.AMBER_STEPPE)),
                        new BiomeKeyRuleSource(ModBiomes.SALT_FLAT,
                                new GeologySurfaceRule(GeologySurfaceRule.Kind.SALT_FLAT)),
                        new BiomeKeyRuleSource(ModBiomes.SALT_CAVERNS,
                                new GeologySurfaceRule(GeologySurfaceRule.Kind.SALT_CAVERNS)),
                        new BiomeKeyRuleSource(ModBiomes.KARST_HIGHLANDS,
                                new GeologySurfaceRule(GeologySurfaceRule.Kind.KARST)),
                        new BiomeKeyRuleSource(ModBiomes.DRAGONBLOOD_WOODLAND,
                                new GeologySurfaceRule(GeologySurfaceRule.Kind.DRAGONBLOOD)),
                        new BiomeKeyRuleSource(ModBiomes.MEDITERRANEAN_SCRUBLAND,
                                MaterialRules.ifTrue(MaterialRules.abovePreliminarySurface(),
                                        MaterialRules.sequence(
                                                MaterialRules.ifTrue(ON_FLOOR, MaterialRules.sequence(
                                                        MaterialRules.ifTrue(MaterialRules.steep(),
                                                                MaterialRules.state(ExpansionBlocks.LIMESTONE.defaultBlockState())),
                                                        MaterialRules.ifTrue(MaterialRules.noiseCondition2d(
                                                                        ResourceKey.create(Registries.NOISE, Identifier.withDefaultNamespace("surface")), 0.34),
                                                                MaterialRules.state(ExpansionBlocks.WEATHERED_LIMESTONE.defaultBlockState()))
                                                )),
                                                MaterialRules.ifTrue(UNDER_FLOOR, MaterialRules.ifTrue(MaterialRules.steep(),
                                                        MaterialRules.state(ExpansionBlocks.LIMESTONE.defaultBlockState())))
                                        ))
                        ),
                        // FLOODED_DELTA: mud only where flooded (at/below water level); above water gets vanilla grass
                        new BiomeKeyRuleSource(ModBiomes.FLOODED_DELTA,
                                MaterialRules.sequence(
                                        MaterialRules.ifTrue(ON_FLOOR,
                                                MaterialRules.ifTrue(MaterialRules.waterBlockCheck(0, 0),
                                                        MaterialRules.state(Blocks.MUD.defaultBlockState()))),
                                        MaterialRules.ifTrue(UNDER_FLOOR,
                                                MaterialRules.state(Blocks.MUD.defaultBlockState())),
                                        MaterialRules.ifTrue(DEEP_UNDER_FLOOR,
                                                MaterialRules.state(Blocks.DIRT.defaultBlockState()))
                                )
                        ),
                        // DEAD_FOREST: coarse dirt surface with dirt beneath
                        new BiomeKeyRuleSource(ModBiomes.DEAD_FOREST,
                                MaterialRules.sequence(
                                        MaterialRules.ifTrue(ON_FLOOR,
                                                MaterialRules.state(Blocks.COARSE_DIRT.defaultBlockState())),
                                        MaterialRules.ifTrue(UNDER_FLOOR,
                                                MaterialRules.state(Blocks.DIRT.defaultBlockState()))
                                )
                        ),
                        // GRAVEL_FLATS: gravel surface, coarse dirt subsurface, stone deep under
                        new BiomeKeyRuleSource(ModBiomes.GRAVEL_FLATS,
                                MaterialRules.sequence(
                                        MaterialRules.ifTrue(ON_FLOOR,
                                                MaterialRules.state(Blocks.GRAVEL.defaultBlockState())),
                                        MaterialRules.ifTrue(UNDER_FLOOR,
                                                MaterialRules.state(Blocks.COARSE_DIRT.defaultBlockState())),
                                        MaterialRules.ifTrue(DEEP_UNDER_FLOOR,
                                                MaterialRules.state(Blocks.STONE.defaultBlockState()))
                                )
                        ),
                        // TEMPERATE_RAINFOREST: podzol surface with dirt beneath (natural forest floor)
                        new BiomeKeyRuleSource(ModBiomes.TEMPERATE_RAINFOREST,
                                MaterialRules.sequence(
                                        MaterialRules.ifTrue(ON_FLOOR,
                                                MaterialRules.state(Blocks.PODZOL.defaultBlockState())),
                                        MaterialRules.ifTrue(UNDER_FLOOR,
                                                MaterialRules.state(Blocks.DIRT.defaultBlockState()))
                                )
                        ),
                        // CORAL_FOREST: sand seafloor over sandstone (ocean biome replacing Warm Ocean)
                        new BiomeKeyRuleSource(ModBiomes.CORAL_FOREST,
                                MaterialRules.sequence(
                                        MaterialRules.ifTrue(ON_FLOOR,
                                                MaterialRules.state(Blocks.SAND.defaultBlockState())),
                                        MaterialRules.ifTrue(UNDER_FLOOR,
                                                MaterialRules.state(Blocks.SAND.defaultBlockState())),
                                        MaterialRules.ifTrue(DEEP_UNDER_FLOOR,
                                                MaterialRules.state(Blocks.SANDSTONE.defaultBlockState()))
                                )
                        ),
                        // ABYSSAL_TRENCHES: sand cave floor (seagrass-compatible), deepslate beneath
                        new BiomeKeyRuleSource(ModBiomes.ABYSSAL_TRENCHES,
                                MaterialRules.sequence(
                                        MaterialRules.ifTrue(ON_FLOOR,
                                                MaterialRules.state(Blocks.SAND.defaultBlockState())),
                                        MaterialRules.ifTrue(UNDER_FLOOR,
                                                MaterialRules.state(Blocks.DEEPSLATE.defaultBlockState())),
                                        MaterialRules.ifTrue(DEEP_UNDER_FLOOR,
                                                MaterialRules.state(Blocks.DEEPSLATE.defaultBlockState()))
                                )
                        ),
                        // MIST_COAST: gravel shore over stone
                        new BiomeKeyRuleSource(ModBiomes.MIST_COAST,
                                MaterialRules.sequence(
                                        MaterialRules.ifTrue(ON_FLOOR,
                                                MaterialRules.state(Blocks.GRAVEL.defaultBlockState())),
                                        MaterialRules.ifTrue(UNDER_FLOOR,
                                                MaterialRules.state(Blocks.STONE.defaultBlockState())),
                                        MaterialRules.ifTrue(DEEP_UNDER_FLOOR,
                                                MaterialRules.state(Blocks.STONE.defaultBlockState()))
                                )
                        ),
                        // GLACIAL_FLATS: snow surface with packed ice beneath, stone deep under
                        new BiomeKeyRuleSource(ModBiomes.GLACIAL_FLATS,
                                MaterialRules.sequence(
                                        MaterialRules.ifTrue(ON_FLOOR,
                                                MaterialRules.state(Blocks.SNOW_BLOCK.defaultBlockState())),
                                        MaterialRules.ifTrue(UNDER_FLOOR,
                                                MaterialRules.state(Blocks.PACKED_ICE.defaultBlockState())),
                                        MaterialRules.ifTrue(DEEP_UNDER_FLOOR,
                                                MaterialRules.state(Blocks.STONE.defaultBlockState()))
                                )
                        ),
                        // FJORDS: bare stone walls (steep check), gravel channel floors under
                        // water; land tops fall through to vanilla grass
                        new BiomeKeyRuleSource(ModBiomes.FJORDS,
                                MaterialRules.sequence(
                                        MaterialRules.ifTrue(MaterialRules.steep(),
                                                MaterialRules.state(Blocks.STONE.defaultBlockState())),
                                        MaterialRules.ifTrue(ON_FLOOR,
                                                MaterialRules.ifTrue(MaterialRules.waterBlockCheck(0, 0),
                                                        MaterialRules.state(Blocks.GRAVEL.defaultBlockState())))
                                )
                        ),
                        // DUNE_SEA: deep sand over sandstone
                        new BiomeKeyRuleSource(ModBiomes.DUNE_SEA,
                                MaterialRules.sequence(
                                        MaterialRules.ifTrue(ON_FLOOR,
                                                MaterialRules.state(Blocks.SAND.defaultBlockState())),
                                        MaterialRules.ifTrue(UNDER_FLOOR,
                                                MaterialRules.state(Blocks.SAND.defaultBlockState())),
                                        MaterialRules.ifTrue(DEEP_UNDER_FLOOR,
                                                MaterialRules.state(Blocks.SANDSTONE.defaultBlockState()))
                                )
                        ),
                        // ALPS: bare stone on the sheer cliff faces (steep check), permanent
                        // snow/packed-ice cap above the snowline, moss-covered gentle slopes below
                        new BiomeKeyRuleSource(ModBiomes.ALPS,
                                MaterialRules.sequence(
                                        MaterialRules.ifTrue(MaterialRules.steep(),
                                                MaterialRules.state(Blocks.STONE.defaultBlockState())),
                                        MaterialRules.ifTrue(MaterialRules.yBlockCheck(VerticalAnchor.absolute(190), 1),
                                                MaterialRules.sequence(
                                                        MaterialRules.ifTrue(ON_FLOOR,
                                                                MaterialRules.state(Blocks.SNOW_BLOCK.defaultBlockState())),
                                                        MaterialRules.ifTrue(UNDER_FLOOR,
                                                                MaterialRules.state(Blocks.PACKED_ICE.defaultBlockState()))
                                                )
                                        ),
                                        MaterialRules.ifTrue(ON_FLOOR,
                                                MaterialRules.state(Blocks.MOSS_BLOCK.defaultBlockState())),
                                        MaterialRules.ifTrue(UNDER_FLOOR,
                                                MaterialRules.state(Blocks.DIRT.defaultBlockState())),
                                        MaterialRules.ifTrue(DEEP_UNDER_FLOOR,
                                                MaterialRules.state(Blocks.STONE.defaultBlockState()))
                                )
                        ),
                        // MONSOON_FOREST: mud only where flooded (at/below water level); above water gets vanilla grass
                        new BiomeKeyRuleSource(ModBiomes.MONSOON_FOREST,
                                MaterialRules.sequence(
                                        MaterialRules.ifTrue(ON_FLOOR,
                                                MaterialRules.ifTrue(MaterialRules.waterBlockCheck(0, 0),
                                                        MaterialRules.state(Blocks.MUD.defaultBlockState()))),
                                        MaterialRules.ifTrue(UNDER_FLOOR,
                                                MaterialRules.state(Blocks.MUD.defaultBlockState())),
                                        MaterialRules.ifTrue(DEEP_UNDER_FLOOR,
                                                MaterialRules.state(Blocks.DIRT.defaultBlockState()))
                                )
                        ),
                        // SEQUOIA_FOREST: podzol forest floor (needle litter under the redwood canopy), dirt
                        // beneath. Gated on abovePreliminarySurface() so this only paints the true generated
                        // surface, not every exposed cave floor/wall within the biome's underground extent.
                        // ON_FLOOR/UNDER_FLOOR fire for any solid-to-air transition, including caves; without
                        // this gate, cave floors under Sequoia Forest get coated in podzol/dirt instead of stone.
                        new BiomeKeyRuleSource(ModBiomes.SEQUOIA_FOREST,
                                MaterialRules.ifTrue(MaterialRules.abovePreliminarySurface(),
                                        MaterialRules.sequence(
                                                MaterialRules.ifTrue(ON_FLOOR,
                                                        MaterialRules.state(Blocks.PODZOL.defaultBlockState())),
                                                MaterialRules.ifTrue(UNDER_FLOOR,
                                                        MaterialRules.state(Blocks.DIRT.defaultBlockState()))
                                        )
                                )
                        )
                )
        );
    }
}

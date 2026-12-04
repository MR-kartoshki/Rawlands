package mrkartoshki.rawlands.world.biome;

import mrkartoshki.rawlands.Rawlands;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

import java.util.List;

public final class ModBiomes {

    public static final ResourceKey<Biome> SALT_FLAT               = key("salt_flat");
    public static final ResourceKey<Biome> SHRUBLAND               = key("shrubland");
    public static final ResourceKey<Biome> SUBALPINE_MEADOW        = key("subalpine_meadow");
    public static final ResourceKey<Biome> MEDITERRANEAN_SCRUBLAND = key("mediterranean_scrubland");
    public static final ResourceKey<Biome> FLOODED_DELTA           = key("flooded_delta");
    public static final ResourceKey<Biome> DEAD_FOREST             = key("dead_forest");
    public static final ResourceKey<Biome> TEMPERATE_RAINFOREST    = key("temperate_rainforest");
    public static final ResourceKey<Biome> ALPINE_FOREST           = key("alpine_forest");
    public static final ResourceKey<Biome> GRAVEL_FLATS            = key("gravel_flats");
    public static final ResourceKey<Biome> ROCKY_FIELDS            = key("rocky_fields");
    public static final ResourceKey<Biome> CORAL_FOREST            = key("coral_forest");
    public static final ResourceKey<Biome> ABYSSAL_TRENCHES        = key("abyssal_trenches");
    public static final ResourceKey<Biome> MOSSWOOD_FOREST         = key("mosswood_forest");
    public static final ResourceKey<Biome> ROCKY_SHRUBLAND         = key("rocky_shrubland");
    public static final ResourceKey<Biome> MIST_COAST              = key("mist_coast");
    public static final ResourceKey<Biome> AZALEA_FOREST           = key("azalea_forest");
    public static final ResourceKey<Biome> GLACIAL_FLATS           = key("glacial_flats");
    public static final ResourceKey<Biome> AMBER_STEPPE            = key("amber_steppe");
    public static final ResourceKey<Biome> MONSOON_FOREST          = key("monsoon_forest");
    public static final ResourceKey<Biome> TEAK_WOODLAND = key("teak_woodland");
    public static final ResourceKey<Biome> BANYAN_GROVE = key("banyan_grove");
    public static final ResourceKey<Biome> FLOODED_FOREST = key("flooded_forest");
    public static final ResourceKey<Biome> BAMBOO_THICKET = key("bamboo_thicket");
    public static final ResourceKey<Biome> PRAIRIE                 = key("prairie");
    public static final ResourceKey<Biome> ALPS                    = key("alps");
    public static final ResourceKey<Biome> FUNGI_FOREST            = key("fungi_forest");
    public static final ResourceKey<Biome> DUNE_SEA                = key("dune_sea");
    public static final ResourceKey<Biome> FJORDS                  = key("fjords");
    public static final ResourceKey<Biome> SEQUOIA_FOREST          = key("sequoia_forest");

    public static final ResourceKey<Biome> DRAGONBLOOD_WOODLAND = key("dragonblood_woodland");

    public static final ResourceKey<Biome> KARST_HIGHLANDS = key("karst_highlands");
    public static final ResourceKey<Biome> SALT_CAVERNS = key("salt_caverns");

    public static final List<ResourceKey<Biome>> ALL = List.of(
        SALT_FLAT,
        SHRUBLAND,
        SUBALPINE_MEADOW,
        MEDITERRANEAN_SCRUBLAND,
        FLOODED_DELTA,
        DEAD_FOREST,
        TEMPERATE_RAINFOREST,
        ALPINE_FOREST,
        GRAVEL_FLATS,
        ROCKY_FIELDS,
        CORAL_FOREST,
        ABYSSAL_TRENCHES,
        MOSSWOOD_FOREST,
        ROCKY_SHRUBLAND,
        MIST_COAST,
        AZALEA_FOREST,
        GLACIAL_FLATS,
        AMBER_STEPPE,
        MONSOON_FOREST,
        TEAK_WOODLAND,
        BANYAN_GROVE,
        FLOODED_FOREST,
        BAMBOO_THICKET,
        PRAIRIE,
        ALPS,
        FUNGI_FOREST,
        DUNE_SEA,
        FJORDS,
        SEQUOIA_FOREST,
        DRAGONBLOOD_WOODLAND,
        KARST_HIGHLANDS,
        SALT_CAVERNS
    );

    private ModBiomes() {}

    private static ResourceKey<Biome> key(String name) {
        return ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, name));
    }
}

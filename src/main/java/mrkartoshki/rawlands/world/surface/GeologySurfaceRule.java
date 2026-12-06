package mrkartoshki.rawlands.world.surface;

import com.mojang.serialization.MapCodec;
import mrkartoshki.rawlands.Rawlands;
import mrkartoshki.rawlands.block.AbyssalBlocks;
import mrkartoshki.rawlands.block.ExpansionBlocks;
import mrkartoshki.rawlands.block.ModBlocks;
import mrkartoshki.rawlands.world.Geology;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;

public record GeologySurfaceRule(Kind kind) implements MaterialRule {
    private static final MapCodec<GeologySurfaceRule> CODEC = StringRepresentable.fromEnum(Kind::values)
        .fieldOf("kind").xmap(GeologySurfaceRule::new, GeologySurfaceRule::kind);

    public static void register() {
        Registry.register(BuiltInRegistries.MATERIAL_RULE_TYPE,
            Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "geology"), CODEC);
    }

    @Override
    public MapCodec<GeologySurfaceRule> codec() {
        return CODEC;
    }

    @Override
    public RuleEvaluator compile(MaterialRuleContext context) {
        long seed = Geology.seed(context.getOrCreateRandomFactory(Geology.REGION));
        return switch (kind) {
            case FJORDS, GLACIAL_FLATS, FLOODED_DELTA, MIST_COAST, DUNE_SEA, GRAVEL_FLATS, PRAIRIE, AMBER_STEPPE ->
                (x, y, z) -> regionalSurface(kind, context, seed, x, y, z);
            case DRAGONBLOOD -> (x, y, z) -> dragonblood(context, seed, x, y, z);
            case KARST -> (x, y, z) -> karst(context, seed, x, y, z);
            case SALT_FLAT -> (x, y, z) -> saltFlat(context, seed, x, y, z);
            case MONSOON_FOREST, TEAK_WOODLAND, BANYAN_GROVE, FLOODED_FOREST, BAMBOO_THICKET ->
                (x, y, z) -> tropicalSurface(kind, context, seed, x, y, z);
            case CORAL_FOREST -> (x, y, z) -> coral(context, seed, x, y, z);
            case ABYSSAL_TRENCHES -> (x, y, z) -> abyssal(context, seed, x, y, z);
            case SALT_CAVERNS -> (x, y, z) -> saltCaverns(context, seed, x, y, z);
        };
    }

    private static BlockState regionalSurface(Kind kind, MaterialRuleContext context, long seed, int x, int y, int z) {
        int depth = context.stoneDepthAbove();
        if (depth > 8 || y < context.getMinSurfaceLevel() - 12) return null;
        double habitat = Geology.habitat(seed, x, z);
        boolean cliff = steep(context);
        boolean coastal = y <= context.getSeaLevel() + 1;
        var block = switch (kind) {
            case FJORDS -> !cliff && y > context.getSeaLevel() + 16 ? null
                : switch (Math.floorMod(y + (int) (habitat * 9), 17)) {
                case 0, 1, 2, 3, 4, 5 -> ExpansionBlocks.BANDED_GNEISS;
                case 6, 7, 8, 9 -> ExpansionBlocks.WEATHERED_GNEISS;
                default -> ExpansionBlocks.GNEISS;
            };
            case GLACIAL_FLATS -> habitat < -0.02 && depth <= 3
                ? (cliff || habitat < -0.41 ? ExpansionBlocks.FROST_CRACKED_GNEISS : ExpansionBlocks.GLACIAL_TILL) : null;
            case FLOODED_DELTA -> depth <= 3 && (coastal || habitat > 0.13)
                ? (coastal ? ExpansionBlocks.WET_SILT : ExpansionBlocks.SILT) : null;
            case MIST_COAST -> (cliff || coastal && habitat > -0.12) && depth <= 5
                ? ExpansionBlocks.WAVE_WORN_SHALE : null;
            case DUNE_SEA -> coastal ? null : cliff && habitat < 0.1
                ? ExpansionBlocks.CROSS_BEDDED_SANDSTONE : depth == 1
                ? ExpansionBlocks.WIND_RIPPLED_SAND : depth > 3 && habitat < 0.35
                ? ExpansionBlocks.CROSS_BEDDED_SANDSTONE : null;
            case GRAVEL_FLATS -> depth <= 3 && habitat > -0.38 ? ExpansionBlocks.ROUNDED_RIVER_GRAVEL : null;
            case PRAIRIE -> depth == 1 && habitat < -0.46 ? net.minecraft.world.level.block.Blocks.COARSE_DIRT : null;
            case AMBER_STEPPE -> depth <= 2 && habitat < -0.26
                ? (cliff ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.COARSE_DIRT) : null;
            default -> null;
        };
        return block == null ? null : block.defaultBlockState();
    }

    private static BlockState dragonblood(MaterialRuleContext context, long seed, int x, int y, int z) {
        int depth = context.stoneDepthAbove();
        if (depth > 3 || y < context.getMinSurfaceLevel()) return null;

        double patch = Geology.noise(seed ^ Geology.STRATA, x / 21.0, z / 21.0)
            + 0.26 * Geology.noise(seed ^ 817L, x / 7.0, z / 7.0);
        if (patch < 0.56) return null;

        double habitat = Geology.habitat(seed, x, z);
        if (habitat < -0.32 && patch > 0.72) {
            return (depth == 1 ? ExpansionBlocks.ROCKY_PLATEAU : ExpansionBlocks.LIMESTONE).defaultBlockState();
        }
        if (depth == 1) {
            if (steep(context)) return ExpansionBlocks.ROCKY_RED_SOIL.defaultBlockState();
            if (habitat < -0.16) return ExpansionBlocks.LIMESTONE_SCATTER.defaultBlockState();
            if (habitat > 0.28) return ExpansionBlocks.DRY_GRASS.defaultBlockState();
        }
        return (depth > 1 && habitat > 0.12 ? ExpansionBlocks.ROOTED_RED_SOIL : ExpansionBlocks.RED_SOIL).defaultBlockState();
    }

    private static BlockState karst(MaterialRuleContext context, long seed, int x, int y, int z) {
        int depth = context.stoneDepthAbove();
        if (y < context.getMinSurfaceLevel() - 34 || depth > 17) return null;
        double habitat = Geology.habitat(seed, x, z);
        boolean cliff = steep(context);
        if (!cliff && depth > 7) return null;
        boolean rockFace = cliff || habitat < -0.26 || y < context.getMinSurfaceLevel();
        if (!rockFace && depth <= 3) {
            if (depth > 1) return ExpansionBlocks.ROCKY_SOIL.defaultBlockState();
            double patch = Geology.noise(seed ^ 0x7A29L, x / 19.0, z / 19.0)
                + 0.22 * Geology.noise(seed ^ 0x4C17L, x / 7.0, z / 7.0);
            if (habitat > 0.02) {
                if (patch > 0.28) return Blocks.GRASS_BLOCK.defaultBlockState();
                if (patch < -0.30) return ExpansionBlocks.ROCKY_SOIL.defaultBlockState();
                if (patch < -0.20) return Blocks.COARSE_DIRT.defaultBlockState();
                return ExpansionBlocks.KARST_GRASS.defaultBlockState();
            }
            return (patch > 0.16 ? Blocks.GRAVEL : ExpansionBlocks.LIMESTONE_RUBBLE).defaultBlockState();
        }
        if (depth > 4 && !rockFace) return null;
        double warp = 7 * Geology.noise(seed ^ Geology.STRATA, x / 43.0, z / 43.0);
        int layer = Math.floorMod(Mth.floor(y + warp), 17);
        if (layer < 4) return ExpansionBlocks.WEATHERED_LIMESTONE.defaultBlockState();
        if (layer < 10) return ExpansionBlocks.LAYERED_LIMESTONE.defaultBlockState();
        if (layer < 14) return ExpansionBlocks.LIMESTONE.defaultBlockState();
        return (habitat > 0.26 ? ExpansionBlocks.MOSSY_LIMESTONE : ExpansionBlocks.LIMESTONE).defaultBlockState();
    }

    private static BlockState saltFlat(MaterialRuleContext context, long seed, int x, int y, int z) {
        int depth = context.stoneDepthAbove();
        if (depth > 2 || y < context.getMinSurfaceLevel() - 6) return null;

        double pan = Geology.saltPan(seed, x, z);
        double island = Geology.saltIslandHeight(seed, x, z, pan);
        if (y >= context.getSeaLevel() && (island > 1.8 || y >= 78 && steep(context))) {
            if (island > 4.5 && steep(context)) return ExpansionBlocks.WEATHERED_LIMESTONE.defaultBlockState();
            return (depth == 1 && !steep(context) ? ExpansionBlocks.ROCKY_SOIL : ExpansionBlocks.LIMESTONE).defaultBlockState();
        }

        double mineral = Geology.noise(seed ^ Geology.STRATA, x / 54.0, z / 54.0)
            + 0.24 * Geology.noise(seed ^ 173L, x / 14.0, z / 14.0);
        if (depth == 2) return (mineral > 0.35 ? ExpansionBlocks.PINK_SALT : ModBlocks.SALT_BLOCK).defaultBlockState();
        if (y < context.getSeaLevel() || pan < -0.53) {
            return (mineral > 0.24 ? ExpansionBlocks.PINK_SALT : ExpansionBlocks.BRINE_CRUST).defaultBlockState();
        }

        double seam = Geology.cellBoundary(seed, x, z);
        if (seam < 0.63) return ModBlocks.COARSE_SALT.defaultBlockState();
        if (mineral > 0.31) return ExpansionBlocks.PINK_SALT.defaultBlockState();
        if (seam < 1.16) return ModBlocks.SALT_BLOCK.defaultBlockState();
        return ModBlocks.FINE_SALT.defaultBlockState();
    }

    private static BlockState tropicalSurface(Kind kind, MaterialRuleContext context, long seed, int x, int y, int z) {
        int depth = context.stoneDepthAbove();
        if (depth > 4 || y < context.getMinSurfaceLevel() - 7) return null;
        double habitat = Geology.habitat(seed, x, z);
        boolean submerged = context.waterHeight() > y && context.waterHeight() <= context.getSeaLevel() + 1;
        var block = switch (kind) {
            case FLOODED_FOREST -> submerged
                || y <= context.getSeaLevel() + 2 && Geology.floodedForestBasin(seed, x, z) < 0.25
                ? Blocks.MUD : depth <= 2 && habitat > 0.27 ? Blocks.ROOTED_DIRT : null;
            case MONSOON_FOREST -> submerged ? Blocks.MUD
                : depth == 1 && habitat > 0.50 ? Blocks.PODZOL : null;
            case BANYAN_GROVE -> habitat > -0.18
                ? (depth == 1 ? Blocks.PODZOL : Blocks.ROOTED_DIRT) : null;
            case TEAK_WOODLAND -> steep(context) && habitat > 0.18 ? Blocks.STONE
                : depth == 1 && habitat < -0.11 ? Blocks.COARSE_DIRT : null;
            case BAMBOO_THICKET -> depth == 1 && habitat > 0.32 ? Blocks.PODZOL : null;
            default -> null;
        };
        return block == null ? null : block.defaultBlockState();
    }

    private static BlockState coral(MaterialRuleContext context, long seed, int x, int y, int z) {
        int depth = context.stoneDepthAbove();
        if (depth > 4 || y < 14 || y >= context.getSeaLevel() - 3 || y >= context.waterHeight()) return null;

        double reef = Geology.reef(seed, x, z);
        if (reef < 0.14 && !steep(context)) return (depth <= 2 ? Blocks.SAND : Blocks.SANDSTONE).defaultBlockState();
        double bands = Geology.noise(seed ^ Geology.STRATA, x / 23.0, y / 6.0, z / 23.0);
        if (bands > 0.3 && (steep(context) || reef > 0.4)) return ExpansionBlocks.WEATHERED_LIMESTONE.defaultBlockState();
        return ExpansionBlocks.LIMESTONE.defaultBlockState();
    }

    private static BlockState abyssal(MaterialRuleContext context, long seed, int x, int y, int z) {
        int depth = context.stoneDepthAbove();
        if (depth > 4 || y >= context.getSeaLevel() - 3 || y < -52) return null;
        if (context.waterHeight() <= y || context.waterHeight() > context.getSeaLevel() + 1) return null;

        double mineral = Geology.habitat(seed, x, z);
        boolean scarp = steep(context) || mineral > 0.19;
        if (!scarp) {
            if (depth > 2) return null;
            if (depth == 1) {
                double nodules = Geology.noise(seed ^ 0x5D1B, x / 14.0, z / 14.0);
                if (mineral < 0.05 && nodules > 0.48) return AbyssalBlocks.MANGANESE_NODULE_BED.defaultBlockState();

                double deposit = Geology.noise(seed ^ 0x82F1, x / 14.0, z / 14.0)
                    + 0.19 * Geology.noise(seed ^ 0xB93C, x / 5.0, z / 5.0);
                if (deposit > 0.72 && mineral < -0.10) return Blocks.CLAY.defaultBlockState();
                if (context.stoneDepthBelow() > 1) {
                    if (deposit > 0.57) return Blocks.SAND.defaultBlockState();
                    if (deposit < -0.61) return Blocks.GRAVEL.defaultBlockState();
                }
            }
            return AbyssalBlocks.ABYSSAL_SEDIMENT.defaultBlockState();
        }
        double seam = Geology.noise(seed ^ Geology.STRATA, x / 43.0, y / 11.0, z / 43.0);
        if (mineral > 0.38 && seam > -0.28) return AbyssalBlocks.PILLOW_BASALT.defaultBlockState();
        if (seam > 0.39) return Blocks.BASALT.defaultBlockState();
        if (seam < -0.34) return Blocks.TUFF.defaultBlockState();
        if (depth > 1 && y < 0) return Blocks.DEEPSLATE.defaultBlockState();
        return AbyssalBlocks.WEATHERED_BASALT.defaultBlockState();
    }

    private static BlockState saltCaverns(MaterialRuleContext context, long seed, int x, int y, int z) {
        if (y < -31 || y > 49 || Math.min(context.stoneDepthAbove(), context.stoneDepthBelow()) > 4) return null;

        double composition = Geology.noise(seed ^ Geology.STRATA, x / 33.0, y / 16.0, z / 33.0);
        if (composition < -0.27) return null;
        if (context.stoneDepthAbove() == 1 && Math.abs((long) context.waterHeight() - y) <= 3) {
            return (composition > 0.43 ? ExpansionBlocks.BRINE_CRUST : ModBlocks.FINE_SALT).defaultBlockState();
        }
        if (composition > 0.46 && (context.stoneDepthAbove() == 1 || context.stoneDepthBelow() == 1)) {
            return ExpansionBlocks.HALITE.defaultBlockState();
        }
        double warp = 5 * Geology.noise(seed ^ Geology.STRATA, x / 58.0, z / 58.0);
        int layer = Math.floorMod(Mth.floor(y + warp), 16);
        if (layer < 4) return (composition > 0.1 ? ExpansionBlocks.PINK_SALT : ExpansionBlocks.LAYERED_SALT).defaultBlockState();
        if (layer < 10) return ExpansionBlocks.LAYERED_SALT.defaultBlockState();
        if (layer < 13) return ModBlocks.SALT_BLOCK.defaultBlockState();
        return (context.stoneDepthAbove() == 1 ? ModBlocks.COARSE_SALT : ExpansionBlocks.SALT_DRIPSTONE_BLOCK).defaultBlockState();
    }

    private static boolean steep(MaterialRuleContext context) {
        return Math.abs(context.surfaceGradientX()) + Math.abs(context.surfaceGradientZ()) >= 4;
    }

    public enum Kind implements StringRepresentable {
        FJORDS("fjords"), GLACIAL_FLATS("glacial_flats"), FLOODED_DELTA("flooded_delta"), MIST_COAST("mist_coast"), DUNE_SEA("dune_sea"), GRAVEL_FLATS("gravel_flats"), PRAIRIE("prairie"), AMBER_STEPPE("amber_steppe"),
        DRAGONBLOOD("dragonblood"), KARST("karst"), SALT_FLAT("salt_flat"), SALT_CAVERNS("salt_caverns"),
        ABYSSAL_TRENCHES("abyssal_trenches"), CORAL_FOREST("coral_forest"),
        MONSOON_FOREST("monsoon_forest"), TEAK_WOODLAND("teak_woodland"), BANYAN_GROVE("banyan_grove"),
        FLOODED_FOREST("flooded_forest"), BAMBOO_THICKET("bamboo_thicket");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}

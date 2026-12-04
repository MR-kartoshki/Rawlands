package mrkartoshki.rawlands.world.biome;

import com.mojang.datafixers.util.Pair;
import mrkartoshki.rawlands.Rawlands;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import terrablender.api.Region;
import terrablender.api.RegionType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class RawlandsRegion extends Region {

    // This is how much of the world Rawlands occupies. Vanilla overworld region uses weight 8. This means that if you play with ONLY Rawlands it will occupy roughly half of the World, HOWEVER, that does NOT mean that half of the world is Rawlands biomes, it means that half of the world is the Rawlands region, and then biomes are distributed inside the region according to the climate parameters. So if you have a lot of biomes with rare climate parameters, they will be rarer than biomes with common climate parameters, even if they are in the same region.
    private static final int WEIGHT = 8;

    public static final float SURFACE_SAMPLE_DEPTH = 0.03f;
    private static final long SURFACE_SAMPLE = Climate.quantizeCoord(SURFACE_SAMPLE_DEPTH);
    private static final long CLIMATE_LIMIT = Climate.quantizeCoord(1.0f);
    private static final int CONTINENTALNESS_AXIS = 2;
    private static final int DEPTH_AXIS = 4;
    private static final Climate.Parameter SURFACE_COLUMN = Climate.Parameter.span(-4.0f, 0.13f);
    private static final BiomeSizeConfig SIZES = BiomeSizeConfig.load();
    private static final List<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> VANILLA =
        MultiNoiseBiomeSourceParameterList.knownPresets().get(MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD).values();
    private static final List<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> RESERVED_SURFACES = placedSurfaces();

    private static List<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> placedSurfaces() {
        var result = new ArrayList<Pair<Climate.ParameterPoint, ResourceKey<Biome>>>();
        for (var profile : reservedSurfaces()) {
            var scaled = scaleProfile(profile);
            if (!scaled.getSecond().equals(ModBiomes.MIST_COAST)) {
                result.add(scaled);
                continue;
            }
            for (var entry : VANILLA) {
                var biome = entry.getSecond();
                var point = entry.getFirst();
                if (point.depth().max() != 0 || !(biome.equals(Biomes.RIVER) || biome.equals(Biomes.FROZEN_RIVER)
                    || biome.identifier().getPath().endsWith("ocean"))) continue;
                var bands = axes(scaled.getFirst());
                var water = axes(point);
                boolean intersects = true;
                for (int i = 0; i < bands.length; i++) {
                    if (i == DEPTH_AXIS) continue;
                    long min = Math.max(bands[i].min(), water[i].min());
                    long max = Math.min(bands[i].max(), water[i].max());
                    if (min > max) {
                        intersects = false;
                        break;
                    }
                    bands[i] = new Climate.Parameter(min, max);
                }
                // Match vanilla's surface priority so the water profile cannot grab nearby land.
                if (intersects) result.add(Pair.of(pointWithAxes(bands, SURFACE_SAMPLE), ModBiomes.MIST_COAST));
            }
        }
        return List.copyOf(result);
    }

    private static List<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> reservedSurfaces() {
        Climate.Parameter surfaceDepth = Climate.Parameter.span(-0.09f, 0.13f);
        Climate.Parameter anyRidge = Climate.Parameter.span(-1.0f, 1.0f);
        return List.of(
            Pair.of(Climate.parameters(
                Climate.Parameter.span(-1.0f, 0.0f), Climate.Parameter.span(-1.0f, 1.0f),
                Climate.Parameter.span(-1.0f, -0.55f), Climate.Parameter.span(-1.0f, 1.0f),
                surfaceDepth, Climate.Parameter.span(-0.3f, 0.3f), 0.0f), ModBiomes.ABYSSAL_TRENCHES),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(0.27f, 0.79f), Climate.Parameter.span(-0.92f, -0.16f),
                Climate.Parameter.span(0.01f, 0.58f), Climate.Parameter.span(0.16f, 1.0f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.SALT_FLAT),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(0.39f, 0.8f), Climate.Parameter.span(-0.58f, -0.08f),
                Climate.Parameter.span(0.14f, 0.65f), Climate.Parameter.span(-0.50f, 0.08f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.DRAGONBLOOD_WOODLAND),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(0.02f, 0.38f), Climate.Parameter.span(-0.31f, 0.42f),
                Climate.Parameter.span(0.2f, 0.81f), Climate.Parameter.span(-0.63f, -0.16f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.KARST_HIGHLANDS),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(0.55f, 0.8f), Climate.Parameter.span(-0.05f, 0.30f),
                Climate.Parameter.span(0.25f, 0.65f), Climate.Parameter.span(-0.15f, 0.20f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.MEDITERRANEAN_SCRUBLAND),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(-0.47f, -0.01f), Climate.Parameter.span(-0.58f, -0.09f),
                Climate.Parameter.span(-0.105f, 0.18f), Climate.Parameter.span(0.46f, 0.73f),
                surfaceDepth, Climate.Parameter.span(-0.55f, 0.55f), 0.0f), ModBiomes.ROCKY_FIELDS),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(0.31f, 0.90f), Climate.Parameter.span(0.43f, 1.0f),
                Climate.Parameter.span(-0.175f, 0.13f), Climate.Parameter.span(0.04f, 0.72f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.FLOODED_DELTA),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(0.64f, 1.0f), Climate.Parameter.span(0.16f, 1.0f),
                Climate.Parameter.span(-0.47f, -0.235f), Climate.Parameter.span(-1.0f, 1.0f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.CORAL_FOREST),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(-0.38f, 0.26f), Climate.Parameter.span(0.06f, 0.65f),
                Climate.Parameter.span(-0.29f, 0.65f), Climate.Parameter.span(-0.65f, 0.65f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.MIST_COAST),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(-0.44f, -0.08f), Climate.Parameter.span(0.18f, 0.75f),
                Climate.Parameter.span(0.26f, 0.77f), Climate.Parameter.span(-0.40f, 0.26f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.SEQUOIA_FOREST),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(-1.0f, -0.45f), Climate.Parameter.span(-0.80f, 0.85f),
                Climate.Parameter.span(0.25f, 1.0f), Climate.Parameter.span(-1.0f, -0.56f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.ALPS),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(0.40f, 1.0f), Climate.Parameter.span(0.30f, 1.0f),
                Climate.Parameter.span(0.13f, 0.43f), Climate.Parameter.span(-0.06f, 1.0f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.FLOODED_FOREST),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(0.43f, 0.90f), Climate.Parameter.span(0.36f, 0.88f),
                Climate.Parameter.span(0.15f, 0.86f), Climate.Parameter.span(-0.52f, 0.09f),
                surfaceDepth, Climate.Parameter.span(-0.62f, 0.62f), 0.0f), ModBiomes.BANYAN_GROVE),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(0.46f, 1.0f), Climate.Parameter.span(0.26f, 0.74f),
                Climate.Parameter.span(0.09f, 0.58f), Climate.Parameter.span(0.08f, 0.47f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.BAMBOO_THICKET),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(0.50f, 1.0f), Climate.Parameter.span(0.11f, 0.43f),
                Climate.Parameter.span(0.10f, 0.76f), Climate.Parameter.span(-0.29f, 0.61f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.TEAK_WOODLAND),
            Pair.of(Climate.parameters(
                Climate.Parameter.span(0.43f, 1.0f), Climate.Parameter.span(0.40f, 1.0f),
                Climate.Parameter.span(0.03f, 0.79f), Climate.Parameter.span(-0.47f, 0.74f),
                surfaceDepth, anyRidge, 0.0f), ModBiomes.MONSOON_FOREST)
        );
    }

    public static boolean canShapeSurface(Holder<Biome> biome, Climate.Sampler sampler,
                                          int quartX, int quartZ) {
        Climate.TargetPoint climate = null;
        for (var entry : RESERVED_SURFACES) {
            if (!biome.is(entry.getSecond())) continue;
            if (climate == null) climate = sampler.sample(quartX, 0, quartZ);
            Climate.ParameterPoint band = entry.getFirst();
            if (band.temperature().distance(climate.temperature()) == 0 &&
                band.humidity().distance(climate.humidity()) == 0 &&
                band.continentalness().distance(climate.continentalness()) == 0 &&
                band.erosion().distance(climate.erosion()) == 0 &&
                band.weirdness().distance(climate.weirdness()) == 0) return true;
        }
        return climate == null;
    }

    public RawlandsRegion(Identifier name) {
        super(name, RegionType.OVERWORLD, WEIGHT);
    }

    @Override
    public void addBiomes(Registry<Biome> registry,
                          Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        Climate.Parameter anyRidge = Climate.Parameter.span(-1.0f, 1.0f);
        Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> columnMapper = pair -> {
            Climate.ParameterPoint point = pair.getFirst();
            if (point.depth().max() <= SURFACE_COLUMN.max()) {
                // Keep the distance at the terrain gate's sample depth when extending a biome into the sky.
                long offset = Math.round(Math.hypot(point.offset(), point.depth().distance(SURFACE_SAMPLE)));
                point = new Climate.ParameterPoint(point.temperature(), point.humidity(), point.continentalness(),
                    point.erosion(), SURFACE_COLUMN, point.weirdness(), offset);
            }
            mapper.accept(Pair.of(point, pair.getSecond()));
        };

        // Larger profiles can overlap. Keep their order so terrain gates never rely on R-tree ties.
        List<Climate.Parameter[]> reservations = new ArrayList<>();
        List<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> reservedSurfaces = new ArrayList<>();
        for (var pair : RESERVED_SURFACES) {
            mapUnreserved(pair, reservations, reservedSurfaces::add);
            reservations.add(axes(pair.getFirst()));
        }
        VANILLA.forEach(pair -> mapUnreserved(pair, reservations, columnMapper));
        addRegionalBiomes(pair -> mapUnreserved(scaleProfile(pair), reservations, columnMapper));
        reservedSurfaces.forEach(columnMapper);
        mapper.accept(scaleProfile(Pair.of(Climate.parameters(
            Climate.Parameter.span(0.27f, 1.0f), Climate.Parameter.span(-1.0f, -0.20f),
            Climate.Parameter.span(0.01f, 0.61f), Climate.Parameter.span(0.17f, 1.0f),
            Climate.Parameter.span(0.22f, 0.82f), anyRidge, 0.0f
        ), ModBiomes.SALT_CAVERNS)));
    }

    private static Pair<Climate.ParameterPoint, ResourceKey<Biome>> scaleProfile(
        Pair<Climate.ParameterPoint, ResourceKey<Biome>> entry) {
        if (!entry.getSecond().identifier().getNamespace().equals(Rawlands.MOD_ID)) return entry;
        double size = SIZES.sizeOf(entry.getSecond());
        if (size == 1) return entry;
        Climate.ParameterPoint point = entry.getFirst();
        Climate.Parameter[] bands = axes(point);
        int constrainedAxes = 0;
        for (int i = 0; i < bands.length; i++) {
            if (i != DEPTH_AXIS && !(i == CONTINENTALNESS_AXIS && entry.getSecond().equals(ModBiomes.MIST_COAST)) && isConstrained(bands[i])) constrainedAxes++;
        }
        if (constrainedAxes == 0) return entry;

        // Applying the full multiplier to each axis would shrink or grow the profile several times over.
        double widthScale = Math.pow(size, 1.0 / constrainedAxes);
        for (int i = 0; i < bands.length; i++) {
            if (i != DEPTH_AXIS && !(i == CONTINENTALNESS_AXIS && entry.getSecond().equals(ModBiomes.MIST_COAST)) && isConstrained(bands[i])) bands[i] = scaleBand(bands[i], widthScale);
        }
        return Pair.of(pointWithAxes(bands, point.offset()), entry.getSecond());
    }

    private static boolean isConstrained(Climate.Parameter band) {
        return band.min() != band.max() && (band.min() > -CLIMATE_LIMIT || band.max() < CLIMATE_LIMIT);
    }

    private static Climate.Parameter scaleBand(Climate.Parameter band, double size) {
        long min = band.min();
        long max = band.max();
        long width = Math.min(2 * CLIMATE_LIMIT, Math.max(1, Math.round((max - min) * size)));
        // Anchor extreme climates so shrinking a profile doesn't move it away from the extreme.
        if (min <= -CLIMATE_LIMIT) return new Climate.Parameter(-CLIMATE_LIMIT, -CLIMATE_LIMIT + width);
        if (max >= CLIMATE_LIMIT) return new Climate.Parameter(CLIMATE_LIMIT - width, CLIMATE_LIMIT);
        long start = Math.clamp(Math.round((min + max - width) * 0.5), -CLIMATE_LIMIT, CLIMATE_LIMIT - width);
        return new Climate.Parameter(start, start + width);
    }

    private static void mapUnreserved(Pair<Climate.ParameterPoint, ResourceKey<Biome>> pair,
                                      List<Climate.Parameter[]> reservations,
                                      Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        List<Climate.ParameterPoint> points = List.of(pair.getFirst());
        for (Climate.Parameter[] reserved : reservations) {
            List<Climate.ParameterPoint> remainder = new ArrayList<>();
            for (Climate.ParameterPoint point : points) subtract(point, reserved, remainder);
            if (remainder.isEmpty()) return;
            points = remainder;
        }
        for (Climate.ParameterPoint point : points) mapper.accept(Pair.of(point, pair.getSecond()));
    }

    private static void subtract(Climate.ParameterPoint point, Climate.Parameter[] reserved,
                                 List<Climate.ParameterPoint> result) {
        Climate.Parameter[] remaining = axes(point);
        for (int i = 0; i < remaining.length; i++) {
            if (remaining[i].min() > reserved[i].max() || remaining[i].max() < reserved[i].min()) {
                result.add(point);
                return;
            }
        }
        // Peel off the disjoint sides of the intersection, one axis at a time.
        for (int i = 0; i < remaining.length; i++) {
            long min = remaining[i].min();
            long max = remaining[i].max();
            long first = reserved[i].min();
            long last = reserved[i].max();
            if (min < first) {
                remaining[i] = new Climate.Parameter(min, first - 1);
                result.add(pointWithAxes(remaining, point.offset()));
            }
            if (max > last) {
                remaining[i] = new Climate.Parameter(last + 1, max);
                result.add(pointWithAxes(remaining, point.offset()));
            }
            remaining[i] = new Climate.Parameter(Math.max(min, first), Math.min(max, last));
        }
    }

    private static Climate.Parameter[] axes(Climate.ParameterPoint point) {
        return new Climate.Parameter[] {point.temperature(), point.humidity(), point.continentalness(),
            point.erosion(), point.depth(), point.weirdness()};
    }

    private static Climate.ParameterPoint pointWithAxes(Climate.Parameter[] axes, long offset) {
        return new Climate.ParameterPoint(axes[0], axes[1], axes[2], axes[3], axes[4], axes[5], offset);
    }

    private void addRegionalBiomes(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        // Continentalness
        final Climate.Parameter coastalBand   = Climate.Parameter.span(-0.55f, -0.15f);// coastal
        final Climate.Parameter lowlandBand   = Climate.Parameter.span(-0.15f,  0.25f);// lowland
        final Climate.Parameter temperateBand = Climate.Parameter.span( 0.25f,  0.65f);// temperate
        final Climate.Parameter highBand      = Climate.Parameter.span( 0.65f,  1.0f); // high

        // Temperature
        final Climate.Parameter coldTemp     = Climate.Parameter.span(-1.0f, -0.5f);  // arctic/alpine
        final Climate.Parameter coolTemp     = Climate.Parameter.span(-0.5f,  0.0f);  // cool temperate
        final Climate.Parameter mildTemp     = Climate.Parameter.span( 0.0f,  0.25f); // mild
        final Climate.Parameter warmTemp     = Climate.Parameter.span( 0.25f,  0.55f);// warm
        final Climate.Parameter hotTemp      = Climate.Parameter.span( 0.55f,  0.8f); // hot

        // Humidity
        final Climate.Parameter aridHumid    = Climate.Parameter.span(-1.0f, -0.35f); // bone dry
        final Climate.Parameter dryHumid     = Climate.Parameter.span(-0.35f, -0.05f);// dry
        final Climate.Parameter moderateHumid= Climate.Parameter.span(-0.05f,  0.3f); // moderate
        final Climate.Parameter wetHumid     = Climate.Parameter.span( 0.3f,   0.6f); // wet
        final Climate.Parameter soakingHumid = Climate.Parameter.span( 0.6f,   1.0f); // soaking
        final Climate.Parameter fullRangeHumid= Climate.Parameter.span(-1.0f,  1.0f); // full range for ocean biomes

        // Erosion
        final Climate.Parameter hillErosion  = Climate.Parameter.span(-0.5f, -0.15f); // hilly
        final Climate.Parameter slopeErosion = Climate.Parameter.span(-0.15f,  0.2f); // gentle slopes
        final Climate.Parameter rollErosion  = Climate.Parameter.span( 0.2f,   0.5f); // rolling terrain
        final Climate.Parameter plainsErosion= Climate.Parameter.span( 0.5f,   0.75f);// flat plains
        final Climate.Parameter flatErosion  = Climate.Parameter.span( 0.75f,  1.0f); // very flat
        final Climate.Parameter fullErosion  = Climate.Parameter.span(-1.0f,   1.0f); // full range for ocean biomes

        // Weirdness
        final Climate.Parameter fullWeird   = Climate.Parameter.span(-1.0f, 1.0f);    // full range
        final Climate.Parameter normalWeird = Climate.Parameter.span(-0.3f, 0.3f);    // makes biome rarer

        // Depth
        final Climate.Parameter surface    = Climate.Parameter.point(0.0f);      // surface
        final Climate.Parameter strictWinDepth = Climate.Parameter.span(0.005f, 0.05f);
        final Climate.Parameter underground= Climate.Parameter.span(0.2f, 0.9f);      // underground


        // GRAVEL_FLATS
        addBiome(mapper, Climate.parameters(
            coolTemp, dryHumid, lowlandBand, flatErosion, surface, normalWeird, 0.0f
        ), ModBiomes.GRAVEL_FLATS);

        // SHRUBLAND
        addBiome(mapper, Climate.parameters(
            warmTemp, aridHumid, temperateBand, plainsErosion, surface, normalWeird, 0.0f
        ), ModBiomes.SHRUBLAND);

        // DEAD_FOREST
        addBiome(mapper, Climate.parameters(
            coolTemp, dryHumid, temperateBand, slopeErosion, surface, normalWeird, 0.0f
        ), ModBiomes.DEAD_FOREST);

        // TEMPERATE_RAINFOREST
        addBiome(mapper, Climate.parameters(
            mildTemp, soakingHumid, temperateBand, slopeErosion, surface, fullWeird, 0.0f
        ), ModBiomes.TEMPERATE_RAINFOREST);

        // MOSSWOOD_FOREST
        addBiome(mapper, Climate.parameters(
            warmTemp, wetHumid, temperateBand, slopeErosion, surface, fullWeird, 0.0f
        ), ModBiomes.MOSSWOOD_FOREST);

        // ROCKY_SHRUBLAND
        addBiome(mapper, Climate.parameters(
            warmTemp, moderateHumid, temperateBand, rollErosion, surface, fullWeird, 0.0f
        ), ModBiomes.ROCKY_SHRUBLAND);

        // AZALEA_FOREST
        addBiome(mapper, Climate.parameters(
            hotTemp, wetHumid, temperateBand, hillErosion, surface, fullWeird, 0.0f
        ), ModBiomes.AZALEA_FOREST);

        // SUBALPINE_MEADOW
        addBiome(mapper, Climate.parameters(
            coolTemp, wetHumid, highBand, hillErosion, surface, fullWeird, 0.0f
        ), ModBiomes.SUBALPINE_MEADOW);

        // ALPINE_FOREST: cold elevated terrain, any humidity, hills and moderate peaks,
        // upper-temperate to high continentalness. The deepest erosion band (below -0.56)
        // is left to ALPS so the two boxes stay disjoint (ties in the nearest-point climate
        // search are unpredictable).
        addBiome(mapper, Climate.parameters(
            Climate.Parameter.span(-1.0f, -0.45f),  // cold (slightly looser than coldTemp)
            Climate.Parameter.span(-0.5f,  0.55f),  // dry-to-wet (was moderateHumid only)
            Climate.Parameter.span( 0.4f,  1.0f),   // upper temperate + high (was highBand only)
            Climate.Parameter.span(-0.56f, -0.1f),  // hills and moderate peaks
            surface, fullWeird, 0.0f
        ), ModBiomes.ALPINE_FOREST);

        // LUSH_CAVES under AZALEA_FOREST
        addBiome(mapper, Climate.parameters(
            hotTemp, wetHumid, temperateBand, hillErosion, underground, fullWeird, 0.0f
        ), net.minecraft.world.level.biome.Biomes.LUSH_CAVES);

        // GLACIAL_FLATS: cold + any flat-to-rolling terrain, anywhere from coastal to temperate, arid-to-moderate humidity
        addBiome(mapper, Climate.parameters(
            coldTemp,                                // cold (unchanged)
            Climate.Parameter.span(-1.0f,  0.15f),  // arid to just-moderate (was dryHumid only)
            Climate.Parameter.span(-0.25f,  0.55f), // coastal-lowland-temperate (was lowlandBand only)
            Climate.Parameter.span( 0.35f,  1.0f),  // rolling to completely flat (was flatErosion 0.75-1.0 only)
            surface, fullWeird, 0.0f
        ), ModBiomes.GLACIAL_FLATS);

        addBiome(mapper, Climate.parameters(
            Climate.Parameter.span(0.4f, 0.8f), Climate.Parameter.span(-1.0f, -0.05f),
            Climate.Parameter.span(-0.15f, 0.7f), Climate.Parameter.span(0.1f, 0.65f),
            surface, fullWeird, 0.0f
        ), ModBiomes.AMBER_STEPPE);

        // PRAIRIE
        addBiome(mapper, Climate.parameters(
            mildTemp, dryHumid, lowlandBand, plainsErosion, surface, fullWeird, 0.0f
        ), ModBiomes.PRAIRIE);

        // Fungi and dunes keep a narrower priority band than fjords at the reference depth.
        final Climate.Parameter surfaceOnlyDepth = Climate.Parameter.span(0.005f, 0.02f);

        // FUNGI_FOREST: mild + soaking humid lowland with gentle terrain. Deliberately disjoint
        // from its wet neighbours: TEMPERATE_RAINFOREST/MOSSWOOD sit in the temperate cont band
        // with slope erosion, MONSOON_FOREST starts at temp 0.4, FLOODED_DELTA is coastal.
        addBiome(mapper, Climate.parameters(
            Climate.Parameter.span( 0.0f,  0.35f),  // mild to mildly-warm
            Climate.Parameter.span( 0.55f, 1.0f),   // soaking
            Climate.Parameter.span(-0.15f, 0.3f),   // lowland
            Climate.Parameter.span( 0.2f,  0.75f),  // rolling to flat plains
            surfaceOnlyDepth, fullWeird, 0.0f
        ), ModBiomes.FUNGI_FOREST);

        // DUNE_SEA: scalding arid inland erg. Interior-disjoint from its hot neighbours:
        // SALT_FLAT and AMBER_STEPPE cap at
        // temp 0.8 (band ceded above), MEDITERRANEAN_SCRUBLAND is moderate-humidity. The
        // asymmetric dune shape (gentle windward slope, steep slip face) is applied by
        // rawlands:dune_sea/gated_shape via the biome_gate density function.
        addBiome(mapper, Climate.parameters(
            Climate.Parameter.span( 0.8f,  1.0f),   // scalding
            Climate.Parameter.span(-1.0f, -0.35f),  // arid
            Climate.Parameter.span( 0.25f,  0.7f),  // inland
            Climate.Parameter.span( 0.2f,  0.75f),  // rolling to flat; dunes supply the relief
            surfaceOnlyDepth, fullWeird, 0.0f
        ), ModBiomes.DUNE_SEA);

        // FJORDS: cold rainy coast. The drowned-channel + steep-wall terrain is applied by
        // rawlands:fjords/gated_shape via biome_gate (a -0.15 base offset carves navigable
        // channels below sea level; the asymmetric ridge raises the walls through it).
        // Disjoint from GLACIAL_FLATS by erosion (it starts at 0.35) and from FLOODED_DELTA /
        // CORAL_FOREST by temperature.
        addBiome(mapper, Climate.parameters(
            Climate.Parameter.span(-1.0f, -0.4f),   // cold
            Climate.Parameter.span( 0.0f,  1.0f),   // moderate-to-soaking (rainy coast)
            Climate.Parameter.span(-0.55f, -0.1f),  // coastal
            Climate.Parameter.span(-0.5f,  0.3f),   // hills to gentle; walls come from our shape
            strictWinDepth, fullWeird, 0.0f
        ), ModBiomes.FJORDS);
    }
}

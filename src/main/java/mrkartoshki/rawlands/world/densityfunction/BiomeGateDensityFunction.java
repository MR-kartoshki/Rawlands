package mrkartoshki.rawlands.world.densityfunction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mrkartoshki.rawlands.world.biome.RawlandsRegion;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Interval;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

// Constant-depth sampling keeps biome selection independent of the terrain offset it controls.
public final class BiomeGateDensityFunction implements DensityFunction {

    public static final MapCodec<BiomeGateDensityFunction> DATA_CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(
            DensityFunction.CODEC.fieldOf("input").forGetter(f -> f.input),
            ResourceKey.codec(Registries.BIOME).listOf().fieldOf("biomes").forGetter(f -> f.biomes),
            Codec.intRange(0, 8).optionalFieldOf("blur_radius", 2).forGetter(f -> f.blurRadius),
            Codec.BOOL.optionalFieldOf("underground", false).forGetter(f -> f.underground)
        ).apply(instance, BiomeGateDensityFunction::new)
    );

    private record GateContext(NoiseBiomeResolver biomeResolver, Climate.@Nullable Sampler surfaceClimate, int generation) {}

    private static final AtomicInteger GENERATION = new AtomicInteger();

    @Nullable
    private static volatile GateContext gateContext;
    @Nullable
    private static volatile GateContext caveContext;

    public static void setContext(BiomeSource biomeSource, Climate.Sampler surface, Climate.Sampler underground) {
        gateContext = new GateContext(biomeSource.createResolver(surface), surface, GENERATION.incrementAndGet());
        caveContext = new GateContext(biomeSource.createResolver(underground), null, GENERATION.incrementAndGet());
    }

    public static void clearContext() {
        gateContext = null;
        caveContext = null;
    }

    // Blur kernels overlap heavily. Cache resolved quart columns per worker and world.
    private static final int CACHE_BITS = 6;
    private static final int CACHE_AXIS_MASK = (1 << CACHE_BITS) - 1;
    private static final int CACHE_SIZE = 1 << (CACHE_BITS * 2);

    private static final class QuartBiomeCache {
        private final long[] keys = new long[CACHE_SIZE];
        private final boolean[] shapes = new boolean[CACHE_SIZE];
        private final Holder<Biome>[] values = newValueArray();
        private int generation = -1;

        @SuppressWarnings("unchecked")
        private static Holder<Biome>[] newValueArray() {
            return (Holder<Biome>[]) new Holder<?>[CACHE_SIZE];
        }

        private void reset(int newGeneration) {
            Arrays.fill(this.values, null);
            this.generation = newGeneration;
        }

        private @Nullable Holder<Biome> get(GateContext gate, int quartX, int quartZ) {
            long key = ((long) quartX << 32) | (quartZ & 0xFFFFFFFFL);
            int slot = ((quartX & CACHE_AXIS_MASK) << CACHE_BITS) | (quartZ & CACHE_AXIS_MASK);

            // A null value is the empty marker: getNoiseBiome never returns null.
            Holder<Biome> cached = this.values[slot];
            if (cached != null && this.keys[slot] == key) {
                return this.shapes[slot] ? cached : null;
            }

            Holder<Biome> biome = gate.biomeResolver().getNoiseBiome(quartX, 0, quartZ);
            this.keys[slot] = key;
            this.values[slot] = biome;
            boolean shapesTerrain = gate.surfaceClimate() == null ||
                RawlandsRegion.canShapeSurface(biome, gate.surfaceClimate(), quartX, quartZ);
            this.shapes[slot] = shapesTerrain;
            return shapesTerrain ? biome : null;
        }
    }

    private static final ThreadLocal<QuartBiomeCache> BIOME_CACHE =
        ThreadLocal.withInitial(QuartBiomeCache::new);
    private static final ThreadLocal<QuartBiomeCache> CAVE_BIOME_CACHE =
        ThreadLocal.withInitial(QuartBiomeCache::new);

    public static boolean isSurfaceBiome(ResourceKey<Biome> biome, int x, int z) {
        GateContext gate = gateContext;
        if (gate == null) return false;

        QuartBiomeCache cache = BIOME_CACHE.get();
        if (cache.generation != gate.generation()) cache.reset(gate.generation());
        Holder<Biome> surface = cache.get(gate, QuartPos.fromBlock(x), QuartPos.fromBlock(z));
        return surface != null && surface.is(biome);
    }

    private final DensityFunction input;
    private final List<ResourceKey<Biome>> biomes;
    private final int blurRadius;
    private final boolean underground;

    public BiomeGateDensityFunction(DensityFunction input, List<ResourceKey<Biome>> biomes, int blurRadius, boolean underground) {
        this.input = input;
        this.biomes = biomes;
        this.blurRadius = blurRadius;
        this.underground = underground;
    }

    @Override
    public DensitySampler compileSampler(CompileContext context) {
        DensitySampler sampler = input.compileSampler(context);
        ThreadLocal<WeightCache> weights = ThreadLocal.withInitial(WeightCache::new);
        return (PointDensitySampler) (samplerContext, x, y, z) -> {
            GateContext gate = underground ? caveContext : gateContext;
            if (gate == null) return 0.0f;

            int quartX = QuartPos.fromBlock(x);
            int quartZ = QuartPos.fromBlock(z);
            float weight = weights.get().get(gate, quartX, quartZ);
            return weight == 0.0f ? 0.0f : weight * sampler.sampleValue(samplerContext, x, y, z);
        };
    }

    private final class WeightCache {
        private final long[] keys = new long[256];
        private final float[] values = new float[256];
        private int generation = -1;

        float get(GateContext gate, int quartX, int quartZ) {
            if (generation != gate.generation()) {
                Arrays.fill(values, -1.0f);
                generation = gate.generation();
            }
            int slot = ((quartX & 15) << 4) | (quartZ & 15);
            long key = ((long) quartX << 32) | (quartZ & 0xFFFFFFFFL);
            float cached = values[slot];
            if (cached >= 0.0f && keys[slot] == key) return cached;
            float weight = weightAt(gate, quartX, quartZ);
            keys[slot] = key;
            values[slot] = weight;
            return weight;
        }
    }

    private float weightAt(GateContext gate, int quartX, int quartZ) {
        QuartBiomeCache cache = (underground ? CAVE_BIOME_CACHE : BIOME_CACHE).get();
        if (cache.generation != gate.generation()) {
            cache.reset(gate.generation());
        }

        int matches = 0;
        int side = 2 * this.blurRadius + 1;
        for (int dx = -this.blurRadius; dx <= this.blurRadius; dx++) {
            for (int dz = -this.blurRadius; dz <= this.blurRadius; dz++) {
                Holder<Biome> biome = cache.get(gate, quartX + dx, quartZ + dz);
                if (biome == null) continue;
                for (ResourceKey<Biome> key : this.biomes) {
                    if (biome.is(key)) {
                        matches++;
                        break;
                    }
                }
            }
        }
        if (matches == 0) {
            return 0.0f;
        }
        return Mth.smoothstep((float) matches / (side * side));
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        DensityFunction rewritten = rule.rewrite(input);
        return rewritten == input ? this : new BiomeGateDensityFunction(rewritten, biomes, blurRadius, underground);
    }

    @Override
    public int domainAxes() {
        return input.domainAxes() | AXIS_X | AXIS_Z;
    }

    @Override
    public Interval range() {
        return Interval.encapsulating(Interval.ofExact(0), input.range());
    }

    @Override
    public MapCodec<? extends DensityFunction> codec() {
        return DATA_CODEC;
    }
}

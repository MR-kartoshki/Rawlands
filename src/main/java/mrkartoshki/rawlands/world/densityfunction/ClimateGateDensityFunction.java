package mrkartoshki.rawlands.world.densityfunction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Interval;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;

import java.util.List;

/**
 * Scales {@code input} by a smooth 0..1 mask that is 1 only where every gate's function value
 * lies inside its {@code [min, max]} band, fading to 0 over {@code margin} at each band edge.
 *
 * <p>This is the generic "apply a custom terrain shape only in this climate region" building
 * block: gate on the vanilla climate density functions ({@code minecraft:overworld/continents},
 * {@code .../erosion}, {@code .../ridges}, optionally wrapped in {@code minecraft:abs} for
 * symmetric weirdness bands) using the same parameter ranges the biome occupies in
 * {@link mrkartoshki.rawlands.world.biome.RawlandsRegion}. Because density functions cannot see
 * biome identity (only x/y/z), gating by climate parameters is what ties a terrain shape to a
 * biome's territory, and the smoothstep margin guarantees a seam-free blend into neighbouring
 * terrain.
 */
public record ClimateGateDensityFunction(DensityFunction input, List<Gate> gates) implements DensityFunction {

    /** One climate dimension of the gate: full strength inside [min+margin, max-margin], zero outside [min, max]. */
    public record Gate(DensityFunction function, double min, double max, double margin) {
        public static final Codec<Gate> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                DensityFunction.CODEC.fieldOf("argument").forGetter(Gate::function),
                Codec.DOUBLE.fieldOf("min").forGetter(Gate::min),
                Codec.DOUBLE.fieldOf("max").forGetter(Gate::max),
                Codec.DOUBLE.fieldOf("margin").forGetter(Gate::margin)
            ).apply(instance, Gate::new)
        );

        double factor(double value) {
            if (value <= this.min || value >= this.max) {
                return 0.0;
            }
            if (this.margin <= 0.0) {
                return 1.0;
            }
            double edge = Math.min(value - this.min, this.max - value) / this.margin;
            return edge >= 1.0 ? 1.0 : Mth.smoothstep((float) edge);
        }
    }

    public static final MapCodec<ClimateGateDensityFunction> DATA_CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(
            DensityFunction.CODEC.fieldOf("input").forGetter(ClimateGateDensityFunction::input),
            Gate.CODEC.listOf().fieldOf("gates").forGetter(ClimateGateDensityFunction::gates)
        ).apply(instance, ClimateGateDensityFunction::new)
    );

    @Override
    public DensitySampler compileSampler(CompileContext context) {
        DensitySampler sampler = input.compileSampler(context);
        List<DensitySampler> gateSamplers = gates.stream()
            .map(gate -> gate.function().compileSampler(context))
            .toList();
        return (PointDensitySampler) (samplerContext, x, y, z) -> {
            double factor = 1.0;
            for (int i = 0; i < gates.size(); i++) {
                float value = gateSamplers.get(i).sampleValue(samplerContext, x, y, z);
                factor *= gates.get(i).factor(value);
                if (factor == 0.0) {
                    return 0.0f;
                }
            }
            return (float) (factor * sampler.sampleValue(samplerContext, x, y, z));
        };
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        return new ClimateGateDensityFunction(
            rule.rewrite(input),
            gates.stream()
                .map(gate -> new Gate(rule.rewrite(gate.function()), gate.min(), gate.max(), gate.margin()))
                .toList());
    }

    @Override
    public int domainAxes() {
        int axes = input.domainAxes();
        for (Gate gate : gates) {
            axes |= gate.function().domainAxes();
        }
        return axes;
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

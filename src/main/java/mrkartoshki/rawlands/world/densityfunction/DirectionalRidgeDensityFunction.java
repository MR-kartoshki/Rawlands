package mrkartoshki.rawlands.world.densityfunction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Interval;
import net.minecraft.util.Mth;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;

public record DirectionalRidgeDensityFunction(
    Holder<NormalNoise> ridgeNoise,
    double xzScale,
    double steepWidth,
    double gentleWidth,
    double amplitude,
    double basinWidth,
    double basinDepth
) implements DensityFunction {
    private static final Codec<Double> POSITIVE_DOUBLE = Codec.DOUBLE.validate(value ->
        Double.isFinite(value) && value > 0.0
            ? DataResult.success(value)
            : DataResult.error(() -> "value must be finite and greater than zero")
    );
    private static final Codec<Double> FINITE_DOUBLE = Codec.DOUBLE.validate(value ->
        Double.isFinite(value)
            ? DataResult.success(value)
            : DataResult.error(() -> "value must be finite")
    );
    private static final Codec<Double> NON_NEGATIVE_DOUBLE = Codec.DOUBLE.validate(value ->
        Double.isFinite(value) && value >= 0.0
            ? DataResult.success(value)
            : DataResult.error(() -> "value must be finite and non-negative")
    );

    public static final MapCodec<DirectionalRidgeDensityFunction> DATA_CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(
            NormalNoise.CODEC.fieldOf("ridge_noise").forGetter(DirectionalRidgeDensityFunction::ridgeNoise),
            POSITIVE_DOUBLE.fieldOf("xz_scale").forGetter(DirectionalRidgeDensityFunction::xzScale),
            POSITIVE_DOUBLE.fieldOf("steep_width").forGetter(DirectionalRidgeDensityFunction::steepWidth),
            POSITIVE_DOUBLE.fieldOf("gentle_width").forGetter(DirectionalRidgeDensityFunction::gentleWidth),
            FINITE_DOUBLE.fieldOf("amplitude").forGetter(DirectionalRidgeDensityFunction::amplitude),
            NON_NEGATIVE_DOUBLE.optionalFieldOf("basin_width", 0.0).forGetter(DirectionalRidgeDensityFunction::basinWidth),
            NON_NEGATIVE_DOUBLE.optionalFieldOf("basin_depth", 0.0).forGetter(DirectionalRidgeDensityFunction::basinDepth)
        ).apply(instance, DirectionalRidgeDensityFunction::new)
    );

    public DirectionalRidgeDensityFunction {
        requirePositiveFinite(xzScale, "xzScale");
        requirePositiveFinite(steepWidth, "steepWidth");
        requirePositiveFinite(gentleWidth, "gentleWidth");
        requireFinite(amplitude, "amplitude");
        requireNonNegativeFinite(basinWidth, "basinWidth");
        requireNonNegativeFinite(basinDepth, "basinDepth");
        if (basinDepth > 0.0 && basinWidth == 0.0) {
            throw new IllegalArgumentException("basinWidth must be greater than zero when basinDepth is enabled");
        }
    }

    @Override
    public DensitySampler compileSampler(CompileContext context) {
        Noise noise = context.createNoiseSampler(ridgeNoise);
        return (PointDensitySampler) (samplerContext, x, y, z) ->
            (float) ridgeHeight(noise.get(x * xzScale, 0.0, z * xzScale));
    }

    private double ridgeHeight(double ridge) {

        if (ridge < 0.0) {
            if (ridge <= -steepWidth) {
                return 0.0;
            }
            return amplitude * Mth.smoothstep((float) (1.0 + ridge / steepWidth));
        }
        if (ridge <= gentleWidth) {
            return amplitude * Mth.smoothstep((float) (1.0 - ridge / gentleWidth));
        }
        if (basinDepth > 0.0 && ridge <= gentleWidth + basinWidth) {
            double progress = (ridge - gentleWidth) / basinWidth;
            double bump = 4.0 * progress * (1.0 - progress);
            return -basinDepth * bump * bump;
        }
        return 0.0;
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        return this;
    }

    @Override
    public int domainAxes() {
        return AXIS_X | AXIS_Z;
    }

    @Override
    public Interval range() {
        return Interval.of((float) Math.min(0.0, Math.min(amplitude, -basinDepth)),
            (float) Math.max(0.0, amplitude));
    }

    @Override
    public MapCodec<? extends DensityFunction> codec() {
        return DATA_CODEC;
    }

    private static void requirePositiveFinite(double value, String name) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(name + " must be finite and greater than zero");
        }
    }

    private static void requireNonNegativeFinite(double value, String name) {
        if (!Double.isFinite(value) || value < 0.0) {
            throw new IllegalArgumentException(name + " must be finite and non-negative");
        }
    }

    private static void requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
    }
}

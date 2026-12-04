package mrkartoshki.rawlands.world.tree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mrkartoshki.rawlands.Rawlands;
import mrkartoshki.rawlands.world.feature.FeatureBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

import java.util.Optional;

public final class ClusterFoliagePlacer extends FoliagePlacer {
    private static final MapCodec<ClusterFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
        foliagePlacerParts(instance).and(instance.group(
            Codec.intRange(1, 4).fieldOf("height").forGetter(placer -> placer.height),
            Codec.floatRange(0, 0.8f).fieldOf("gaps").forGetter(placer -> placer.gaps),
            BlockState.CODEC.optionalFieldOf("flowers").forGetter(placer -> placer.flowers),
            Codec.floatRange(0, 1).optionalFieldOf("flower_chance", 0.0f).forGetter(placer -> placer.flowerChance)
        )).apply(instance, ClusterFoliagePlacer::new));
    private static final FoliagePlacerType<ClusterFoliagePlacer> TYPE = Registry.register(
        BuiltInRegistries.FOLIAGE_PLACER_TYPE, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "cluster_foliage"),
        new FoliagePlacerType<>(CODEC));

    private final int height;
    private final float gaps;
    private final Optional<BlockState> flowers;
    private final float flowerChance;

    private ClusterFoliagePlacer(IntProvider radius, IntProvider offset, int height, float gaps,
                                 Optional<BlockState> flowers, float flowerChance) {
        super(radius, offset);
        this.height = height;
        this.gaps = gaps;
        this.flowers = flowers;
        this.flowerChance = flowerChance;
    }

    public static void register() {}

    @Override
    protected FoliagePlacerType<?> type() {
        return TYPE;
    }

    @Override
    protected void createFoliage(WorldGenLevel level, FoliageSetter setter, RandomSource random, TreeFeature tree,
                                 int trunkHeight, FoliageAttachment attachment, int foliageHeight, int radius, int offset) {
        BlockPos center = attachment.pos().above(offset);
        BlockState flowersForCluster = random.nextFloat() < flowerChance ? flowers.orElse(null) : null;
        var pos = new BlockPos.MutableBlockPos();
        boolean tropical = tree.trunkPlacer() instanceof SculptedTrunkPlacer trunk && trunk.isTropical();
        double edge = radius + 0.55;
        for (int dy = 0; dy < foliageHeight; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double distance = (dx * dx + dz * dz) / (edge * edge);
                    double roof = dy / (double) foliageHeight;
                    if (distance + roof * roof > 1 || ((dx != 0 || dz != 0) && random.nextFloat() < gaps * (0.25 + distance))) {
                        continue;
                    }
                    pos.setWithOffset(center, dx, dy, dz);
                    boolean writable = tropical ? FeatureBounds.canWriteWithMargin(level, pos, 2)
                        : FeatureBounds.canWrite(level, pos);
                    if (!writable || setter.isSet(pos)) continue;
                    if (flowersForCluster == null) {
                        tryPlaceLeaf(level, setter, random, tree, pos);
                    } else if (TreeFeature.validTreePos(level, pos)
                            && !level.getBlockState(pos).getValueOrElse(LeavesBlock.PERSISTENT, false)) {
                        setter.set(pos, flowersForCluster.setValue(LeavesBlock.WATERLOGGED, level.getFluidState(pos).isSource()));
                    }
                }
            }
        }
    }

    @Override
    public int foliageHeight(RandomSource random, int height, TreeFeature tree) {
        return this.height;
    }

    @Override
    protected boolean shouldSkipLocation(RandomSource random, int x, int y, int z, int radius, boolean doubleTrunk) {
        return false;
    }
}

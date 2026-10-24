package mrkartoshki.rawlands.world.tree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mrkartoshki.rawlands.Rawlands;
import mrkartoshki.rawlands.world.feature.FeatureBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.FoliageAttachment;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

public final class SculptedTrunkPlacer extends TrunkPlacer {
    private static final MapCodec<SculptedTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
        trunkPlacerParts(instance).and(instance.group(
            StringRepresentable.fromEnum(Form::values).fieldOf("form").forGetter(placer -> placer.form),
            BlockState.CODEC.optionalFieldOf("roots").forGetter(placer -> placer.roots),
            BlockState.CODEC.optionalFieldOf("branches").forGetter(placer -> placer.branches),
            Codec.intRange(1, 7).fieldOf("spread").forGetter(placer -> placer.spread),
            BlockState.CODEC.optionalFieldOf("resin_log").forGetter(placer -> placer.resinLog)
        )).apply(instance, SculptedTrunkPlacer::new));
    private static final TrunkPlacerType<SculptedTrunkPlacer> TYPE = Registry.register(
        BuiltInRegistries.TRUNK_PLACER_TYPE, Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "sculpted_trunk"),
        new TrunkPlacerType<>(CODEC));

    private final Form form;
    private final Optional<BlockState> roots;
    private final Optional<BlockState> branches;
    private final int spread;
    private final Optional<BlockState> resinLog;

    private SculptedTrunkPlacer(int height, int randomA, int randomB, Form form, Optional<BlockState> roots,
                                Optional<BlockState> branches, int spread, Optional<BlockState> resinLog) {
        super(height, randomA, randomB);
        this.form = form;
        this.roots = roots;
        this.branches = branches;
        this.spread = spread;
        this.resinLog = resinLog;
    }

    public static void register() {}

    @Override
    protected TrunkPlacerType<?> type() {
        return TYPE;
    }

    @Override
    public List<FoliageAttachment> placeTrunk(WorldGenLevel level, BiConsumer<BlockPos, BlockState> setter,
                                              RandomSource random, int height, BlockPos origin, TreeFeature tree) {
        placeBelowTrunkBlock(level, setter, random, origin.below(), tree);
        List<FoliageAttachment> foliage = new ArrayList<>();
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos top = origin;
        int bole = switch (form) {
            case OLIVE -> Math.max(2, height - 3);
            case BOTTLE -> Math.max(2, height - 2);
            case UMBRELLA -> height - 3;
        };

        for (int y = 0; y <= bole; y++) {
            BlockPos center = top;
            if (y != 0) {
                center = top.above();
                if (!put(level, setter, random, center, tree, Direction.Axis.Y, Optional.empty())) {
                    break;
                }
            } else if (!put(level, setter, random, center, tree, Direction.Axis.Y, Optional.empty())) {
                return foliage;
            }

            if (form == Form.BOTTLE && y < Math.max(2, height / 2)) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (y < 2 || side != lean.getOpposite()) {
                        put(level, setter, random, center.relative(side), tree, Direction.Axis.Y, Optional.empty());
                    }
                }
                if (y < 2 && height >= 6) {
                    put(level, setter, random, center.relative(lean).relative(lean.getClockWise()),
                        tree, Direction.Axis.Y, Optional.empty());
                }
            } else if (height >= 8 && y < bole - 1) {
                put(level, setter, random, center.relative(lean.getOpposite()), tree, Direction.Axis.Y, Optional.empty());
                if (form == Form.OLIVE && y < 2 && height >= 9) {
                    put(level, setter, random, center.relative(lean.getClockWise()), tree, Direction.Axis.Y, Optional.empty());
                }
            }

            if ((form == Form.OLIVE && y > 0 && y % 2 == 1) || (form == Form.UMBRELLA && y == bole / 2 && height >= 7)) {
                BlockPos shifted = center.relative(lean);
                if (put(level, setter, random, shifted, tree, lean.getAxis(), Optional.empty())) {
                    center = shifted;
                    if (form == Form.OLIVE) lean = lean.getClockWise();
                }
            }
            top = center;
        }

        if (height >= 8 || form == Form.BOTTLE) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos root = origin.relative(side, form == Form.BOTTLE ? 2 : 1);
                if (FeatureBounds.canWrite(level, root) && level.getBlockState(root.below()).isSolid()
                    && (form != Form.BOTTLE || level.getBlockState(origin.relative(side)).is(logBlock(tree, level, random, origin)))) {
                    put(level, setter, random, root, tree, side.getAxis(), roots);
                }
            }
        }

        int start = random.nextInt(8);
        int branchCount = form == Form.UMBRELLA && height >= 9 ? 8 : form == Form.BOTTLE ? 3 : 4;
        for (int i = 0; i < branchCount; i++) {
            double angle = (start + i * (8.0 / branchCount)) * Math.PI / 4.0;
            int length = form == Form.OLIVE && i == 0 ? Math.max(1, spread - 2) : spread - random.nextInt(Math.min(2, spread));
            BlockPos end = branch(level, setter, random, tree, top, angle, length, Math.max(1, height - bole - 1));
            foliage.add(new FoliageAttachment(end.above(), 0, false));
            if (form == Form.UMBRELLA && height >= 10 && i % 2 == 0 && !end.equals(top)) {
                BlockPos fork = branch(level, setter, random, tree, end, angle + 1.1, 2, 0);
                foliage.add(new FoliageAttachment(fork.above(), 0, false));
            }
        }
        if (form != Form.OLIVE || height <= 5) {
            foliage.add(new FoliageAttachment(top.above(form == Form.UMBRELLA ? 2 : 1), 0, false));
        }
        if (height >= 7 && resinLog.isPresent() && random.nextInt(3) == 0) {
            BlockPos bark = origin.above(random.nextInt(3));
            BlockState outer = level.getBlockState(bark);
            if (outer.is(logBlock(tree, level, random, bark))) {
                setter.accept(bark, resinLog.get().setValue(RotatedPillarBlock.AXIS, outer.getValue(RotatedPillarBlock.AXIS)));
            }
        }
        return foliage;
    }

    private BlockPos branch(WorldGenLevel level, BiConsumer<BlockPos, BlockState> setter, RandomSource random,
                            TreeFeature tree, BlockPos start, double angle, int length, int rise) {
        BlockPos tip = start;
        for (int i = 1; i <= length; i++) {
            BlockPos target = start.offset((int) Math.round(Math.cos(angle) * i), rise * i / length,
                (int) Math.round(Math.sin(angle) * i));
            for (Direction.Axis axis : Direction.Axis.values()) {
                int delta = axis.choose(target.getX() - tip.getX(), target.getY() - tip.getY(), target.getZ() - tip.getZ());
                if (delta == 0) continue;
                Direction direction = Direction.fromAxisAndDirection(axis,
                    delta > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
                for (int step = 0; step < Math.abs(delta); step++) {
                    BlockPos next = tip.relative(direction);
                    if (!put(level, setter, random, next, tree, axis, branches)) return tip;
                    tip = next;
                }
            }
        }
        return tip;
    }

    private boolean put(WorldGenLevel level, BiConsumer<BlockPos, BlockState> setter, RandomSource random,
                        BlockPos pos, TreeFeature tree, Direction.Axis axis, Optional<BlockState> override) {
        if (!FeatureBounds.canWrite(level, pos)) return false;
        BlockState current = level.getBlockState(pos);
        if (current.is(logBlock(tree, level, random, pos)) || override.filter(state -> current.is(state.getBlock())).isPresent()) {
            return true;
        }
        return placeLog(level, setter, random, pos, tree,
            state -> override.orElse(state).trySetValue(RotatedPillarBlock.AXIS, axis));
    }

    private static net.minecraft.world.level.block.Block logBlock(TreeFeature tree, WorldGenLevel level,
                                                                 RandomSource random, BlockPos pos) {
        return tree.trunkProvider().value().getState(level, random, pos).getBlock();
    }

    private enum Form implements StringRepresentable {
        OLIVE("olive"), UMBRELLA("umbrella"), BOTTLE("bottle");

        private final String name;

        Form(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}

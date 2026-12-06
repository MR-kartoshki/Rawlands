package mrkartoshki.rawlands.world.tree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mrkartoshki.rawlands.Rawlands;
import mrkartoshki.rawlands.block.MonsoonBlocks;
import mrkartoshki.rawlands.world.feature.TreeBranchHelper;
import mrkartoshki.rawlands.world.feature.FeatureBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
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
            Codec.intRange(1, 20).fieldOf("spread").forGetter(placer -> placer.spread),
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
        if (isTropical()) return tropical(level, setter, random, height, origin, tree);
        placeBelowTrunkBlock(level, setter, random, origin.below(), tree);
        List<FoliageAttachment> foliage = new ArrayList<>();
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos top = origin;
        int bole = switch (form) {
            case OLIVE -> Math.max(2, height - 3);
            case BOTTLE -> Math.max(2, height - 2);
            case UMBRELLA -> height - 3;
            default -> throw new IllegalStateException("Expected an existing sculpted tree form");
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

    private List<FoliageAttachment> tropical(WorldGenLevel level, BiConsumer<BlockPos, BlockState> setter,
                                             RandomSource random, int height, BlockPos origin, TreeFeature tree) {
        boolean banyan = form == Form.BANYAN;
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        List<FoliageAttachment> foliage = new ArrayList<>();
        List<BlockPos> spine = new ArrayList<>(height);
        int bole = banyan ? height - 3 : height - 4;
        BlockPos center = origin;
        for (int y = 0; y <= bole; y++) {
            if (y != 0) center = center.above();
            if (!canGrowTrunkAt(level, center)) return foliage;
            if (trunkLeansAt(y, bole, banyan)) {
                center = center.relative(lean);
                if (!canGrowTrunkAt(level, center)) return foliage;
            }
        }

        placeBelowTrunkBlock(level, setter, random, origin.below(), tree);
        center = origin;
        for (int y = 0; y <= bole; y++) {
            if (y != 0) center = center.above();
            put(level, setter, random, center, tree, Direction.Axis.Y, Optional.empty());
            if (y < (banyan ? bole - 2 : height / 3) && (banyan || height >= 24)) {
                put(level, setter, random, center.relative(lean.getOpposite()), tree, Direction.Axis.Y, Optional.empty());
                if (banyan && y < height * 2 / 3) {
                    put(level, setter, random, center.relative(lean.getClockWise()), tree, Direction.Axis.Y, Optional.empty());
                    put(level, setter, random, center.relative(lean.getOpposite()).relative(lean.getClockWise()),
                        tree, Direction.Axis.Y, Optional.empty());
                }
            }
            if (trunkLeansAt(y, bole, banyan)) {
                center = center.relative(lean);
                put(level, setter, random, center, tree, lean.getAxis(), Optional.empty());
            }
            spine.add(center);
        }
        if (spine.size() < 5) return foliage;
        foliage.add(new FoliageAttachment(spine.getLast().above(), 0, false));
        tropicalRoots(level, setter, random, tree, origin, banyan);

        double phase = random.nextDouble() * Math.PI * 2;
        int limbs = banyan ? (spread > 13 ? 9 : 7) : 6;
        for (int i = 0; i < limbs; i++) {
            double angle = phase + i * Math.PI * 2 / limbs + (random.nextDouble() - 0.5) * 0.30;
            int levelIndex = Math.max(2, spine.size() - 3 - random.nextInt(banyan ? 4 : 6));
            BlockPos start = spine.get(levelIndex);
            int length = spread - random.nextInt(Math.max(2, spread / 3));
            BlockPos tip = branch(level, setter, random, tree, start, angle, length,
                banyan ? 1 + random.nextInt(3) : 3 + random.nextInt(4));
            if (tip.equals(start)) continue;
            foliage.add(new FoliageAttachment(tip.above(), 0, false));
            BlockPos fork = branch(level, setter, random, tree, tip, angle + (i % 2 == 0 ? 1.4 : -1.4),
                banyan ? 3 + random.nextInt(2) : 2 + random.nextInt(2), 1 + random.nextInt(2));
            if (!fork.equals(tip)) foliage.add(new FoliageAttachment(fork.above(), 0, false));
            if (banyan && tip.distManhattan(start) > 5) {
                lowerRoots(level, setter, random, tree, tip, origin.getY(), spread >= 12 && i % 2 == 0);
                if (!fork.equals(tip)) lowerRoots(level, setter, random, tree, fork, origin.getY(), spread >= 12 && i % 3 == 0);
                Direction inward = Direction.getApproximateNearest(-Math.cos(angle), 0, -Math.sin(angle));
                BlockPos inside = tip.relative(inward);
                if (spread >= 12 && FeatureBounds.canWriteWithMargin(level, inside, 3)
                    && level.getBlockState(inside).is(BlockTags.LOGS)) {
                    lowerRoots(level, setter, random, tree, inside, origin.getY(), false);
                }
            }
        }
        return foliage;
    }

    private static boolean canGrowTrunkAt(WorldGenLevel level, BlockPos pos) {
        return FeatureBounds.canWriteWithMargin(level, pos, 3) && TreeFeature.validTreePos(level, pos);
    }

    private static boolean trunkLeansAt(int y, int bole, boolean banyan) {
        return y == bole / 3 || banyan && y == bole * 2 / 3;
    }

    private void tropicalRoots(WorldGenLevel level, BiConsumer<BlockPos, BlockState> setter, RandomSource random,
                               TreeFeature tree, BlockPos origin, boolean banyan) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos root = origin;
            int length = 1 + random.nextInt(banyan ? 4 : 2);
            for (int i = 1; i <= length; i++) {
                BlockPos next = root.relative(side);
                if (!FeatureBounds.canWrite(level, next.below()) || !level.getBlockState(next.below()).isSolid()) break;
                boolean wet = level.getFluidState(next).isSource();
                Optional<BlockState> bark = banyan ? Optional.of((wet ? MonsoonBlocks.MUDDY_BANYAN_ROOTS
                    : MonsoonBlocks.BANYAN_ROOT_TANGLE).defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, wet))
                    : Optional.empty();
                if (bark.isPresent()) {
                    if (!FeatureBounds.canWriteWithMargin(level, next, 3) || !TreeBranchHelper.canReplace(level, next)) break;
                    level.setBlock(next, bark.get(), TreeBranchHelper.TREE_UPDATE_FLAGS);
                } else if (!put(level, setter, random, next, tree, side.getAxis(), Optional.empty())) {
                    break;
                }
                root = next;
            }
        }
    }

    private void lowerRoots(WorldGenLevel level, BiConsumer<BlockPos, BlockState> setter, RandomSource random,
                            TreeFeature tree, BlockPos branch, int groundY, boolean prop) {
        BlockPos tip = branch.below();
        if (!FeatureBounds.canWrite(level, tip)) return;
        if (prop) {
            BlockPos foot = tip;
            while (foot.getY() >= groundY - 5 && FeatureBounds.canWrite(level, foot) && TreeBranchHelper.canReplace(level, foot)) {
                foot = foot.below();
            }
            if (foot.getY() >= groundY - 5 && foot.getY() < tip.getY() - 2 && FeatureBounds.canWrite(level, foot)
                && TreeBranchHelper.isDirtLike(level.getBlockState(foot))) {
                for (BlockPos pos = tip; pos.getY() > foot.getY(); pos = pos.below()) {
                    if (!put(level, setter, random, pos, tree, Direction.Axis.Y, Optional.empty())) break;
                }
                return;
            }
        }
        int length = 2 + random.nextInt(5);
        BlockPos end = null;
        for (int i = 0; i < length && tip.getY() > groundY + 2; i++, tip = tip.below()) {
            if (!FeatureBounds.canWriteWithMargin(level, tip, 2)) break;
            BlockState current = level.getBlockState(tip);
            if (!current.isAir() && !current.is(BlockTags.LEAVES)) break;
            level.setBlock(tip, MonsoonBlocks.BANYAN_AERIAL_ROOTS_DENSE.defaultBlockState(), TreeBranchHelper.TREE_UPDATE_FLAGS);
            end = tip;
        }
        if (end != null) {
            level.setBlock(end, MonsoonBlocks.BANYAN_AERIAL_ROOTS.defaultBlockState(), TreeBranchHelper.TREE_UPDATE_FLAGS);
        }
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
        // The decorator and edge-update passes can read beyond a placed log.
        if (isTropical() ? !FeatureBounds.canWriteWithMargin(level, pos, 3) : !FeatureBounds.canWrite(level, pos)) return false;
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

    boolean isTropical() {
        return form == Form.TEAK || form == Form.BANYAN;
    }

    private enum Form implements StringRepresentable {
        OLIVE("olive"), UMBRELLA("umbrella"), BOTTLE("bottle"), TEAK("teak"), BANYAN("banyan");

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

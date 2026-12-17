package mrkartoshki.rawlands.block;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class VentFormations {
    private static final List<Block> BLOCKS = new ArrayList<>();
    private VentFormations() {}

    public static void register() {
        register("small_sulfide_chimney", false,
            new double[][]{{4, 0, 4, 12, 4, 12}, {2, 1, 7, 4, 5, 9}, {3, 2, 3, 13, 9, 4}, {3, 2, 4, 4, 9, 7}, {12, 2, 4, 13, 9, 13}, {3, 2, 9, 4, 9, 13}, {4, 2, 12, 12, 9, 13}, {4, 4, 4, 12, 13, 5}, {4, 4, 5, 5, 13, 12}, {11, 4, 5, 12, 13, 12}, {5, 4, 11, 11, 13, 12}, {3, 5, 7, 4, 9, 9}, {5, 9, 5, 11, 15, 6}, {5, 9, 6, 6, 15, 11}, {10, 9, 6, 11, 15, 11}, {6, 9, 10, 10, 15, 11}},
            new double[][]{{0.5, 0.9375, 0.5}});
        register("tall_sulfide_chimney", false,
            new double[][]{{5, 0, 5, 11, 4, 11}, {4, 2, 4, 12, 11, 5}, {4, 2, 5, 5, 11, 12}, {11, 2, 5, 12, 11, 12}, {5, 2, 11, 11, 11, 12}, {5, 4, 5, 11, 15, 6}, {5, 4, 6, 6, 15, 11}, {10, 4, 6, 11, 15, 11}, {6, 4, 10, 10, 15, 11}, {3, 6, 6, 4, 9, 8}, {12, 8, 7, 13, 14, 9}, {6, 11, 6, 10, 16, 7}, {6, 11, 7, 7, 16, 10}, {9, 11, 7, 10, 16, 10}, {11, 11, 7, 12, 12, 9}, {7, 11, 9, 9, 16, 10}, {13, 12, 7, 14, 14, 9}},
            new double[][]{{0.5, 1.0, 0.5}});
        register("branched_sulfide_chimney_cluster", false,
            new double[][]{{2, 0, 4, 14, 2, 12}, {14, 1, 6, 15, 4, 8}, {1, 1, 7, 2, 4, 9}, {4, 2, 2, 12, 4, 14}, {13, 2, 6, 14, 4, 8}, {2, 2, 7, 3, 4, 9}, {5, 4, 5, 11, 12, 7}, {5, 4, 7, 7, 12, 11}, {9, 4, 7, 11, 12, 11}, {7, 4, 9, 9, 12, 11}, {3, 7, 6, 5, 12, 8}, {11, 8, 8, 13, 12, 10}, {2, 10, 5, 4, 13, 6}, {2, 10, 6, 3, 13, 7}, {13, 11, 8, 14, 15, 10}, {3, 12, 6, 4, 15, 7}, {6, 12, 6, 10, 16, 7}, {6, 12, 7, 7, 16, 10}, {9, 12, 7, 10, 16, 10}, {12, 12, 8, 13, 13, 10}, {7, 12, 9, 9, 16, 10}, {1, 13, 5, 3, 15, 6}, {1, 13, 6, 2, 15, 7}, {14, 13, 8, 15, 15, 9}, {2, 15, 5, 3, 16, 6}, {13, 15, 8, 14, 16, 9}},
            new double[][]{{0.5, 1.0, 0.5}, {0.15625, 0.9375, 0.40625}, {0.90625, 0.9375, 0.59375}, {0.53125, 0.75, 0.15625}});
        register("small_carbonate_chimney", true,
            new double[][]{{4, 0, 2, 13, 1, 14}, {3, 0, 3, 4, 1, 13}, {13, 0, 3, 14, 1, 13}, {2, 0, 4, 3, 1, 12}, {14, 0, 4, 15, 1, 12}, {5, 1, 2, 12, 2, 14}, {4, 1, 3, 5, 2, 13}, {12, 1, 3, 13, 2, 13}, {3, 1, 4, 4, 2, 12}, {13, 1, 4, 14, 2, 12}, {5, 2, 4, 12, 9, 6}, {4, 2, 5, 5, 7, 11}, {12, 2, 5, 13, 8, 11}, {5, 2, 6, 6, 9, 12}, {10, 2, 6, 12, 8, 12}, {6, 2, 9, 10, 9, 12}, {4, 5, 4, 5, 8, 5}, {3, 5, 5, 4, 7, 11}, {4, 5, 11, 5, 7, 12}, {5, 7, 3, 12, 8, 4}, {12, 7, 4, 13, 9, 5}, {4, 7, 5, 5, 9, 10}, {5, 8, 3, 8, 9, 4}, {9, 8, 3, 12, 9, 4}, {12, 8, 5, 13, 9, 7}, {10, 8, 6, 12, 9, 11}, {12, 8, 8, 13, 9, 11}, {4, 8, 10, 5, 9, 11}, {11, 8, 11, 12, 9, 12}},
            new double[][]{{0.5, 0.5625, 0.46875}});
        register("tall_porous_carbonate_spire", true,
            new double[][]{{4, 0, 2, 12, 2, 14}, {3, 0, 3, 4, 2, 13}, {12, 0, 3, 13, 2, 13}, {2, 0, 4, 3, 2, 12}, {13, 0, 4, 14, 2, 12}, {5, 2, 4, 11, 6, 7}, {4, 2, 5, 5, 6, 11}, {11, 2, 5, 12, 6, 11}, {3, 2, 7, 4, 6, 10}, {5, 2, 7, 7, 4, 12}, {9, 2, 7, 11, 6, 12}, {7, 2, 9, 9, 6, 12}, {5, 4, 8, 7, 6, 12}, {12, 5, 5, 13, 8, 8}, {5, 5, 7, 7, 8, 8}, {6, 6, 4, 11, 10, 7}, {5, 6, 5, 6, 10, 7}, {11, 6, 5, 12, 10, 10}, {9, 6, 7, 11, 16, 11}, {5, 6, 8, 7, 12, 10}, {7, 6, 9, 9, 15, 11}, {6, 6, 10, 7, 13, 11}, {6, 10, 5, 11, 13, 7}, {5, 10, 6, 6, 13, 8}, {11, 10, 6, 13, 12, 8}, {6, 10, 7, 7, 16, 8}, {11, 10, 8, 12, 16, 10}, {11, 12, 6, 12, 15, 8}, {5, 12, 9, 7, 13, 10}, {7, 13, 5, 11, 16, 7}, {6, 13, 6, 7, 16, 7}, {6, 13, 8, 7, 16, 10}, {11, 15, 6, 12, 16, 7}, {7, 15, 9, 9, 16, 10}, {7, 15, 10, 8, 16, 11}},
            new double[][]{{0.5, 1.0, 0.5}});
        register("branched_carbonate_chimney_cluster", true,
            new double[][]{{4, 0, 1, 12, 2, 15}, {3, 0, 2, 4, 4, 14}, {12, 0, 2, 13, 2, 14}, {2, 0, 3, 3, 2, 13}, {13, 0, 3, 14, 2, 13}, {1, 0, 4, 2, 2, 12}, {14, 0, 4, 15, 2, 12}, {4, 2, 2, 8, 4, 5}, {2, 2, 3, 3, 4, 8}, {8, 2, 3, 9, 4, 15}, {4, 2, 5, 5, 4, 15}, {7, 2, 5, 8, 8, 11}, {9, 2, 6, 14, 4, 9}, {5, 2, 7, 7, 8, 11}, {14, 2, 7, 15, 4, 12}, {9, 2, 9, 11, 8, 13}, {13, 2, 9, 14, 12, 13}, {5, 2, 11, 6, 8, 15}, {11, 2, 11, 13, 12, 13}, {6, 2, 13, 8, 8, 15}, {9, 2, 13, 10, 7, 14}, {4, 4, 3, 8, 15, 5}, {3, 4, 4, 4, 14, 8}, {8, 4, 4, 9, 14, 8}, {4, 4, 5, 5, 15, 9}, {10, 4, 7, 14, 12, 9}, {9, 4, 8, 10, 11, 9}, {14, 4, 8, 15, 11, 12}, {8, 4, 9, 9, 8, 15}, {4, 4, 10, 5, 7, 14}, {4, 7, 11, 5, 8, 14}, {7, 8, 5, 8, 15, 9}, {5, 8, 7, 7, 15, 9}, {9, 8, 9, 11, 12, 12}, {10, 8, 12, 11, 12, 13}, {14, 11, 8, 15, 12, 11}, {8, 14, 4, 9, 15, 7}, {3, 14, 5, 4, 15, 8}},
            new double[][]{{0.375, 0.9375, 0.375}, {0.75, 0.75, 0.625}, {0.4375, 0.5, 0.75}});
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(output ->
            output.insertAfter(AbyssalBlocks.CARBONATE_VENT, BLOCKS.toArray(Block[]::new)));
    }

    private static void register(String name, boolean carbonate, double[][] boxes, double[][] vents) {
        VoxelShape shape = Shapes.empty();
        for (double[] box : boxes) {
            shape = Shapes.or(shape, Block.box(box[0], box[1], box[2], box[3], box[4], box[5]));
        }
        var id = Identifier.fromNamespaceAndPath("rawlands", name);
        var properties = BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id))
            .mapColor(carbonate ? MapColor.TERRACOTTA_WHITE : MapColor.COLOR_BLACK).sound(BlockSoundSets.STONE)
            .strength(1.7F, 4.5F).requiresCorrectToolForDrops().noOcclusion();
        BLOCKS.add(ModBlocks.register(name, new Formation(properties, shape.optimize(), carbonate, vents)));
    }

    public static Block choose(boolean carbonate, double random) {
        int base = carbonate ? 3 : 0;
        return BLOCKS.get(base + (random < 0.6 ? 0 : random < 0.88 ? 1 : 2));
    }

    private static final class Formation extends Block implements SimpleWaterloggedBlock {
        private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
        private final VoxelShape shape;
        private final boolean carbonate;
        private final double[][] vents;

        private Formation(Properties properties, VoxelShape shape, boolean carbonate, double[][] vents) {
            super(properties);
            this.shape = shape;
            this.carbonate = carbonate;
            this.vents = vents;
            registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(WATERLOGGED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).isSourceOfType(Fluids.WATER));
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shape;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shape;
        }

        @Override
        protected FluidState getFluidState(BlockState state) {
            return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        }

        @Override
        protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                         Direction direction, BlockPos neighbor, BlockState adjacent, RandomSource random) {
            if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
                return state.getValue(WATERLOGGED) ? net.minecraft.world.level.block.Blocks.WATER.defaultBlockState()
                    : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            }
            return super.updateShape(state, level, ticks, pos, direction, neighbor, adjacent, random);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (!state.getValue(WATERLOGGED) || random.nextInt(14) != 0) return;
            double[] mouth = vents[random.nextInt(vents.length)];
            double x = pos.getX() + mouth[0], y = pos.getY() + mouth[1] + 0.02, z = pos.getZ() + mouth[2];
            if (!level.getFluidState(BlockPos.containing(x, y, z)).is(Fluids.WATER)) return;
            var particle = random.nextInt(5) == 0 ? ParticleTypes.BUBBLE : carbonate ? ParticleTypes.WHITE_SMOKE : ParticleTypes.SMOKE;
            level.addParticle(particle, x, y, z, 0, 0.04, 0);
        }
    }
}

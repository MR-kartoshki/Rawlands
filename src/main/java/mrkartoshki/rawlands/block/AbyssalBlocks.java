package mrkartoshki.rawlands.block;

import mrkartoshki.rawlands.Rawlands;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.TallSeagrassBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;

public final class AbyssalBlocks {
    private static final VoxelShape SHORT = Shapes.or(
        Block.box(0, 0, 8, 5, 10, 10),
        Block.box(4, 0, 3, 8, 13, 5),
        Block.box(7, 0, 10, 12, 15, 13),
        Block.box(10, 0, 5, 16, 11, 7));
    private static final VoxelShape LOWER = Shapes.or(
        Block.box(0, 0, 8, 4, 16, 11),
        Block.box(3, 0, 3, 7, 16, 6),
        Block.box(7, 0, 8, 11, 16, 11),
        Block.box(11, 0, 4, 16, 16, 7),
        Block.box(5, 0, 13, 10, 12, 15));
    private static final VoxelShape UPPER = Shapes.or(
        Block.box(0, 0, 8, 4, 7, 11),
        Block.box(3, 0, 3, 7, 12, 6),
        Block.box(7, 0, 8, 11, 15, 11),
        Block.box(11, 0, 4, 16, 10, 7));

    public static final Block ABYSSAL_SEDIMENT = ModBlocks.register("abyssal_sediment",
        new Block(properties("abyssal_sediment").mapColor(MapColor.COLOR_BLACK).strength(0.55f).sound(BlockSoundSets.GRAVEL)));
    public static final Block WEATHERED_BASALT = stone("weathered_basalt", MapColor.COLOR_BLACK);
    public static final Block MANGANESE_NODULE_BED = stone("manganese_nodule_bed", MapColor.COLOR_BLACK);
    public static final Block PILLOW_BASALT = stone("pillow_basalt", MapColor.COLOR_BLACK);

    public static final Block SULFIDE_CHIMNEY = stone("sulfide_chimney", MapColor.COLOR_BLACK);
    public static final Block POROUS_SULFIDE_CHIMNEY = stone("porous_sulfide_chimney", MapColor.COLOR_BLACK);
    public static final Block LAYERED_SULFIDE_CHIMNEY = stone("layered_sulfide_chimney", MapColor.COLOR_BLACK);
    public static final Block OXIDIZED_SULFIDE_CHIMNEY = stone("oxidized_sulfide_chimney", MapColor.TERRACOTTA_BROWN);
    public static final Block INACTIVE_SULFIDE_CHIMNEY = stone("inactive_sulfide_chimney", MapColor.TERRACOTTA_BROWN);
    public static final Block CARBONATE_CHIMNEY = stone("carbonate_chimney", MapColor.TERRACOTTA_WHITE);
    public static final Block POROUS_CARBONATE_CHIMNEY = stone("porous_carbonate_chimney", MapColor.TERRACOTTA_WHITE);
    public static final Block LAYERED_CARBONATE_CHIMNEY = stone("layered_carbonate_chimney", MapColor.TERRACOTTA_WHITE);

    public static final Block HYDROTHERMAL_VENT = vent("hydrothermal_vent", false);
    public static final Block CARBONATE_VENT = vent("carbonate_vent", true);
    public static final MultifaceBlock SULFUR_CRUST = sulfurCrust();

    public static final Block TUBE_WORM_COLONY = ModBlocks.register("tube_worm_colony",
        new TubeWormColonyBlock(organismProperties("tube_worm_colony")));
    public static final Block TALL_TUBE_WORM_COLONY = ModBlocks.registerBlockOnly("tall_tube_worm_colony",
        new TallTubeWormColonyBlock(organismProperties("tall_tube_worm_colony")));
    public static final Block VENT_MUSSELS = organism("vent_mussels", 12, 3, 0);
    public static final Block GLASS_SPONGE = organism("glass_sponge", 8, 13, 0);
    public static final Block DEEP_SEA_FAN = ModBlocks.register("deep_sea_fan",
        new DeepSeaFanBlock(organismProperties("deep_sea_fan")));
    public static final Block LUMINOUS_ANEMONE = organism("luminous_anemone", 8, 7, 5);
    public static final Block BACTERIAL_MAT = organism("bacterial_mat", 16, 1, 0);

    private AbyssalBlocks() {}

    public static void register() {
        Identifier tall = id("tall_tube_worm_colony");
        Registry.register(BuiltInRegistries.ITEM, tall, new DoubleHighBlockItem(TALL_TUBE_WORM_COLONY,
            new Item.Properties().setId(ResourceKey.create(Registries.ITEM, tall)).useBlockDescriptionPrefix()));

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(output -> {
            output.insertAfter(Items.GRAVEL, ABYSSAL_SEDIMENT, MANGANESE_NODULE_BED);
            output.insertAfter(Items.SMOOTH_BASALT, WEATHERED_BASALT, PILLOW_BASALT, SULFIDE_CHIMNEY,
                POROUS_SULFIDE_CHIMNEY, LAYERED_SULFIDE_CHIMNEY, OXIDIZED_SULFIDE_CHIMNEY, INACTIVE_SULFIDE_CHIMNEY,
                HYDROTHERMAL_VENT, CARBONATE_CHIMNEY, POROUS_CARBONATE_CHIMNEY, LAYERED_CARBONATE_CHIMNEY,
                CARBONATE_VENT, SULFUR_CRUST);
            output.insertAfter(Items.SEA_PICKLE, TUBE_WORM_COLONY, TALL_TUBE_WORM_COLONY, VENT_MUSSELS,
                GLASS_SPONGE, DEEP_SEA_FAN, LUMINOUS_ANEMONE, BACTERIAL_MAT);
        });
    }

    private static MultifaceBlock sulfurCrust() {
        var crust = new MultifaceBlock(organismProperties("sulfur_crust").sound(BlockSoundSets.CALCITE)) {
            @Override
            protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                             Direction direction, BlockPos neighbor, BlockState adjacent, RandomSource random) {
                BlockState updated = super.updateShape(state, level, ticks, pos, direction, neighbor, adjacent, random);
                return updated.isAir() && state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : updated;
            }
        };
        ModBlocks.register("sulfur_crust", crust);
        return crust;
    }

    private static Block stone(String name, MapColor color) {
        return ModBlocks.register(name, new Block(stoneProperties(name, color)));
    }

    private static Block vent(String name, boolean carbonate) {
        return ModBlocks.register(name, new Block(stoneProperties(name, carbonate ? MapColor.TERRACOTTA_WHITE : MapColor.COLOR_BLACK)) {
            @Override
            public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                if (!level.getFluidState(pos.above()).isSourceOfType(Fluids.WATER) || random.nextInt(3) != 0) return;
                double x = pos.getX() + 0.35 + random.nextDouble() * 0.3;
                double y = pos.getY() + 1.03;
                double z = pos.getZ() + 0.35 + random.nextDouble() * 0.3;
                var particle = random.nextInt(5) == 0 ? ParticleTypes.BUBBLE
                    : carbonate ? ParticleTypes.WHITE_SMOKE : ParticleTypes.SMOKE;
                level.addParticle(particle, x, y, z, 0, 0.04, 0);
            }
        });
    }

    private static Block organism(String name, int width, int height, int light) {
        return ModBlocks.register(name, new AbyssalOrganismBlock(
            organismProperties(name).lightLevel(state -> light), Block.column(width, 0, height)));
    }

    private static class AbyssalOrganismBlock extends VegetationBlock {
        private final VoxelShape shape;

        AbyssalOrganismBlock(Properties properties, VoxelShape shape) {
            super(properties);
            this.shape = shape;
        }
        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.isFaceSturdy(level, pos, Direction.UP);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return context.getLevel().getFluidState(context.getClickedPos()).isSourceOfType(Fluids.WATER)
                ? super.getStateForPlacement(context) : null;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shape;
        }

        @Override
        protected FluidState getFluidState(BlockState state) {
            return Fluids.WATER.getSource();
        }

        @Override
        protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                         Direction direction, BlockPos neighbor, BlockState adjacent, RandomSource random) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            BlockState updated = super.updateShape(state, level, ticks, pos, direction, neighbor, adjacent, random);
            return updated.isAir() ? Blocks.WATER.defaultBlockState() : updated;
        }

    }

    private static final class DeepSeaFanBlock extends AbyssalOrganismBlock implements EntityBlock {
        DeepSeaFanBlock(Properties properties) {
            super(properties, Block.column(10, 0, 14));
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new DeepSeaFanBlockEntity(pos, state);
        }
    }

    private static final class TubeWormColonyBlock extends AbyssalOrganismBlock implements EntityBlock {
        TubeWormColonyBlock(Properties properties) {
            super(properties, SHORT);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new TubeWormBlockEntity(pos, state);
        }
    }

    public static final class TallTubeWormColonyBlock extends TallSeagrassBlock implements EntityBlock {
        TallTubeWormColonyBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return TubeWormBlockEntity.ownsModel(state) ? new TubeWormBlockEntity(pos, state) : null;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER
                ? LOWER : UPPER;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return context.getLevel().getFluidState(context.getClickedPos()).isSourceOfType(Fluids.WATER)
                ? super.getStateForPlacement(context) : null;
        }

        @Override
        protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
            return new ItemStack(asItem());
        }

        @Override
        protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                         Direction direction, BlockPos neighbor, BlockState adjacent, RandomSource random) {
            BlockState updated = super.updateShape(state, level, ticks, pos, direction, neighbor, adjacent, random);
            return updated.isAir() ? Blocks.WATER.defaultBlockState() : updated;
        }
    }

    private static BlockBehaviour.Properties properties(String name) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(name)));
    }

    private static BlockBehaviour.Properties stoneProperties(String name, MapColor color) {
        return properties(name).mapColor(color).strength(1.7f, 4.5f).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties organismProperties(String name) {
        return properties(name).mapColor(MapColor.PLANT).noCollision().noOcclusion().instabreak().sound(BlockSoundSets.WET_GRASS);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, path);
    }
}

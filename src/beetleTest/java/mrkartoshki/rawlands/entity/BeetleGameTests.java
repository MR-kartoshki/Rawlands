package mrkartoshki.rawlands.entity;

import mrkartoshki.rawlands.block.HollowLogBlock;
import mrkartoshki.rawlands.block.ModBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BeetleGameTests {
    @GameTest
    public void deadForestPlants(GameTestHelper test) {
        var world = test.getLevel();
        var pos = test.absolutePos(new BlockPos(3, 2, 3));
        var features = world.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.FEATURE);
        for (String name : java.util.List.of("dead_fern", "dead_bramble", "withered_wildflowers", "tall_dead_fern")) {
            var id = net.minecraft.resources.Identifier.parse("rawlands:" + name);
            var feature = features.getValueOrThrow(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.FEATURE, id));
            var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(id);
            require(block.asItem() != net.minecraft.world.item.Items.AIR, "missing item for " + name);
            world.setBlockAndUpdate(pos.below(), Blocks.PODZOL.defaultBlockState());
            var generator = world.getChunkSource().getGenerator();
            if (block instanceof net.minecraft.world.level.block.DoublePlantBlock) {
                world.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
                require(!feature.place(world, generator, world.getRandom(), pos), "fern grew through stone");
                world.removeBlock(pos.above(), false);
            }
            require(feature.place(world, generator, world.getRandom(), pos) && world.getBlockState(pos).is(block),
                "failed to generate " + name);
            if (block instanceof net.minecraft.world.level.block.DoublePlantBlock) {
                require(world.getBlockState(pos.above()).is(block), "missing upper fern");
                world.removeBlock(pos.above(), false);
            } else {
                world.removeBlock(pos.below(), false);
            }
            require(world.isEmptyBlock(pos), "orphaned " + name);
        }
        test.succeed();
    }

    @GameTest
    public void floorToWallToCeiling(GameTestHelper test) {
        for (int z = 2; z <= 5; z++) {
            test.setBlock(3, 1, z, Blocks.STONE);
            test.setBlock(3, 4, z, Blocks.STONE);
        }
        for (int y = 2; y <= 3; y++) test.setBlock(3, y, 5, Blocks.STONE);
        BeetleSurface surface = at(test, new BlockPos(3, 2, 3), new Vec3(0.5, 0.079, 0.2));
        surface.steer(new Vec3(0, 0, 1), Math.PI);
        moveUntil(surface, Direction.NORTH);
        moveUntil(surface, Direction.DOWN);
        test.succeed();
    }

    @GameTest
    public void hollowLogInteriors(GameTestHelper test) {
        for (Direction.Axis axis : Direction.Axis.values()) {
            Direction along = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
            var pos = new BlockPos(3, 3, 3);
            test.setBlock(pos, ModBlocks.HOLLOW_OAK_LOG.defaultBlockState().setValue(HollowLogBlock.AXIS, axis));
            test.setBlock(pos.relative(along), ModBlocks.HOLLOW_DARK_OAK_LOG.defaultBlockState().setValue(HollowLogBlock.AXIS, axis));
            Direction normal = axis == Direction.Axis.Y ? Direction.EAST : Direction.UP;
            Vec3 offset = new Vec3(0.5, 0.5, 0.5).subtract(BeetleSurface.vector(normal).scale(0.375 - BeetleSurface.OFFSET));
            BeetleSurface surface = at(test, pos, offset);
            surface.steer(BeetleSurface.vector(along), Math.PI);
            Vec3 start = surface.contact();
            for (int i = 0; i < 100; i++) surface.crawl(0.009);
            require(surface.contact().distanceTo(start) > 0.8, "could not cross hollow-log seam on " + axis);
            test.setBlock(pos, Blocks.AIR);
            test.setBlock(pos.relative(along), Blocks.AIR);
            require(!surface.supported(), "removed shell still supplied contact");
        }
        test.succeed();
    }

    @GameTest
    public void slabLipAndInterruptedTurn(GameTestHelper test) {
        test.setBlock(3, 2, 3, Blocks.STONE_SLAB);
        BeetleSurface surface = at(test, new BlockPos(3, 2, 3), new Vec3(0.5, 0.579, 0.2));
        surface.steer(new Vec3(0, 0, -1), Math.PI);
        for (int i = 0; i < 40 && !surface.cornering(); i++) surface.crawl(0.009);
        require(surface.cornering(), "slab edge was not detected");
        surface.steer(new Vec3(0, 0, 1), Math.PI);
        for (int i = 0; i < 30 && surface.cornering(); i++) surface.crawl(0.009);
        require(!surface.cornering() && surface.normal() == Direction.UP, "turn did not reverse to the slab floor");
        test.succeed();
    }

    @GameTest
    public void stairsAndThinCollisionShape(GameTestHelper test) {
        test.setBlock(3, 1, 3, Blocks.STONE);
        test.setBlock(3, 2, 4, Blocks.STONE_STAIRS.defaultBlockState()
            .setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH));
        test.setBlock(5, 2, 3, Blocks.OAK_TRAPDOOR);
        BeetleSurface stair = at(test, new BlockPos(3, 2, 3), new Vec3(0.5, 0.079, 0.5));
        BeetleSurface trapdoor = at(test, new BlockPos(5, 2, 3), new Vec3(0.5, 0.1875 + 0.079, 0.24));
        stair.steer(new Vec3(0, 0, 1), Math.PI);
        trapdoor.steer(new Vec3(0, 0, -1), Math.PI);
        for (int i = 0; i < 75; i++) {
            stair.crawl(0.009);
            trapdoor.crawl(0.009);
        }
        require(stair.supported() && stair.contact().y > test.absolutePos(new BlockPos(3, 2, 3)).getY(),
            "beetle did not climb the compound stairs");
        require(trapdoor.normal() == Direction.NORTH || trapdoor.normal() == Direction.DOWN,
            "beetle did not traverse the thin trapdoor edge");
        test.succeed();
    }

    @GameTest
    public void allHollowVariantsShareTheirShell(GameTestHelper test) {
        var variants = new java.util.ArrayList<>(java.util.List.of(ModBlocks.HOLLOW_OAK_LOG, ModBlocks.HOLLOW_DARK_OAK_LOG));
        variants.addAll(java.util.List.of(mrkartoshki.rawlands.block.HollowLogs.additionalVariants()));
        require(variants.size() == 18, "expected 18 registered hollow blocks");
        var pos = test.absolutePos(new BlockPos(3, 3, 3));
        for (var block : variants) {
            var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
            require(block.getDescriptionId().equals("block.rawlands." + id.getPath()), "wrong translation for " + id);
            require(block.getLootTable().orElseThrow().identifier().getPath().equals("blocks/" + id.getPath()), "wrong loot table for " + id);
            for (Direction.Axis axis : Direction.Axis.values()) {
                var state = block.defaultBlockState().setValue(HollowLogBlock.AXIS, axis);
                var oak = ModBlocks.HOLLOW_OAK_LOG.defaultBlockState().setValue(HollowLogBlock.AXIS, axis);
                require(state.getCollisionShape(test.getLevel(), pos).toAabbs().equals(
                    oak.getCollisionShape(test.getLevel(), pos).toAabbs()), "different collision shell for " + id + " " + axis);
            }
        }
        test.succeed();
    }

    @GameTest
    public void vanillaFallenTreeCanBecomeHollow(GameTestHelper test) {
        var world = test.getLevel();
        var origin = new BlockPos(4, 2, 4);
        var birch = net.minecraft.world.level.levelgen.feature.FallenTreeFeature.builder(
            new net.minecraft.world.level.levelgen.feature.stateproviders.SimpleStateProvider(Blocks.BIRCH_LOG.defaultBlockState()),
            net.minecraft.util.valueproviders.ConstantInt.of(3)).build();
        var hollow = mrkartoshki.rawlands.block.HollowLogs.variant(Blocks.BIRCH_LOG);
        int hollowTrees = 0;
        var bounds = net.minecraft.world.phys.AABB.ofSize(Vec3.atCenterOf(test.absolutePos(origin)), 8, 4, 8);
        for (int seed = 0; seed < 24; seed++) {
            for (int x = 1; x <= 7; x++) for (int z = 1; z <= 7; z++) {
                test.setBlock(x, 1, z, Blocks.DIRT);
                test.setBlock(x, 2, z, Blocks.AIR);
            }
            birch.place(world, world.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(seed), test.absolutePos(origin));
            require(world.getBlockState(test.absolutePos(origin)).is(Blocks.BIRCH_LOG), "stump changed");
            boolean converted = false;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                for (int distance = 2; distance <= 3; distance++) {
                    if (world.getBlockState(test.absolutePos(origin.relative(direction, distance))).is(hollow)) converted = true;
                }
            }
            var beetles = world.getEntities(ModEntityTypes.STAG_BEETLE, bounds, beetle -> true);
            if (converted) {
                hollowTrees++;
                require(!beetles.isEmpty() && beetles.size() <= 3, "hollow trunk did not spawn one beetle group");
                for (var beetle : beetles) {
                    require(world.getBlockState(beetle.blockPosition()).is(hollow), "beetle spawned outside the hollow trunk");
                    beetle.discard();
                }
            } else {
                require(beetles.isEmpty(), "ordinary trunk spawned beetles");
            }
        }
        require(hollowTrees > 0 && hollowTrees < 24, "expected both hollow and ordinary fallen trunks, got " + hollowTrees);
        test.succeed();
    }


    @GameTest
    public void tubeWormRenderOwners(GameTestHelper test) {
        var world = test.getLevel();
        var pos = new BlockPos(3, 2, 3);
        test.setBlock(pos.below(), Blocks.STONE);
        test.setBlock(pos.east().below(), Blocks.STONE);
        var tall = mrkartoshki.rawlands.block.AbyssalBlocks.TALL_TUBE_WORM_COLONY.defaultBlockState();
        test.setBlock(pos, tall);
        test.setBlock(pos.above(), tall.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF,
            net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        test.setBlock(pos.east(), mrkartoshki.rawlands.block.AbyssalBlocks.TUBE_WORM_COLONY);
        require(world.getBlockEntity(test.absolutePos(pos)) instanceof mrkartoshki.rawlands.block.TubeWormBlockEntity colony
            && colony.tall(), "lower half should own the tall renderer");
        require(world.getBlockEntity(test.absolutePos(pos.above())) == null, "upper half produced a duplicate renderer");
        require(world.getBlockEntity(test.absolutePos(pos.east())) instanceof mrkartoshki.rawlands.block.TubeWormBlockEntity shortColony
            && !shortColony.tall(), "short colony renderer missing");
        require(world.getFluidState(test.absolutePos(pos)).isSource() && world.getFluidState(test.absolutePos(pos.above())).isSource()
            && world.getFluidState(test.absolutePos(pos.east())).isSource(), "colony displaced source water");
        test.setBlock(pos.below(), Blocks.AIR);
        test.succeedWhen(() -> {
            require(world.getBlockState(test.absolutePos(pos)).is(Blocks.WATER), "unsupported lower colony did not restore water");
            require(world.getBlockState(test.absolutePos(pos.above())).is(Blocks.WATER), "unsupported upper colony did not restore water");
            require(world.getBlockEntity(test.absolutePos(pos)) == null, "removed colony retained its renderer");
        });
    }

    @GameTest
    public void deepSeaFanRendererAndWater(GameTestHelper test) {
        var world = test.getLevel();
        var pos = new BlockPos(3, 2, 3);
        test.setBlock(pos.below(), Blocks.STONE);
        test.setBlock(pos, mrkartoshki.rawlands.block.AbyssalBlocks.DEEP_SEA_FAN);
        var absolute = test.absolutePos(pos);
        require(world.getBlockEntity(absolute) instanceof mrkartoshki.rawlands.block.DeepSeaFanBlockEntity,
            "fan has no renderer");
        require(world.getFluidState(absolute).isSource(), "fan does not contain source water");
        test.setBlock(pos.below(), Blocks.AIR);
        test.succeedWhen(() -> {
            require(world.getBlockState(absolute).is(Blocks.WATER), "fan did not restore water");
            require(world.getBlockEntity(absolute) == null, "removed fan retained renderer");
        });
    }

    private static BeetleSurface at(GameTestHelper test, BlockPos block, Vec3 offset) {
        var world = test.getLevel();
        var beetle = ModEntityTypes.STAG_BEETLE.create(world, EntitySpawnReason.COMMAND);
        Vec3 center = Vec3.atLowerCornerOf(test.absolutePos(block)).add(offset);
        beetle.setPos(center.x, center.y - StagBeetle.RADIUS, center.z);
        BeetleSurface surface = new BeetleSurface(beetle);
        require(surface.findSupport(0.18), "missing initial support at " + block);
        return surface;
    }

    private static void moveUntil(BeetleSurface surface, Direction normal) {
        for (int i = 0; i < 450 && surface.normal() != normal; i++) {
            require(surface.supported(), "lost support during turn");
            surface.crawl(0.009);
        }
        require(surface.normal() == normal, "did not reach " + normal);
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}

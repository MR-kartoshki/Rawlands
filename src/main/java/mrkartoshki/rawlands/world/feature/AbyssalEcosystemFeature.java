package mrkartoshki.rawlands.world.feature;

import com.mojang.serialization.MapCodec;
import mrkartoshki.rawlands.world.Geology;
import mrkartoshki.rawlands.world.biome.ModBiomes;
import mrkartoshki.rawlands.block.VentFormations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.util.ArrayList;
import java.util.List;

import static mrkartoshki.rawlands.block.AbyssalBlocks.*;

public final class AbyssalEcosystemFeature implements Feature {
    public static final MapCodec<AbyssalEcosystemFeature> CODEC = MapCodec.unit(AbyssalEcosystemFeature::new);

    private static final int FIELD_SPACING = 64;
    private static final int FIELD_RADIUS = 34;
    private static final Direction[] CRUST_FACES = {
        Direction.DOWN, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
    };

    private enum FieldType { ACTIVE, EXTINCT, CARBONATE }

    private record Tower(double x, double z, int y, int height, double radius, double leanX, double leanZ) {}
    private record VentField(int x, int z, long seed, FieldType type, List<Tower> towers) {}

    @Override
    public MapCodec<AbyssalEcosystemFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int chunkX = origin.getX() & ~15;
        int chunkZ = origin.getZ() & ~15;
        int sea = generator.getSeaLevel();
        var pos = new BlockPos.MutableBlockPos();
        boolean[] abyssal = new boolean[256];
        boolean any = false;
        for (int dz = 0; dz < 16; dz++) {
            for (int dx = 0; dx < 16; dx++) {
                boolean matches = level.getBiome(pos.set(chunkX + dx, sea - 3, chunkZ + dz)).is(ModBiomes.ABYSSAL_TRENCHES);
                abyssal[dz * 16 + dx] = matches;
                any |= matches;
            }
        }
        if (!any) return false;

        long seed = level.getSeed();
        List<VentField> fields = fields(level, generator, chunkX, chunkZ, sea, seed);
        boolean placed = false;
        for (int dz = 0; dz < 16; dz++) {
            for (int dx = 0; dx < 16; dx++) {
                if (!abyssal[dz * 16 + dx]) continue;
                int x = chunkX + dx;
                int z = chunkZ + dz;
                int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                if (floor >= sea - 7) continue;
                if (floor < 5 && level.getBlockState(pos.set(x, sea - 3, z)).is(Blocks.WATER)) {
                    // Vanilla carvers can open dry pockets below a trench after the noise pass.
                    for (int y = floor; y < Math.min(floor + 24, sea - 7); y++) {
                        if (level.getBlockState(pos.set(x, y, z)).isAir()) {
                            placed |= level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                }
                for (VentField field : fields) {
                    if (Math.abs(x - field.x()) <= FIELD_RADIUS && Math.abs(z - field.z()) <= FIELD_RADIUS) {
                        placed |= chimneys(level, pos, field, x, z, floor, sea);
                    }
                }
            }
        }

        for (int dz = 0; dz < 16; dz++) {
            for (int dx = 0; dx < 16; dx++) {
                if (!abyssal[dz * 16 + dx]) continue;
                placed |= organisms(level, pos, fields, seed, chunkX + dx, chunkZ + dz, sea);
            }
        }
        return placed;
    }

    private static List<VentField> fields(WorldGenLevel level, ChunkGenerator generator, int chunkX, int chunkZ,
                                          int sea, long seed) {
        List<VentField> fields = new ArrayList<>();
        var randomState = level.getLevel().getChunkSource().randomState();
        var biomes = generator.getBiomeSource().createUncachedResolver(randomState);
        for (int rz = Math.floorDiv(chunkZ - FIELD_RADIUS, FIELD_SPACING);
             rz <= Math.floorDiv(chunkZ + 15 + FIELD_RADIUS, FIELD_SPACING); rz++) {
            for (int rx = Math.floorDiv(chunkX - FIELD_RADIUS, FIELD_SPACING);
                 rx <= Math.floorDiv(chunkX + 15 + FIELD_RADIUS, FIELD_SPACING); rx++) {
                long fieldSeed = Geology.hash(seed ^ 0x5D1A2F, rx, rz);
                RandomSource plan = RandomSource.create(fieldSeed);
                int x = rx * FIELD_SPACING + 12 + plan.nextInt(FIELD_SPACING - 24);
                int z = rz * FIELD_SPACING + 12 + plan.nextInt(FIELD_SPACING - 24);
                if (x + FIELD_RADIUS < chunkX || x - FIELD_RADIUS > chunkX + 15
                    || z + FIELD_RADIUS < chunkZ || z - FIELD_RADIUS > chunkZ + 15 || plan.nextFloat() > 0.83) continue;

                var biome = biomes.getNoiseBiome(x >> 2, (sea - 3) >> 2, z >> 2);
                if (!biome.is(ModBiomes.ABYSSAL_TRENCHES)) continue;
                int floor = generator.getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
                if (floor > sea - 20 || floor < -51) continue;

                double age = 0.55 * Geology.habitat(seed ^ 0xB34ACE, x, z) + 0.45 * (2 * plan.nextDouble() - 1);
                FieldType type = age > 0.18 ? FieldType.CARBONATE : age < -0.19 ? FieldType.EXTINCT : FieldType.ACTIVE;
                boolean cathedral = type == FieldType.CARBONATE && plan.nextInt(4) == 0;
                int height = switch (type) {
                    case ACTIVE -> 10 + plan.nextInt(11);
                    case EXTINCT -> 5 + plan.nextInt(9);
                    case CARBONATE -> cathedral ? 24 + plan.nextInt(7) : 11 + plan.nextInt(9);
                };
                List<Tower> towers = new ArrayList<>();
                double radius = type == FieldType.CARBONATE ? 5.4 : 3.4;
                towers.add(new Tower(x, z, floor, height, radius, plan.nextDouble() * 4 - 2, plan.nextDouble() * 4 - 2));
                int satellites = (cathedral ? 11 : 5) + plan.nextInt(4);
                for (int i = 0; i < satellites; i++) {
                    double angle = plan.nextDouble() * Mth.TWO_PI;
                    double distance = i < 3 ? 3 + plan.nextDouble() * 5 : 8 + plan.nextDouble() * (cathedral ? 20 : 16);
                    int tx = x + Mth.floor(Math.cos(angle) * distance);
                    int tz = z + Mth.floor(Math.sin(angle) * distance);
                    int ty = generator.getFirstFreeHeight(tx, tz, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
                    if (ty > sea - 15 || Math.abs(ty - floor) > 18) continue;
                    int towerHeight = i < 3 ? height * 2 / 3 + plan.nextInt(5) : 2 + plan.nextInt(cathedral ? 14 : 9);
                    if (type == FieldType.EXTINCT) towerHeight = Math.max(2, towerHeight - 3);
                    double lean = Math.min(0.19, towerHeight / (distance * 4));
                    towers.add(new Tower(tx, tz, ty, towerHeight, 1.4 + plan.nextDouble() * radius * 0.7,
                        (x - tx) * lean, (z - tz) * lean));
                }
                fields.add(new VentField(x, z, fieldSeed, type, towers));
            }
        }
        return fields;
    }

    private static boolean chimneys(WorldGenLevel level, BlockPos.MutableBlockPos pos, VentField field,
                                    int x, int z, int floor, int sea) {
        boolean placed = false;
        double mineral = Geology.noise(field.seed(), x / 6.0, z / 6.0);
        for (Tower tower : field.towers()) {
            double dx = x - tower.x();
            double dz = z - tower.z();
            double reach = tower.radius() + Math.hypot(tower.leanX(), tower.leanZ()) + 2;
            if (dx * dx + dz * dz > reach * reach || floor < tower.y() - 6) continue;
            int top = Math.min(sea - 3, tower.y() + tower.height() + Mth.floor(mineral * 1.8));
            for (int y = floor; y <= top; y++) {
                double h = Math.clamp((double) (y - tower.y()) / tower.height(), 0, 1);
                double lobe = Math.sin(h * 9 + mineral * 2) * (field.type() == FieldType.CARBONATE ? 0.67 : 0.37);
                double radius = tower.radius() * (1 - 0.65 * h)
                    + lobe + mineral * 0.64 + 0.4 * Geology.noise(field.seed() ^ 52, x / 3.0, y / 5.0, z / 3.0);
                double distance = Math.hypot(dx - tower.leanX() * h, dz - tower.leanZ() * h);
                if (distance > Math.max(1.05, radius)) continue;
                if (!level.getBlockState(pos.set(x, y, z)).is(Blocks.WATER)) continue;

                boolean opening = y == top && distance < 1;
                Block material = material(field.type(), y - tower.y(), mineral, opening);
                placed |= level.setBlock(pos, material.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        if (field.type() == FieldType.CARBONATE) {
            Tower main = field.towers().getFirst();
            for (Tower side : field.towers().subList(1, field.towers().size())) {
                double dx = side.x() - main.x();
                double dz = side.z() - main.z();
                double length = dx * dx + dz * dz;
                if (length < 49 || length > 289 || side.height() < 7 || Math.abs(main.y() - side.y()) > 7) continue;
                double t = ((x - main.x()) * dx + (z - main.z()) * dz) / length;
                if (t <= 0 || t >= 1) continue;
                double distance = Math.hypot(x - main.x() - dx * t, z - main.z() - dz * t);
                double radius = 1.65 + mineral * 0.5;
                if (distance > radius) continue;
                double crest = Mth.lerp(t, main.y() + main.height() * 0.47, side.y() + side.height() * 0.45)
                    + Math.sin(t * Math.PI) * 4.2;
                double thickness = Math.sqrt(radius * radius - distance * distance);
                for (int y = Math.max(floor, Mth.ceil(crest - thickness)); y <= Math.min(sea - 3, crest + thickness); y++) {
                    if (level.getBlockState(pos.set(x, y, z)).is(Blocks.WATER)) {
                        placed |= level.setBlock(pos, LAYERED_CARBONATE_CHIMNEY.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        return placed;
    }

    private static Block material(FieldType type, int layer, double mineral, boolean opening) {
        return switch (type) {
            case ACTIVE -> opening ? HYDROTHERMAL_VENT : layer < 2 && mineral < -0.15 ? PILLOW_BASALT
                : mineral > 0.33 ? POROUS_SULFIDE_CHIMNEY
                : Math.floorMod(layer + (int) (mineral * 3), 9) < 3 ? LAYERED_SULFIDE_CHIMNEY : SULFIDE_CHIMNEY;
            case EXTINCT -> opening ? INACTIVE_SULFIDE_CHIMNEY : mineral > 0.24 ? POROUS_SULFIDE_CHIMNEY
                : layer < 2 ? WEATHERED_BASALT : OXIDIZED_SULFIDE_CHIMNEY;
            case CARBONATE -> opening ? CARBONATE_VENT : mineral < -0.31 ? POROUS_CARBONATE_CHIMNEY
                : Math.floorMod(layer + (int) (mineral * 4), 8) < 3 ? LAYERED_CARBONATE_CHIMNEY : CARBONATE_CHIMNEY;
        };
    }

    private static boolean organisms(WorldGenLevel level, BlockPos.MutableBlockPos pos, List<VentField> fields,
                                     long seed, int x, int z, int sea) {
        double habitat = Geology.habitat(seed ^ 0x7BF10B, x, z);
        double chance = Geology.unit(seed ^ 0x2FCC, x, z);
        FieldType type = null;
        double nearest = 27 * 27;
        for (VentField field : fields) {
            double distance = Mth.square(x - field.x()) + Mth.square(z - field.z());
            if (distance < nearest) {
                nearest = distance;
                type = field.type();
            }
        }
        boolean active = type == FieldType.ACTIVE || type == FieldType.CARBONATE;
        double colony = Geology.noise(seed ^ 0x9EF541, x / 11.0, z / 11.0) + habitat * 0.35;
        boolean ventCommunity = active && (nearest < 17 * 17 || colony > -0.08);
        double threshold = ventCommunity ? 0.42 : colony > 0.08 ? 0.22 : 0.025;
        if (chance > threshold) return false;
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
        if (floor < -51) return false;
        int top = Math.min(sea - 4, floor + 30);

        for (int y = top; y >= Math.max(-51, floor - 48); y--) {
            pos.set(x, y, z);
            if (!level.getBlockState(pos).is(Blocks.WATER)) continue;
            BlockState ground = level.getBlockState(pos.below());
            if (ventCommunity && chance < 0.02 && crust(level, pos, x, z)) return true;
            if (!ground.isFaceSturdy(level, pos.below(), Direction.UP) || ground.is(HYDROTHERMAL_VENT)
                || ground.is(CARBONATE_VENT) || ground.is(INACTIVE_SULFIDE_CHIMNEY)) continue;

            if (active && nearest < 22 * 22 && chance < 0.12
                && (ground.is(SULFIDE_CHIMNEY) || ground.is(POROUS_SULFIDE_CHIMNEY)
                    || ground.is(LAYERED_SULFIDE_CHIMNEY) || ground.is(CARBONATE_CHIMNEY)
                    || ground.is(POROUS_CARBONATE_CHIMNEY) || ground.is(LAYERED_CARBONATE_CHIMNEY))) {
                Block formation = VentFormations.choose(type == FieldType.CARBONATE,
                    Geology.unit(seed ^ 0x17AB9, x, z));
                return level.setBlock(pos, formation.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true),
                    Block.UPDATE_CLIENTS);
            }

            boolean sediment = ground.is(ABYSSAL_SEDIMENT) || ground.is(MANGANESE_NODULE_BED)
                || ground.is(Blocks.SAND) || ground.is(Blocks.GRAVEL) || ground.is(Blocks.CLAY);
            Block organism;
            if (ventCommunity) {
                organism = chance < 0.054 ? TALL_TUBE_WORM_COLONY : chance < 0.135 ? TUBE_WORM_COLONY
                    : chance < 0.224 ? VENT_MUSSELS : BACTERIAL_MAT;
            } else if (sediment) {
                if (chance > threshold * 0.68) continue;
                organism = y < 28 && chance < threshold * 0.19 ? LUMINOUS_ANEMONE
                    : Geology.unit(seed ^ 0xD33F, x, z) < 0.5 ? GLASS_SPONGE : DEEP_SEA_FAN;
            } else {
                if (type == FieldType.EXTINCT && chance > threshold * 0.36) continue;
                organism = Geology.unit(seed ^ 0xD33F, x, z) < 0.5 ? GLASS_SPONGE : DEEP_SEA_FAN;
            }

            if (organism == TALL_TUBE_WORM_COLONY && level.getBlockState(pos.above()).is(Blocks.WATER)
                && organism.defaultBlockState().canSurvive(level, pos)) {
                DoublePlantBlock.placeAt(level, organism.defaultBlockState(), pos, Block.UPDATE_CLIENTS);
                return true;
            }
            if (organism == TALL_TUBE_WORM_COLONY) organism = TUBE_WORM_COLONY;
            if (organism.defaultBlockState().canSurvive(level, pos)) {
                return level.setBlock(pos, organism.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        return false;
    }

    private static boolean crust(WorldGenLevel level, BlockPos pos, int x, int z) {
        // Restrict support reads to this decoration chunk.
        for (Direction face : CRUST_FACES) {
            BlockPos neighbor = pos.relative(face);
            if ((neighbor.getX() >> 4) != (x >> 4) || (neighbor.getZ() >> 4) != (z >> 4)) continue;
            var support = level.getBlockState(neighbor);
            if (!support.is(SULFIDE_CHIMNEY) && !support.is(POROUS_SULFIDE_CHIMNEY)
                && !support.is(LAYERED_SULFIDE_CHIMNEY) && !support.is(PILLOW_BASALT)) continue;
            var state = SULFUR_CRUST.getStateForPlacement(SULFUR_CRUST.defaultBlockState(), level, pos, face);
            if (state != null) {
                return level.setBlock(pos, state.setValue(MultifaceBlock.WATERLOGGED, true), Block.UPDATE_CLIENTS);
            }
        }
        return false;
    }
}

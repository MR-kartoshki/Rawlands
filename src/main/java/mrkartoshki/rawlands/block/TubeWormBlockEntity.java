package mrkartoshki.rawlands.block;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;

public final class TubeWormBlockEntity extends BlockEntity implements GeoBlockEntity {
    private static final RawAnimation AMBIENT = RawAnimation.begin().thenLoop("ambient");
    public static final BlockEntityType<TubeWormBlockEntity> TYPE = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.parse("rawlands:tube_worm_colony"),
        new BlockEntityType<>(TubeWormBlockEntity::new, Set.of(AbyssalBlocks.TUBE_WORM_COLONY, AbyssalBlocks.TALL_TUBE_WORM_COLONY)));

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public TubeWormBlockEntity(BlockPos pos, BlockState state) {
        super(TYPE, pos, state);
    }

    static boolean ownsModel(BlockState state) {
        return state.is(AbyssalBlocks.TUBE_WORM_COLONY) || state.is(AbyssalBlocks.TALL_TUBE_WORM_COLONY)
            && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER;
    }

    public boolean tall() {
        return getBlockState().is(AbyssalBlocks.TALL_TUBE_WORM_COLONY);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<TubeWormBlockEntity>("ambient", 0, test -> test.setAndContinue(AMBIENT)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    public static void register() {
        GeckoLibUtil.addCustomSimpleEasingType("rawlands_exact_hold", t -> t >= 1 ? 1 : 0);
        // Chunks saved before the renderer was added have no colony block entity tags.
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk, generated) -> { if (!generated) addMissingColonies(chunk); });
    }

    private static boolean needsRenderer(BlockState state) {
        return state.is(AbyssalBlocks.DEEP_SEA_FAN) || ownsModel(state);
    }

    private static void addMissingColonies(LevelChunk chunk) {
        var sections = chunk.getSections();
        var pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < sections.length; i++) {
            var section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(TubeWormBlockEntity::needsRenderer)) continue;
            int baseY = chunk.getSectionYFromSectionIndex(i) << 4;
            int baseX = chunk.getPos().getMinBlockX();
            int baseZ = chunk.getPos().getMinBlockZ();
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                if (needsRenderer(section.getBlockState(x, y, z))) {
                    chunk.getBlockEntity(pos.set(baseX + x, baseY + y, baseZ + z).immutable(), LevelChunk.EntityCreationType.IMMEDIATE);
                }
            }
        }
    }
}

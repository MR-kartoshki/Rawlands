package mrkartoshki.rawlands.block;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public final class DeepSeaFanBlockEntity extends BlockEntity implements GeoBlockEntity {
    public static final BlockEntityType<DeepSeaFanBlockEntity> TYPE = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.parse("rawlands:deep_sea_fan"),
        new BlockEntityType<>(DeepSeaFanBlockEntity::new, Set.of(AbyssalBlocks.DEEP_SEA_FAN)));

    private static final RawAnimation SWAY = RawAnimation.begin().thenLoop("ambient_sway");
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public DeepSeaFanBlockEntity(BlockPos pos, BlockState state) {
        super(TYPE, pos, state);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<DeepSeaFanBlockEntity>("sway", 0, test -> test.setAndContinue(SWAY)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    public static void register() {}
}

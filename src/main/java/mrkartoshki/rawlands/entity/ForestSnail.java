package mrkartoshki.rawlands.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import mrkartoshki.rawlands.entity.animation.MotionController;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.EnumSet;

public final class ForestSnail extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Boolean> RETRACTING = SynchedEntityData.defineId(
        ForestSnail.class, EntityDataSerializers.BOOLEAN);
    private static final int RETRACT_TICKS = 24;
    private static final int SAFE_DELAY = 60;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation CRAWL = RawAnimation.begin().thenLoop("crawl");
    private static final RawAnimation RETRACT = RawAnimation.begin().thenPlayAndHold("retract");

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    private int alertTicks;
    private int shellTicks;
    private int previousShellTicks;

    public ForestSnail(EntityType<? extends ForestSnail> type, Level level) {
        super(type, level);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new MotionController<ForestSnail>((snail, state) -> {
            float partial = state.getPartialTick();
            float shell = snail.shellSeconds(partial);
            if (shell > 0) return new MotionController.Sample(RETRACT, shell);
            if (snail.walkAnimation.speed(partial) > 0.025F) {
                return new MotionController.Sample(CRAWL, snail.walkAnimation.position(partial) * 0.35);
            }
            return new MotionController.Sample(IDLE, state.getAnimatableAge() / 20);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, 0.045);
    }

    public static boolean canSpawn(EntityType<ForestSnail> type, ServerLevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        if (!checkMobSpawnRules(type, level, reason, pos, random)) return false;
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        return pos.getY() >= level.getSeaLevel() - 2 && shaded(level, pos);
    }

    private static boolean shaded(LevelReader level, BlockPos pos) {
        return level.getBrightness(LightLayer.SKY, pos) <= 12
            || level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos) > pos.getY() + 1;
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return shaded(level, pos) ? 1 : 0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RETRACTING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new Goal() {
            {
                setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
            }

            @Override
            public boolean canUse() {
                return entityData.get(RETRACTING) || shellTicks > 0;
            }

            @Override
            public void start() {
                getNavigation().stop();
            }
        });
        goalSelector.addGoal(1, new RandomStrollGoal(this, 1, 50));
    }

    @Override
    public void tick() {
        if (!level().isClientSide()) {
            if (tickCount % 5 == 0 && level().getNearestPlayer(getX(), getY(), getZ(), 2.5,
                candidate -> candidate instanceof Player player
                    && !player.isCreative() && !player.isSpectator() && !player.isCrouching()
                    && hasLineOfSight(player)) != null) {
                alertTicks = SAFE_DELAY;
            }
            entityData.set(RETRACTING, alertTicks > 0);
            if (alertTicks > 0) alertTicks--;
        }
        previousShellTicks = shellTicks;
        shellTicks = Math.clamp(shellTicks + (entityData.get(RETRACTING) ? 1 : -1), 0, RETRACT_TICKS);
        super.tick();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!super.hurtServer(level, source, damage)) return false;
        alertTicks = SAFE_DELAY;
        entityData.set(RETRACTING, true);
        getNavigation().stop();
        return true;
    }

    public float shellSeconds(float partialTick) {
        return Mth.lerp(partialTick, previousShellTicks, shellTicks) / 20;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_HURT_BABY;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_DEATH_BABY;
    }

    @Override
    protected float getSoundVolume() {
        return 0.25F;
    }
}

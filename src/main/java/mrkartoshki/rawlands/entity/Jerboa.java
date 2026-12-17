package mrkartoshki.rawlands.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import mrkartoshki.rawlands.entity.animation.MotionController;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Locale;

public final class Jerboa extends Animal implements GeoEntity {
    private static final EntityDataAccessor<Integer> MOTION = SynchedEntityData.defineId(Jerboa.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> MOTION_START = SynchedEntityData.defineId(Jerboa.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> GAIT_PHASE = SynchedEntityData.defineId(Jerboa.class, EntityDataSerializers.FLOAT);
    private static final Clip[] CLIPS = Clip.values();
    private static final double WALK_SPEED_MODIFIER = 0.60;
    private static final double FLEE_SPEED_MODIFIER = 1.03;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    private Clip clip = Clip.IDLE;
    private int clipTicks;
    private int alarmTicks;
    private int motionCooldown;
    private int settlingTicks;
    private float turnYaw;
    private boolean nearbyStimulus;
    private boolean seedNearby;
    private LivingEntity threat;

    private Clip clientClip = Clip.IDLE;
    private float clientTime;
    private float clientPhase;
    private float previousPhase;

    public Jerboa(EntityType<? extends Jerboa> type, Level level) {
        super(type, level);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new MotionController<Jerboa>((jerboa, state) ->
            new MotionController.Sample(jerboa.clientClip.animation, jerboa.animationTicks(state.getPartialTick()) / 20)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 4)
            .add(Attributes.MOVEMENT_SPEED, 0.15).add(Attributes.TEMPT_RANGE, 7);
    }

    public static boolean canSpawn(EntityType<Jerboa> type, ServerLevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        BlockPos ground = pos.below();
        return level.getFluidState(pos).isEmpty() && level.getFluidState(ground).isEmpty()
            && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
            && (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION
                || pos.getY() >= level.getSeaLevel() - 3 && level.canSeeSky(pos));
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getFluidState(pos).isEmpty() ? (level.canSeeSky(pos) ? 0 : 1) : -10;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOTION, Clip.IDLE.ordinal());
        builder.define(MOTION_START, 0L);
        builder.define(GAIT_PHASE, 0F);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Goal() {
            {
                setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
            }

            @Override
            public boolean canUse() {
                return holdsStill();
            }

            @Override
            public void start() {
                getNavigation().stop();
            }
        });
        goalSelector.addGoal(2, new FleeGoal());
        goalSelector.addGoal(3, new BreedGoal(this, WALK_SPEED_MODIFIER));
        goalSelector.addGoal(4, new TemptGoal(this, WALK_SPEED_MODIFIER, this::isFood, false));
        goalSelector.addGoal(5, new RandomStrollGoal(this, WALK_SPEED_MODIFIER, 90) {
            @Override
            public boolean canUse() {
                return (!level().isBrightOutside() || random.nextInt(4) == 0) && super.canUse();
            }
        });
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.WHEAT_SEEDS) || stack.is(Items.BEETROOT_SEEDS) || stack.is(Items.MELON_SEEDS)
            || stack.is(Items.PUMPKIN_SEEDS) || stack.is(Items.TORCHFLOWER_SEEDS);
    }

    @Override
    public Jerboa getBreedOffspring(ServerLevel level, AgeableMob other) {
        return ModEntityTypes.JERBOA.create(level, EntitySpawnReason.BREEDING);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        boolean seed = isFood(player.getItemInHand(hand));
        InteractionResult result = super.mobInteract(player, hand);
        if (!level().isClientSide() && seed && result.consumesAction()) {
            alarmTicks = 0;
            setClip(Clip.EAT_ENTER);
            getNavigation().stop();
        }
        return result;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!super.hurtServer(level, source, damage)) return false;
        alarmTicks = 80;
        if (source.getEntity() instanceof LivingEntity attacker) threat = attacker;
        return true;
    }

    @Override
    public void tick() {
        if (level().isClientSide()) {
            super.tick();
            updateClientAnimation();
            return;
        }
        var level = (ServerLevel) level();
        if (tickCount % 5 == 0) scanSurroundings(level);
        updateActivity();
        double x = getX();
        double z = getZ();
        super.tick();
        if (clip == Clip.TURN) {
            float t = Math.clamp(clipTicks / (float) Clip.TURN.ticks, 0, 1);
            float yaw = turnYaw + 30 * t * t * (3 - 2 * t);
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
        }
        if (!holdsStill()) updateGait(Math.hypot(getX() - x, getZ() - z));
        if (alarmTicks > 0) alarmTicks--;
        if (motionCooldown > 0) motionCooldown--;
    }

    private void scanSurroundings(ServerLevel level) {
        Player player = level.getNearestPlayer(getX(), getY(), getZ(), 5,
            candidate -> candidate instanceof Player p && !p.isSpectator() && hasLineOfSight(p)
                && (!p.isCreative() || holdsSeeds(p)));
        seedNearby = player != null && holdsSeeds(player);
        nearbyStimulus = player != null && !player.isCreative() && !player.isCrouching() && !seedNearby;
        if (nearbyStimulus && distanceToSqr(player) < 9) {
            threat = player;
            alarmTicks = 60;
            return;
        }
        var enemies = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4, 2, 4),
            entity -> entity instanceof Enemy && entity.isAlive() && hasLineOfSight(entity));
        if (!enemies.isEmpty()) {
            threat = enemies.getFirst();
            alarmTicks = 60;
        } else if (alarmTicks == 0) {
            threat = null;
        }
    }

    private boolean holdsSeeds(Player player) {
        return isFood(player.getMainHandItem()) || isFood(player.getOffhandItem());
    }

    private void updateActivity() {
        clipTicks++;
        boolean frightened = alarmTicks > 0;
        if (frightened) {
            if (clip == Clip.SLEEP || clip == Clip.SLEEP_ENTER) {
                setClip(Clip.WAKE);
            } else if (holdsStill() && clip != Clip.WAKE) {
                setClip(Clip.IDLE);
            }
        }
        boolean finished = clipTicks >= clip.ticks;
        switch (clip) {
            case SLEEP_ENTER -> { if (finished) setClip(Clip.SLEEP); }
            case SLEEP -> {
                if (clipTicks % clip.ticks == 0 && (!level().isBrightOutside() || seedNearby || isInLove())) {
                    setClip(Clip.WAKE);
                }
            }
            case EAT_ENTER -> { if (finished) setClip(Clip.EAT); }
            case EAT -> { if (finished) setClip(Clip.EAT_EXIT); }
            case ALERT -> { if (finished && !nearbyStimulus) setClip(Clip.ALERT_RETURN); }
            case WAKE, EAT_EXIT, ALERT_RETURN, GROOM, TURN -> {
                if (finished) {
                    if (clip == Clip.TURN) {
                        setYRot(turnYaw + 30);
                        setYBodyRot(turnYaw + 30);
                        setYHeadRot(turnYaw + 30);
                    }
                    setClip(Clip.IDLE);
                }
            }
            case IDLE -> {
                if (frightened || seedNearby || isInLove() || !onGround() || !getNavigation().isDone()) return;
                if (nearbyStimulus) {
                    setClip(Clip.ALERT);
                } else if (motionCooldown == 0) {
                    if (level().isBrightOutside() && random.nextInt(level().canSeeSky(blockPosition()) ? 180 : 40) == 0) {
                        setClip(Clip.SLEEP_ENTER);
                    } else if (random.nextInt(360) == 0) {
                        setClip(Clip.GROOM);
                    } else if (random.nextInt(520) == 0) {
                        turnYaw = getYRot();
                        setClip(Clip.TURN);
                    }
                }
            }
            default -> {}
        }
    }

    private void updateGait(double distance) {
        if (distance > 0.003 && (clip.gait() || !getNavigation().isDone())) {
            Clip moving = alarmTicks > 0 ? Clip.SPRINT : Clip.HOP;
            float phase = entityData.get(GAIT_PHASE);
            if (!clip.gait() || moving != clip && phase % clip.ticks < clip.contactTicks) {
                setClip(moving);
                phase = 0;
            }
            settlingTicks = 0;
            // Collisions and knockback can exceed the speed the planted-foot track can follow.
            entityData.set(GAIT_PHASE, phase + (float) Math.min(1.6, distance / clip.blocksPerTick));
        } else if (clip.gait()) {
            float phase = entityData.get(GAIT_PHASE);
            if (phase % clip.ticks < clip.contactTicks || settlingTicks++ >= clip.ticks) {
                setClip(Clip.IDLE);
            } else {
                entityData.set(GAIT_PHASE, phase + 1);
            }
        }
    }

    private boolean holdsStill() {
        return clip != Clip.IDLE && !clip.gait();
    }

    private void setClip(Clip next) {
        if (clip == next) return;
        if (next == Clip.IDLE) motionCooldown = 50;
        clip = next;
        clipTicks = 0;
        entityData.set(MOTION, next.ordinal());
        entityData.set(MOTION_START, level().getGameTime());
        entityData.set(GAIT_PHASE, 0F);
    }

    private void updateClientAnimation() {
        Clip next = CLIPS[entityData.get(MOTION)];
        if (next != clientClip) {
            clientClip = next;
            clientPhase = entityData.get(GAIT_PHASE);
        }
        previousPhase = clientPhase;
        clientPhase = entityData.get(GAIT_PHASE);
        clientTime = Math.max(0, level().getGameTime() - entityData.get(MOTION_START));
    }

    private float animationTicks(float partialTick) {
        return clientClip.gait() ? Mth.lerp(partialTick, previousPhase, clientPhase) : clientTime + partialTick;
    }

    public float physicsArc(float partialTick) {
        if (onGround() || !clientClip.gait()) return 0;
        float flight = Math.max(0, (animationTicks(partialTick) % clientClip.ticks - clientClip.contactTicks)
            / (clientClip.ticks - clientClip.contactTicks));
        return (clientClip == Clip.SPRINT ? 1.75F : 1.32F) * 4 * flight * (1 - flight);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.25F;
    }

    public enum Clip {
        IDLE(120), HOP(16, 7.68F, 0.018F), SPRINT(12, 3, 0.0525F), TURN(12),
        ALERT(13), ALERT_RETURN(16), EAT_ENTER(12), EAT(64), EAT_EXIT(12),
        SLEEP_ENTER(32), SLEEP(96), WAKE(27), GROOM(48);

        private final RawAnimation animation;
        private final int ticks;
        private final float contactTicks;
        private final float blocksPerTick;

        Clip(int ticks) {
            this(ticks, 0, 0);
        }

        Clip(int ticks, float contactTicks, float blocksPerTick) {
            this.ticks = ticks;
            this.contactTicks = contactTicks;
            this.blocksPerTick = blocksPerTick;
            String name = name().toLowerCase(Locale.ROOT);
            animation = switch (name) {
                case "idle", "hop", "sprint", "eat", "sleep" -> RawAnimation.begin().thenLoop(name);
                default -> RawAnimation.begin().thenPlayAndHold(name);
            };
        }

        public boolean gait() {
            return blocksPerTick != 0;
        }
    }

    private final class FleeGoal extends Goal {
        private FleeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return alarmTicks > 0 && !holdsStill();
        }

        @Override
        public void start() {
            flee();
        }

        @Override
        public void tick() {
            if (getNavigation().isDone() && tickCount % 5 == 0) flee();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        private void flee() {
            Vec3 target = threat != null && threat.isAlive()
                ? DefaultRandomPos.getPosAway(Jerboa.this, 12, 3, threat.position())
                : DefaultRandomPos.getPos(Jerboa.this, 12, 3);
            if (target != null) getNavigation().moveTo(target.x, target.y, target.z, FLEE_SPEED_MODIFIER);
        }
    }
}

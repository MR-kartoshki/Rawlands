package mrkartoshki.rawlands.entity;

import com.mojang.serialization.Codec;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import mrkartoshki.rawlands.block.HollowLogBlock;
import mrkartoshki.rawlands.entity.animation.MotionController;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

import java.util.Locale;

public final class StagBeetle extends PathfinderMob implements GeoEntity {
    private static final boolean DEBUG_CRAWLING = Boolean.getBoolean("rawlands.beetle.debug");
    static final double RADIUS = 0.079;
    private static final EntityDataAccessor<Boolean> FEMALE = SynchedEntityData.defineId(StagBeetle.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ATTACHED = SynchedEntityData.defineId(StagBeetle.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Quaternionfc> FRAME = SynchedEntityData.defineId(StagBeetle.class, EntityDataSerializers.QUATERNION);
    private static final EntityDataAccessor<Float> CLEARANCE = SynchedEntityData.defineId(StagBeetle.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MOTION = SynchedEntityData.defineId(StagBeetle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> PHASE = SynchedEntityData.defineId(StagBeetle.class, EntityDataSerializers.FLOAT);
    private static final Clip[] CLIPS = Clip.values();

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final BeetleSurface surface = new BeetleSurface(this);
    private final Quaternionf clientFrame = new Quaternionf();
    private final Quaternionf previousFrame = new Quaternionf();
    private Clip clip = Clip.IDLE;
    private Clip clientClip = Clip.IDLE;
    private float clientPhase;
    private float previousPhase;
    private boolean sexSet;
    private boolean resumeRest;
    private int age;
    private int alarm;
    private int decision = 30;
    private int contestCooldown;
    private final BeetleIntent intent = new BeetleIntent();
    private int reattachDelay;
    private boolean recovering;
    private Vec3 flight = Vec3.ZERO;
    private StagBeetle rival;

    public StagBeetle(EntityType<? extends StagBeetle> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, 0.1);
    }

    public static boolean canSpawn(EntityType<StagBeetle> type, ServerLevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        if (!level.getFluidState(pos).isEmpty()) return false;
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        boolean nearWood = false;
        for (BlockPos check : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 1, 2))) {
            if (reason == EntitySpawnReason.CHUNK_GENERATION
                && ((check.getX() >> 4) != (pos.getX() >> 4) || (check.getZ() >> 4) != (pos.getZ() >> 4))) continue;
            if (!level.hasChunkAt(check)) continue;
            var state = level.getBlockState(check);
            if (state.getBlock() instanceof HollowLogBlock) return true;
            nearWood |= BeetleSurface.isWood(state);
        }
        return nearWood && random.nextInt(3) == 0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FEMALE, false);
        builder.define(ATTACHED, false);
        builder.define(FRAME, new Quaternionf());
        builder.define(CLEARANCE, (float) BeetleSurface.OFFSET);
        builder.define(MOTION, Clip.IDLE.ordinal());
        builder.define(PHASE, 0F);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Female", isFemale());
        output.store("SurfaceHeading", Vec3.CODEC, surface.forward());
        output.putBoolean("ShelteredRest", clip == Clip.REST || clip == Clip.REST_ENTER);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        sexSet = input.read("Female", Codec.BOOL).isPresent();
        entityData.set(FEMALE, input.getBooleanOr("Female", false));
        input.read("SurfaceHeading", Vec3.CODEC).ifPresent(surface::restoreHeading);
        resumeRest = input.getBooleanOr("ShelteredRest", false);
        setNoGravity(false);
    }

    public boolean isFemale() {
        return entityData.get(FEMALE);
    }

    public boolean isAttached() {
        return entityData.get(ATTACHED);
    }

    public Quaternionf renderFrame(float partialTick) {
        return previousFrame.slerp(clientFrame, partialTick, new Quaternionf());
    }

    public float contactOffset() {
        return entityData.get(CLEARANCE);
    }

    public float stridePhase(float partialTick) {
        if (!clientClip.gait()) return -1;
        return Mth.lerp(partialTick, previousPhase, clientPhase) / clientClip.cycle;
    }

    public float stanceDuty() {
        return switch (clientClip) {
            case CRAWL -> 0.65F;
            case FAST_CRAWL -> 0.53F;
            case CLIMBING -> 0.73F;
            default -> 0.75F;
        };
    }

    public int plantedFeet(float partialTick) {
        return switch (clientClip) {
            case IDLE, FEEDING, REST -> 63;
            case CRAWL, FAST_CRAWL, CLIMBING, INVERTED_CRAWL -> {
                float phase = Mth.lerp(partialTick, previousPhase, clientPhase) / clientClip.cycle;
                phase -= (float) Math.floor(phase);
                float duty = stanceDuty();
                int first = phase < duty ? 0b010101 : 0;
                int second = (phase + 0.5F) % 1 < duty ? 0b101010 : 0;
                yield first | second;
            }
            default -> 0;
        };
    }

    void surfacePose(Vec3 up, Vec3 heading) {
        surfacePose(up, heading, BeetleSurface.OFFSET);
    }

    void surfacePose(Vec3 up, Vec3 heading, double clearance) {
        Vec3 right = heading.cross(up);
        var basis = new Matrix3f()
            .setColumn(0, (float) right.x, (float) right.y, (float) right.z)
            .setColumn(1, (float) up.x, (float) up.y, (float) up.z)
            .setColumn(2, (float) -heading.x, (float) -heading.y, (float) -heading.z);
        entityData.set(FRAME, new Quaternionf().setFromNormalized(basis));
        entityData.set(CLEARANCE, (float) clearance);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        previousFrame.set(clientFrame);
        clientFrame.slerp(entityData.get(FRAME), 0.48F);
        Clip current = CLIPS[entityData.get(MOTION)];
        float phase = entityData.get(PHASE);
        previousPhase = current == clientClip ? clientPhase : phase;
        clientPhase = phase;
        clientClip = current;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new MotionController<StagBeetle>((beetle, state) ->
            new MotionController.Sample(beetle.clientClip.gait() ? Clip.IDLE.animation : beetle.clientClip.animation,
                beetle.clientClip.gait() ? 0 : Mth.lerp(state.getPartialTick(), beetle.previousPhase, beetle.clientPhase))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!super.hurtServer(level, source, damage)) return false;
        if (isAlive()) {
            intent.disturbed(source.getSourcePosition());
            startle();
        }
        return true;
    }

    @Override
    public void knockback(double power, double x, double z, DamageSource source, float damage, boolean comesFromEffect) {
        Vec3 before = getDeltaMovement();
        super.knockback(power, x, z, source, damage, comesFromEffect);
        if (!level().isClientSide() && !getDeltaMovement().equals(before)) releaseForImpulse();
    }

    @Override
    public void push(double x, double y, double z) {
        super.push(x, y, z);
        if (!level().isClientSide() && x * x + y * y + z * z > 0.000001 && getDeltaMovement().isFinite()) {
            releaseForImpulse();
        }
    }

    private void releaseForImpulse() {
        if (surface.attached() || clip == Clip.TAKEOFF || clip == Clip.FLIGHT || clip == Clip.LANDING) detach();
        recovering = true;
        reattachDelay = 6;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (!sexSet) {
            entityData.set(FEMALE, random.nextBoolean());
            decision = 10 + random.nextInt(45);
            sexSet = true;
        }
        age++;
        if (decision > 0) decision--;
        if (reattachDelay > 0) reattachDelay--;
        if (contestCooldown > 0) contestCooldown--;
        if (alarm > 0) alarm--;
        if (tickCount % 13 == getId() % 13 && alarm == 0) {
            var player = level.getNearestPlayer(this, 1.8);
            if (player != null && !player.isCreative() && !player.isSpectator() && player.isSprinting()
                && hasLineOfSight(player)) {
                intent.disturbed(player.position());
                startle();
            }
        }

        if (surface.attached() && (isInWater() || !surface.supported())) detach();

        if (clip == Clip.TAKEOFF || clip == Clip.FLIGHT || clip == Clip.LANDING) {
            fly();
        } else if (!surface.attached()) {
            if (recovering && (reattachDelay > 0 || !onGround() || getDeltaMovement().horizontalDistanceSqr() > 0.0004)) return;
            boolean floorOnly = recovering;
            recovering = false;
            if (surface.findSupport(floorOnly ? 0.11 : 0.18, floorOnly)) {
                attached();
                if (resumeRest && intent.sheltered(this)) {
                    decision = 80 + random.nextInt(160);
                    play(Clip.REST);
                }
                resumeRest = false;
            }

        } else {
            tickAttached(level);
            if (!surface.attached()) detach();
            else syncSurfacePhysics();
        }
        if (!clip.gait()) entityData.set(PHASE, age / 20F);
    }

    private void attached() {
        syncSurfacePhysics();
        setDeltaMovement(Vec3.ZERO);
    }

    private void syncSurfacePhysics() {
        boolean adhering = surface.adhering();
        entityData.set(ATTACHED, adhering);
        setNoGravity(adhering);
    }

    private void detach() {
        surface.detach();
        setNoGravity(false);
        entityData.set(ATTACHED, false);
        recovering = true;
        reattachDelay = 6;
        surfacePose(new Vec3(0, 1, 0), new Vec3(0, 0, -1));
        idle();
    }

    private void startle() {
        alarm = 340;
        decision = 0;
        if (surface.cornering()) return;
        if (surface.attached() && clip != Clip.STARTLE && clip != Clip.WAKE) {
            play(clip == Clip.REST || clip == Clip.REST_ENTER ? Clip.WAKE : Clip.STARTLE);
        }
    }

    private void tickAttached(ServerLevel level) {
        if (clip == Clip.WING_FOLD && finished()) idle();
        if (clip == Clip.FLIGHT_PREPARE && finished()) {
            launch();
            return;
        }
        if (clip == Clip.REST_ENTER && finished()) {
            play(Clip.REST);
            return;
        }
        if (clip == Clip.REST && (decision == 0 || tickCount % 20 == 0 && !intent.sheltered(this))) play(Clip.WAKE);
        if (clip == Clip.REST || clip == Clip.FEEDING && decision > 0) return;
        if (clip == Clip.FEEDING) idle();
        if (clip.wrestling()) {
            tickContest();
            return;
        }
        if (clip.duration > 0) {
            if (!finished()) return;
            idle();
        }

        BeetleIntent.Activity activity = intent.update(this, surface, alarm > 0);
        if (!surface.cornering() && decision == 0) {
            decision = 90 + random.nextInt(140);
            if (activity == BeetleIntent.Activity.REST || activity == BeetleIntent.Activity.RETREAT) {
                decision += 150;
                alarm = 0;
                play(Clip.REST_ENTER);
                return;
            }
            if (alarm == 0 && chooseQuietAction(level)) return;
        }

        Vec3 previousHeading = surface.forward();
        surface.steer(intent.heading(previousHeading), 0.095);
        Clip gait = switch (surface.normal()) {
            case UP -> alarm > 0 ? Clip.FAST_CRAWL : Clip.CRAWL;
            case DOWN -> Clip.INVERTED_CRAWL;
            default -> Clip.CLIMBING;
        };
        play(gait);
        double individualSpeed = 0.85 + (getUUID().getLeastSignificantBits() & 31) / 100.0;
        double moved = surface.crawl(gait.speed * individualSpeed / 20);
        if (DEBUG_CRAWLING && surface.attached() && tickCount % 10 == 0) {
            Vec3 contact = surface.contact();
            Vec3 target = contact.add(intent.heading(surface.forward()).scale(0.13));
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, contact.x, contact.y, contact.z, 1, 0, 0, 0, 0);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, target.x, target.y, target.z, 1, 0, 0, 0, 0);
        }
        if (moved < 0.00001 && !surface.cornering()) intent.replan();
        double turnDistance = previousHeading.distanceTo(surface.forward()) * 0.055;
        entityData.set(PHASE, entityData.get(PHASE) + (float) (Math.max(moved, turnDistance) / gait.speed));
    }

    private boolean chooseQuietAction(ServerLevel level) {
        if (!isFemale() && contestCooldown == 0 && beginContest(level)) return true;
        switch (random.nextInt(16)) {
            case 0 -> play(Clip.GROOMING);
            case 1 -> play(Clip.ANTENNA_SEARCH);
            case 2 -> play(Clip.MANDIBLE_DISPLAY);
            case 3 -> {
                if (!surface.onWood()) return false;
                play(Clip.FEEDING);
            }
            case 4 -> {
                if (intent.sheltered(this) || !wingClearance()) return false;
                play(Clip.FLIGHT_PREPARE);
            }
            default -> { return false; }
        }
        return true;
    }

    private boolean beginContest(ServerLevel level) {
        if (surface.normal() != Direction.UP) return false;
        for (StagBeetle other : level.getEntitiesOfClass(StagBeetle.class, getBoundingBox().inflate(0.36),
            mate -> mate != this && !mate.isFemale() && mate.alarm == 0 && mate.contestCooldown == 0
                && mate.clip == Clip.IDLE && mate.surface.attached() && mate.surface.normal() == Direction.UP)) {
            double gap = distanceToSqr(other);
            if (gap < 0.069 || gap > 0.15 || Math.abs(getY() - other.getY()) > 0.025 || !hasLineOfSight(other)) continue;
            rival = other;
            other.rival = this;
            contestCooldown = 400;
            other.contestCooldown = 400;
            play(Clip.WRESTLING_READY);
            other.play(Clip.WRESTLING_READY);
            return true;
        }
        return false;
    }

    private void tickContest() {
        if (clip == Clip.WRESTLING_RECOVER) {
            if (finished()) {
                rival = null;
                idle();
            }
            return;
        }
        if (rival == null || !rival.isAlive() || rival.rival != this || !rival.clip.wrestling()
            || !rival.surface.supported() || distanceToSqr(rival) > 0.21) {
            play(Clip.WRESTLING_RECOVER);
            return;
        }
        surface.steer(rival.position().subtract(position()), 0.19);
        if (getId() > rival.getId()) return;
        if (clip == Clip.WRESTLING_LIFT && age >= 6 && age <= 14) {
            rival.surface.yieldTo(rival.position().subtract(position()));
        }
        if (!finished()) return;
        Clip next = switch (clip) {
            case WRESTLING_READY -> Clip.WRESTLING_PUSH;
            case WRESTLING_PUSH -> Clip.WRESTLING_LIFT;
            default -> Clip.WRESTLING_RECOVER;
        };
        play(next);
        rival.play(next);
    }

    private boolean wingClearance() {
        Vec3 center = position().add(0, RADIUS, 0);
        Vec3 away = BeetleSurface.vector(surface.normal());
        Vec3 side = surface.forward().cross(away).scale(0.19);
        Vec3 open = center.add(away.scale(0.24));
        return surface.clear(open) && surface.clear(open.add(side)) && surface.clear(open.subtract(side));
    }

    private void launch() {
        if (!wingClearance()) {
            play(Clip.WING_FOLD);
            return;
        }
        flight = surface.forward().scale(0.045).add(BeetleSurface.vector(surface.normal()).scale(0.068));
        surface.detach();
        entityData.set(ATTACHED, false);
        setNoGravity(true);
        play(Clip.TAKEOFF);
    }

    private void fly() {
        if (clip == Clip.TAKEOFF && finished()) play(Clip.FLIGHT);
        if (clip == Clip.FLIGHT && (age > 30 || horizontalCollision || verticalCollision)) play(Clip.LANDING);
        if (clip == Clip.LANDING && surface.findSupport(age > 5 ? 0.19 : 0.12)) {
            attached();
            play(Clip.WING_FOLD);
            return;
        }
        if (clip == Clip.LANDING && (finished() || isInWater() || onGround())) {
            setNoGravity(false);
            idle();
            return;
        }
        Vec3 horizontal = flight.multiply(1, 0, 1);
        if (horizontal.lengthSqr() < 0.0001) horizontal = new Vec3(0, 0, -0.045);
        surfacePose(new Vec3(0, 1, 0), horizontal.normalize());
        if (clip == Clip.FLIGHT) flight = horizontal.add(0, 0.01 * Math.cos(age * 0.17), 0);
        if (clip == Clip.LANDING) flight = horizontal.scale(0.9).add(0, -0.055, 0);
        Vec3 center = position().add(flight).add(0, RADIUS, 0);
        if (!surface.clear(center) && clip != Clip.LANDING) play(Clip.LANDING);
        if (level().isLoaded(BlockPos.containing(center))) move(MoverType.SELF, flight);
    }

    @Override
    public void travel(Vec3 input) {
        if (!isNoGravity() && !surface.attached()) super.travel(input);
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    private void idle() {
        play(Clip.IDLE);
    }

    private boolean finished() {
        return age >= clip.duration;
    }

    private void play(Clip next) {
        if (clip == next) return;
        float phase = clip.gait() && next.gait()
            ? entityData.get(PHASE) / clip.cycle * next.cycle : 0;
        age = 0;
        clip = next;
        entityData.set(MOTION, next.ordinal());
        entityData.set(PHASE, phase);
    }

    private enum Clip {
        IDLE(), CRAWL(0.86F, 0.0783F), FAST_CRAWL(0.40F, 0.2417F), CLIMBING(1.12F, 0.0443F),
        INVERTED_CRAWL(1.22F, 0.0355F), 
        ANTENNA_SEARCH(48), GROOMING(64), MANDIBLE_DISPLAY(30), STARTLE(11), FEEDING(),
        REST_ENTER(25), REST(), WAKE(19), WRESTLING_READY(15), WRESTLING_PUSH(17), WRESTLING_LIFT(22),
        WRESTLING_RECOVER(17), FLIGHT_PREPARE(27), TAKEOFF(13), FLIGHT(), LANDING(13), WING_FOLD(24);

        private final int duration;
        private final float cycle;
        private final float speed;
        private final RawAnimation animation;

        Clip() {
            this(0, 0, 0);
        }

        Clip(int duration) {
            this(duration, 0, 0);
        }

        Clip(float cycle, float speed) {
            this(0, cycle, speed);
        }

        Clip(int duration, float cycle, float speed) {
            this.duration = duration;
            this.cycle = cycle;
            this.speed = speed;
            String name = "animation.stag_beetle." + name().toLowerCase(Locale.ROOT);
            animation = duration == 0 ? RawAnimation.begin().thenLoop(name) : RawAnimation.begin().thenPlayAndHold(name);
        }

        boolean gait() {
            return speed > 0;
        }

        boolean wrestling() {
            return switch (this) {
                case WRESTLING_READY, WRESTLING_PUSH, WRESTLING_LIFT, WRESTLING_RECOVER -> true;
                default -> false;
            };
        }
    }
}

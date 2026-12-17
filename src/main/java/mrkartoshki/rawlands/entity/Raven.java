package mrkartoshki.rawlands.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import mrkartoshki.rawlands.entity.animation.MotionController;
import mrkartoshki.rawlands.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.Locale;

public final class Raven extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Integer> MOTION = SynchedEntityData.defineId(Raven.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(Raven.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<ItemStack> FOOD = SynchedEntityData.defineId(Raven.class, EntityDataSerializers.ITEM_STACK);
    private static final Clip[] CLIPS = Clip.values();

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private Clip clip = Clip.IDLE;
    private int age;
    private int wait = 35;
    private int alarm;
    private Vec3 escapeFrom;
    private Vec3 movement;
    private Vec3 flightTarget;
    private int flightTicks;
    private float turnStart;
    private float bankTurn;
    private BlockPos perch;
    private Landing landing;
    private Vec3 approachStart;
    private ItemEntity food;

    public Raven(EntityType<? extends Raven> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 8)
            .add(Attributes.MOVEMENT_SPEED, 0.12).add(Attributes.FLYING_SPEED, 0.23);
    }

    public static boolean canSpawn(EntityType<Raven> type, ServerLevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        BlockPos ground = pos.below();
        return pos.getY() >= level.getSeaLevel() - 3 && level.getFluidState(pos).isEmpty()
            && level.getFluidState(ground).isEmpty()
            && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOTION, Clip.IDLE.ordinal());
        builder.define(START, 0L);
        builder.define(FOOD, ItemStack.EMPTY);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new MotionController<Raven>((raven, state) -> {
            Clip current = CLIPS[raven.entityData.get(MOTION)];
            double elapsed = Math.max(0, raven.level().getGameTime() - raven.entityData.get(START) + state.getPartialTick());
            return new MotionController.Sample(current.animation, elapsed / 20);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    public ItemStack beakFood() {
        return entityData.get(FOOD);
    }

    @Override
    public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!super.hurtServer(level, source, damage)) return false;
        startAlarm(source.getSourcePosition());
        return true;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (isInWater() || isInLava()) {
            perch = null;
            landing = null;
            play(Clip.FLIGHT);
            steer(forward(0.13).add(0, 0.18, 0));
            return;
        }

        age++;
        if (wait > 0) wait--;
        if (alarm > 0) alarm--;
        if (tickCount % 10 == 0 && alarm == 0) {
            var player = level.getNearestPlayer(this, 5);
            if (player != null && !player.isCreative() && !player.isSpectator() && player.isSprinting()
                && hasLineOfSight(player)) startAlarm(player.position());
        }

        Landing currentPerch = perch == null ? null : support(perch, true);
        if (perch != null && (currentPerch == null || position().distanceToSqr(currentPerch.feet) > 0.12)) {
            perch = null;
            launch();
        }

        switch (clip) {
            case TAKEOFF, PERCH_TAKEOFF -> tickLaunch();
            case FLIGHT, GLIDE, SOAR, BANK_LEFT, BANK_RIGHT -> tickFlight();
            case LANDING, PERCH_LANDING -> tickLanding();
            case SLEEP_ENTER, SLEEP, WAKE, PERCH, PERCH_IDLE, PERCH_ADJUST,
                 PERCHED_CALL, PERCHED_HEAD_TILT, PERCHED_LOOK_AROUND -> tickPerch(level);
            default -> tickGround(level);
        }
    }

    private void startAlarm(Vec3 source) {
        if (alarm > 0) return;
        escapeFrom = source;
        alarm = 110;
        if (clip == Clip.SLEEP || clip == Clip.SLEEP_ENTER) play(Clip.WAKE);
        else if (perch != null) launch();
        else if (onGround() && clip != Clip.TAKEOFF) play(Clip.STARTLE);
        else if (clip == Clip.LANDING || clip == Clip.PERCH_LANDING) abortLanding();
        else if (isFlying()) flightTarget = null;
    }

    private void tickGround(ServerLevel level) {
        if (clip == Clip.STARTLE) {
            if (finished()) launch();
            return;
        }
        if (clip == Clip.HOP) {
            if (age >= 6 && age <= 11) steer(forward(0.036).add(0, (8.5 - age) * 0.026, 0));
            if (finished()) settle();
            return;
        }
        if (!onGround()) {
            if (getDeltaMovement().y < -0.14) {
                flightTarget = null;
                play(Clip.FLIGHT);
            }
            return;
        }

        switch (clip) {
            case IDLE -> {
                if (alarm > 0) launch();
                else if (wait == 0) chooseGroundAction(level);
            }
            case WALK, RUN -> {
                double speed = clip == Clip.WALK ? 0.018 : 0.0425;
                Vec3 step = forward(speed).add(0, -0.04, 0);
                if (horizontalCollision || support(BlockPos.containing(position().add(forward(0.58)).add(0, -0.13, 0)), false) == null
                    || age >= (clip == Clip.WALK ? 65 : 35)) settle();
                else steer(step);
            }
            case TURN_LEFT, TURN_RIGHT -> {
                float progress = Math.clamp((age / 15.6F - 0.12F) / 0.76F, 0, 1);
                face(turnStart + (clip == Clip.TURN_LEFT ? -30 : 30) * progress * progress * (3 - 2 * progress));
                if (finished()) settle();
            }
            case ALERT -> {
                if (age >= 26) play(Clip.ALERT_RETURN);
            }
            case CALL -> tickCall();
            case EATING -> tickEating();
            default -> {
                if (finished()) returnToRest();
            }
        }
    }

    private void chooseGroundAction(ServerLevel level) {
        food = level.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(0.8, 0.35, 0.8),
            item -> isScavengeFood(item.getItem()) && hasLineOfSight(item)).stream()
            .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (food != null) {
            face(yawToward(food.position().subtract(position())));
            play(Clip.EATING);
            return;
        }
        var visitor = level.getNearestPlayer(this, 6);
        if (visitor != null && !visitor.isSpectator() && hasLineOfSight(visitor) && random.nextInt(3) == 0) {
            face(yawToward(visitor.position().subtract(position())));
            play(distanceToSqr(visitor) < 9 ? Clip.ALERT : Clip.HEAD_TILT);
            return;
        }

        Clip next = switch (random.nextInt(22)) {
            case 0, 1, 2 -> Clip.TAKEOFF;
            case 3, 4, 5 -> Clip.WALK;
            case 6 -> Clip.RUN;
            case 7 -> Clip.HOP;
            case 8 -> Clip.TURN_LEFT;
            case 9 -> Clip.TURN_RIGHT;
            case 10 -> Clip.CALL;
            case 11 -> Clip.SCAVENGING;
            case 12 -> Clip.PECK;
            case 13 -> Clip.PREEN;
            case 14 -> Clip.FEATHER_RUFFLE;
            case 15 -> Clip.WING_STRETCH_LEFT;
            case 16 -> Clip.WING_STRETCH_RIGHT;
            case 17, 18 -> Clip.HEAD_TILT;
            default -> Clip.LOOK_AROUND;
        };
        if (next == Clip.TAKEOFF) {
            launch();
            return;
        }
        double side = next == Clip.WING_STRETCH_LEFT ? -1 : 1;
        Vec3 front = forward(0.6);
        if ((next == Clip.WING_STRETCH_LEFT || next == Clip.WING_STRETCH_RIGHT)
            && !clearAt(position().add(side * front.z, 0.15, -side * front.x))) next = Clip.FEATHER_RUFFLE;
        if (next == Clip.HOP && (!clearAt(position().add(forward(0.3)).add(0, 0.2, 0))
            || support(BlockPos.containing(position().add(forward(0.25)).add(0, -0.1, 0)), false) == null)) next = Clip.WALK;
        turnStart = getYRot();
        play(next);
    }

    private static boolean isScavengeFood(ItemStack stack) {
        return stack.is(Items.WHEAT_SEEDS) || stack.is(Items.PUMPKIN_SEEDS) || stack.is(Items.MELON_SEEDS)
            || stack.is(Items.BEETROOT_SEEDS) || stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES);
    }

    private void tickEating() {
        if (age == 9) {
            if (food == null || !food.isAlive() || distanceToSqr(food) > 1 || !isScavengeFood(food.getItem())) {
                settle();
                return;
            }
            ItemStack remaining = food.getItem().copy();
            entityData.set(FOOD, remaining.split(1));
            if (remaining.isEmpty()) food.discard();
            else food.setItem(remaining);
        }
        if (age == 30) entityData.set(FOOD, ItemStack.EMPTY);
        if (finished()) settle();
    }

    private void launch() {
        landing = null;
        flightTarget = null;
        flightTicks = 0;
        play(perch == null ? Clip.TAKEOFF : Clip.PERCH_TAKEOFF);
    }

    private void tickLaunch() {
        int lift = clip == Clip.PERCH_TAKEOFF ? 10 : 7;
        if (age == lift) {
            if (!clearAt(position().add(0, 0.5, 0))) {
                if (perch != null) play(Clip.PERCH_IDLE);
                else settle();
                return;
            }
            perch = null;
        }
        if (age >= lift) steer(forward(age > lift + 5 ? 0.13 : 0.07).add(0, 0.18, 0));
        if (finished()) play(Clip.FLIGHT);
    }

    private void tickFlight() {
        flightTicks++;
        if (horizontalCollision || verticalCollision) flightTarget = null;
        boolean readyToLand = flightTicks > (alarm > 0 ? 190 : 75);
        if (readyToLand && flightTicks % 15 == 0 && tryLanding()) return;
        if (flightTarget == null || position().distanceToSqr(flightTarget) < 2
            || readyToLand && flightTicks % 30 == 0) chooseFlightTarget(readyToLand);

        if (flightTicks % 97 == 0 && random.nextInt(3) == 0) playSound(ModSounds.RAVEN_FLIGHT_CALL, 0.8F, 1);

        Vec3 delta = flightTarget.subtract(position());
        float turn = Mth.wrapDegrees(yawToward(delta) - getYRot());
        if (clip == Clip.BANK_LEFT || clip == Clip.BANK_RIGHT) {
            if (finished()) play(Clip.FLIGHT);
            else turn = bankTurn;
        } else if (Math.abs(turn) > 38 && age > 12 && !horizontalCollision) {
            bankTurn = Math.clamp(turn / 12, -9, 9);
            play(turn < 0 ? Clip.BANK_LEFT : Clip.BANK_RIGHT);
        } else if (age >= 22) {
            Clip next = delta.y > 1.8 || alarm > 0 ? Clip.FLIGHT
                : delta.y < -1.2 ? Clip.GLIDE : Clip.SOAR;
            if (clip != next) play(next);
        }
        // Cross the 0.42 s marker in each 0.64 s loop without rounding the loop to ticks.
        if (clip == Clip.FLIGHT && Math.floorMod(age * 5 - 42, 64) < 5) {
            playSound(ModSounds.RAVEN_FLAP, 0.45F, 1);
        }
        face(getYRot() + Math.clamp(turn, -10, 10));
        double speed = getAttributeValue(Attributes.FLYING_SPEED) * (alarm > 0 ? 1.35 : 1);
        double rise = Math.clamp(delta.y * 0.13, -0.14, 0.19);
        Vec3 step = forward(speed).add(0, rise, 0);
        if (!clearAt(position().add(step.scale(3)))) {
            flightTarget = null;
            step = clearAt(position().add(0, 0.45, 0)) ? new Vec3(0, 0.17, 0) : Vec3.ZERO;
        }
        steer(step);
    }

    private void chooseFlightTarget(boolean descending) {
        Vec3 away = escapeFrom == null ? forward(1) : position().subtract(escapeFrom).multiply(1, 0, 1).normalize();
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = random.nextDouble() * Math.TAU;
            double radius = 6 + random.nextInt(10);
            Vec3 offset = new Vec3(Math.cos(angle) * radius, random.nextInt(9) - 3, Math.sin(angle) * radius);
            if (alarm > 0) offset = offset.add(away.scale(11)).add(0, 2, 0);
            Vec3 target = position().add(offset);
            BlockPos pos = BlockPos.containing(target);
            if (!level().isLoaded(pos)) continue;
            int roof = level().getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
            if (descending) target = new Vec3(target.x, Math.min(target.y, roof + 2.5), target.z);
            if (target.y > level().getMinY() + 2 && target.y < level().getMaxY() - 2
                && target.y <= roof + 15 && clearAt(target)) {
                flightTarget = target;
                return;
            }
        }
        flightTarget = position().add(forward(2)).add(0, 1, 0);
    }

    private boolean tryLanding() {
        int x = getBlockX();
        int z = getBlockZ();
        // Search locally so every candidate can be reached within the authored flare.
        for (int attempt = 0; attempt < 14; attempt++) {
            int dx = attempt == 0 ? 0 : random.nextInt(9) - 4;
            int dz = attempt == 0 ? 0 : random.nextInt(9) - 4;
            BlockPos column = new BlockPos(x + dx, getBlockY(), z + dz);
            if (!level().isLoaded(column)) continue;
            for (int dy = 0; dy <= 6; dy++) {
                BlockPos block = column.below(dy);
                Landing site = support(block, true);
                if (site == null) site = support(block, false);
                if (site == null || site.feet.y > getY() - 0.2 || position().distanceToSqr(site.feet) > 34) continue;
                Vec3 approach = site.feet.subtract(position());
                boolean clear = true;
                for (int step = 1; step <= 12; step++) {
                    if (!clearAt(position().add(approach.scale(step / 12.0)).add(0, 0.001, 0))) {
                        clear = false;
                        break;
                    }
                }
                if (!clear) continue;
                if (approach.horizontalDistanceSqr() > 0.16) face(yawToward(approach));
                landing = site;
                approachStart = position();
                play(site.perched ? Clip.PERCH_LANDING : Clip.LANDING);
                return true;
            }
        }
        return false;
    }

    private void tickLanding() {
        if (landing == null || support(landing.block, landing.perched) == null || (age > 1 && horizontalCollision)) {
            abortLanding();
            return;
        }
        int contact = landing.perched ? 20 : 17;
        if (age <= contact) {
            double u = (double) age / contact;
            double eased = 1 - (1 - u) * (1 - u);
            Vec3 next = approachStart.lerp(landing.feet, eased);
            steer(next.subtract(position()).add(0, age == contact ? -0.025 : 0, 0));
        } else if (position().distanceToSqr(landing.feet) > 0.06) {
            abortLanding();
        } else if (finished()) {
            perch = landing.perched ? landing.block : null;
            landing = null;
            if (perch != null) {
                wait = 35;
                play(Clip.PERCH);
            } else settle();
        } else {
            steer(new Vec3(0, -0.04, 0));
        }
    }

    private void abortLanding() {
        landing = null;
        flightTarget = null;
        play(Clip.FLIGHT);
    }

    private Landing support(BlockPos block, boolean perched) {
        if (!level().isLoaded(block) || !level().getFluidState(block).isEmpty()) return null;
        var state = level().getBlockState(block);
        if (perched ? !state.is(BlockTags.FENCES) && !state.is(BlockTags.LOGS)
            : !state.isFaceSturdy(level(), block, Direction.UP)) return null;
        Vec3 feet = Vec3.atBottomCenterOf(block).add(0, state.is(BlockTags.FENCES) ? 1.5 : 1, 0);
        return new Landing(block, feet, perched);
    }

    private void tickPerch(ServerLevel level) {
        if (alarm > 0 && clip != Clip.WAKE) {
            launch();
            return;
        }
        long time = Math.floorMod(level.getDefaultClockTime(), 24000);
        boolean night = time >= 13000 && time < 23000;
        switch (clip) {
            case SLEEP_ENTER -> {
                if (finished()) play(Clip.SLEEP);
            }
            case SLEEP -> {
                if (!night) play(Clip.WAKE);
            }
            case WAKE -> {
                if (finished()) {
                    if (alarm > 0) launch();
                    else play(Clip.PERCH);
                }
            }
            case PERCH -> {
                if (age >= 4) play(night ? Clip.SLEEP_ENTER : Clip.PERCH_IDLE);
            }
            case PERCH_IDLE -> {
                if (night) play(Clip.PERCH);
                else if (wait == 0 && age >= 30) {
                    switch (random.nextInt(7)) {
                        case 0, 1 -> launch();
                        case 2 -> play(Clip.PERCH_ADJUST);
                        case 3 -> play(Clip.PERCHED_HEAD_TILT);
                        case 4 -> play(Clip.PERCHED_LOOK_AROUND);
                        case 5 -> play(Clip.PERCHED_CALL);
                        default -> {
                            playSound(ModSounds.RAVEN_DISTANT, 0.58F, 1);
                            wait = 100;
                        }
                    }
                }
            }
            case PERCHED_CALL -> tickCall();
            default -> {
                if (finished()) returnToRest();
            }
        }
    }

    private void tickCall() {
        if (age == 4 || age == 18) playSound(ModSounds.RAVEN_AMBIENT, 0.75F, 1);
        if (finished()) returnToRest();
    }

    private void returnToRest() {
        if (perch == null) settle();
        else {
            wait = 45 + random.nextInt(85);
            play(Clip.PERCH_IDLE);
        }
    }

    private void settle() {
        wait = 18 + random.nextInt(58);
        Vec3 velocity = getDeltaMovement();
        setDeltaMovement(0, velocity.y, 0);
        play(Clip.IDLE);
    }

    private void play(Clip next) {
        if (clip == next) return;
        if (clip == Clip.EATING) {
            entityData.set(FOOD, ItemStack.EMPTY);
            food = null;
        }
        clip = next;
        age = 0;
        entityData.set(MOTION, next.ordinal());
        entityData.set(START, level().getGameTime());
        switch (next) {
            case TAKEOFF -> playSound(ModSounds.RAVEN_TAKEOFF, 0.65F, 1);
            case PERCH_TAKEOFF -> playSound(ModSounds.RAVEN_PERCH_TAKEOFF, 0.65F, 1);
            case LANDING -> playSound(ModSounds.RAVEN_LANDING, 0.38F, 1);
            case PERCH_LANDING -> playSound(ModSounds.RAVEN_PERCH_LANDING, 0.38F, 1);
            default -> {}
        }
    }

    private boolean finished() {
        return age >= clip.duration;
    }

    private boolean isFlying() {
        return switch (clip) {
            case FLIGHT, GLIDE, SOAR, BANK_LEFT, BANK_RIGHT -> true;
            default -> false;
        };
    }

    private boolean clearAt(Vec3 feet) {
        var box = getBoundingBox().move(feet.subtract(position())).inflate(0.04, 0, 0.04);
        return level().hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ),
            BlockPos.containing(box.maxX, box.maxY, box.maxZ))
            && level().getWorldBorder().isWithinBounds(box)
            && level().noCollision(this, box) && !level().containsAnyLiquid(box);
    }

    private void steer(Vec3 velocity) {
        movement = velocity;
    }

    @Override
    public void travel(Vec3 input) {
        if (movement == null) {
            super.travel(input);
            return;
        }
        Vec3 step = movement;
        movement = null;
        if (level().isLoaded(BlockPos.containing(position().add(step)))) {
            setDeltaMovement(step);
            move(MoverType.SELF, step);
        } else setDeltaMovement(Vec3.ZERO);
    }

    private Vec3 forward(double distance) {
        return Vec3.directionFromRotation(0, getYRot()).scale(distance);
    }

    private static float yawToward(Vec3 direction) {
        return (float) Math.toDegrees(Mth.atan2(-direction.x, direction.z));
    }

    private void face(float yaw) {
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private record Landing(BlockPos block, Vec3 feet, boolean perched) {}

    private enum Clip {
        TAKEOFF(23), FLIGHT(), GLIDE(), SOAR(), BANK_LEFT(23), BANK_RIGHT(23),
        LANDING(30, true), PERCH_LANDING(37, true), IDLE(), WALK(), RUN(), HOP(17),
        TURN_LEFT(16), TURN_RIGHT(16), PERCH(), PERCH_IDLE(), PERCH_ADJUST(24), PERCH_TAKEOFF(26),
        LOOK_AROUND(57), HEAD_TILT(27), ALERT(10, true), ALERT_RETURN(13), CALL(32),
        PECK(16), SCAVENGING(90), EATING(39), PREEN(59), FEATHER_RUFFLE(23),
        WING_STRETCH_LEFT(55), WING_STRETCH_RIGHT(55), SLEEP_ENTER(33, true), SLEEP(),
        WAKE(28), STARTLE(17), PERCHED_CALL(32), PERCHED_HEAD_TILT(27), PERCHED_LOOK_AROUND(57);

        private final int duration;
        private final RawAnimation animation;

        Clip() {
            duration = Integer.MAX_VALUE;
            animation = RawAnimation.begin().thenLoop(id());
        }

        Clip(int duration) {
            this(duration, false);
        }

        Clip(int duration, boolean hold) {
            this.duration = duration;
            animation = hold ? RawAnimation.begin().thenPlayAndHold(id()) : RawAnimation.begin().thenPlay(id());
        }

        private String id() {
            return "animation.raven." + name().toLowerCase(Locale.ROOT);
        }
    }
}

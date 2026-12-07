package mrkartoshki.rawlands.client.entity;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class BeetleFeet {
    private static final String[] LEGS = {"left_front", "left_middle", "left_hind", "right_front", "right_middle", "right_hind"};
    private static final float[] MALE_Z = {-1.75F, -0.41F, 0.82F};
    private static final float[] FEMALE_Z = {-1.57F, -0.23F, 0.95F};
    // Authored limits, converted to GeckoLib's mirrored model axes.
    private static final int[][] MIN_ANGLES = {{-30, -42, -30}, {-30, -18, -35}, {-45, -12, -55}};
    private static final int[][] MAX_ANGLES = {{30, 42, 30}, {30, 18, 35}, {85, 12, 55}};
    private static final String[] JOINTS = {"_coxa", "_femur", "_tibia"};

    private BeetleFeet() {}

    static void align(BoneSnapshots snapshots, Contact contact) {
        Quaternionf inverse = new Quaternionf(contact.frame).conjugate();
        Vector3f up = contact.frame.transform(new Vector3f(0, 1, 0));
        for (int i = 0; i < LEGS.length; i++) {
            boolean planted = (contact.planted & (1 << i)) != 0;
            if (!planted && contact.phase < 0) continue;
            String leg = LEGS[i];
            BoneSnapshot claw = snapshots.get(leg + "_claw").orElseThrow();
            int segment = i % 3;
            float x = (segment == 1 ? 2.15F : 1.94F) * (i < 3 ? -1 : 1);
            float z = (contact.female ? FEMALE_Z : MALE_Z)[segment];
            Vector3f rest = new Vector3f(x / 16F, 0, z / 16F);
            Vector3f current = position(claw, rest);
            Vector3f rotated = contact.frame.transform(current, new Vector3f());
            Vec3 toe = contact.root.add(rotated.x, rotated.y, rotated.z);
            Vec3 normal = new Vec3(up.x, up.y, up.z);
            Vec3 foothold = contact.stance.feet[i];
            if (planted) {
                if (contact.stance.swinging[i]) {
                    foothold = contact.stance.landings[i];
                    contact.stance.feet[i] = foothold;
                    contact.stance.swinging[i] = false;
                }
                if (foothold == null || toe.distanceToSqr(foothold) > 0.0036
                    || !contact.level.isLoaded(BlockPos.containing(foothold))) {
                    foothold = findFoothold(contact.level, toe, normal);
                    contact.stance.feet[i] = foothold;
                }
            } else {
                float phase = (contact.phase + ((0b010101 & (1 << i)) == 0 ? 0.5F : 0)) % 1;
                float swing = Math.clamp((phase - contact.duty) / (1 - contact.duty), 0, 1);
                Vector3f lead = contact.frame.transform(new Vector3f(0, 0, -0.035F * swing));
                Vec3 probe = toe.add(lead.x, lead.y, lead.z);
                Vec3 landing = findFoothold(contact.level, probe, normal);
                if (landing == null) landing = probe;
                if (foothold == null) foothold = toe;
                foothold = foothold.lerp(landing, swing).add(normal.scale(0.018 * Math.sin(swing * Math.PI)));
                contact.stance.landings[i] = landing;
                contact.stance.swinging[i] = true;
            }
            if (foothold == null) continue;
            Vec3 delta = foothold.subtract(toe);
            if (delta.lengthSqr() < 0.000006 || delta.lengthSqr() > 0.0036) continue;
            Vector3f goal = inverse.transform(new Vector3f((float) delta.x, (float) delta.y, (float) delta.z)).add(current);
            solve(snapshots, leg, claw, rest, goal);
        }
    }

    private static Vec3 findFoothold(Level level, Vec3 toe, Vec3 up) {
        Vec3 best = trace(level, toe, up);
        if (best != null && best.distanceToSqr(toe) < 0.000006) return best;
        for (Direction side : Direction.values()) {
            Vec3 normal = Vec3.atLowerCornerOf(side.getUnitVec3i());
            if (normal.dot(up) < -0.02 || normal.dot(up) > 0.99) continue;
            Vec3 sample = trace(level, toe, normal);
            if (sample != null && (best == null || toe.distanceToSqr(sample) < toe.distanceToSqr(best))) best = sample;
        }
        return best;
    }

    private static Vec3 trace(Level level, Vec3 toe, Vec3 normal) {
        Vec3 start = toe.add(normal.scale(0.06));
        Vec3 end = toe.subtract(normal.scale(0.052));
        if (!level.isLoaded(BlockPos.containing(start)) || !level.isLoaded(BlockPos.containing(end))) return null;
        var hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
            net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return hit.getType() == HitResult.Type.BLOCK && !hit.isInside()
            ? hit.getLocation().add(hit.getDirection().getStepX() * 0.001, hit.getDirection().getStepY() * 0.001,
                hit.getDirection().getStepZ() * 0.001) : null;
    }

    private static void solve(BoneSnapshots snapshots, String leg, BoneSnapshot claw, Vector3f rest, Vector3f target) {
        BoneSnapshot[] joints = new BoneSnapshot[JOINTS.length];
        Vector3f[] original = new Vector3f[JOINTS.length];
        for (int j = 0; j < joints.length; j++) {
            joints[j] = snapshots.get(leg + JOINTS[j]).orElseThrow();
            original[j] = new Vector3f(joints[j].getRotX(), joints[j].getRotY(), joints[j].getRotZ());
        }
        Vector3f point = position(claw, rest);
        float startError = point.distanceSquared(target);
        for (int iteration = 0; iteration < 2; iteration++) {
            for (int joint = joints.length - 1; joint >= 0; joint--) {
                BoneSnapshot bone = joints[joint];
                for (int axis = 0; axis < 3; axis++) {
                    if (point.distanceSquared(target) < 0.000003F) return;
                    float angle = angle(bone, axis);
                    setAngle(bone, axis, angle + 0.01745F);
                    Vector3f tangent = position(claw, rest).sub(point);
                    float step = target.sub(point, new Vector3f()).dot(tangent)
                        / Math.max(0.000000001F, tangent.lengthSquared()) * 0.01745F;
                    float next = Math.clamp(angle + Math.clamp(step, -0.18F, 0.18F),
                        (float) Math.toRadians(MIN_ANGLES[joint][axis]), (float) Math.toRadians(MAX_ANGLES[joint][axis]));
                    setAngle(bone, axis, next);
                    Vector3f candidate = position(claw, rest);
                    if (candidate.distanceSquared(target) < point.distanceSquared(target)) point = candidate;
                    else setAngle(bone, axis, angle);
                }
            }
        }
        if (point.distanceSquared(target) > startError * 0.75F) {
            for (int j = 0; j < joints.length; j++) joints[j].setRotation(original[j].x, original[j].y, original[j].z);
        }
    }

    private static float angle(BoneSnapshot bone, int axis) {
        return switch (axis) {
            case 0 -> bone.getRotX();
            case 1 -> bone.getRotY();
            default -> bone.getRotZ();
        };
    }

    private static void setAngle(BoneSnapshot bone, int axis, float angle) {
        switch (axis) {
            case 0 -> bone.setRotX(angle);
            case 1 -> bone.setRotY(angle);
            default -> bone.setRotZ(angle);
        }
    }

    private static Vector3f position(BoneSnapshot claw, Vector3f rest) {
        PoseStack pose = new PoseStack();
        transform(pose, claw.getBone());
        return pose.last().pose().transformPosition(rest, new Vector3f());
    }

    private static void transform(PoseStack pose, com.geckolib.cache.model.GeoBone bone) {
        if (bone.parent() != null) transform(pose, bone.parent());
        RenderUtil.prepMatrixForBone(pose, bone);
    }

    static final class Stance {
        final Vec3[] feet = new Vec3[LEGS.length];
        final Vec3[] landings = new Vec3[LEGS.length];
        final boolean[] swinging = new boolean[LEGS.length];
    }

    record Contact(Level level, Vec3 root, Quaternionf frame, int planted, boolean female, float phase, float duty, Stance stance) {}
}

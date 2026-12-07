package mrkartoshki.rawlands.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class BeetleIntent {
    enum Activity { EXPLORE, SEEK_COVER, REST, RETREAT, ESCAPE }

    private static final double[] TURNS = {0, -0.55, 0.55, -1.15, 1.15, -2.05, 2.05, Math.PI};
    private static final Direction[] COVER_PROBES = {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
    private final Vec3[] visited = new Vec3[10];
    private int history;
    private int reconsider;
    private Activity activity = Activity.EXPLORE;
    private Vec3 heading;
    private Vec3 danger;
    private Vec3 blocked;
    private double blockedWeight;

    void disturbed(Vec3 source) {
        danger = source;
        reconsider = 0;
    }

    boolean sheltered(StagBeetle beetle) {
        return cover(beetle, beetle.position()) > 1;
    }

    Activity update(StagBeetle beetle, BeetleSurface surface, boolean alarm) {
        if (surface.cornering() || --reconsider > 0) return activity;
        Vec3 here = surface.contact();
        double cover = cover(beetle, beetle.position());
        double temperament = (beetle.getUUID().getLeastSignificantBits() & 255) / 255.0;
        Activity desired = Activity.EXPLORE;
        double bestActivity = Double.NEGATIVE_INFINITY;
        for (Activity candidate : Activity.values()) {
            double utility = switch (candidate) {
                case EXPLORE -> 0.9 + temperament * 0.35;
                case SEEK_COVER -> 1.35 - cover * 0.55 - temperament * 0.25;
                case REST -> cover * 0.65 + beetle.getRandom().nextDouble() * 0.42;
                case RETREAT -> alarm ? 1 + cover : -1;
                case ESCAPE -> alarm ? 2.15 - cover * 0.25 : -1;
            };
            if (candidate == activity) utility += 0.15;
            if (utility > bestActivity) {
                bestActivity = utility;
                desired = candidate;
            }
        }
        boolean changed = desired != activity;
        activity = desired;
        reconsider = 22 + beetle.getRandom().nextInt(19);
        Vec3 forward = surface.forward();
        Vec3 normal = BeetleSurface.vector(surface.normal());
        Vec3 lateral = normal.cross(forward);
        double best = Double.NEGATIVE_INFINITY;
        Vec3 choice = forward;
        for (double angle : TURNS) {
            Vec3 candidate = forward.scale(Math.cos(angle)).add(lateral.scale(Math.sin(angle)));
            Vec3 near = here.add(candidate.scale(0.13));
            Vec3 far = here.add(candidate.scale(0.65)).add(normal.scale(0.1));
            boolean supported = surface.continues(candidate, 0.13);
            double score = candidate.dot(forward) * 0.7;
            if (heading != null && !changed) score += candidate.dot(heading) * 0.5;
            if (blocked != null) score -= Math.max(0, candidate.dot(blocked)) * blockedWeight;
            if (supported) score += 0.45;
            score += cover(beetle, far) * (activity == Activity.EXPLORE ? 0.33 : 0.85);
            if (danger != null && alarm) score += candidate.dot(here.subtract(danger).normalize());
            for (Vec3 place : visited) {
                if (place != null) score -= Math.max(0, 0.65 - near.distanceTo(place)) * 0.8;
            }
            score += beetle.getRandom().nextDouble() * 0.25;
            if (score > best) {
                best = score;
                choice = candidate;
            }
        }
        heading = choice;
        blockedWeight *= 0.6;
        if (visited[(history + visited.length - 1) % visited.length] == null
            || visited[(history + visited.length - 1) % visited.length].distanceToSqr(here) > 0.025) {
            visited[history] = here;
            history = (history + 1) % visited.length;
        }
        return activity;
    }

    Vec3 heading(Vec3 fallback) {
        return heading == null ? fallback : heading;
    }

    void replan() {
        blocked = heading;
        blockedWeight = 2.2;
        reconsider = 0;
    }

    private static double cover(StagBeetle beetle, Vec3 point) {
        var world = beetle.level();
        BlockPos pos = BlockPos.containing(point);
        if (!world.isLoaded(pos) || !world.getFluidState(pos).isEmpty()) return -2;
        double result = (15 - world.getMaxLocalRawBrightness(pos)) / 15.0;
        for (Direction side : COVER_PROBES) {
            Vec3 end = point.add(BeetleSurface.vector(side).scale(0.45));
            if (!world.isLoaded(BlockPos.containing(end))) continue;
            var hit = world.clip(new ClipContext(point, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, beetle));
            if (hit.getType() != HitResult.Type.BLOCK || hit.isInside()) continue;
            result += BeetleSurface.isWood(world.getBlockState(hit.getBlockPos())) ? 0.46 : 0.28;
        }
        return result;
    }
}

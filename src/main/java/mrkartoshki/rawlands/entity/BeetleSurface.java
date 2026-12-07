package mrkartoshki.rawlands.entity;

import mrkartoshki.rawlands.block.HollowLogBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class BeetleSurface {
    static final double OFFSET = 0.091;
    private static final double EPS = 0.0001;


    private final StagBeetle beetle;
    private final Level level;
    private Vec3 anchor;
    private Direction normal = Direction.UP;
    private Vec3 forward = new Vec3(0, 0, -1);
    private Corner corner;
    private double velocity;
    private double cornerDrive = 1;
    private boolean cornerBlocked;

    BeetleSurface(StagBeetle beetle) {
        this.beetle = beetle;
        level = beetle.level();
    }

    boolean attached() {
        return anchor != null;
    }

    boolean cornering() {
        return corner != null;
    }

    boolean adhering() {
        return attached() && (cornering() || normal != Direction.UP);
    }

    Direction normal() {
        return normal;
    }

    Vec3 forward() {
        return forward;
    }

    void restoreHeading(Vec3 heading) {
        forward = heading;
    }

    void detach() {
        anchor = null;
        corner = null;
        velocity = 0;
    }

    static boolean isWood(BlockState state) {
        return state.is(BlockTags.LOGS) || state.getBlock() instanceof HollowLogBlock;
    }

    boolean onWood() {
        return attached() && isWood(level.getBlockState(BlockPos.containing(anchor.subtract(vector(normal).scale(EPS)))));
    }

    Vec3 contact() {
        return anchor;
    }

    boolean continues(Vec3 heading, double distance) {
        Vec3 next = anchor.add(heading.scale(distance));
        if (!exposed(next, normal)) return false;
        Vec3 lateral = vector(normal).cross(heading).scale(0.055);
        return exposed(next.add(lateral), normal) || exposed(next.subtract(lateral), normal);
    }

    boolean findSupport(double distance) {
        return findSupport(distance, false);
    }

    boolean findSupport(double distance, boolean floorOnly) {
        Vec3 center = beetle.position().add(0, StagBeetle.RADIUS, 0);
        BlockHitResult closest = null;
        double best = Double.POSITIVE_INFINITY;
        for (Direction side : Direction.values()) {
            if (floorOnly && side != Direction.UP) continue;
            Vec3 end = center.add(vector(side).scale(-distance));
            if (!level.isLoaded(BlockPos.containing(end))) continue;
            var hit = level.clip(new ClipContext(center, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, beetle));
            if (hit.getType() != HitResult.Type.BLOCK || hit.isInside()) continue;
            if (hit.getDirection() == Direction.UP && beetle.getY() - hit.getLocation().y > 0.035) continue;
            double squared = hit.getLocation().distanceToSqr(center);
            if (squared < best && clear(hit.getLocation().add(vector(hit.getDirection()).scale(OFFSET)))) {
                best = squared;
                closest = hit;
            }
        }
        if (closest == null) return false;
        anchor = closest.getLocation();
        normal = closest.getDirection();
        forward = tangent(forward, vector(normal));
        if (normal == Direction.UP) {
            beetle.move(MoverType.SELF, new Vec3(0, -0.035, 0));
        } else if (!advance(anchor.add(vector(normal).scale(OFFSET)))) {
            detach();
            return false;
        }
        beetle.surfacePose(vector(normal), forward);
        return true;
    }

    boolean supported() {
        if (!attached()) return false;
        if (!exposed(anchor, normal)) return false;
        return corner == null || exposed(corner.exit, corner.next);
    }

    void steer(Vec3 target, double amount) {
        if (corner != null) {
            if (cornerBlocked) return;
            Vec3 next = corner.endHeading;
            double drive = target.dot(corner.startHeading.add(next));
            if (Math.abs(drive) > 0.35) cornerDrive = Math.signum(drive);
            return;
        }
        Vec3 up = vector(normal);
        Vec3 desired = target.subtract(up.scale(target.dot(up))).normalize();
        if (desired.lengthSqr() < EPS) return;
        double angle = Math.atan2(up.dot(forward.cross(desired)), forward.dot(desired));
        angle = Math.clamp(angle, -amount, amount);
        forward = forward.scale(Math.cos(angle)).add(up.cross(forward).scale(Math.sin(angle))).normalize();
        beetle.surfacePose(up, forward);
    }

    double crawl(double speed) {
        velocity += (speed - velocity) * 0.35;
        if (speed == 0 && velocity < 0.0001) velocity = 0;
        if (corner != null) return advanceCorner(velocity * cornerDrive);
        speed = velocity;
        if (speed == 0) return 0;
        Vec3 up = vector(normal);
        Vec3 next = anchor.add(forward.scale(speed));
        Edge edge = findEdge(speed);
        if (edge != null) {
            Vec3 along = vector(edge.direction);
            if (edge.concave) {
                double offsetTime = OFFSET / forward.dot(along);
                if (edge.distance <= offsetTime + speed) {
                    Vec3 entry = edge.point.subtract(forward.scale(offsetTime));
                    Vec3 exit = entry.add(along.scale(OFFSET)).add(up.scale(OFFSET));
                    return startCorner(entry, exit, edge.direction.getOpposite(), true, along);
                }
            } else if (edge.distance <= speed) {
                Vec3 rim = edge.point;
                Vec3 exit = rim.subtract(up.scale(EPS * 4));
                return startCorner(rim.subtract(along.scale(EPS * 4)), exit, edge.direction, false, along);
            }
        }
        if (!exposed(next, normal)) return 0;
        if (normal == Direction.UP) return walkFloor(next);
        if (!advance(next.add(up.scale(OFFSET)))) return 0;
        anchor = next;
        return speed;
    }

    boolean yieldTo(Vec3 away) {
        Vec3 up = vector(normal);
        Vec3 next = anchor.add(tangent(away, up).scale(0.006));
        if (!exposed(next, normal)) return false;
        if (normal == Direction.UP) return walkFloor(next) > 0;
        if (!advance(next.add(up.scale(OFFSET)))) return false;
        anchor = next;
        return true;
    }

    private double walkFloor(Vec3 target) {
        Vec3 before = beetle.position();
        if (!level.isLoaded(BlockPos.containing(target))) return 0;
        beetle.move(MoverType.SELF, new Vec3(target.x - before.x, -0.035, target.z - before.z));
        Vec3 after = beetle.position();
        anchor = new Vec3(after.x, beetle.onGround() ? after.y : anchor.y, after.z);
        return after.subtract(before).horizontalDistance();
    }

    private Edge findEdge(double speed) {
        Vec3 up = vector(normal);
        Edge best = null;
        Vec3 end = anchor.add(forward.scale(0.18));
        AABB region = new AABB(anchor, end).inflate(0.16);
        if (!level.hasChunksAt(BlockPos.containing(region.minX, region.minY, region.minZ),
            BlockPos.containing(region.maxX, region.maxY, region.maxZ))) return null;
        for (var shape : level.getBlockCollisions(beetle, region)) {
            for (AABB box : shape.toAabbs()) {
                for (Direction side : Direction.values()) {
                    if (side.getAxis() == normal.getAxis()) continue;
                    Vec3 tangent = vector(side);
                    double component = forward.dot(tangent);
                    if (component <= EPS) continue;
                    var axis = side.getAxis();
                    double plane = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(axis) : -box.min(axis);
                    Edge edge = probeEdge(side, up, tangent, component, plane, speed);
                    if (edge != null && (best == null || edge.distance < best.distance)) best = edge;

                    plane = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.min(axis) : -box.max(axis);
                    edge = probeEdge(side, up, tangent, component, plane, speed);
                    if (edge != null && (best == null || edge.distance < best.distance)) best = edge;
                }
            }
        }
        return best;
    }

    private Edge probeEdge(Direction side, Vec3 up, Vec3 tangent, double component, double plane, double speed) {
        double advance = plane - anchor.dot(tangent);
        if (advance < -EPS || advance > OFFSET + speed) return null;
        double distance = Math.max(0, advance / component);
        if (distance > 0.18) return null;
        Vec3 seam = anchor.add(forward.scale(distance));
        Vec3 before = seam.subtract(tangent.scale(EPS * 4));
        if (!exposed(before, normal)) return null;
        Vec3 after = seam.add(tangent.scale(EPS * 4));
        if (solid(after.add(up.scale(EPS * 4)))) return new Edge(side, seam, distance, true);
        if (distance <= speed && !solid(after.subtract(up.scale(EPS * 4)))) return new Edge(side, seam, distance, false);
        return null;
    }

    private double startCorner(Vec3 entry, Vec3 exit, Direction next, boolean concave, Vec3 along) {
        Vec3 up = vector(normal), nextUp = vector(next);
        Vec3 transported = forward.subtract(along.scale(forward.dot(along)))
            .add(up.scale(forward.dot(along) * (concave ? 1 : -1))).normalize();
        Vec3 entryCenter = entry.add(up.scale(OFFSET));
        Vec3 exitCenter = exit.add(nextUp.scale(OFFSET));
        if (!exposed(entry, normal) || !exposed(exit, next) || !clear(exitCenter)) return 0;
        if (!advance(entryCenter)) return 0;
        anchor = entry;
        cornerDrive = 1;
        cornerBlocked = false;
        corner = new Corner(entry, exit, next, forward, transported, concave, 0);
        return advanceCorner(velocity);
    }

    private double advanceCorner(double distance) {
        Corner turn = corner;
        if (distance == 0) return 0;
        double fraction = progress(turn.progress, distance, OFFSET);
        double angle = fraction * Math.PI / 2;
        Vec3 sourceUp = vector(normal), destinationUp = vector(turn.next);
        Vec3 up = sourceUp.scale(Math.cos(angle)).add(destinationUp.scale(Math.sin(angle)));
        Vec3 hinge = sourceUp.cross(destinationUp);
        Vec3 heading = turn.startHeading.scale(Math.cos(angle))
            .add(hinge.cross(turn.startHeading).scale(Math.sin(angle)))
            .add(hinge.scale(hinge.dot(turn.startHeading) * (1 - Math.cos(angle))));
        // The extra clearance keeps the axis-aligned collider outside the convex lip.
        double rimClearance = Math.sin(2 * angle);
        double clearance = turn.concave ? OFFSET : OFFSET + 0.036 * rimClearance * rimClearance;
        Vec3 center = turn.concave
            ? turn.entry.add(sourceUp.scale(OFFSET)).lerp(turn.exit.add(destinationUp.scale(OFFSET)), fraction)
            : turn.entry.lerp(turn.exit, fraction).add(up.scale(clearance));
        if (!advance(center)) {
            if (cornerDrive < 0) {
                detach();
                return 0;
            }
            cornerBlocked = true;
            cornerDrive = -1;
            return 0;
        }
        beetle.surfacePose(up, heading, clearance);
        if (fraction >= 1) {
            anchor = turn.exit;
            normal = turn.next;
            forward = turn.endHeading;
            corner = null;
            if (normal == Direction.UP) beetle.move(MoverType.SELF, new Vec3(0, -0.035, 0));
        } else if (fraction <= 0) {
            corner = null;
            forward = turn.startHeading;
            if (normal == Direction.UP) beetle.move(MoverType.SELF, new Vec3(0, -0.035, 0));
        } else {
            corner = new Corner(turn.entry, turn.exit, turn.next, turn.startHeading, turn.endHeading, turn.concave, fraction);
        }
        return Math.abs(fraction - turn.progress) * OFFSET * Math.PI / 2;
    }

    static double progress(double current, double distance, double radius) {
        double step = distance / (radius * Math.PI / 2);
        return Math.clamp(current + Math.clamp(step, -0.085, 0.085), 0, 1);
    }

    private boolean exposed(Vec3 point, Direction side) {
        Vec3 offset = vector(side).scale(EPS);
        Vec3 outside = point.add(offset);
        return level.isLoaded(BlockPos.containing(outside)) && solid(point.subtract(offset)) && !solid(outside);
    }

    private boolean solid(Vec3 point) {
        BlockPos pos = BlockPos.containing(point);
        if (!level.isLoaded(pos)) return false;
        if (contains(level.getBlockState(pos), pos, point)) return true;
        if (point.y - pos.getY() >= 0.5) return false;
        BlockPos below = pos.below();
        if (!level.isLoaded(below)) return false;
        BlockState state = level.getBlockState(below);
        return state.hasLargeCollisionShape() && contains(state, below, point);
    }

    private boolean contains(BlockState state, BlockPos pos, Vec3 point) {
        double x = point.x - pos.getX(), y = point.y - pos.getY(), z = point.z - pos.getZ();
        for (AABB box : state.getCollisionShape(level, pos).toAabbs()) {
            if (box.contains(x, y, z)) return true;
        }
        return false;
    }

    private boolean advance(Vec3 center) {
        Vec3 old = beetle.position().add(0, StagBeetle.RADIUS, 0);
        int steps = Math.max(1, (int) Math.ceil(old.distanceTo(center) / 0.035));
        for (int step = 1; step <= steps; step++) {
            if (!clear(old.lerp(center, (double) step / steps))) return false;
        }
        beetle.setPos(center.x, center.y - StagBeetle.RADIUS, center.z);
        return true;
    }

    boolean clear(Vec3 center) {
        AABB box = AABB.ofSize(center, 2 * StagBeetle.RADIUS, 2 * StagBeetle.RADIUS, 2 * StagBeetle.RADIUS);
        return level.hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ),
            BlockPos.containing(box.maxX, box.maxY, box.maxZ))
            && level.getWorldBorder().isWithinBounds(box) && level.noCollision(beetle, box)
            && !level.containsAnyLiquid(box);
    }

    static Vec3 vector(Direction direction) {
        return Vec3.atLowerCornerOf(direction.getUnitVec3i());
    }

    private static Vec3 tangent(Vec3 vector, Vec3 normal) {
        Vec3 projected = vector.subtract(normal.scale(vector.dot(normal)));
        if (projected.lengthSqr() < EPS) {
            projected = Math.abs(normal.x) > 0.5 ? new Vec3(0, 0, -1) : new Vec3(1, 0, 0);
        }
        return projected.normalize();
    }

    private record Edge(Direction direction, Vec3 point, double distance, boolean concave) {}
    private record Corner(Vec3 entry, Vec3 exit, Direction next, Vec3 startHeading, Vec3 endHeading, boolean concave, double progress) {}
}

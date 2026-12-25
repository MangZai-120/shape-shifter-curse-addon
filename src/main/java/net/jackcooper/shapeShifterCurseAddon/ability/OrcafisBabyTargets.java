package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.List;
import java.util.function.Predicate;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisBabyHitboxes;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;

/** The moving body parts supplement the player's collision box for hit detection only. */
public final class OrcafisBabyTargets {
    // Keep the original 5.4-block search radius at normal scale regardless of body width.
    private static final double SEARCH_WIDTH_FACTOR = 5.4 / OrcafisBabyForm.STANDING.width;

    private final OrcafisBabyHitboxes rig = new OrcafisBabyHitboxes();
    private Box[] parts;
    private int sampledAge;
    private Vec3d feet;
    private EntityPose pose;

    public static boolean active(PlayerEntity player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping()
                && OrcafisBabyForm.is(player) && !player.hasStatusEffect(SscAddon.MIST_FORM);
    }

    void tick(PlayerEntity player) {
        rig.tick(player);
    }

    /** Returned boxes belong to the current pose. Never retain or modify the array. */
    public static @Nullable Box[] parts(PlayerEntity player) {
        if (!active(player)) return null;
        return OrcafisBabySkills.STATE.get(player).targets().sample(player);
    }

    private Box[] sample(PlayerEntity player) {
        if (parts == null || player.age != sampledAge || feet != player.getPos() || pose != player.getPose()) {
            parts = rig.sample(player);
            sampledAge = player.age;
            feet = player.getPos();
            pose = player.getPose();
        }
        return parts;
    }

    public static @Nullable EntityHitResult raycast(Entity source, Vec3d start, Vec3d end, Box search,
                                                   Predicate<Entity> filter, double maxSquared,
                                                   @Nullable EntityHitResult hit) {
        double nearest = hit == null ? maxSquared : Math.min(maxSquared, start.squaredDistanceTo(hit.getPos()));
        return trace(source, start, end, search, filter, nearest, -1, hit);
    }

    public static @Nullable EntityHitResult projectile(Entity shot, Vec3d start, Vec3d end, Box search,
                                                      Predicate<Entity> filter, float margin,
                                                      @Nullable EntityHitResult hit) {
        EntityHitResult extra = trace(shot, start, end, search, filter, Double.POSITIVE_INFINITY, margin, null);
        if (extra == null) return hit;
        if (hit == null) return extra;
        // 1.20.1 returns the entity's feet for this overload. Compare the actual intersections.
        Box box = hit.getEntity().getBoundingBox().expand(margin);
        Vec3d original = box.contains(start) ? start : box.raycast(start, end).orElse(hit.getPos());
        return start.squaredDistanceTo(original) <= start.squaredDistanceTo(extra.getPos()) ? hit : extra;
    }

    static @Nullable EntityHitResult trace(Entity source, Vec3d start, Vec3d end, Box search,
                                                  Predicate<Entity> filter, double nearest, float margin,
                                                  @Nullable EntityHitResult hit) {
        List<? extends PlayerEntity> players = source.getWorld().getPlayers();
        Entity shooter = source instanceof ProjectileEntity projectile ? projectile.getOwner() : source;
        for (int i = 0; i < players.size(); i++) {
            PlayerEntity target = players.get(i);
            if (target == source || target == shooter) continue;
            // Include tips beyond the normal broad phase. Avoid a second world entity query.
            double reach = Math.max(target.getWidth() * SEARCH_WIDTH_FACTOR, target.getHeight() * 2);
            if (search.squaredMagnitude(target.getPos()) > reach * reach) continue;
            if (!active(target) || source.isConnectedThroughVehicle(target)
                    || shooter != null && shooter.isConnectedThroughVehicle(target)) continue;
            double padding = margin < 0 ? target.getTargetingMargin() : margin;
            Vec3d point = intersect(target, start, end, padding, nearest);
            if (point == null || !filter.test(target)) continue;
            nearest = start.squaredDistanceTo(point);
            hit = new EntityHitResult(target, point);
        }
        return hit;
    }

    static @Nullable Vec3d intersect(PlayerEntity player, Vec3d start, Vec3d end,
                                             double padding, double nearest) {
        Vec3d best = null;
        for (Box part : OrcafisBabySkills.STATE.get(player).targets().sample(player)) {
            Box box = padding > 0 ? part.expand(padding) : part;
            Vec3d point = box.contains(start) ? start : box.raycast(start, end).orElse(null);
            if (point == null) continue;
            double distance = start.squaredDistanceTo(point);
            if (distance < nearest && exposed(player, point)) {
                nearest = distance;
                best = point;
            }
        }
        return best;
    }

    // A long neck or tail may extend through a solid wall. Do not expose that remote section.
    private static boolean exposed(PlayerEntity player, Vec3d point) {
        Box body = player.getBoundingBox();
        double y = MathHelper.clamp(point.y, body.minY + .01, body.maxY - .01);
        Vec3d from = new Vec3d(player.getX(), y, player.getZ());
        return player.getWorld().raycast(new RaycastContext(from, point, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
    }
}

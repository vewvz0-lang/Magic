package dev.mysticarts.hero.strange;

import net.minecraft.world.phys.Vec3;

public record PortalPlane(Vec3 normal, Vec3 right, Vec3 up) {
    public static final double HALF_WIDTH = 1.65;
    public static final double HALF_HEIGHT = 1.90;

    public static PortalPlane facing(Vec3 direction) {
        Vec3 normal = direction.normalize();
        Vec3 reference = Math.abs(normal.y) > .92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = reference.cross(normal).normalize();
        return new PortalPlane(normal, right, normal.cross(right).normalize());
    }

    public boolean contains(Vec3 offset, double padding) {
        double x = offset.dot(right) / (HALF_WIDTH + padding);
        double y = offset.dot(up) / (HALF_HEIGHT + padding);
        return x * x + y * y <= 1;
    }

    public boolean hitBy(Vec3 center, Vec3 start, Vec3 limit) {
        Vec3 ray = limit.subtract(start);
        double facing = ray.dot(normal);
        if (Math.abs(facing) < .0001) return false;
        double t = center.subtract(start).dot(normal) / facing;
        return t >= 0 && t <= 1 && contains(start.add(ray.scale(t)).subtract(center), 0);
    }
}

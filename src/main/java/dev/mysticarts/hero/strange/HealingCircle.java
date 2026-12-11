package dev.mysticarts.hero.strange;

import dev.mysticarts.network.VisualNetwork.Palette;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

record HealingCircle(Vec3 center, double radius, double recovery, long start) {
    boolean tick(ServerPlayer caster, long time) {
        long age = time - start;
        if (age >= 82) return false;
        if (age % 20 != 1) return true;
        var level = caster.serverLevel();
        StrangeFx.disk(level, center.add(0, .12, 0), new Vec3(0, 1, 0), radius, Palette.VISHANTI);
        var box = new AABB(center, center).inflate(radius, 5.2, radius);
        for (var ally : level.getEntitiesOfClass(LivingEntity.class, box, ally ->
                ally.isAlive() && !ally.isSpectator() && ally.distanceToSqr(center) <= radius * radius
                && (ally == caster || caster.isAlliedTo(ally)
                    || ally instanceof TamableAnimal pet && pet.isOwnedBy(caster)))) {
            if (ally.getHealth() >= ally.getMaxHealth()) continue;
            ally.heal((float) recovery);
            StrangeFx.sparks(level, ally.position().add(0, .6, 0), Palette.VISHANTI, .21, 5);
            if (ally == caster) StrangeFx.burst(level, caster.position().add(0, .7, 0), Palette.VISHANTI, 1.4);
        }
        return true;
    }
}

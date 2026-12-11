package dev.doomarts;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class DoomBolt extends ThrowableProjectile {
    private float damage = 5;
    private float blastRadius;

    public DoomBolt(EntityType<? extends DoomBolt> type, Level level) {
        super(type, level);
    }

    DoomBolt(LivingEntity caster, float damage, float blastRadius) {
        super(DoomContent.BOLT.get(), caster, caster.level());
        this.damage = damage;
        this.blastRadius = blastRadius;
    }

    @Override protected void defineSynchedData() {}
    @Override protected float getGravity() { return 0; }

    public float impactDamage() { return damage; }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            var motion = getDeltaMovement();
            var center = position().subtract(motion.scale(.25));
            var trailing = motion.scale(-.064);
            level().addParticle(DoomContent.SPARK.get(), center.x, center.y, center.z, trailing.x, trailing.y, trailing.z);
            center = center.subtract(motion.scale(.35));
            level().addParticle(DoomContent.SHARD.get(), center.x, center.y, center.z, trailing.x, trailing.y, trailing.z);
        } else if (tickCount >= 36) {
            discard();
        }
    }

    @Override protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        return super.canHitEntity(target) && (owner == null || !owner.isAlliedTo(target));
    }

    @Override protected void onHitEntity(EntityHitResult hit) {
        if (level().isClientSide || !canHitEntity(hit.getEntity())) return;
        var shooter = getOwner() instanceof LivingEntity owner ? owner : null;
        hit.getEntity().hurt(damageSources().mobProjectile(this, shooter), damage);
    }

    @Override protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level) {
            if (blastRadius > 0) splash(level, hit);
            DoomFx.burst(level, hit.getLocation(), .55f + .25f * blastRadius);
            discard();
        }
    }

    private void splash(ServerLevel level, HitResult hit) {
        var origin = hit.getLocation().subtract(getDeltaMovement().normalize().scale(.08));
        Entity primary = hit instanceof EntityHitResult result ? result.getEntity() : null;
        Entity owner = getOwner();
        var source = damageSources().indirectMagic(this, owner);
        int affected = 0;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(blastRadius),
                entity -> entity != primary && entity != owner && entity.isAlive() && !entity.isSpectator()
                        && (owner == null || !owner.isAlliedTo(entity)))) {
            var center = target.getBoundingBox().getCenter();
            double distance = origin.distanceTo(center);
            if (distance >= blastRadius || level.clip(new ClipContext(origin, center, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) continue;
            target.hurt(source, damage * (float) (.60 - .35 * distance / blastRadius));
            if (++affected == 24) break;
        }
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("BoltDamage", damage);
        tag.putFloat("BlastRadius", blastRadius);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BoltDamage")) damage = tag.getFloat("BoltDamage");
        blastRadius = Mth.clamp(tag.getFloat("BlastRadius"), 0, 6.5f);
    }
}

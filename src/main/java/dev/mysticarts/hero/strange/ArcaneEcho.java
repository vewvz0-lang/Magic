package dev.mysticarts.hero.strange;

import dev.mysticarts.hero.MageScaling;
import dev.mysticarts.item.BookBonuses;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ArcaneEcho extends PathfinderMob {
    public static final int CLONE = 0, SHADE = 1, BODY = 2;
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(ArcaneEcho.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> CASTER =
            SynchedEntityData.defineId(ArcaneEcho.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> MODEL_FLAGS =
            SynchedEntityData.defineId(ArcaneEcho.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> USING_TICKS =
            SynchedEntityData.defineId(ArcaneEcho.class, EntityDataSerializers.INT);
    private static final Map<EquipmentSlot, EntityDataAccessor<ItemStack>> MIRRORED_EQUIPMENT = new EnumMap<>(EquipmentSlot.class);
    static {
        for (var slot : EquipmentSlot.values()) {
            MIRRORED_EQUIPMENT.put(slot, SynchedEntityData.defineId(ArcaneEcho.class, EntityDataSerializers.ITEM_STACK));
        }
    }
    private static final int LEFT_HANDED = 1 << 7;
    private static final int CROUCHING = 1 << 8;
    private static final int USING_OFFHAND = 1 << 9;
    private long expiration;
    private int observedSwing = -1;
    private boolean appearanceCaptured;

    ArcaneEcho(EntityType<? extends ArcaneEcho> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, .31).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ATTACK_DAMAGE, 4);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ROLE, CLONE);
        entityData.define(CASTER, Optional.empty());
        entityData.define(MODEL_FLAGS, 0);
        entityData.define(USING_TICKS, -1);
        MIRRORED_EQUIPMENT.values().forEach(accessor -> entityData.define(accessor, ItemStack.EMPTY));
    }

    @Override protected void registerGoals() { goalSelector.addGoal(1, new Assist()); }
    public int role() { return entityData.get(ROLE); }
    public Optional<UUID> casterId() { return entityData.get(CASTER); }
    private UUID caster() { return casterId().orElse(null); }
    public ItemStack mirroredItem(EquipmentSlot slot) { return entityData.get(MIRRORED_EQUIPMENT.get(slot)); }
    public boolean copiesModelPart(PlayerModelPart part) { return (entityData.get(MODEL_FLAGS) & part.getMask()) != 0; }
    public boolean mirrorsCrouch() { return (entityData.get(MODEL_FLAGS) & CROUCHING) != 0; }
    public int mirroredUseTicks() { return entityData.get(USING_TICKS); }
    public InteractionHand mirroredUseHand() {
        return (entityData.get(MODEL_FLAGS) & USING_OFFHAND) == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    @Override public HumanoidArm getMainArm() {
        return (entityData.get(MODEL_FLAGS) & LEFT_HANDED) != 0 ? HumanoidArm.LEFT : super.getMainArm();
    }

    static ArcaneEcho summon(ServerPlayer owner, Vec3 at, int role, int lifetime, int rank) {
        var level = owner.serverLevel();
        var echo = StrangeContent.ECHO.get().create(level);
        if (echo == null) return null;
        echo.moveTo(at.x, at.y, at.z, owner.getYRot(), 0);
        if (!level.noCollision(echo)) return null;
        echo.entityData.set(ROLE, role);
        echo.entityData.set(CASTER, Optional.of(owner.getUUID()));
        echo.setCanPickUpLoot(false);
        echo.mirrorAppearance(owner);
        echo.expiration = level.getGameTime() + lifetime;
        echo.setNoAi(role == BODY);
        echo.getAttribute(Attributes.MAX_HEALTH).setBaseValue(role == BODY ? owner.getMaxHealth() : (24 + 6 * rank) * 3);
        echo.setHealth(role == BODY ? owner.getHealth() : echo.getMaxHealth());
        echo.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue((4 + 1.15 * rank) * MageScaling.DAMAGE_MULTIPLIER
                * BookBonuses.spellPower(owner));
        if (role == BODY) echo.setNoGravity(true);
        return level.addFreshEntity(echo) ? echo : null;
    }

    @Override public void tick() {
        if (level() instanceof ServerLevel server) {
            var caster = caster();
            if (server.getGameTime() >= expiration || caster == null
                    || !(server.getPlayerByUUID(caster) instanceof ServerPlayer owner) || !StrangeProgress.isInitiated(owner)) {
                discard();
                return;
            }
            if (role() == CLONE || !appearanceCaptured) mirrorAppearance(owner);
        }
        super.tick();
    }

    private void mirrorAppearance(ServerPlayer owner) {
        appearanceCaptured = true;
        for (var slot : EquipmentSlot.values()) {
            var item = owner.getItemBySlot(slot);
            if (!ItemStack.matches(item, mirroredItem(slot))) {
                entityData.set(MIRRORED_EQUIPMENT.get(slot), item.copy());
            }
        }

        int modelFlags = owner.getMainArm() == HumanoidArm.LEFT ? LEFT_HANDED : 0;
        for (var part : PlayerModelPart.values()) {
            if (owner.isModelPartShown(part)) modelFlags |= part.getMask();
        }
        boolean live = role() == CLONE;
        if (live && owner.isCrouching()) modelFlags |= CROUCHING;
        if (live && owner.getUsedItemHand() == InteractionHand.OFF_HAND) modelFlags |= USING_OFFHAND;
        entityData.set(MODEL_FLAGS, modelFlags);
        if (!live) return;

        // The renderer poses the item without starting or completing an actual use by the echo.
        entityData.set(USING_TICKS, owner.isUsingItem() ? owner.getUseItemRemainingTicks() : -1);
        if (owner.swinging && owner.swingingArm != null
                && (observedSwing < 0 || owner.swingTime < observedSwing)) {
            swing(owner.swingingArm, true);
        }
        observedSwing = owner.swinging ? owner.swingTime : -1;
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (role() == BODY && level() instanceof ServerLevel server
                && caster() != null && server.getPlayerByUUID(caster()) instanceof ServerPlayer owner && owner.isAlive()) {
            StrangeSpells.returnFromProjection(owner);
            return owner.hurt(source, amount);
        }
        return super.hurt(source, amount);
    }

    @Override public void move(MoverType type, Vec3 motion) {
        if (role() != BODY) super.move(type, motion);
    }

    @Override protected boolean shouldDropLoot() { return false; }
    @Override public boolean shouldDropExperience() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Role", role());
        casterId().ifPresent(id -> tag.putUUID("Caster", id));
        tag.putLong("Expiration", expiration);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ROLE, tag.getInt("Role"));
        entityData.set(CASTER, tag.hasUUID("Caster") ? Optional.of(tag.getUUID("Caster")) : Optional.empty());
        expiration = tag.getLong("Expiration");
    }

    private final class Assist extends Goal {
        private int strike;

        Assist() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return role() != BODY; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override public void tick() {
            var caster = caster();
            if (!(level() instanceof ServerLevel server) || caster == null) return;
            var owner = server.getPlayerByUUID(caster);
            if (owner == null) return;
            if (tickCount % 12 == 0 || getTarget() != null && !getTarget().isAlive()) {
                var mobs = server.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(24),
                        mob -> StrangeSpells.hostile(owner, mob) && mob.distanceToSqr(owner) < 36 * 36);
                setTarget(mobs.stream().min(java.util.Comparator.comparingDouble(ArcaneEcho.this::distanceToSqr)).orElse(null));
                if (getTarget() != null) getNavigation().moveTo(getTarget(), 1.1);
                else if (distanceToSqr(owner) > 12) getNavigation().moveTo(owner, 1.05);
                else getNavigation().stop();
            }
            if (strike > 0) strike--;
            var target = getTarget();
            if (target != null) {
                getLookControl().setLookAt(target, 30, 30);
                if (role() == SHADE && strike == 0 && distanceToSqr(target) < 6.25 && hasLineOfSight(target)) {
                    strike = 16;
                    target.hurt(damageSources().indirectMagic(ArcaneEcho.this, owner),
                            (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
                }
            }
        }
    }
}

package dev.doomarts;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

final class DoomEffects {
    private static final String HELLFIRE_CASTER = "DoomArtsHellfireCaster";

    private DoomEffects() {}

    static void applyDischarge(ServerPlayer caster, LivingEntity target, int duration, int amplifier) {
        if (target.addEffect(new MobEffectInstance(DoomContent.HELLFIRE.get(), duration, amplifier, true, false, true), caster)) {
            target.getPersistentData().putUUID(HELLFIRE_CASTER, caster.getUUID());
        }
    }

    static void clearDischargeCaster(LivingEntity target) {
        target.getPersistentData().remove(HELLFIRE_CASTER);
    }

    static final class Hellfire extends MobEffect {
        Hellfire() { super(MobEffectCategory.HARMFUL, 0x145A2E); }
        @Override public boolean isDurationEffectTick(int duration, int amplifier) { return duration % 20 == 0; }

        @Override public void applyEffectTick(LivingEntity target, int amplifier) {
            if (!(target.level() instanceof ServerLevel level)) return;
            var data = target.getPersistentData();
            var owner = data.hasUUID(HELLFIRE_CASTER) ? level.getPlayerByUUID(data.getUUID(HELLFIRE_CASTER)) : null;
            var source = owner == null ? level.damageSources().magic() : level.damageSources().indirectMagic(owner, owner);
            target.hurt(source, (2.7f + .88f * amplifier) * DoomProgress.DAMAGE_MULTIPLIER);
            var center = target.getBoundingBox().getCenter();
            DoomFx.burst(level, center, 1.05f + amplifier * .14f);
        }
    }
}

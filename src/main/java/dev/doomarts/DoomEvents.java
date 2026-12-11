package dev.doomarts;

import dev.mysticarts.MysticArts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;

@Mod.EventBusSubscriber(modid = MysticArts.ID)
public final class DoomEvents {
    private DoomEvents() {}

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            var progress = DoomProgress.of(player);
            progress.reconcileSchool();
            if (player.tickCount % 20 == 0) progress.migrateGrimoire();
            DoomSpells.tick(player, progress);
        }
    }

    @SubscribeEvent
    public static void livingTick(LivingEvent.LivingTickEvent event) {
        var entity = event.getEntity();
        if (entity.level().isClientSide) return;
        DoomSpells.constrain(entity);
        if (entity.tickCount % 12 == 0 && entity instanceof Mob mob && mob.getTarget() instanceof ServerPlayer owner
                && DoomSpells.undisturbed(owner, mob)) {
            mob.setTarget(null);
            mob.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET);
            if (mob instanceof net.minecraft.world.entity.NeutralMob neutral
                    && owner.getUUID().equals(neutral.getPersistentAngerTarget())) neutral.stopBeingAngry();
        }
    }

    @SubscribeEvent
    public static void newTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Mob mob && event.getNewTarget() instanceof ServerPlayer player
                && DoomSpells.undisturbed(player, mob)) {
            event.setNewTarget(null);
        }
    }

    @SubscribeEvent
    public static void attacked(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && event.getEntity() instanceof Mob) {
            DoomSpells.provoke(attacker, event.getEntity());
        }
    }

    @SubscribeEvent
    public static void protection(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !DoomSuit.wornBy(player)) return;
        var progress = DoomProgress.of(player);
        if (!progress.initiated()) return;
        var source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        int rank = -1;
        if (source.is(DamageTypeTags.IS_PROJECTILE)) rank = progress.rank(Art.PROJECTILE_GUARD);
        if (source.is(DamageTypeTags.IS_EXPLOSION)) rank = Math.max(rank, progress.rank(Art.BLAST_GUARD));
        if (source.is(DamageTypes.LAVA) || source.is(DamageTypes.ON_FIRE) && player.isInLava()) {
            rank = Math.max(rank, progress.rank(Art.LAVA_GUARD));
        }
        if (source.is(DamageTypes.DROWN)) rank = Math.max(rank, progress.rank(Art.DROWN_GUARD));
        float reduction = rank < 0 ? .24f : .42f + rank * .09f;
        event.setAmount(event.getAmount() * (1 - reduction));
    }

    @SubscribeEvent
    public static void jumping(LivingEvent.LivingJumpEvent event) {
        var entity = event.getEntity();
        if (DoomSpells.chained(entity) || DoomSpells.inRunes(entity)) {
            var current = entity.getDeltaMovement();
            entity.setDeltaMovement(current.x, Math.min(current.y, 0), current.z);
            entity.hurtMarked = true;
        }
    }

    @SubscribeEvent
    public static void teleport(EntityTeleportEvent event) {
        if (DoomSpells.chained(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void changeDimension(EntityTravelToDimensionEvent event) {
        if (DoomSpells.chained(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void join(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var progress = DoomProgress.of(player);
            DoomFlight.recover(player, progress);
            progress.restore();
            progress.migrateGrimoire();
            DoomNetwork.sync(player);
        }
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DoomSpells.cleanup(player);
            DoomNetwork.sync(player);
        }
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer original) DoomSpells.cleanup(original);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var progress = DoomProgress.of(player);
            DoomFlight.recover(player, progress);
            progress.restore();
            DoomNetwork.sync(player);
        }
    }

    @SubscribeEvent
    public static void leave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) DoomSpells.cleanup(player);
    }

    @SubscribeEvent
    public static void migrateRetiredContent(MissingMappingsEvent event) {
        for (var mapping : event.getMappings(ForgeRegistries.Keys.ITEMS, DoomArts.NAMESPACE)) {
            var replacement = switch (mapping.getKey().getPath()) {
                case "doom_helmet" -> Items.NETHERITE_HELMET;
                case "doom_chestplate" -> Items.NETHERITE_CHESTPLATE;
                case "doom_leggings" -> Items.NETHERITE_LEGGINGS;
                case "doom_boots" -> Items.NETHERITE_BOOTS;
                default -> null;
            };
            if (replacement != null) mapping.remap(replacement);
        }
        for (var mapping : event.getMappings(ForgeRegistries.Keys.MOB_EFFECTS, DoomArts.NAMESPACE)) {
            if (mapping.getKey().equals(DoomArts.id("red_eyes"))) mapping.ignore();
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) { DoomSpells.clear(); }
}

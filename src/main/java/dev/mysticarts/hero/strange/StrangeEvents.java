package dev.mysticarts.hero.strange;

import dev.mysticarts.item.BookBonuses;
import dev.mysticarts.network.ArtsNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class StrangeEvents {
    public static void tell(ServerPlayer player, String message, Object... args) {
        player.displayClientMessage(Component.translatable("mysticarts.message." + message, args), false);
    }

    @SubscribeEvent public static void commands(RegisterCommandsEvent event) {
        StrangeCommands.register(event.getDispatcher());
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 == 0) MysticCurios.reconcileUniqueBooks(player);
        MysticCurios.enforceBookLimit(player);
        if (TimeStop.frozen(player)) return;
        BookBonuses.tick(player);
        if (StrangeProgress.boundOnlyToDoom(player)) {
            if (StrangeSpells.current(player) != null) StrangeSpells.cleanup(player, player.isAlive());
            if (player.tickCount % 5 == 0) StrangeProgress.of(player).refreshBookPowers();
            return;
        }
        CloakFlight.catchFall(player);
        if (!player.getPersistentData().contains(Player.PERSISTED_NBT_TAG) && StrangeSpells.current(player) == null) return;
        var progress = StrangeProgress.of(player);
        if (!progress.initiated() && StrangeSpells.current(player) == null) return;
        progress.refreshBookPowers();
        StrangeSpells.tick(player, progress);
        if (progress.initiated() && player.tickCount % 5 == 0) ArtsNetwork.sync(player);
    }

    @SubscribeEvent public static void levelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level) TimeStop.tick(level);
    }

    @SubscribeEvent public static void levelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) TimeStop.unload(level);
    }

    @SubscribeEvent public static void mobTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level) {
            StrangeSpells.bindTick(mob, level.getGameTime());
            var data = mob.getPersistentData();
            if (data.contains(TimeLoop.LEASE) && data.getLong(TimeLoop.LEASE) <= level.getGameTime()) {
                TimeLoop.release(mob);
            }
        }
    }

    @SubscribeEvent public static void clonePlayer(PlayerEvent.Clone event) {
        var original = event.getOriginal().getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!original.contains(StrangeProgress.DATA)) return;
        var persisted = event.getEntity().getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        var copied = original.getCompound(StrangeProgress.DATA).copy();
        persisted.put(StrangeProgress.DATA, copied);
        event.getEntity().getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    @SubscribeEvent public static void joined(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MysticCurios.reconcileUniqueBooks(player);
            MysticCurios.enforceBookLimit(player);
            StrangeSpells.recoverFlight(player);
            StrangeProgress.of(player).restorePowers();
            ArtsNetwork.sync(player);
        }
    }

    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MysticCurios.reconcileUniqueBooks(player);
            MysticCurios.enforceBookLimit(player);
            StrangeProgress.of(player).restorePowers();
            ArtsNetwork.sync(player);
        }
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) StrangeSpells.cleanup(player, player.isAlive());
    }

    @SubscribeEvent public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) StrangeSpells.cleanup(player, false);
    }

    @SubscribeEvent public static void travel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (projecting(player)) event.setCanceled(true);
            else StrangeSpells.cleanup(player, true);
        }
    }

    @SubscribeEvent public static void blockProjectile(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof ServerPlayer player)) return;
        var ward = SeraphimWard.active(player);
        var projectile = event.getProjectile();
        if (ward == null || !ward.blocks(player, projectile) || !ward.intercept(player, projectile, hit.getLocation())) return;
        event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
    }

    @SubscribeEvent public static void wardDamage(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var ward = SeraphimWard.active(player);
        if (ward == null || !ward.blocks(player, event.getSource())
                || !ward.absorb(player, SeraphimWard.center(player), event.getAmount())) return;
        event.setCanceled(true);
    }

    @SubscribeEvent public static void targeting(LivingChangeTargetEvent event) {
        if (!(event.getNewTarget() instanceof ServerPlayer target)) return;
        if (StrangeSpells.concealedFrom(target, event.getEntity())) event.setNewTarget(null);
        else {
            var decoy = StrangeSpells.decoy(target, event.getEntity());
            if (decoy != null) event.setNewTarget(decoy);
        }
    }

    @SubscribeEvent public static void astralInteract(PlayerInteractEvent.RightClickBlock event) {
        if (projecting(event.getEntity())) event.setCanceled(true);
    }
    @SubscribeEvent public static void astralBreak(PlayerInteractEvent.LeftClickBlock event) {
        if (projecting(event.getEntity())) event.setCanceled(true);
    }
    @SubscribeEvent public static void astralItem(PlayerInteractEvent.RightClickItem event) {
        if (projecting(event.getEntity())) event.setCanceled(true);
    }
    @SubscribeEvent public static void astralEntity(PlayerInteractEvent.EntityInteract event) {
        if (projecting(event.getEntity())) event.setCanceled(true);
    }
    @SubscribeEvent public static void astralAttack(AttackEntityEvent event) {
        if (projecting(event.getEntity())) event.setCanceled(true);
    }
    @SubscribeEvent public static void astralPickup(EntityItemPickupEvent event) {
        if (projecting(event.getEntity())) event.setCanceled(true);
    }

    private static boolean projecting(Player player) { return player.hasEffect(StrangeContent.PROJECTION.get()); }
}

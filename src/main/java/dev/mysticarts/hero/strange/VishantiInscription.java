package dev.mysticarts.hero.strange;

import dev.mysticarts.network.ArtsNetwork;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

public final class VishantiInscription {
    private static final Spell SPELL = Spell.INSCRIPTION;
    private static final VishantiCharm[] CHARMS = VishantiCharm.values();

    private VishantiInscription() {}

    record Selection(UUID token, int slot, ItemStack held, ItemStack preview) {
        boolean matches(ServerPlayer player) {
            return player.getInventory().selected == slot && player.getMainHandItem() == held
                    && ItemStack.matches(held, preview);
        }
    }

    static void open(ServerPlayer player, SpellSession session, StrangeProgress progress) {
        session.inscription = null;
        ItemStack held = player.getMainHandItem();
        if (Arrays.stream(CHARMS).noneMatch(charm -> charm.accepts(held))) {
            StrangeEvents.tell(player, "inscription_item");
            return;
        }
        if (progress.energy() < SPELL.energy) {
            StrangeEvents.tell(player, "energy");
            return;
        }
        var selection = new Selection(UUID.randomUUID(), player.getInventory().selected, held, held.copy());
        session.inscription = selection;
        ArtsNetwork.openInscription(player, selection.token(), selection.preview(), progress.rank(SPELL));
    }

    public static void inscribe(ServerPlayer player, UUID token, int choice) {
        var session = StrangeSpells.current(player);
        if (session == null || session.inscription == null || !session.inscription.token().equals(token)) return;
        var selection = session.inscription;
        session.inscription = null;
        if (choice < 0 || choice >= CHARMS.length || !player.isAlive() || player.isSpectator()
                || session.dimension != player.level().dimension() || session.body != null || TimeStop.frozen(player)) return;
        var progress = StrangeProgress.of(player);
        if (!progress.canCast(SPELL)) return;
        var charm = CHARMS[choice];
        int level = selection.matches(player) ? charm.nextLevel(selection.held(), progress.rank(SPELL)) : 0;
        if (level == 0) {
            StrangeEvents.tell(player, "inscription_unavailable");
            return;
        }
        if (progress.energy() < SPELL.energy) {
            StrangeEvents.tell(player, "energy");
            return;
        }
        charm.apply(selection.held(), level);
        progress.useEnergy(SPELL.energy);
        session.regenAfter = player.serverLevel().getGameTime() + 30;
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.PLAYERS, .7f, 1.15f);
        ArtsNetwork.sync(player);
    }
}

package dev.mysticarts.hero;

import dev.doomarts.DoomArts;
import dev.doomarts.DoomContent;
import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.MysticCurios;
import dev.mysticarts.hero.strange.Spell;
import dev.mysticarts.hero.strange.StrangeContent;
import dev.mysticarts.hero.strange.StrangeEvents;
import dev.mysticarts.hero.strange.StrangeProgress;
import dev.mysticarts.item.BookBonuses;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MysticArts.ID)
public final class HeroRenunciation {
    private HeroRenunciation() {}

    public static boolean ownsPower(ResourceLocation power) {
        return DoomArts.POWER.equals(power) || Spell.ORDINARY.equals(power)
                || Spell.VISHANTI.equals(power) || Spell.DARKHOLD.equals(power) || Spell.AGAMOTTO.equals(power);
    }

    public static boolean renounce(ServerPlayer player, ResourceLocation power) {
        if (!ownsPower(power)) return false;
        boolean strange = StrangeProgress.isInitiated(player);
        if (DoomArts.POWER.equals(power) ? strange || !DoomArts.isInitiated(player) : !strange) return false;

        // Clear a dormant Doom initiation before Strange's so a legacy dual save cannot switch by itself.
        DoomArts.renounce(player);
        StrangeProgress.renounce(player);
        BookBonuses.update(player);
        return true;
    }

    public static boolean removeMagicBranch(ServerPlayer player, ResourceLocation power) {
        if (!StrangeProgress.isInitiated(player)) return false;
        if (Spell.VISHANTI.equals(power)) return StrangeProgress.of(player).unequip(Spell.School.VISHANTI);
        if (Spell.DARKHOLD.equals(power)) return StrangeProgress.of(player).unequip(Spell.School.DARKHOLD);
        if (Spell.AGAMOTTO.equals(power)) return StrangeProgress.of(player).unequip(Spell.School.AGAMOTTO);
        return false;
    }

    public static boolean useAltar(Player player, InteractionHand hand, BlockState state) {
        ResourceLocation power = altarPower(player, hand, state);
        if (power == null) return false;
        if (player instanceof ServerPlayer server) {
            StrangeEvents.tell(server, renounce(server, power) ? "school_renounced" : "no_school_to_renounce");
        }
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void allowSneakingAltarUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getUseBlock() != Result.DENY && altarPower(event.getEntity(), event.getHand(),
                event.getLevel().getBlockState(event.getPos())) != null) {
            event.setUseBlock(Result.ALLOW);
        }
    }

    private static ResourceLocation altarPower(Player player, InteractionHand hand, BlockState state) {
        if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.isAlive() || player.isSpectator()) {
            return null;
        }
        var held = player.getMainHandItem();
        boolean seal = held.is(StrangeContent.RENUNCIATION_SEAL.get());
        if (state.is(StrangeContent.KAMAR_TAJ.get()) && (seal || MysticCurios.isBook(held, false))) return Spell.ORDINARY;
        if (state.is(DoomContent.ALTAR.get()) && (seal || held.is(DoomContent.MASK.get()))) return DoomArts.POWER;
        return null;
    }
}

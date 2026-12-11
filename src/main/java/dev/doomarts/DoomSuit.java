package dev.doomarts;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.threetag.palladium.item.SuitSet;

public final class DoomSuit {
    private static final Set<ResourceLocation> FSANG18_SUITS = Set.of(
            new ResourceLocation("fsang", "dr_doom"),
            new ResourceLocation("fsang", "dr_doom_god"),
            new ResourceLocation("fsang", "iron_man_model_51_doom"));

    private DoomSuit() {}

    public static boolean wornBy(Player player) {
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.isEmpty()) return false;
        var suit = SuitSet.ITEM_SUIT_SET_LOOK_UP.get(chest.getItem());
        if (suit == null) return false;
        var id = SuitSet.REGISTRY.getKey(suit);
        return id != null && FSANG18_SUITS.contains(id) && suit.isWearing(player);
    }
}

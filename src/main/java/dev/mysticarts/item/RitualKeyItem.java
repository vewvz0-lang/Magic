package dev.mysticarts.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class RitualKeyItem extends Item {
    private final String altarName;

    public RitualKeyItem(Properties properties, String altarName) {
        super(properties);
        this.altarName = altarName;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flags) {
        tooltip.add(Component.translatable("mysticarts.item.renounce",
                Component.translatable(altarName), Component.keybind("key.sneak"), Component.keybind("key.use"))
                .withStyle(ChatFormatting.GRAY));
    }
}

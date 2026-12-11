package dev.mysticarts.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class GrimoireItem extends Item {
    public enum Kind { VISHANTI, DARKHOLD }

    private final Kind kind;

    public GrimoireItem(Properties properties, Kind kind) {
        super(properties.stacksTo(1).fireResistant());
        this.kind = kind;
    }

    public static Kind kind(ItemStack stack) {
        return stack.getItem() instanceof GrimoireItem book && !stack.isEmpty() ? book.kind : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flags) {
        String book = kind == Kind.VISHANTI ? "vishanti" : "darkhold";
        tooltip.add(Component.translatable("mysticarts.grimoire." + book + ".source").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("mysticarts.grimoire." + book + ".passive").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        return UniqueGrimoires.protectDroppedBook(entity);
    }
}

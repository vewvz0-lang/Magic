package dev.mysticarts.hero.strange;

import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;

public enum VishantiCharm {
    UNBREAKING(Enchantments.UNBREAKING),
    MENDING(Enchantments.MENDING),
    PROTECTION(Enchantments.ALL_DAMAGE_PROTECTION),
    SHARPNESS(Enchantments.SHARPNESS),
    FORTUNE(Enchantments.BLOCK_FORTUNE),
    LOOTING(Enchantments.MOB_LOOTING),
    EFFICIENCY(Enchantments.BLOCK_EFFICIENCY),
    SILK_TOUCH(Enchantments.SILK_TOUCH),
    POWER(Enchantments.POWER_ARROWS),
    FEATHER_FALLING(Enchantments.FALL_PROTECTION);

    private final Enchantment enchantment;

    VishantiCharm(Enchantment enchantment) { this.enchantment = enchantment; }

    public ItemStack book(int level) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, level));
    }

    public boolean accepts(ItemStack stack) {
        return stack.getCount() == 1 && enchantment.canEnchant(stack);
    }

    public int nextLevel(ItemStack stack, int rank) {
        if (!accepts(stack)) return 0;
        var enchantments = EnchantmentHelper.getEnchantments(stack);
        int next = enchantments.getOrDefault(enchantment, 0) + 1;
        if (next < 1 || next > Math.min(rank, enchantment.getMaxLevel())) return 0;
        for (var existing : enchantments.keySet()) {
            if (existing != enchantment && !enchantment.isCompatibleWith(existing)) return 0;
        }
        return stack.isBookEnchantable(book(next)) ? next : 0;
    }

    public net.minecraft.network.chat.Component name(int level) {
        return enchantment.getFullname(level);
    }

    void apply(ItemStack stack, int level) {
        var enchantments = EnchantmentHelper.getEnchantments(stack);
        enchantments.put(enchantment, level);
        EnchantmentHelper.setEnchantments(enchantments, stack);
    }
}

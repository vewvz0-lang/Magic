package dev.mysticarts.hero.strange;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

final class ArcaneScroll extends Item {
    static final List<Spell> SPELLS = List.of(Spell.SHIELD, Spell.BANDS, Spell.WHIP, Spell.SPARKS,
            Spell.PUSH, Spell.LEVITATION);
    private static final String SPELL = "Spell";
    private static final String RANK = "Rank";
    private static final int INK_COST = 10;
    private final boolean inscribed;

    ArcaneScroll(boolean inscribed) {
        super(new Properties().stacksTo(inscribed ? 1 : 16).rarity(Rarity.UNCOMMON));
        this.inscribed = inscribed;
    }

    static ItemStack inscribed(Spell spell, int rank) {
        var scroll = new ItemStack(StrangeContent.SPELL_SCROLL.get());
        var data = scroll.getOrCreateTag();
        data.putString(SPELL, spell.id);
        data.putInt(RANK, rank);
        return scroll;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var scroll = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer mage)) return InteractionResultHolder.success(scroll);
        if (player.isSpectator() || TimeStop.frozen(player)) return InteractionResultHolder.fail(scroll);
        if (inscribed) {
            Spell spell = selected(scroll);
            if (spell == null || !StrangeSpells.castScroll(mage, spell, recordedRank(scroll))) {
                return InteractionResultHolder.fail(scroll);
            }
            player.getCooldowns().addCooldown(this, 20);
            if (!player.getAbilities().instabuild) scroll.shrink(1);
            return InteractionResultHolder.consume(scroll);
        }

        var progress = StrangeProgress.of(mage);
        var learned = SPELLS.stream().filter(progress::canCast).toList();
        if (learned.isEmpty()) {
            StrangeEvents.tell(mage, "scroll_learn");
            return InteractionResultHolder.fail(scroll);
        }
        Spell selection = selected(scroll);
        int index = selection == null ? -1 : learned.indexOf(selection);
        if (player.isShiftKeyDown()) {
            var spell = learned.get((index + 1) % learned.size());
            scroll.getOrCreateTag().putString(SPELL, spell.id);
            StrangeEvents.tell(mage, "scroll_selected", spell.title());
            return InteractionResultHolder.consume(scroll);
        }

        if (progress.energy() < INK_COST) {
            StrangeEvents.tell(mage, "energy");
            return InteractionResultHolder.fail(scroll);
        }
        var spell = learned.get(Math.max(0, index));
        var result = inscribed(spell, progress.rank(spell));
        progress.useEnergy(INK_COST);
        if (!player.getAbilities().instabuild) scroll.shrink(1);
        StrangeContent.play(mage.serverLevel(), mage.position(), StrangeContent.SOCKET, .55f, 1.2f);
        if (scroll.isEmpty()) return InteractionResultHolder.consume(result);
        if (!player.addItem(result)) player.drop(result, false);
        return InteractionResultHolder.consume(scroll);
    }

    @Override
    public void appendHoverText(ItemStack scroll, Level level, List<Component> tooltip, TooltipFlag flags) {
        Spell spell = selected(scroll);
        if (inscribed && spell != null) {
            tooltip.add(Component.translatable("mysticarts.scroll.inscribed", spell.title(), recordedRank(scroll))
                    .withStyle(ChatFormatting.GOLD));
        } else if (!inscribed) {
            if (spell != null) tooltip.add(spell.title().copy().withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("mysticarts.scroll.controls").withStyle(ChatFormatting.GRAY));
        }
    }

    private static Spell selected(ItemStack scroll) {
        if (!scroll.hasTag()) return null;
        String key = scroll.getTag().getString(SPELL);
        for (Spell spell : SPELLS) {
            if (spell.id.equals(key)) return spell;
        }
        return null;
    }

    private static int recordedRank(ItemStack scroll) {
        return Mth.clamp(scroll.getTag().getInt(RANK), 1, StrangeProgress.MAX_RANK);
    }
}

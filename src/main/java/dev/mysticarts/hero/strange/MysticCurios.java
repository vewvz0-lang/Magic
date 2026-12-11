package dev.mysticarts.hero.strange;

import dev.doomarts.DoomContent;
import dev.mysticarts.MysticArts;
import dev.mysticarts.item.GrimoireItem;
import dev.mysticarts.item.UniqueGrimoires;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class MysticCurios {
    public static final String BOOK_SLOT = "mysticarts_grimoire";
    public static final String RING_SLOT = "ring";
    public static final String NECKLACE_SLOT = "necklace";
    private static final TagKey<Item> GRIMOIRES = TagKey.create(Registries.ITEM, MysticArts.id("grimoires"));

    static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            var grimoire = new GrimoireSlot();
            CuriosApi.registerCurio(StrangeContent.VISHANTI.get(), grimoire);
            CuriosApi.registerCurio(StrangeContent.DARKHOLD.get(), grimoire);
            CuriosApi.registerCurio(DoomContent.VISHANTI.get(), grimoire);
            CuriosApi.registerCurio(DoomContent.DARKHOLD.get(), grimoire);
            CuriosApi.registerCurio(StrangeContent.EYE.get(), new ICurioItem() {
                @Override public boolean canEquip(SlotContext slot, ItemStack stack) {
                    return NECKLACE_SLOT.equals(slot.identifier()) && !slot.cosmetic();
                }
            });
            CuriosApi.registerCurio(StrangeContent.SLING_RING.get(), new ICurioItem() {
                @Override
                public boolean canEquip(SlotContext slot, ItemStack stack) {
                    return RING_SLOT.equals(slot.identifier());
                }
            });
        });
    }

    static void enforceBookLimit(ServerPlayer player) {
        var offhand = player.getOffhandItem();
        if (!offhand.is(GRIMOIRES)) return;
        CuriosApi.getCuriosInventory(player).resolve()
                .flatMap(inventory -> inventory.getStacksHandler(BOOK_SLOT)).ifPresent(slot -> {
                    var stacks = slot.getStacks();
                    if (stacks.getSlots() == 0) return;
                    if (!stacks.getStackInSlot(0).is(GRIMOIRES)) return;

                    var spare = offhand.copy();
                    player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                    player.getInventory().add(spare);
                    if (!spare.isEmpty()) player.drop(spare, false);
                    StrangeEvents.tell(player, "one_book");
                });
    }

    public static boolean migrateLegacyOffhand(ServerPlayer player) {
        var offhand = player.getOffhandItem();
        if (!isBook(offhand, false) && !isBook(offhand, true)) return true;
        return CuriosApi.getCuriosInventory(player).resolve()
                .flatMap(inventory -> inventory.getStacksHandler(BOOK_SLOT))
                .map(slot -> {
                    var stacks = slot.getStacks();
                    if (stacks.getSlots() == 0) return false;
                    if (stacks.getStackInSlot(0).isEmpty()) {
                        stacks.setStackInSlot(0, offhand.copyWithCount(1));
                        player.setItemInHand(InteractionHand.OFF_HAND, offhand.copyWithCount(offhand.getCount() - 1));
                        StrangeEvents.tell(player, "book_migrated");
                    }
                    enforceBookLimit(player);
                    return true;
                }).orElse(false);
    }

    public static boolean isBook(ItemStack stack, boolean dark) {
        return dark ? stack.is(StrangeContent.DARKHOLD.get()) || stack.is(DoomContent.DARKHOLD.get())
                : stack.is(StrangeContent.VISHANTI.get()) || stack.is(DoomContent.VISHANTI.get());
    }

    public static boolean wearsBook(LivingEntity entity, boolean dark) {
        return equippedBook(entity) == (dark ? GrimoireItem.Kind.DARKHOLD : GrimoireItem.Kind.VISHANTI);
    }

    public static GrimoireItem.Kind equippedBook(LivingEntity entity) {
        var equipped = CuriosApi.getCuriosInventory(entity).resolve()
                .flatMap(inventory -> inventory.findCurio(BOOK_SLOT, 0)).orElse(null);
        if (equipped == null) return null;
        var kind = GrimoireItem.kind(equipped.stack());
        if (kind != null && entity instanceof ServerPlayer player
                && !UniqueGrimoires.authorize(player.serverLevel(), equipped.stack())) return null;
        return kind;
    }

    static void reconcileUniqueBooks(ServerPlayer player) {
        var slot = CuriosApi.getCuriosInventory(player).resolve()
                .flatMap(inventory -> inventory.getStacksHandler(BOOK_SLOT)).orElse(null);
        boolean returned = false;
        if (slot != null && slot.getStacks().getSlots() > 0) {
            var stacks = slot.getStacks();
            var worn = stacks.getStackInSlot(0);
            if (GrimoireItem.kind(worn) != null && !UniqueGrimoires.authorize(player.serverLevel(), worn)) {
                var faded = UniqueGrimoires.fadedBook(worn);
                stacks.setStackInSlot(0, ItemStack.EMPTY);
                if (!player.addItem(faded)) player.drop(faded, false);
                returned = true;
            }
        }
        if (UniqueGrimoires.cleanInventory(player) || returned) StrangeEvents.tell(player, "grimoire_faded");
    }

    public static boolean wearsSlingRing(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity)
                .map(inventory -> inventory.findCurios(RING_SLOT).stream()
                        .anyMatch(curio -> curio.stack().is(StrangeContent.SLING_RING.get())))
                .orElse(false);
    }

    public static boolean wearsEye(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).map(inventory -> inventory.findCurios(NECKLACE_SLOT)
                .stream().anyMatch(curio -> curio.stack().is(StrangeContent.EYE.get()))).orElse(false);
    }

    static boolean unequipSchool(ServerPlayer player, Spell.School school) {
        return CuriosApi.getCuriosInventory(player).map(inventory -> {
            var matches = school == Spell.School.AGAMOTTO ? inventory.findCurios(NECKLACE_SLOT)
                    : inventory.findCurio(BOOK_SLOT, 0).stream().toList();
            boolean changed = false;
            for (var match : matches) {
                var context = match.slotContext();
                if (context.cosmetic()) continue;
                var stack = match.stack();
                boolean grantsSchool = switch (school) {
                    case AGAMOTTO -> stack.is(StrangeContent.EYE.get());
                    case DARKHOLD -> isBook(stack, true);
                    case VISHANTI -> isBook(stack, false);
                    case ORDINARY -> false;
                };
                if (!grantsSchool) continue;
                var recovered = stack.copy();
                inventory.setEquippedCurio(context.identifier(), context.index(), ItemStack.EMPTY);
                player.getInventory().add(recovered);
                if (!recovered.isEmpty()) player.drop(recovered, false);
                changed = true;
            }
            return changed;
        }).orElse(false);
    }

    private static final class GrimoireSlot implements ICurioItem {
        @Override
        public boolean canEquip(SlotContext slot, ItemStack stack) {
            return BOOK_SLOT.equals(slot.identifier()) && slot.index() == 0 && !slot.cosmetic()
                    && !slot.entity().getOffhandItem().is(GRIMOIRES);
        }
    }
}

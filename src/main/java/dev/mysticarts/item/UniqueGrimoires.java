package dev.mysticarts.item;

import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.StrangeContent;
import dev.mysticarts.item.GrimoireItem.Kind;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MysticArts.ID)
public final class UniqueGrimoires extends SavedData {
    private static final String FILE = "mysticarts_grimoires";
    private static final String SEAL = "MysticArtsGrimoire";
    private final Map<Kind, UUID> issued = new EnumMap<>(Kind.class);

    private static UniqueGrimoires levelData(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(UniqueGrimoires::load, UniqueGrimoires::new, FILE);
    }

    private static UniqueGrimoires load(CompoundTag tag) {
        var data = new UniqueGrimoires();
        for (Kind kind : Kind.values()) {
            if (tag.hasUUID(kind.name())) data.issued.put(kind, tag.getUUID(kind.name()));
        }
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag) {
        issued.forEach((kind, id) -> tag.putUUID(kind.name(), id));
        return tag;
    }

    private void issue(Kind kind, ItemStack stack) {
        UUID id = UUID.randomUUID();
        issued.put(kind, id);
        stack.getOrCreateTag().putUUID(SEAL, id);
        setDirty();
    }

    public static boolean authorize(ServerLevel level, ItemStack stack) {
        Kind kind = GrimoireItem.kind(stack);
        if (kind == null) return false;
        var data = levelData(level);
        UUID id = data.issued.get(kind);
        if (id != null) return matches(stack, id);
        if (stack.getTag() != null && stack.getTag().hasUUID(SEAL)) return false;
        // Upgrade the first surviving, unsealed book presented in an old world.
        data.issue(kind, stack);
        return true;
    }

    private static boolean matches(ItemStack stack, UUID id) {
        var tag = stack.getTag();
        return tag != null && tag.hasUUID(SEAL) && id.equals(tag.getUUID(SEAL));
    }

    private static boolean redundant(ServerLevel level, ItemStack stack) {
        Kind kind = GrimoireItem.kind(stack);
        if (kind == null) return false;
        UUID id = levelData(level).issued.get(kind);
        return id != null && !matches(stack, id);
    }

    public static ItemStack fadedBook(ItemStack stack) {
        ItemStack faded = new ItemStack(Items.BOOK, stack.getCount());
        if (stack.hasCustomHoverName()) faded.setHoverName(stack.getHoverName());
        return faded;
    }

    public static boolean cleanInventory(ServerPlayer player) {
        var inventory = player.getInventory();
        boolean changed = false;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (redundant(player.serverLevel(), stack)) {
                inventory.setItem(i, fadedBook(stack));
                changed = true;
            }
        }
        return changed;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void dropFromBoss(LivingDropsEvent event) {
        var boss = event.getEntity();
        if (!(boss.level() instanceof ServerLevel level) || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) return;
        Kind kind;
        if (boss.getType() == EntityType.WITHER) kind = Kind.DARKHOLD;
        else if (boss.getType() == EntityType.WARDEN) kind = Kind.VISHANTI;
        else return;
        var data = levelData(level);
        if (data.issued.containsKey(kind)) return;
        var stack = new ItemStack((kind == Kind.DARKHOLD ? StrangeContent.DARKHOLD : StrangeContent.VISHANTI).get());
        data.issue(kind, stack);
        event.getDrops().add(drop(level, boss.position().add(0, .55, 0), stack));
    }

    private static ItemEntity drop(ServerLevel level, Vec3 position, ItemStack stack) {
        var entity = new ItemEntity(level, position.x, position.y, position.z, stack);
        entity.setDefaultPickUpDelay();
        entity.setUnlimitedLifetime();
        entity.setInvulnerable(true);
        return entity;
    }

    static boolean protectDroppedBook(ItemEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return false;
        var stack = entity.getItem();
        if (redundant(level, stack)) {
            entity.setItem(fadedBook(stack));
            entity.setInvulnerable(false);
            return false;
        }
        entity.setUnlimitedLifetime();
        entity.setInvulnerable(true);
        if (entity.getY() >= level.getMinBuildHeight() - 12) return false;
        var overworld = level.getServer().overworld();
        var spawn = overworld.getSharedSpawnPos();
        int y = Math.max(spawn.getY(), overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ()));
        var destination = drop(overworld, new Vec3(spawn.getX() + .5, y + .5, spawn.getZ() + .5), stack.copy());
        if (!overworld.addFreshEntity(destination)) return false;
        entity.discard();
        return true;
    }
}

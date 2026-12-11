package dev.doomarts;

import dev.mysticarts.item.GrimoireItem;
import dev.mysticarts.item.RitualKeyItem;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.mojang.serialization.Codec;

public final class DoomContent {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, DoomArts.NAMESPACE);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, DoomArts.NAMESPACE);
    private static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, DoomArts.NAMESPACE);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DoomArts.NAMESPACE);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, DoomArts.NAMESPACE);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, DoomArts.NAMESPACE);
    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, DoomArts.NAMESPACE);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, DoomArts.NAMESPACE);
    private static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, DoomArts.NAMESPACE);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB, DoomArts.NAMESPACE);

    public static final RegistryObject<Block> ORE = block("latverian_ore", () -> new Block(
            BlockBehaviour.Properties.copy(Blocks.NETHER_QUARTZ_ORE).strength(4.5f, 6)
                    .requiresCorrectToolForDrops().lightLevel(state -> 5)));
    public static final RegistryObject<Block> METAL = block("latverian_block", () -> new Block(
            BlockBehaviour.Properties.copy(Blocks.NETHERITE_BLOCK).strength(8, 12)));
    public static final RegistryObject<Block> ALTAR = block("altar", () -> new LatverianAltar(false));
    public static final RegistryObject<Block> PEDESTAL = block("pedestal", () -> new LatverianAltar(true));
    public static final RegistryObject<BlockEntityType<LatverianAltar.Offering>> OFFERING = TILES.register("offering", () ->
            BlockEntityType.Builder.of(LatverianAltar.Offering::new, ALTAR.get(), PEDESTAL.get()).build(null));

    public static final RegistryObject<Item> INGOT = item("latverian_ingot", 64);
    public static final RegistryObject<Item> RUNE = item("latverian_rune", 16);
    public static final RegistryObject<Item> MASK = ITEMS.register("iron_mask", () ->
            new RitualKeyItem(new Item.Properties().stacksTo(1).fireResistant(), "block.doomarts.altar"));
    public static final RegistryObject<Item> TEMPLATE = item("latverian_template", 64);
    public static final RegistryObject<Item> PLATE = item("latverian_plate", 64);
    public static final RegistryObject<Item> BINDING = item("vishanti_binding", 16);
    public static final RegistryObject<Item> VISHANTI = ITEMS.register("vishanti", () ->
            new GrimoireItem(new Item.Properties(), GrimoireItem.Kind.VISHANTI));
    public static final RegistryObject<Item> DARKHOLD = ITEMS.register("darkhold", () ->
            new GrimoireItem(new Item.Properties(), GrimoireItem.Kind.DARKHOLD));
    public static final RegistryObject<EntityType<DoomBolt>> BOLT = ENTITIES.register("green_bolt", () ->
            EntityType.Builder.<DoomBolt>of(DoomBolt::new, MobCategory.MISC).sized(.38f, .38f)
                    .clientTrackingRange(5).updateInterval(2).build("doomarts:green_bolt"));
    public static final RegistryObject<MobEffect> HELLFIRE = EFFECTS.register("hellfire",
            () -> new DoomEffects.Hellfire());
    public static final RegistryObject<SimpleParticleType> SPARK = PARTICLES.register("latverian_ember",
            () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> SHARD = PARTICLES.register("latverian_shard",
            () -> new SimpleParticleType(false));
    public static final RegistryObject<Feature<?>> VEIN = FEATURES.register("latverian_vein", LatverianVein::new);
    public static final RegistryObject<Codec<ChestLoot>> CHEST_LOOT = LOOT.register("chest_loot", () -> ChestLoot.CODEC);
    public static final RegistryObject<SoundEvent> SERVO = sound("servo");
    public static final RegistryObject<SoundEvent> SHOT = sound("green_shot");
    public static final RegistryObject<SoundEvent> LASER = sound("green_laser");
    public static final RegistryObject<SoundEvent> RUNE_CHIME = sound("rune_chime");
    public static final RegistryObject<SoundEvent> MAGIC = sound("magic_hum");
    public static final RegistryObject<SoundEvent> DARK = sound("dark_echo");
    public static final RegistryObject<SoundEvent> REVERB = sound("reverb");

    static {
        TABS.register("doom", () -> CreativeModeTab.builder().icon(() -> new net.minecraft.world.item.ItemStack(MASK.get()))
                .title(Component.translatable("itemGroup.doomarts.doom"))
                .displayItems((parameters, output) -> ITEMS.getEntries().stream()
                        .filter(entry -> entry != VISHANTI && entry != DARKHOLD && entry != BINDING
                                && entry != TEMPLATE && entry != PLATE)
                        .forEach(entry -> output.accept(entry.get())))
                .build());
    }

    private DoomContent() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TILES.register(bus);
        ENTITIES.register(bus);
        EFFECTS.register(bus);
        FEATURES.register(bus);
        LOOT.register(bus);
        SOUNDS.register(bus);
        PARTICLES.register(bus);
        TABS.register(bus);
    }

    private static RegistryObject<Block> block(String name, java.util.function.Supplier<Block> block) {
        var result = BLOCKS.register(name, block);
        ITEMS.register(name, () -> new BlockItem(result.get(), new Item.Properties().fireResistant()));
        return result;
    }

    private static RegistryObject<Item> item(String name, int stackSize) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(stackSize).fireResistant()));
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(DoomArts.id(name)));
    }
}

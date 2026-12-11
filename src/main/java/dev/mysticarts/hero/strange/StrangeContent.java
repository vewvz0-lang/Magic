package dev.mysticarts.hero.strange;

import dev.mysticarts.MysticArts;
import dev.mysticarts.item.GrimoireItem;
import dev.mysticarts.item.RitualKeyItem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class StrangeContent {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MysticArts.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MysticArts.ID);
    private static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MysticArts.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MysticArts.ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, MysticArts.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MysticArts.ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, MysticArts.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MysticArts.ID);

    public static final RegistryObject<Item> RUNE_VISHANTI = item("rune_vishanti", 16, Rarity.UNCOMMON);
    public static final RegistryObject<Item> RUNE_AGAMOTTO = item("rune_agamotto", 16, Rarity.UNCOMMON);
    public static final RegistryObject<Item> RUNE_CYTTORAK = item("rune_cyttorak", 16, Rarity.UNCOMMON);
    public static final RegistryObject<Item> RUNE_DARKHOLD = item("rune_darkhold", 16, Rarity.RARE);

    public static final RegistryObject<Item> VISHANTI = ITEMS.register("book_vishanti", () ->
            new GrimoireItem(new Item.Properties().rarity(Rarity.EPIC), GrimoireItem.Kind.VISHANTI));
    public static final RegistryObject<Item> DARKHOLD = ITEMS.register("darkhold", () ->
            new GrimoireItem(new Item.Properties().rarity(Rarity.EPIC), GrimoireItem.Kind.DARKHOLD));
    public static final RegistryObject<Item> RENUNCIATION_SEAL = ITEMS.register("renunciation_seal", () ->
            new RitualKeyItem(new Item.Properties().stacksTo(1), "mysticarts.renunciation.altars"));
    public static final RegistryObject<Item> SLING_RING = item("sling_ring", 1, Rarity.RARE);
    public static final RegistryObject<Item> EYE = item("eye_of_agamotto", 1, Rarity.EPIC);
    public static final RegistryObject<Item> BLANK_SCROLL = ITEMS.register("blank_scroll", () -> new ArcaneScroll(false));
    public static final RegistryObject<Item> SPELL_SCROLL = ITEMS.register("spell_scroll", () -> new ArcaneScroll(true));
    public static final RegistryObject<Item> CLOAK = ITEMS.register("levitation_cloak",
            () -> new ArmorItem(new CloakMaterial(), ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Block> KAMAR_TAJ = vessel("kamar_taj_altar", RitualBlock.Kind.LIGHT);
    public static final RegistryObject<Block> DARK_ALTAR = vessel("dark_altar", RitualBlock.Kind.DARK);
    public static final RegistryObject<Block> PEDESTAL = vessel("rune_pedestal", RitualBlock.Kind.PEDESTAL);
    public static final RegistryObject<Block> DARK_PEDESTAL = vessel("dark_pedestal", RitualBlock.Kind.DARK_PEDESTAL);
    public static final RegistryObject<BlockEntityType<RitualVessel>> VESSEL = TILES.register("strange_vessel",
            () -> BlockEntityType.Builder.of(RitualVessel::new, KAMAR_TAJ.get(), DARK_ALTAR.get(), PEDESTAL.get(), DARK_PEDESTAL.get()).build(null));

    public static final RegistryObject<EntityType<ArcaneEcho>> ECHO = ENTITIES.register("strange_echo",
            () -> EntityType.Builder.of(ArcaneEcho::new, MobCategory.MISC).sized(.60f, 1.86f)
                    .clientTrackingRange(8).updateInterval(3).build(MysticArts.id("strange_echo").toString()));
    public static final RegistryObject<MobEffect> DARK_FORM = EFFECTS.register("dark_form",
            () -> new MysticEffect(MobEffectCategory.BENEFICIAL, 0xff2d55)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE, "44823dab-ab39-4711-8ed1-b1fe34e458fc", 7.5,
                            AttributeModifier.Operation.ADDITION));
    public static final RegistryObject<MobEffect> PROJECTION = EFFECTS.register("astral_projection",
            () -> new MysticEffect(MobEffectCategory.NEUTRAL, 0xffe08a));
    public static final RegistryObject<MobEffect> VISHANTI_STRENGTH = EFFECTS.register("vishanti_strength",
            () -> new MysticEffect(MobEffectCategory.BENEFICIAL, 0xebc86a)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE, "df0cb005-5604-4920-9163-f1be5acc9f79", 3,
                            AttributeModifier.Operation.ADDITION));

    public static final RegistryObject<SimpleParticleType> VISHANTI_SPARK =
            PARTICLES.register("vishanti_spark", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> DARKHOLD_SPARK =
            PARTICLES.register("darkhold_spark", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> PORTAL_SPARK =
            PARTICLES.register("portal_spark", () -> new SimpleParticleType(false));

    public static final RegistryObject<SoundEvent> AWAKEN = sound("ritual_awaken");
    public static final RegistryObject<SoundEvent> SOCKET = sound("rune_socket");
    public static final RegistryObject<SoundEvent> CAST = sound("light_cast");
    public static final RegistryObject<SoundEvent> GUARD = sound("mandala_guard");
    public static final RegistryObject<SoundEvent> PORTAL = sound("portal_open");
    public static final RegistryObject<SoundEvent> RESONANCE = sound("portal_resonance");
    public static final RegistryObject<SoundEvent> HEAL = sound("healing_circle");
    public static final RegistryObject<SoundEvent> TIME = sound("time_fold");
    public static final RegistryObject<SoundEvent> DARK = sound("dark_cast");
    public static final RegistryObject<SoundEvent> WHISPER = sound("dark_whisper");
    public static final RegistryObject<SoundEvent> CLOTH = sound("cloak_wing");

    private static final List<RegistryObject<Item>> RUNES = List.of(RUNE_VISHANTI, RUNE_AGAMOTTO, RUNE_CYTTORAK, RUNE_DARKHOLD);

    static {
        TABS.register("strange", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.mysticarts.strange")).icon(() -> VISHANTI.get().getDefaultInstance())
                .displayItems((parameters, output) -> {
                    ITEMS.getEntries().stream().filter(item -> item != SPELL_SCROLL && item != VISHANTI && item != DARKHOLD)
                            .forEach(item -> output.accept(item.get()));
                    for (Spell spell : ArcaneScroll.SPELLS) output.accept(ArcaneScroll.inscribed(spell, 1));
                }).build());
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(MysticCurios::setup);
        TILES.register(bus);
        ENTITIES.register(bus);
        PARTICLES.register(bus);
        SOUNDS.register(bus);
        EFFECTS.register(bus);
        TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(ECHO.get(), ArcaneEcho.attributes().build()));
    }

    static boolean isRune(ItemStack stack) { return RUNES.stream().anyMatch(rune -> stack.is(rune.get())); }

    private static RegistryObject<Item> item(String name, int stack, Rarity rarity) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(stack).rarity(rarity)));
    }

    private static RegistryObject<Block> vessel(String name, RitualBlock.Kind kind) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new RitualBlock(kind, BlockBehaviour.Properties.of()
                .strength(3.2f, kind.dark ? 75 : 16).sound(SoundType.DEEPSLATE)
                .lightLevel(state -> state.getValue(RitualBlock.LIT) ? (kind.dark ? 7 : 11) : 0)
                .noOcclusion().requiresCorrectToolForDrops()));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static RegistryObject<SoundEvent> sound(String key) {
        return SOUNDS.register(key, () -> SoundEvent.createVariableRangeEvent(MysticArts.id(key)));
    }

    public static void play(ServerLevel level, Vec3 at, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        level.playSound(null, BlockPos.containing(at), sound.get(), SoundSource.PLAYERS, volume, pitch);
    }

    private static final class MysticEffect extends MobEffect {
        MysticEffect(MobEffectCategory category, int color) { super(category, color); }
    }

    private static final class CloakMaterial implements ArmorMaterial {
        @Override public int getDurabilityForType(ArmorItem.Type type) { return 1008; }
        @Override public int getDefenseForType(ArmorItem.Type type) { return 12; }
        @Override public int getEnchantmentValue() { return 20; }
        @Override public SoundEvent getEquipSound() { return CLOTH.get(); }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(net.minecraft.world.item.Items.RED_WOOL); }
        @Override public String getName() { return MysticArts.ID + ":levitation_cloak"; }
        @Override public float getToughness() { return 3; }
        @Override public float getKnockbackResistance() { return .12f; }
    }
}

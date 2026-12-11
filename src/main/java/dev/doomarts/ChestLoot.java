package dev.doomarts;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.ForgeRegistries;

public final class ChestLoot extends LootModifier {
    public static final Codec<ChestLoot> CODEC = RecordCodecBuilder.create(builder -> codecStart(builder).and(
            builder.group(ResourceLocation.CODEC.fieldOf("item").forGetter(value -> value.item),
                    Codec.intRange(1, 64).fieldOf("min").forGetter(value -> value.min),
                    Codec.intRange(1, 64).fieldOf("max").forGetter(value -> value.max))
    ).apply(builder, ChestLoot::new));

    private final ResourceLocation item;
    private final int min;
    private final int max;

    private ChestLoot(LootItemCondition[] conditions, ResourceLocation item, int min, int max) {
        super(conditions);
        this.item = item;
        this.min = min;
        this.max = Math.max(min, max);
    }

    @Override protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Item result = ForgeRegistries.ITEMS.getValue(item);
        if (result != null) loot.add(new ItemStack(result, context.getRandom().nextIntBetweenInclusive(min, max)));
        return loot;
    }

    @Override public Codec<? extends IGlobalLootModifier> codec() { return CODEC; }
}

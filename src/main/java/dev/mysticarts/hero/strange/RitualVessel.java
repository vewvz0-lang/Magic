package dev.mysticarts.hero.strange;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class RitualVessel extends BlockEntity {
    private ItemStack offering = ItemStack.EMPTY;

    public RitualVessel(BlockPos pos, BlockState state) { super(StrangeContent.VESSEL.get(), pos, state); }
    public ItemStack offering() { return offering; }

    void place(ItemStack stack) {
        offering = stack;
        setChanged();
        if (level != null) {
            var old = getBlockState();
            var updated = old.setValue(RitualBlock.LIT, !offering.isEmpty());
            if (updated != old) level.setBlock(worldPosition, updated, 3);
            level.sendBlockUpdated(worldPosition, old, updated, 3);
        }
    }

    ItemStack take() {
        ItemStack stack = offering;
        place(ItemStack.EMPTY);
        return stack;
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        offering = ItemStack.of(tag.getCompound("Offering"));
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!offering.isEmpty()) tag.put("Offering", offering.save(new CompoundTag()));
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}

package dev.doomarts;

import dev.mysticarts.hero.HeroRenunciation;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class LatverianAltar extends BaseEntityBlock {
    public static final BooleanProperty SOCKETED = BooleanProperty.create("socketed");
    private static final VoxelShape SHRINE = Shapes.or(
            box(0, 0, 0, 16, 3, 16), box(2, 3, 2, 14, 10, 14), box(0, 10, 0, 16, 14, 16));
    private static final VoxelShape STAND = Shapes.or(
            box(2, 0, 2, 14, 3, 14), box(5, 3, 5, 11, 10, 11), box(3, 10, 3, 13, 12, 13));
    private final boolean pedestal;

    LatverianAltar(boolean pedestal) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(5, 9)
                .requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(SOCKETED) ? 8 : 0));
        this.pedestal = pedestal;
        registerDefaultState(stateDefinition.any().setValue(SOCKETED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SOCKETED);
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return pedestal ? STAND : SHRINE;
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Offering(pos, state); }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                           InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof Offering vessel)) {
            return InteractionResult.PASS;
        }
        if (HeroRenunciation.useAltar(player, hand, state)) return InteractionResult.sidedSuccess(level.isClientSide);
        ItemStack held = player.getItemInHand(hand);
        if (vessel.item().isEmpty()) {
            if (!held.is(pedestal ? DoomContent.RUNE.get() : DoomContent.MASK.get())) return InteractionResult.PASS;
            if (player instanceof ServerPlayer server) {
                vessel.setOffering(held.copyWithCount(1));
                if (!server.getAbilities().instabuild) held.shrink(1);
                DoomFx.sound(server, pos.getCenter(), DoomContent.RUNE_CHIME.get(), .68f, 1.1f);
            }
        } else if (held.isEmpty() && (pedestal || player.isShiftKeyDown())) {
            if (player instanceof ServerPlayer server) {
                ItemStack stack = vessel.item();
                vessel.setOffering(ItemStack.EMPTY);
                if (!server.addItem(stack)) server.drop(stack, false);
            }
        } else if (!pedestal && player instanceof ServerPlayer server) {
            activate(server, vessel);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void activate(ServerPlayer caster, Offering center) {
        var progress = DoomProgress.of(caster);
        if (progress.boundToStrange()) {
            DoomProgress.message(caster, "other_magic");
            return;
        }
        if (progress.initiated()) {
            DoomProgress.message(caster, "ritual_known");
            return;
        }
        var world = caster.serverLevel();
        var runes = new ArrayList<Offering>(4);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pos = center.getBlockPos().relative(side, 2);
            if (!world.hasChunkAt(pos) || !world.getBlockState(pos).is(DoomContent.PEDESTAL.get())
                    || !(world.getBlockEntity(pos) instanceof Offering rune) || !rune.item().is(DoomContent.RUNE.get())) {
                DoomProgress.message(caster, "ritual_layout");
                return;
            }
            runes.add(rune);
        }
        if (!progress.grant()) {
            DoomProgress.message(caster, "power_missing");
            return;
        }
        runes.forEach(rune -> rune.setOffering(ItemStack.EMPTY));
        center.setOffering(ItemStack.EMPTY);
        DoomFx.aura(caster, center.getBlockPos().getCenter().add(0, .52, 0), 3.4f, 70);
        DoomFx.burst(world, center.getBlockPos().getCenter().add(0, .5, 0), 1.9f);
        DoomFx.sound(caster, center.getBlockPos().getCenter(), DoomContent.MAGIC.get(), 1, .72f);
        DoomProgress.message(caster, "ritual_success");
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!replacement.is(state.getBlock()) && level.getBlockEntity(pos) instanceof Offering vessel
                && !vessel.item().isEmpty() && !level.isClientSide) {
            Containers.dropItemStack(level, pos.getX() + .5, pos.getY() + .8, pos.getZ() + .5, vessel.item());
        }
        super.onRemove(state, level, pos, replacement, moving);
    }

    public static final class Offering extends BlockEntity {
        private ItemStack offering = ItemStack.EMPTY;
        Offering(BlockPos pos, BlockState state) { super(DoomContent.OFFERING.get(), pos, state); }
        public ItemStack item() { return offering; }

        void setOffering(ItemStack stack) {
            offering = stack;
            setChanged();
            if (level == null || level.isClientSide) return;
            var before = getBlockState();
            var after = before.setValue(SOCKETED, !stack.isEmpty());
            level.setBlock(worldPosition, after, Block.UPDATE_ALL);
            level.sendBlockUpdated(worldPosition, before, after, Block.UPDATE_CLIENTS);
        }

        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.put("Offering", offering.save(new CompoundTag()));
        }

        @Override public void load(CompoundTag tag) {
            super.load(tag);
            offering = ItemStack.of(tag.getCompound("Offering"));
        }

        @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}

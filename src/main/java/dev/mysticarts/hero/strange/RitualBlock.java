package dev.mysticarts.hero.strange;

import dev.mysticarts.hero.HeroRenunciation;
import dev.mysticarts.item.UniqueGrimoires;
import dev.mysticarts.network.ArtsNetwork;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.threetag.palladium.power.PowerManager;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class RitualBlock extends BaseEntityBlock {
    public enum Kind {
        LIGHT(false, false), DARK(true, false), PEDESTAL(false, true), DARK_PEDESTAL(true, true);
        public final boolean dark, pedestal;

        Kind(boolean dark, boolean pedestal) {
            this.dark = dark;
            this.pedestal = pedestal;
        }
    }

    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    public static final int RITUAL_RADIUS = 2;
    private static final VoxelShape ALTAR_SHAPE = Shapes.or(
            box(1, 0, 1, 15, 3, 15), box(3, 3, 3, 13, 10, 13), box(0, 10, 0, 16, 14, 16));
    private static final VoxelShape PEDESTAL_SHAPE = Shapes.or(
            box(3, 0, 3, 13, 2, 13), box(5, 2, 5, 11, 9, 11), box(2, 9, 2, 14, 12, 14));
    public final Kind kind;

    RitualBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new RitualVessel(pos, state); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind.pedestal ? PEDESTAL_SHAPE : ALTAR_SHAPE;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof RitualVessel vessel)) {
            return InteractionResult.PASS;
        }
        if (HeroRenunciation.useAltar(player, hand, state)) return InteractionResult.sidedSuccess(level.isClientSide);
        ItemStack held = player.getItemInHand(hand);
        if (vessel.offering().isEmpty()) {
            if (!accepts(held)) return InteractionResult.PASS;
            if (player instanceof ServerPlayer server) {
                if (!kind.pedestal && !UniqueGrimoires.authorize(server.serverLevel(), held)) {
                    StrangeEvents.tell(server, "grimoire_faded");
                    return InteractionResult.CONSUME;
                }
                vessel.place(held.copyWithCount(1));
                if (!kind.pedestal || !player.getAbilities().instabuild) held.shrink(1);
                StrangeContent.play(server.serverLevel(), pos.getCenter(), StrangeContent.SOCKET, .55f, 1f);
            }
        } else if (player instanceof ServerPlayer server) {
            if ((kind.pedestal && held.isEmpty()) || (player.isShiftKeyDown() && held.isEmpty())) {
                ItemStack offering = vessel.take();
                if (!player.addItem(offering)) player.drop(offering, false);
            } else if (!kind.pedestal) {
                activate(server, vessel);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private boolean accepts(ItemStack stack) {
        if (kind.pedestal) return StrangeContent.isRune(stack);
        return MysticCurios.isBook(stack, kind.dark);
    }

    private void activate(ServerPlayer player, RitualVessel center) {
        if (StrangeProgress.boundOnlyToDoom(player)) {
            StrangeEvents.tell(player, "other_magic");
            return;
        }
        var progress = StrangeProgress.of(player);
        if (kind.dark && !progress.initiated()) {
            StrangeEvents.tell(player, "light_first");
            return;
        }
        if (kind.dark ? progress.dark() : progress.initiated()) {
            StrangeEvents.tell(player, "ritual_known");
            return;
        }
        var level = player.serverLevel();
        if (!MysticCurios.isBook(center.offering(), kind.dark) || !UniqueGrimoires.authorize(level, center.offering())) {
            StrangeEvents.tell(player, "grimoire_faded");
            return;
        }
        var pedestalType = kind.dark ? StrangeContent.DARK_PEDESTAL.get() : StrangeContent.PEDESTAL.get();
        var vessels = new ArrayList<RitualVessel>();
        var runes = new HashSet<Item>();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            var pos = center.getBlockPos().relative(direction, RITUAL_RADIUS);
            if (!level.getBlockState(pos).is(pedestalType)
                    || !(level.getBlockEntity(pos) instanceof RitualVessel pedestal)
                    || pedestal.offering().isEmpty()) {
                StrangeEvents.tell(player, "ritual_layout");
                return;
            }
            runes.add(pedestal.offering().getItem());
            vessels.add(pedestal);
        }
        var darkRune = StrangeContent.RUNE_DARKHOLD.get();
        boolean valid = kind.dark ? runes.equals(java.util.Set.of(darkRune)) :
                runes.containsAll(List.of(StrangeContent.RUNE_VISHANTI.get(), StrangeContent.RUNE_AGAMOTTO.get(),
                        StrangeContent.RUNE_CYTTORAK.get(), darkRune));
        if (!valid) {
            StrangeEvents.tell(player, kind.dark ? "ritual_dark_runes" : "ritual_light_runes");
            return;
        }
        if (kind.dark && !progress.canSpend(StrangeProgress.DARK_RITUAL_COST)) return;
        var powerId = kind.dark ? Spell.DARKHOLD : Spell.ORDINARY;
        if (PowerManager.getInstance(level).getPower(powerId) == null) {
            StrangeEvents.tell(player, "power_missing");
            return;
        }
        int originalLevel = player.experienceLevel;
        if (kind.dark && !progress.spend(StrangeProgress.DARK_RITUAL_COST)) return;
        if (!progress.grant(kind.dark)) {
            if (kind.dark) {
                player.setExperienceLevels(originalLevel);
            }
            StrangeEvents.tell(player, "power_missing");
            return;
        }
        vessels.forEach(RitualVessel::take);
        StrangeFx.ritual(level, center.getBlockPos().getCenter().add(0, .62, 0), kind.dark);
        StrangeContent.play(level, center.getBlockPos().getCenter(),
                kind.dark ? StrangeContent.WHISPER : StrangeContent.AWAKEN, .95f, 1f);
        StrangeEvents.tell(player, kind.dark ? "dark_awaken" : "awaken");
        ArtsNetwork.sync(player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof RitualVessel vessel) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), vessel.offering());
        }
        super.onRemove(state, level, pos, next, moving);
    }
}

package dev.mysticarts.network;

import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.Spell;
import dev.mysticarts.hero.strange.Stat;
import dev.mysticarts.hero.strange.StrangeProgress;
import dev.mysticarts.hero.strange.StrangeSpells;
import dev.mysticarts.hero.strange.VishantiInscription;
import java.util.Arrays;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ArtsNetwork {
    private static final String PROTOCOL = "6";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            MysticArts.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static Consumer<Snapshot> clientReceiver = snapshot -> {};
    private static Consumer<InscriptionMenu> inscriptionReceiver = menu -> {};

    public static void register() {
        CHANNEL.messageBuilder(Snapshot.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Snapshot::write).decoder(Snapshot::read)
                .consumerMainThread((msg, ctx) -> clientReceiver.accept(msg)).add();
        CHANNEL.messageBuilder(PortalClose.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, out) -> {}).decoder(in -> new PortalClose())
                .consumerMainThread((msg, ctx) -> {
                    var sender = ctx.get().getSender();
                    if (sender != null && sender.isAlive() && !sender.isSpectator()) {
                        StrangeSpells.closePortal(sender);
                    }
                }).add();
        CHANNEL.messageBuilder(InscriptionMenu.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(InscriptionMenu::write).decoder(InscriptionMenu::read)
                .consumerMainThread((msg, ctx) -> inscriptionReceiver.accept(msg)).add();
        CHANNEL.messageBuilder(InscriptionChoice.class, 3, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, out) -> out.writeUUID(msg.token()).writeVarInt(msg.index()))
                .decoder(in -> new InscriptionChoice(in.readUUID(), in.readVarInt()))
                .consumerMainThread((msg, ctx) -> {
                    var sender = ctx.get().getSender();
                    if (sender != null) VishantiInscription.inscribe(sender, msg.token(), msg.index());
                }).add();
    }

    public static void receiveSnapshots(Consumer<Snapshot> receiver) { clientReceiver = receiver; }
    public static void requestPortalClose() {
        CHANNEL.sendToServer(new PortalClose());
    }

    public static void receiveInscriptions(Consumer<InscriptionMenu> receiver) { inscriptionReceiver = receiver; }

    public static void openInscription(ServerPlayer player, UUID token, ItemStack preview, int rank) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new InscriptionMenu(token, preview, rank));
    }

    public static void chooseInscription(UUID token, int index) {
        CHANNEL.sendToServer(new InscriptionChoice(token, index));
    }

    public static void sync(ServerPlayer player) {
        if (player.connection == null || player.isRemoved()) return;
        var progress = StrangeProgress.of(player);
        int[] spells = Arrays.stream(Spell.values()).mapToInt(progress::rank).toArray();
        int[] stats = Arrays.stream(Stat.values()).mapToInt(progress::rank).toArray();
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new Snapshot(progress.initiated(), progress.dark(), progress.spent(), progress.tier(), progress.energy(),
                        progress.maximum(), spells, stats));
    }

    public record Snapshot(boolean initiated, boolean dark, int spent, int tier, float energy, int maximum,
                           int[] spells, int[] stats) {
        public static final Snapshot EMPTY = new Snapshot(false, false, 0, 0, 0, 100,
                new int[Spell.values().length], new int[Stat.values().length]);

        void write(FriendlyByteBuf out) {
            out.writeBoolean(initiated);
            out.writeBoolean(dark);
            out.writeVarInt(spent);
            out.writeVarInt(tier);
            out.writeFloat(energy);
            out.writeVarInt(maximum);
            out.writeVarIntArray(spells);
            out.writeVarIntArray(stats);
        }

        static Snapshot read(FriendlyByteBuf in) {
            return new Snapshot(in.readBoolean(), in.readBoolean(), in.readVarInt(), in.readVarInt(), in.readFloat(),
                    in.readVarInt(),
                    in.readVarIntArray(Spell.values().length), in.readVarIntArray(Stat.values().length));
        }

        public int rank(Spell spell) { return spells[spell.ordinal()]; }
        public int rank(Stat stat) { return stats[stat.ordinal()]; }
    }

    private record PortalClose() {}
    private record InscriptionChoice(UUID token, int index) {}

    public record InscriptionMenu(UUID token, ItemStack preview, int rank) {
        void write(FriendlyByteBuf out) {
            out.writeUUID(token).writeItem(preview).writeVarInt(rank);
        }
        static InscriptionMenu read(FriendlyByteBuf in) {
            return new InscriptionMenu(in.readUUID(), in.readItem(), in.readVarInt());
        }
    }
}

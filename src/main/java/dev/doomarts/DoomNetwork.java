package dev.doomarts;

import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class DoomNetwork {
    private static final String VERSION = "5";
    private static final int ART_COUNT = Art.values().length;
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            DoomArts.id("control"), () -> VERSION, VERSION::equals, VERSION::equals);
    private static Consumer<Status> statusReceiver = msg -> {};
    private static Consumer<Fx> fxReceiver = msg -> {};

    private DoomNetwork() {}

    static void register() {
        CHANNEL.messageBuilder(Status.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Status::encode).decoder(Status::decode)
                .consumerMainThread((msg, ctx) -> statusReceiver.accept(msg)).add();
        CHANNEL.messageBuilder(Fx.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Fx::encode).decoder(Fx::decode)
                .consumerMainThread((msg, ctx) -> fxReceiver.accept(msg)).add();
        CHANNEL.messageBuilder(Cast.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, out) -> out.writeEnum(msg.art)).decoder(in -> new Cast(in.readEnum(Art.class)))
                .consumerMainThread((msg, ctx) -> {
                    ServerPlayer player = ctx.get().getSender();
                    if (player != null) DoomSpells.cast(player, msg.art, DoomSpells.Source.WHEEL);
                }).add();
        CHANNEL.messageBuilder(Flight.class, 3, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, out) -> out.writeBoolean(msg.ctrl).writeByte(msg.scroll))
                .decoder(in -> new Flight(in.readBoolean(), in.readByte()))
                .consumerMainThread((msg, ctx) -> {
                    ServerPlayer player = ctx.get().getSender();
                    if (player != null) DoomFlight.input(player, msg.ctrl, msg.scroll);
                }).add();
    }

    public static void client(Consumer<Status> status, Consumer<Fx> effects) {
        statusReceiver = status;
        fxReceiver = effects;
    }

    public static void select(Art art) { CHANNEL.sendToServer(new Cast(art)); }
    public static void flight(boolean ctrl, int scroll) { CHANNEL.sendToServer(new Flight(ctrl, scroll)); }

    static void sync(ServerPlayer player) {
        if (player.connection == null || player.isRemoved()) return;
        var progress = DoomProgress.of(player);
        var state = DoomSpells.current(player);
        Art[] arts = Art.values();
        int[] ranks = new int[arts.length];
        int[] cooldowns = new int[arts.length];
        long now = player.level().getGameTime();
        for (Art art : arts) {
            ranks[art.ordinal()] = progress.rank(art);
            cooldowns[art.ordinal()] = (int) Math.max(0, progress.ready(art) - now);
        }
        int held = state == null || state.held == null ? -1 : state.held.art().ordinal();
        boolean boost = DoomFlight.boosting(player, progress, state, now);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new Status(progress.initiated(), progress.energy(), progress.maximum(),
                        DoomFlight.step(progress), boost, held, ranks, cooldowns));
    }

    static void fx(ServerLevel level, Fx fx) {
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(fx.point.x, fx.point.y, fx.point.z,
                fx.shape == DoomFx.Shape.AURA ? 130 : 75, level.dimension())), fx);
    }

    private static void vector(FriendlyByteBuf out, Vec3 vec) {
        out.writeDouble(vec.x).writeDouble(vec.y).writeDouble(vec.z);
    }

    private static Vec3 vector(FriendlyByteBuf in) {
        return new Vec3(in.readDouble(), in.readDouble(), in.readDouble());
    }

    private record Cast(Art art) {}
    private record Flight(boolean ctrl, int scroll) {}

    public record Fx(DoomFx.Shape shape, int actor, Vec3 point, Vec3 vector, float radius, int tint, int ticks) {
        void encode(FriendlyByteBuf out) {
            out.writeEnum(shape).writeInt(actor);
            DoomNetwork.vector(out, point);
            DoomNetwork.vector(out, vector);
            out.writeFloat(radius).writeInt(tint);
            out.writeVarInt(ticks);
        }

        static Fx decode(FriendlyByteBuf in) {
            return new Fx(in.readEnum(DoomFx.Shape.class), in.readInt(), DoomNetwork.vector(in), DoomNetwork.vector(in),
                    in.readFloat(), in.readInt(), in.readVarInt());
        }
    }

    public record Status(boolean initiated, float energy, int maximum, int speed,
                         boolean boost, int held, int[] ranks, int[] cooldowns) {
        public static final Status EMPTY = new Status(false, 0, 100, 1, false, -1,
                new int[ART_COUNT], new int[ART_COUNT]);

        public int rank(Art art) { return ranks[art.ordinal()]; }
        public int cooldown(Art art) { return cooldowns[art.ordinal()]; }

        void encode(FriendlyByteBuf out) {
            out.writeBoolean(initiated).writeFloat(energy);
            out.writeVarInt(maximum).writeVarInt(speed);
            out.writeBoolean(boost);
            out.writeVarInt(held + 1);
            out.writeVarIntArray(ranks).writeVarIntArray(cooldowns);
        }

        static Status decode(FriendlyByteBuf in) {
            return new Status(in.readBoolean(), in.readFloat(), in.readVarInt(), in.readVarInt(),
                    in.readBoolean(), in.readVarInt() - 1, in.readVarIntArray(ART_COUNT),
                    in.readVarIntArray(ART_COUNT));
        }
    }
}

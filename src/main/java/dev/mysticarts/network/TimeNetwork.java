package dev.mysticarts.network;

import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.TimeStop;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class TimeNetwork {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            MysticArts.id("time"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private TimeNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(Snapshot.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Snapshot::write).decoder(Snapshot::read)
                .consumerMainThread((snapshot, context) -> TimeStop.receive(snapshot)).add();
    }

    public static void send(ServerLevel level, Snapshot snapshot) {
        CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), snapshot);
    }

    public record Origin(UUID owner, Vec3 pos) {}

    public record Snapshot(ResourceLocation dimension, List<Origin> origins) {
        public static final Snapshot EMPTY = new Snapshot(MysticArts.id("none"), List.of());

        void write(FriendlyByteBuf out) {
            out.writeResourceLocation(dimension);
            out.writeCollection(origins, (buffer, origin) -> {
                buffer.writeUUID(origin.owner());
                buffer.writeDouble(origin.pos().x);
                buffer.writeDouble(origin.pos().y);
                buffer.writeDouble(origin.pos().z);
            });
        }

        static Snapshot read(FriendlyByteBuf in) {
            return new Snapshot(in.readResourceLocation(), in.readList(buffer ->
                    new Origin(buffer.readUUID(), new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()))));
        }
    }
}

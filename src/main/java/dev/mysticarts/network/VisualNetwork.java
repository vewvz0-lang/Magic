package dev.mysticarts.network;

import dev.mysticarts.MysticArts;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class VisualNetwork {
    private static final String PROTOCOL = "3";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            MysticArts.id("visuals"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static Consumer<Pulse> receiver = pulse -> {};

    private VisualNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(Pulse.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Pulse::write).decoder(Pulse::read)
                .consumerMainThread((pulse, context) -> receiver.accept(pulse)).add();
    }

    public static void receive(Consumer<Pulse> handler) { receiver = handler; }

    public static void emit(ServerLevel level, Shape shape, Vec3 center, Vec3 direction,
                            double radius, Palette palette, int duration, int actor) {
        double range = shape == Shape.BEAM || shape == Shape.LASH ? 128 : 80;
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                center.x, center.y, center.z, range, level.dimension())),
                new Pulse(shape, center, direction, (float) radius, palette, duration, actor));
    }

    public enum Shape {
        DISK, BURST, WAVE, HELIX, BEAM, LASH, PORTAL, PORTAL_PREVIEW, PORTAL_CLOSE, SHIELD, FIELD, SHIELD_CLOSE
    }

    public enum Palette {
        ORDINARY(0xFFAB55, 0xFFE4A8), VISHANTI(0x65CAFF, 0xE4F8FF), DARKHOLD(0xFF2D55, 0xFF92B5),
        AGAMOTTO(0x47E399, 0xD6FFCE);

        public final int accent;
        public final int highlight;

        Palette(int accent, int highlight) {
            this.accent = accent;
            this.highlight = highlight;
        }
    }

    public record Pulse(Shape shape, Vec3 center, Vec3 direction, float radius, Palette palette, int duration, int actor) {
        private void write(FriendlyByteBuf out) {
            out.writeEnum(shape);
            writeVector(out, center);
            writeVector(out, direction);
            out.writeFloat(radius);
            out.writeEnum(palette);
            out.writeVarInt(duration);
            out.writeVarInt(actor);
        }

        private static Pulse read(FriendlyByteBuf in) {
            return new Pulse(in.readEnum(Shape.class), readVector(in), readVector(in),
                    in.readFloat(), in.readEnum(Palette.class), in.readVarInt(), in.readVarInt());
        }

        private static void writeVector(FriendlyByteBuf out, Vec3 value) {
            out.writeDouble(value.x);
            out.writeDouble(value.y);
            out.writeDouble(value.z);
        }

        private static Vec3 readVector(FriendlyByteBuf in) {
            return new Vec3(in.readDouble(), in.readDouble(), in.readDouble());
        }
    }
}

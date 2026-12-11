package dev.mysticarts.hero.strange;

import com.mojang.brigadier.CommandDispatcher;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

final class StrangeCommands {
    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mysticarts")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("maxspells")
                        .executes(context -> maxSpells(context.getSource(),
                                List.of(context.getSource().getPlayerOrException())))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(context -> maxSpells(context.getSource(),
                                        EntityArgument.getPlayers(context, "players"))))));
    }

    private static int maxSpells(CommandSourceStack source, Collection<ServerPlayer> targets) {
        int applied = 0;
        for (var player : targets) {
            if (StrangeProgress.boundOnlyToDoom(player)) {
                source.sendFailure(Component.translatable("mysticarts.message.other_magic"));
            } else if (StrangeProgress.of(player).maxSpells()) {
                source.sendSuccess(() -> Component.translatable("mysticarts.command.maxspells.success",
                        StrangeProgress.MAX_RANK, player.getDisplayName()), true);
                applied++;
            } else {
                source.sendFailure(Component.translatable("mysticarts.command.maxspells.failed", player.getDisplayName()));
            }
        }
        return applied;
    }
}

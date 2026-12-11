package dev.mysticarts.mixin;

import dev.doomarts.DoomArts;
import dev.mysticarts.hero.HeroRenunciation;
import dev.mysticarts.hero.strange.Spell;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.threetag.palladium.command.SuperpowerCommand;
import net.threetag.palladium.power.SuperpowerUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = SuperpowerCommand.class, remap = false)
public abstract class MysticSuperpowerRemove {
    @Redirect(method = "removeSuperpower(Lnet/minecraft/commands/CommandSourceStack;Ljava/util/Collection;Ljava/lang/String;)I",
            at = @At(value = "INVOKE", target = "Lnet/threetag/palladium/power/SuperpowerUtil;removeSuperpowersByIds(Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)I"))
    private static int mysticarts$removeCommandPower(LivingEntity entity, Predicate<ResourceLocation> filter) {
        int removed = SuperpowerUtil.removeSuperpowersByIds(entity, filter);
        if (!(entity instanceof ServerPlayer player)) return removed;

        if ((filter.test(Spell.ORDINARY) && HeroRenunciation.renounce(player, Spell.ORDINARY))
                || (filter.test(DoomArts.POWER) && HeroRenunciation.renounce(player, DoomArts.POWER))) {
            return Math.max(1, removed);
        }

        for (var branch : List.of(Spell.VISHANTI, Spell.DARKHOLD, Spell.AGAMOTTO)) {
            if (filter.test(branch) && HeroRenunciation.removeMagicBranch(player, branch)) {
                return Math.max(1, removed);
            }
        }
        return removed;
    }
}

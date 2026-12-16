package dev.gatocriativo.mixin;

import dev.gatocriativo.criativo.SessaoCriativa;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Flechas e tridentes cravados também ficam onde estão (um tridente pego no criativo se perderia). */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
	@Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
	private void gatocriativo$naoPegar(Player player, CallbackInfo ci) {
		if (player instanceof ServerPlayer sp && SessaoCriativa.ativa(sp)) {
			ci.cancel();
		}
	}
}

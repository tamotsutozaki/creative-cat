package dev.gatocriativo.mixin;

import dev.gatocriativo.criativo.SessaoCriativa;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nenhuma conquista (nem parte dela) é ganha no criativo do gato. */
@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin {
	@Shadow
	private ServerPlayer player;

	@Inject(method = "award", at = @At("HEAD"), cancellable = true)
	private void gatocriativo$semConquistas(AdvancementHolder conquista, String criterio, CallbackInfoReturnable<Boolean> cir) {
		if (SessaoCriativa.ativa(this.player)) {
			cir.setReturnValue(false);
		}
	}
}

package dev.gatocriativo.mixin;

import dev.gatocriativo.criativo.SessaoCriativa;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No criativo do gato não se pega item do chão (ele ficaria no inventário do criativo e sumiria no fim). */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
	@Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
	private void gatocriativo$naoPegar(Player player, CallbackInfo ci) {
		if (player instanceof ServerPlayer sp && SessaoCriativa.ativa(sp)) {
			ci.cancel();
		}
	}
}

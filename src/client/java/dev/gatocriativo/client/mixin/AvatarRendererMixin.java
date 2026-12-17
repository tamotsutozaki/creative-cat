package dev.gatocriativo.client.mixin;

import dev.gatocriativo.client.AuraDoCriativo;
import dev.gatocriativo.client.MascaraDoGato;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quem está no criativo do gato: ganha a máscara e fica aceso (luz cheia) mesmo no escuro. */
@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
		at = @At("TAIL"))
	private void gatocriativo$noCriativo(Avatar entidade, AvatarRenderState estado, float parcial, CallbackInfo ci) {
		boolean noCriativo = entidade instanceof Player player && AuraDoCriativo.emCriativo(player);
		estado.setData(MascaraDoGato.NO_CRIATIVO, noCriativo);
		if (noCriativo) {
			estado.lightCoords = LightCoordsUtil.FULL_BRIGHT;
		}
	}
}

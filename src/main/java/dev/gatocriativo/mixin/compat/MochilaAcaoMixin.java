package dev.gatocriativo.mixin.compat;

import dev.gatocriativo.criativo.Restricoes;
import dev.gatocriativo.criativo.SessaoCriativa;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Traveler's Backpack: tranca ações da mochila (abrir, trocar ferramenta, vestir) enquanto o criativo do gato estiver ligado, senão um bloco do criativo
 * iria parar na mochila (e ficaria no sobrevivência) ou uma ferramenta da mochila viria pro criativo (e sumiria).
 * Só vale se a mochila estiver instalada; se o mod mudar, o gato não quebra o jogo (require = 0).
 */
@Pseudo
@Mixin(targets = "com.tiviacz.travelersbackpack.network.ServerboundActionTagPacket")
public abstract class MochilaAcaoMixin {
	@Inject(method = "handle", at = @At("HEAD"), cancellable = true, require = 0)
	private static void gatocriativo$trancar(@Coerce Object pacote, ServerPlayNetworking.Context contexto, CallbackInfo ci) {
		if (SessaoCriativa.ativa(contexto.player())) {
			Restricoes.avisar(contexto.player(), "mochila");
			ci.cancel();
		}
	}
}

package dev.gatocriativo.mixin;

import dev.gatocriativo.criativo.Restricoes;
import dev.gatocriativo.criativo.SessaoCriativa;
import java.util.OptionalInt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	/** Nenhuma tela de baú, bancada, mochila ou máquina abre no criativo do gato (pega também as telas de mods). */
	@Inject(method = "openMenu", at = @At("HEAD"), cancellable = true)
	private void gatocriativo$semTelas(@Nullable MenuProvider provider, CallbackInfoReturnable<OptionalInt> cir) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		if (provider != null && SessaoCriativa.ativa(self)) {
			Restricoes.avisar(self, "abrir");
			cir.setReturnValue(OptionalInt.empty());
		}
	}

	/** O que é largado no criativo do gato (tecla Q, arrastar pra fora) some em vez de cair no chão. */
	@Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;",
		at = @At("HEAD"), cancellable = true)
	private void gatocriativo$semLargar(ItemStack item, boolean daMao, Prediction previsao, CallbackInfoReturnable<@Nullable ItemEntity> cir) {
		if (SessaoCriativa.ativa((ServerPlayer) (Object) this)) {
			cir.setReturnValue(null);
		}
	}
}

package dev.gatocriativo.mixin;

import dev.gatocriativo.criativo.Regras;
import dev.gatocriativo.criativo.Restricoes;
import dev.gatocriativo.criativo.SessaoCriativa;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O servidor decide o que entra no inventário do criativo do gato: menu do criativo e o "pegar bloco" (botão do meio). */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "handleSetCreativeModeSlot",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;hasInfiniteMaterials()Z"), cancellable = true)
	private void gatocriativo$filtrarMenuDoCriativo(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
		if (!SessaoCriativa.ativa(this.player)) {
			return;
		}
		int slot = packet.slotNum();
		ItemStack item = packet.itemStack();
		if (slot < 0) {
			ci.cancel(); // arrastar pra fora da tela = largar no chão: não vale
			return;
		}
		if (item.isEmpty()) {
			return;
		}
		ItemStack limpo = Regras.permitido(item) ? Regras.limpo(item) : ItemStack.EMPTY;
		if (limpo == item) {
			return;
		}
		ci.cancel();
		if (limpo.isEmpty()) {
			Restricoes.avisar(this.player, "item");
		} else if (slot >= 1 && slot <= 45 && limpo.getCount() <= limpo.getMaxStackSize()) {
			this.player.inventoryMenu.getSlot(slot).setByPlayer(limpo);
		}
		this.player.inventoryMenu.sendAllDataToRemote(); // o cliente volta a ver o que o servidor tem
	}

	@Inject(method = "tryPickItem", at = @At("HEAD"), cancellable = true)
	private void gatocriativo$filtrarPegarBloco(ItemStack item, CallbackInfo ci) {
		if (SessaoCriativa.ativa(this.player) && !Regras.permitido(item)) {
			Restricoes.avisar(this.player, "item");
			ci.cancel();
		}
	}

	@ModifyVariable(method = "tryPickItem", at = @At("HEAD"), argsOnly = true)
	private ItemStack gatocriativo$limparPegarBloco(ItemStack item) {
		return SessaoCriativa.ativa(this.player) ? Regras.limpo(item) : item;
	}
}

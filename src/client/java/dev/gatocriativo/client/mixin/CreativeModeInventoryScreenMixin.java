package dev.gatocriativo.client.mixin;

import dev.gatocriativo.criativo.Regras;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No criativo do gato, o menu (abas, busca, barras salvas) só mostra blocos de construção. O servidor confere de novo. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {
	@Shadow
	private static CreativeModeTab selectedTab;

	@Inject(method = {"selectTab", "refreshSearchResults", "refreshCurrentTabContents"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$ItemPickerMenu;scrollTo(F)V"))
	private void gatocriativo$esconderProibidos(CallbackInfo ci) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || !Regras.emSessao(player)) {
			return;
		}
		NonNullList<ItemStack> itens = ((CreativeModeInventoryScreen) (Object) this).getMenu().items;
		if (selectedTab.getType() == CreativeModeTab.Type.HOTBAR) {
			itens.replaceAll(item -> Regras.permitido(item) ? item : ItemStack.EMPTY); // barras salvas: mantém as posições
		} else {
			itens.removeIf(item -> !Regras.permitido(item));
		}
	}
}

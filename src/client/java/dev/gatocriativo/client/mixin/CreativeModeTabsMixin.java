package dev.gatocriativo.client.mixin;

import dev.gatocriativo.client.AbasDoCriativo;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** O jogo só remonta as abas quando muda permissão ou recurso; aqui também quando o criativo do gato liga ou desliga. */
@Mixin(CreativeModeTabs.class)
public abstract class CreativeModeTabsMixin {
	@Shadow
	private static CreativeModeTab.ItemDisplayParameters CACHED_PARAMETERS;

	@Unique
	private static int gatocriativo$estado = Integer.MIN_VALUE;

	@Inject(method = "tryRebuildTabContents", at = @At("HEAD"))
	private static void gatocriativo$remontarSeMudou(FeatureFlagSet recursos, boolean permissao, HolderLookup.Provider registros,
		CallbackInfoReturnable<Boolean> cir) {
		int agora = AbasDoCriativo.estado();
		if (agora != gatocriativo$estado) {
			gatocriativo$estado = agora;
			CACHED_PARAMETERS = null;
		}
	}
}

package dev.gatocriativo.client;

import dev.gatocriativo.rede.ConquistasDoMod;
import dev.gatocriativo.rede.EstadoContrato;
import dev.gatocriativo.registro.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import dev.gatocriativo.GatoCriativo;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class GatoCriativoClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRenderers.register(ModEntities.GATO, GatoRenderer::new);
		AbasDoCriativo.init();
		AuraDoCriativo.init();
		MascaraDoGato.init();
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, GatoCriativo.id("relogio_do_criativo"), RelogioDoCriativo::desenhar);
		// o servidor manda o estado do contrato: abre o pergaminho ou atualiza o que já está aberto
		ClientPlayNetworking.registerGlobalReceiver(EstadoContrato.TYPE, (estado, context) -> {
			var mc = context.client();
			if (mc.gui.screen() instanceof ContratoScreen tela) {
				tela.atualizar(estado);
			} else if (estado.abrir()) {
				mc.gui.setScreen(new ContratoScreen(estado));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(ConquistasDoMod.TYPE, (lista, context) -> {
			if (context.client().gui.screen() instanceof ContratoScreen tela) {
				tela.receberConquistas(lista);
			}
		});
	}
}

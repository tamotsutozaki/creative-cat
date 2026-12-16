package dev.gatocriativo.rede;

import dev.gatocriativo.Config;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import dev.gatocriativo.contrato.Contratos;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** Registra as mensagens do pergaminho (os dois lados precisam conhecer os tipos). */
public final class Rede {
	private Rede() {}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(EstadoContrato.TYPE, EstadoContrato.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ConquistasDoMod.TYPE, ConquistasDoMod.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(RegrasDoServidor.TYPE, RegrasDoServidor.CODEC);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (ServerPlayNetworking.canSend(handler.player, RegrasDoServidor.TYPE)) {
				sender.sendPacket(regras());
			}
		});
		PayloadTypeRegistry.serverboundPlay().register(AcaoContrato.TYPE, AcaoContrato.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AcaoContrato.TYPE, (acao, context) -> Contratos.receber(acao, context.player()));
	}

	public static RegrasDoServidor regras() {
		return new RegrasDoServidor(Config.atual().itensLiberados(), Config.atual().itensProibidos());
	}
}

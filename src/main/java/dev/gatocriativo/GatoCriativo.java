package dev.gatocriativo;

import dev.gatocriativo.comando.GatoComando;
import dev.gatocriativo.contrato.Contratos;
import dev.gatocriativo.contrato.FiltroDeConquistas;
import dev.gatocriativo.criativo.Regras;
import dev.gatocriativo.criativo.Restricoes;
import dev.gatocriativo.criativo.SessaoCriativa;
import dev.gatocriativo.rede.Rede;
import dev.gatocriativo.registro.ModAttachments;
import dev.gatocriativo.registro.ModEntities;
import dev.gatocriativo.registro.ModItems;
import dev.gatocriativo.registro.ModParticulas;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GatoCriativo implements ModInitializer {
	public static final String MOD_ID = "gatocriativo";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModAttachments.init();
		ModEntities.init();
		ModItems.init();
		ModParticulas.init();
		GatoComando.registrar();
		Rede.init();
		ServerTickEvents.END_SERVER_TICK.register(Contratos::tick);
		SessaoCriativa.init();
		Restricoes.init();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			LOGGER.info(Config.carregar());
			Regras.definirListas(Config.atual().itensLiberados(), Config.atual().itensProibidos());
		});
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(id("conquistas"), new FiltroDeConquistas.Carregador());
		LOGGER.info("Gato Criativo carregado. Miau.");
	}
}

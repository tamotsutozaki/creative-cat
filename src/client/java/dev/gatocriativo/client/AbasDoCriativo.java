package dev.gatocriativo.client;

import dev.gatocriativo.GatoCriativo;
import dev.gatocriativo.criativo.Regras;
import dev.gatocriativo.rede.RegrasDoServidor;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;

/**
 * No criativo do gato, as abas do menu já são montadas só com blocos de construção. Aba que fica vazia (ferramentas,
 * combate, comida, mochilas…) o próprio jogo esconde. A remontagem acontece quando o criativo liga/desliga ou as regras mudam
 * (ver CreativeModeTabsMixin).
 */
public final class AbasDoCriativo {
	private static final Identifier DEPOIS_DOS_OUTROS = GatoCriativo.id("filtro_do_criativo");

	private AbasDoCriativo() {}

	public static void init() {
		CreativeModeTabEvents.MODIFY_OUTPUT_ALL.addPhaseOrdering(Event.DEFAULT_PHASE, DEPOIS_DOS_OUTROS);
		CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register(DEPOIS_DOS_OUTROS, (aba, saida) -> {
			if (emSessao()) {
				saida.getDisplayStacks().removeIf(item -> !Regras.permitido(item));
				saida.getSearchTabStacks().removeIf(item -> !Regras.permitido(item));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(RegrasDoServidor.TYPE,
			(regras, contexto) -> Regras.definirListas(regras.liberados(), regras.proibidos()));
	}

	private static boolean emSessao() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && Regras.emSessao(player);
	}

	/** Muda quando o menu precisa ser remontado. */
	public static int estado() {
		return Regras.versao() * 2 + (emSessao() ? 1 : 0);
	}
}

package dev.gatocriativo.criativo;

import dev.gatocriativo.GatoCriativo;
import dev.gatocriativo.entity.GatoEntity;
import java.util.List;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * As restrições do criativo do gato que não precisam de mixin. Todas rodam numa fase antes das dos outros mods,
 * para que o Carry On, a colheita com clique direito etc. nem cheguem a ver o clique.
 */
public final class Restricoes {
	private static final Identifier ANTES = GatoCriativo.id("restricoes");

	private Restricoes() {}

	public static void init() {
		Regras.init();

		UseBlockCallback.EVENT.addPhaseOrdering(ANTES, Event.DEFAULT_PHASE);
		UseBlockCallback.EVENT.register(ANTES, (player, level, hand, hit) -> {
			if (!Regras.emSessao(player)) {
				return InteractionResult.PASS;
			}
			ItemStack naMao = player.getItemInHand(hand);
			if (!Regras.permitido(naMao)) {
				return negar(player, "item");
			}
			boolean temAlgoNaMao = !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty();
			if (player.isSecondaryUseActive() && temAlgoNaMao) {
				return InteractionResult.PASS; // agachado com bloco na mão: o jogo só coloca, não mexe no bloco clicado
			}
			if (player.isSecondaryUseActive() || Regras.usoBloqueado(level, hit.getBlockPos())) {
				return negar(player, "mexer"); // agachado de mão vazia é o "pegar no colo" do Carry On
			}
			return InteractionResult.PASS;
		});

		UseItemCallback.EVENT.addPhaseOrdering(ANTES, Event.DEFAULT_PHASE);
		UseItemCallback.EVENT.register(ANTES, (player, level, hand) ->
			Regras.emSessao(player) && !Regras.permitido(player.getItemInHand(hand)) ? negar(player, "item") : InteractionResult.PASS);

		UseEntityCallback.EVENT.addPhaseOrdering(ANTES, Event.DEFAULT_PHASE);
		UseEntityCallback.EVENT.register(ANTES, (player, level, hand, entidade, hit) ->
			Regras.emSessao(player) && !(entidade instanceof GatoEntity) ? negar(player, "mexer") : InteractionResult.PASS);

		AttackEntityCallback.EVENT.addPhaseOrdering(ANTES, Event.DEFAULT_PHASE);
		AttackEntityCallback.EVENT.register(ANTES, (player, level, hand, entidade, hit) ->
			Regras.emSessao(player) ? negar(player, "atacar") : InteractionResult.PASS);

		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> {
			if (Regras.emSessao(player) && Regras.quebraBloqueada(state, be)) {
				avisar(player, "quebrar");
				return false;
			}
			return true;
		});

		ServerTickEvents.END_SERVER_TICK.register(Restricoes::vasculhar);
	}

	/** A cada tick: o que não é bloco de construção e apareceu no inventário (JEI, mods, Ctrl + botão do meio) some. */
	private static void vasculhar(MinecraftServer server) {
		for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
			if (!SessaoCriativa.ativa(player)) {
				continue;
			}
			Inventory inv = player.getInventory();
			boolean tirou = false;
			for (int slot = 0; slot < inv.getContainerSize(); slot++) {
				ItemStack item = inv.getItem(slot);
				if (item.isEmpty()) {
					continue;
				}
				if (!Regras.permitido(item)) {
					inv.setItem(slot, ItemStack.EMPTY);
					tirou = true;
				} else {
					ItemStack limpo = Regras.limpo(item);
					if (limpo != item) {
						inv.setItem(slot, limpo);
					}
				}
			}
			ItemStack carregado = player.containerMenu.getCarried();
			if (!Regras.permitido(carregado)) {
				player.containerMenu.setCarried(ItemStack.EMPTY);
				tirou = true;
			}
			if (tirou) {
				player.containerMenu.broadcastChanges();
				avisar(player, "item");
			}
		}
	}

	private static InteractionResult negar(Player player, String regra) {
		avisar(player, regra);
		return InteractionResult.FAIL;
	}

	/** Recado na barra de ação. Vale dos dois lados: quando o cliente já barra o clique, o servidor nem fica sabendo. */
	public static void avisar(Player player, String regra) {
		player.sendOverlayMessage(Component.translatable("gatocriativo.regra." + regra).withStyle(ChatFormatting.GOLD));
	}
}

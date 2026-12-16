package dev.gatocriativo.comando;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.gatocriativo.Config;
import dev.gatocriativo.contrato.BancoDeTempo;
import dev.gatocriativo.contrato.Contratos;
import dev.gatocriativo.contrato.FiltroDeConquistas;
import dev.gatocriativo.criativo.Regras;
import dev.gatocriativo.entity.GatoDoMundo;
import dev.gatocriativo.entity.GatoEntity;
import dev.gatocriativo.rede.EstadoContrato;
import dev.gatocriativo.rede.Rede;
import dev.gatocriativo.rede.RegrasDoServidor;
import java.util.List;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceKeyArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/**
 * Comandos de administração (só op): /gato onde | pao | dormir | acordar | sumir | recarregar
 * | conquistas [jogador] | oferece <conquista> | banco [jogador] [minutos] | cumprir [jogador]
 */
public final class GatoComando {
	private GatoComando() {}

	public static void registrar() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(
			Commands.literal("gato")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("onde").executes(GatoComando::onde))
				.then(Commands.literal("pao").executes(c -> humor(c, GatoEntity.PAO, "O gato virou pão.")))
				.then(Commands.literal("dormir").executes(c -> humor(c, GatoEntity.DORMINDO, "O gato deitou de barriga pra cima e dormiu.")))
				.then(Commands.literal("acordar").executes(c -> humor(c, GatoEntity.ACORDADO, "O gato acordou.")))
				.then(Commands.literal("sumir").executes(GatoComando::sumir))
				.then(Commands.literal("recarregar").executes(GatoComando::recarregar))
				.then(Commands.literal("conquistas")
					.executes(c -> conquistas(c, c.getSource().getPlayerOrException()))
					.then(Commands.argument("jogador", EntityArgument.player())
						.executes(c -> conquistas(c, EntityArgument.getPlayer(c, "jogador")))))
				.then(Commands.literal("banco")
					.executes(c -> banco(c, c.getSource().getPlayerOrException()))
					.then(Commands.argument("jogador", EntityArgument.player())
						.executes(c -> banco(c, EntityArgument.getPlayer(c, "jogador")))
						.then(Commands.argument("minutos", IntegerArgumentType.integer(0, 100000))
							.executes(c -> definirBanco(c, EntityArgument.getPlayer(c, "jogador"), IntegerArgumentType.getInteger(c, "minutos"))))))
				.then(Commands.literal("cumprir")
					.executes(c -> cumprir(c, c.getSource().getPlayerOrException()))
					.then(Commands.argument("jogador", EntityArgument.player())
						.executes(c -> cumprir(c, EntityArgument.getPlayer(c, "jogador")))))
				.then(Commands.literal("oferece")
					.then(Commands.argument("conquista", ResourceKeyArgument.key(Registries.ADVANCEMENT))
						.executes(c -> oferece(c, ResourceKeyArgument.getAdvancement(c, "conquista")))))
		));
	}

	private static int onde(CommandContext<CommandSourceStack> c) {
		CommandSourceStack source = c.getSource();
		GatoEntity gato = GatoDoMundo.achar(source.getServer());
		if (gato == null) {
			String msg = GatoDoMundo.registrado(source.getServer()) == null
				? "Este mundo ainda não tem gato. Toque o Sino do Gato para ele aparecer."
				: "O gato existe, mas está numa parte do mundo que não está carregada. Toque o sino para chamá-lo.";
			source.sendSuccess(() -> Component.literal(msg), false);
			return 0;
		}
		String estado = switch (gato.getHumor()) {
			case GatoEntity.DORMINDO -> "dormindo";
			case GatoEntity.PAO -> "de pão";
			default -> gato.isSentado() ? "sentado" : (gato.getJogadorSeguido() != null ? "seguindo " + gato.getJogadorSeguido().getName().getString() : "passeando");
		};
		String texto = String.format("O gato está em %d, %d, %d (%s), %s.", gato.getBlockX(), gato.getBlockY(), gato.getBlockZ(),
			gato.level().dimension().identifier(), estado);
		source.sendSuccess(() -> Component.literal(texto), false);
		return 1;
	}

	private static int humor(CommandContext<CommandSourceStack> c, byte humor, String mensagem) {
		GatoEntity gato = GatoDoMundo.achar(c.getSource().getServer());
		if (gato == null) {
			c.getSource().sendFailure(Component.literal("Não achei o gato carregado. Toque o Sino do Gato primeiro."));
			return 0;
		}
		gato.forcarHumor(humor);
		c.getSource().sendSuccess(() -> Component.literal(mensagem), false);
		return 1;
	}

	/** Relê config/gatocriativo.json sem fechar o mundo e manda as listas de itens novas para quem está jogando. */
	private static int recarregar(CommandContext<CommandSourceStack> c) {
		String resultado = Config.carregar();
		Regras.definirListas(Config.atual().itensLiberados(), Config.atual().itensProibidos());
		for (ServerPlayer player : c.getSource().getServer().getPlayerList().getPlayers()) {
			if (ServerPlayNetworking.canSend(player, RegrasDoServidor.TYPE)) {
				ServerPlayNetworking.send(player, Rede.regras());
			}
		}
		c.getSource().sendSuccess(() -> Component.literal(resultado + "\nCada conquista vale ").append(Contratos.tempo(Config.ticksPorConquista()))
			.append(" de criativo."), true);
		return 1;
	}

	/** Quantas conquistas o jogador ainda pode escolher no gato, por mod. */
	private static int conquistas(CommandContext<CommandSourceStack> c, ServerPlayer player) {
		List<EstadoContrato.Mod> mods = Contratos.mods(player);
		int total = mods.stream().mapToInt(EstadoContrato.Mod::pendentes).sum();
		String porMod = mods.stream().map(m -> m.nome() + " " + m.pendentes()).collect(Collectors.joining(" · "));
		MutableComponent resposta = Component.literal(player.getName().getString() + " ainda pode escolher " + total + " conquistas:\n" + porMod);
		c.getSource().sendSuccess(() -> resposta, false);
		return total;
	}

	private static int oferece(CommandContext<CommandSourceStack> c, AdvancementHolder holder) {
		AdvancementNode node = c.getSource().getServer().getAdvancements().tree().get(holder);
		if (node == null) {
			c.getSource().sendFailure(Component.literal("Conquista não encontrada."));
			return 0;
		}
		FiltroDeConquistas.Motivo motivo = FiltroDeConquistas.avaliar(node);
		Component titulo = node.advancement().display().map(d -> d.title()).orElse(Component.literal(holder.id().toString()));
		MutableComponent resposta = Component.empty().append(titulo).append(": " + motivo.descricao);
		c.getSource().sendSuccess(() -> resposta, false);
		return motivo == FiltroDeConquistas.Motivo.OFERECE ? 1 : 0;
	}

	private static int banco(CommandContext<CommandSourceStack> c, ServerPlayer player) {
		long ticks = BancoDeTempo.ticks(player);
		c.getSource().sendSuccess(() -> Component.literal(player.getName().getString() + " tem ").append(Contratos.tempo(ticks))
			.append(" de criativo no banco."), false);
		return BancoDeTempo.minutos(ticks);
	}

	private static int definirBanco(CommandContext<CommandSourceStack> c, ServerPlayer player, int minutos) {
		BancoDeTempo.definir(player, minutos * 1200L);
		return banco(c, player);
	}

	/** Dá ao jogador a conquista que ele escolheu no gato (para testar o carimbo sem jogar). */
	private static int cumprir(CommandContext<CommandSourceStack> c, ServerPlayer player) {
		var server = c.getSource().getServer();
		var escolha = Contratos.escolha(player);
		AdvancementHolder holder = escolha.map(e -> server.getAdvancements().get(e.conquista())).orElse(null);
		if (holder == null) {
			c.getSource().sendFailure(Component.literal(player.getName().getString() + " não escolheu nenhuma conquista."));
			return 0;
		}
		for (String criterio : player.getAdvancements().getOrStartProgress(holder).getRemainingCriteria()) {
			player.getAdvancements().award(holder, criterio);
		}
		c.getSource().sendSuccess(() -> Component.literal("Dei a conquista escolhida para " + player.getName().getString() + "."), false);
		return 1;
	}

	private static int sumir(CommandContext<CommandSourceStack> c) {
		GatoEntity gato = GatoDoMundo.achar(c.getSource().getServer());
		if (gato != null) {
			gato.discard();
		}
		GatoDoMundo.registrar(c.getSource().getServer(), null);
		c.getSource().sendSuccess(() -> Component.literal("O gato foi embora. O próximo toque do sino faz aparecer um novo."), false);
		return 1;
	}
}

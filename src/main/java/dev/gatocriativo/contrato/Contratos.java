package dev.gatocriativo.contrato;

import dev.gatocriativo.Config;
import dev.gatocriativo.criativo.SessaoCriativa;
import dev.gatocriativo.entity.GatoDoMundo;
import dev.gatocriativo.entity.GatoEntity;
import dev.gatocriativo.rede.AcaoContrato;
import dev.gatocriativo.rede.ConquistasDoMod;
import dev.gatocriativo.rede.EstadoContrato;
import dev.gatocriativo.registro.ModAttachments;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * O contrato com o gato: o jogador escolhe uma conquista que ainda não fez (primeiro o mod, depois a conquista),
 * faz no sobrevivência e volta pra carimbar. Cada conquista carimbada vale o mesmo tempo de criativo (30 min por padrão).
 * Cada jogador tem a sua escolha, guardada nele; trocar é livre.
 */
public final class Contratos {
	private static final String MINECRAFT = "Minecraft";
	private static final List<String> ABAS_DO_MINECRAFT = List.of("minecraft:story/root", "minecraft:nether/root", "minecraft:end/root",
		"minecraft:adventure/root", "minecraft:husbandry/root");

	private Contratos() {}

	public static Optional<Escolha> escolha(ServerPlayer player) {
		return Optional.ofNullable(player.getAttached(ModAttachments.ESCOLHA));
	}

	private static boolean feita(ServerPlayer player, AdvancementHolder holder) {
		return player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	/** Pode escolher: existe, o gato oferece e o jogador ainda não fez. */
	private static boolean disponivel(ServerPlayer player, AdvancementNode node) {
		return FiltroDeConquistas.oferece(node) && !feita(player, node.holder());
	}

	/** Nome do mod como a tela mostra; o Minecraft fica com nome fixo. */
	private static String modDe(Identifier id) {
		return id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) ? MINECRAFT : FiltroDeConquistas.nomeDoMod(id.getNamespace());
	}

	/** Todas as conquistas na ordem das abas, de cima para baixo em cada árvore (os primeiros passos vêm antes). */
	private static List<AdvancementNode> emOrdem(MinecraftServer server) {
		List<AdvancementNode> raizes = new ArrayList<>();
		server.getAdvancements().tree().roots().forEach(raizes::add);
		// abas do Minecraft na ordem do jogo (Minecraft, Nether, End, Aventura, Agricultura); as dos mods em ordem alfabética
		raizes.sort(Comparator.comparingInt((AdvancementNode n) -> ABAS_DO_MINECRAFT.indexOf(n.holder().id().toString()) & Integer.MAX_VALUE)
			.thenComparing(n -> n.holder().id().toString()));
		List<AdvancementNode> lista = new ArrayList<>();
		for (AdvancementNode raiz : raizes) {
			descer(raiz, lista);
		}
		return lista;
	}

	private static void descer(AdvancementNode node, List<AdvancementNode> lista) {
		lista.add(node);
		for (AdvancementNode filho : node.children()) {
			descer(filho, lista);
		}
	}

	/** Clique direito no gato: abre o pergaminho. */
	public static void abrirMenu(ServerPlayer player, GatoEntity gato) {
		gato.abrirContrato();
		enviarEstado(player, true);
	}

	public static void receber(AcaoContrato acao, ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		GatoEntity gato = GatoDoMundo.achar(server);
		if (acao.tipo() == AcaoContrato.Tipo.FECHAR) {
			if (gato != null) {
				gato.fecharContrato(); // guarda o pergaminho; o próximo clique abre de novo
			}
			return;
		}
		if (acao.tipo() == AcaoContrato.Tipo.VER_MOD) {
			// só lê: responde mesmo de longe, senão a tela ficaria em "Procurando as conquistas..." pra sempre
			acao.mod().ifPresent(mod -> enviarConquistasDoMod(player, mod));
			return;
		}
		if (gato == null || gato.level() != player.level() || gato.distanceToSqr(player) > Config.alcanceDoGatoAoQuadrado()) {
			player.sendOverlayMessage(Component.translatable("gatocriativo.contrato.longe"));
			return;
		}
		switch (acao.tipo()) {
			case ESCOLHER -> acao.conquista().ifPresent(id -> escolher(player, id));
			case TROCAR -> trocar(player);
			case CARIMBAR -> carimbar(player, gato);
			case ATIVAR -> SessaoCriativa.ativar(player, gato);
			case PAUSAR -> SessaoCriativa.encerrar(player, SessaoCriativa.Motivo.PAUSA);
			default -> {}
		}
		enviarEstado(player, false);
	}

	private static void escolher(ServerPlayer player, Identifier id) {
		MinecraftServer server = player.level().getServer();
		AdvancementHolder holder = server.getAdvancements().get(id);
		AdvancementNode node = holder == null ? null : server.getAdvancements().tree().get(holder);
		if (node == null || !disponivel(player, node)) {
			player.sendSystemMessage(fala(Component.translatable("gatocriativo.contrato.nao_vale")));
			return;
		}
		Optional<AdvancementHolder> atual = escolha(player).map(e -> server.getAdvancements().get(e.conquista()));
		if (atual.filter(h -> feita(player, h)).isPresent()) {
			return; // a escolhida já foi feita: primeiro carimba (a tela nem mostra a lista nesse caso)
		}
		player.setAttached(ModAttachments.ESCOLHA, new Escolha(id, false));
		player.sendSystemMessage(fala(Component.translatable("gatocriativo.contrato.escolheu", titulo(holder), tempo(Config.ticksPorConquista()))));
	}

	/** Troca livre: larga a escolhida e volta pra lista de mods. Não vale depois de feita (aí é carimbar). */
	private static void trocar(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		escolha(player).ifPresent(e -> {
			AdvancementHolder holder = server.getAdvancements().get(e.conquista());
			if (holder != null && feita(player, holder)) {
				return;
			}
			player.removeAttached(ModAttachments.ESCOLHA);
		});
	}

	private static void carimbar(ServerPlayer player, GatoEntity gato) {
		MinecraftServer server = player.level().getServer();
		escolha(player).ifPresent(e -> {
			AdvancementHolder holder = server.getAdvancements().get(e.conquista());
			if (holder == null || !feita(player, holder)) {
				return;
			}
			player.removeAttached(ModAttachments.ESCOLHA);
			long ganho = Config.ticksPorConquista();
			BancoDeTempo.somar(player, ganho);
			gato.carimbarContrato();
			player.sendSystemMessage(fala(Component.translatable("gatocriativo.contrato.carimbado",
				tempo(ganho), tempo(BancoDeTempo.ticks(player)))));
		});
	}

	/** Uma vez por segundo: avisa quem fez a conquista escolhida e solta a escolha de conquista que sumiu (mod removido). */
	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Escolha e = player.getAttached(ModAttachments.ESCOLHA);
			if (e == null || e.avisada()) {
				continue;
			}
			AdvancementHolder holder = server.getAdvancements().get(e.conquista());
			if (holder == null) {
				player.removeAttached(ModAttachments.ESCOLHA);
				enviarEstado(player, false);
				continue;
			}
			if (!feita(player, holder)) {
				continue;
			}
			player.setAttached(ModAttachments.ESCOLHA, new Escolha(e.conquista(), true));
			player.sendSystemMessage(fala(Component.translatable("gatocriativo.contrato.cumprido", titulo(holder)).withStyle(ChatFormatting.GREEN)));
			player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.3F);
			enviarEstado(player, false);
		}
	}

	public static void enviarEstado(ServerPlayer player, boolean abrir) {
		if (ServerPlayNetworking.canSend(player, EstadoContrato.TYPE)) {
			ServerPlayNetworking.send(player, montarEstado(player, abrir));
		}
	}

	public static EstadoContrato montarEstado(ServerPlayer player, boolean abrir) {
		MinecraftServer server = player.level().getServer();
		Optional<EstadoContrato.Item> escolhida = Optional.empty();
		boolean pronta = false;
		Optional<Escolha> e = escolha(player);
		if (e.isPresent()) {
			AdvancementHolder holder = server.getAdvancements().get(e.get().conquista());
			if (holder != null) {
				escolhida = Optional.of(item(holder));
				pronta = feita(player, holder);
			}
		}
		List<EstadoContrato.Mod> mods = escolhida.isPresent() ? List.of() : mods(player);
		return new EstadoContrato(abrir, BancoDeTempo.ticks(player), SessaoCriativa.ativa(player),
			(int) (Config.ticksPorConquista() / 1200L), escolhida, pronta, mods);
	}

	/** Os mods que ainda têm conquista pra escolher: Minecraft primeiro, os outros em ordem alfabética. */
	public static List<EstadoContrato.Mod> mods(ServerPlayer player) {
		Map<String, ItemStack> icones = new LinkedHashMap<>();
		Map<String, Integer> contagem = new LinkedHashMap<>();
		for (AdvancementNode node : emOrdem(player.level().getServer())) {
			if (!disponivel(player, node)) {
				continue;
			}
			String mod = modDe(node.holder().id());
			contagem.merge(mod, 1, Integer::sum);
			icones.computeIfAbsent(mod, m -> node.root().advancement().display().map(d -> d.icon().create()).orElse(ItemStack.EMPTY));
		}
		List<EstadoContrato.Mod> lista = new ArrayList<>();
		contagem.forEach((mod, n) -> lista.add(new EstadoContrato.Mod(mod, icones.get(mod), n)));
		lista.sort(Comparator.comparing((EstadoContrato.Mod m) -> !m.nome().equals(MINECRAFT)).thenComparing(m -> m.nome().toLowerCase()));
		return lista;
	}

	/** As conquistas de um mod que o jogador ainda pode escolher, na ordem das árvores. */
	public static List<EstadoContrato.Item> conquistasDoMod(ServerPlayer player, String mod) {
		List<EstadoContrato.Item> lista = new ArrayList<>();
		for (AdvancementNode node : emOrdem(player.level().getServer())) {
			if (disponivel(player, node) && modDe(node.holder().id()).equals(mod)) {
				lista.add(item(node.holder()));
			}
		}
		return lista;
	}

	private static void enviarConquistasDoMod(ServerPlayer player, String mod) {
		if (ServerPlayNetworking.canSend(player, ConquistasDoMod.TYPE)) {
			ServerPlayNetworking.send(player, new ConquistasDoMod(mod, conquistasDoMod(player, mod)));
		}
	}

	private static EstadoContrato.Item item(AdvancementHolder holder) {
		Optional<DisplayInfo> display = holder.value().display();
		ItemStack icone = display.map(d -> d.icon().create()).orElse(ItemStack.EMPTY);
		Component descricao = display.map(DisplayInfo::description).orElse(Component.empty());
		return new EstadoContrato.Item(holder.id(), icone, titulo(holder), descricao, modDe(holder.id()));
	}

	private static Component titulo(AdvancementHolder holder) {
		return holder.value().display().map(DisplayInfo::title).orElse(Component.literal(holder.id().toString()));
	}

	/** "Gato Mago: …" em dourado, como se o gato falasse no chat. */
	public static Component fala(Component texto) {
		return Component.empty()
			.append(Component.translatable("entity.gatocriativo.gato_mago").withStyle(ChatFormatting.GOLD))
			.append(Component.literal(": ").withStyle(ChatFormatting.GOLD))
			.append(texto);
	}

	/** "12 min" ou "1 h 05 min" ou "40 s". */
	public static Component tempo(long ticks) {
		long segundos = ticks / 20L;
		if (segundos < 60) {
			return Component.translatable("gatocriativo.tempo.segundos", segundos);
		}
		long minutos = segundos / 60L;
		if (minutos < 60) {
			return Component.translatable("gatocriativo.tempo.minutos", minutos);
		}
		return Component.translatable("gatocriativo.tempo.horas", minutos / 60L, String.format("%02d", minutos % 60L));
	}
}

package dev.gatocriativo.criativo;

import dev.gatocriativo.GatoCriativo;
import dev.gatocriativo.contrato.BancoDeTempo;
import dev.gatocriativo.contrato.Contratos;
import dev.gatocriativo.entity.GatoEntity;
import dev.gatocriativo.registro.ModAttachments;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * O criativo pago com tempo do banco. Ativa e pausa só no gato. Enquanto ativo, o banco desconta 1 s por segundo de jogo
 * (para junto com o servidor e quando o jogador sai). Ao acabar, o inventário do sobrevivência volta e, se estiver no ar,
 * o jogador desce com Queda Lenta e sem dano de queda.
 */
public final class SessaoCriativa {
	private static final long UM_MINUTO = 20L * 60L;
	private static final long DEZ_SEGUNDOS = 20L * 10L;
	/** Queda Lenta longa; é tirada assim que o jogador encosta no chão ou na água. */
	private static final int DURACAO_DO_POUSO = 20 * 120;

	public enum Motivo { PAUSA, FIM_DO_TEMPO, MORTE, MODO_MUDOU }

	private static final Identifier DEPOIS_DO_FABRIC = GatoCriativo.id("depois_da_copia");

	private SessaoCriativa() {}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(SessaoCriativa::tick);
		// morreu no criativo (vazio, /kill): o inventário do criativo some em vez de cair no chão
		ServerPlayerEvents.ALLOW_DEATH.register((player, fonte, dano) -> {
			if (ativa(player)) {
				player.getInventory().clearContent();
			}
			return true;
		});
		// ao renascer, a sessão termina e o inventário do sobrevivência volta. O próprio Fabric copia os dados do jogador
		// morto para o novo num ouvinte deste mesmo evento, e a ordem entre mods não é garantida: por isso o gato roda numa
		// fase depois da padrão e, se ainda assim a sessão não veio, pega a do jogador antigo.
		// "vivo" é a volta do End pelo portal final, que não é morte: aí o criativo continua.
		ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(Event.DEFAULT_PHASE, DEPOIS_DO_FABRIC);
		ServerPlayerEvents.AFTER_RESPAWN.register(DEPOIS_DO_FABRIC, (antigo, novo, vivo) -> {
			if (vivo) {
				return;
			}
			Sessao daMorte = novo.getAttached(ModAttachments.SESSAO);
			if (daMorte == null) {
				daMorte = antigo.getAttached(ModAttachments.SESSAO);
			}
			if (daMorte != null) {
				antigo.removeAttached(ModAttachments.SESSAO);
				antigo.removeAttached(ModAttachments.EM_CRIATIVO);
				novo.setAttached(ModAttachments.SESSAO, daMorte);
				encerrar(novo, Motivo.MORTE);
			}
		});
		ServerPlayerEvents.JOIN.register(player -> marcarCriativo(player, ativa(player)));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entidade, fonte, dano) ->
			!(entidade instanceof ServerPlayer p && emPouso(p) && fonte.is(DamageTypeTags.IS_FALL)));
	}

	public static boolean ativa(ServerPlayer player) {
		return player.getAttached(ModAttachments.SESSAO) != null;
	}

	private static boolean emPouso(ServerPlayer player) {
		return Boolean.TRUE.equals(player.getAttached(ModAttachments.POUSO_SEGURO));
	}

	private static void marcarCriativo(ServerPlayer player, boolean ativo) {
		if (ativo) {
			player.setAttached(ModAttachments.EM_CRIATIVO, true);
		} else {
			player.removeAttached(ModAttachments.EM_CRIATIVO);
		}
	}

	/** Botão "Ativar criativo" no pergaminho. */
	public static void ativar(ServerPlayer player, GatoEntity gato) {
		if (ativa(player)) {
			return;
		}
		if (BancoDeTempo.ticks(player) <= 0) {
			player.sendSystemMessage(Contratos.fala(Component.translatable("gatocriativo.criativo.sem_tempo")));
			return;
		}
		GameType modo = player.gameMode();
		if (modo != GameType.SURVIVAL && modo != GameType.ADVENTURE) {
			player.sendSystemMessage(Contratos.fala(Component.translatable("gatocriativo.criativo.so_sobrevivencia")));
			return;
		}
		Inventory inv = player.getInventory();
		List<ItemStackWithSlot> guardado = new ArrayList<>();
		for (int slot = 0; slot < inv.getContainerSize(); slot++) {
			ItemStack item = inv.getItem(slot);
			if (!item.isEmpty()) {
				guardado.add(new ItemStackWithSlot(slot, item.copy()));
			}
		}
		// salva antes de mexer no inventário: se algo der errado daqui pra frente, nada se perde
		player.setAttached(ModAttachments.SESSAO, new Sessao(List.copyOf(guardado), modo, inv.getSelectedSlot()));
		inv.clearContent();
		player.containerMenu.broadcastChanges();
		player.setGameMode(GameType.CREATIVE);
		marcarCriativo(player, true);
		player.removeAttached(ModAttachments.POUSO_SEGURO);

		gato.brilhar(1.2F);
		ServerLevel level = player.level();
		level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.4F);
		level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.5, 0.8, 0.5, 1.0);
		player.sendSystemMessage(Contratos.fala(Component.translatable("gatocriativo.criativo.ativou",
			Contratos.tempo(BancoDeTempo.ticks(player))).withStyle(ChatFormatting.AQUA)));
	}

	/** Botão "Pausar criativo" no pergaminho, fim do tempo, morte ou alguém trocou o modo de jogo por comando. */
	public static void encerrar(ServerPlayer player, Motivo motivo) {
		Sessao sessao = player.getAttached(ModAttachments.SESSAO);
		if (sessao == null) {
			return;
		}
		// sai da sessão antes de devolver: o que não couber no inventário pode cair no chão normalmente
		player.removeAttached(ModAttachments.SESSAO);
		Inventory inv = player.getInventory();
		inv.clearContent(); // o que foi pego no criativo some
		for (ItemStackWithSlot s : sessao.inventario()) {
			if (s.slot() >= 0 && s.slot() < inv.getContainerSize() && inv.getItem(s.slot()).isEmpty()) {
				inv.setItem(s.slot(), s.stack().copy());
			} else if (!inv.add(s.stack().copy())) {
				player.drop(s.stack().copy(), false, Prediction.SERVER_ONLY);
			}
		}
		inv.setSelectedSlot(Math.clamp(sessao.slotSelecionado(), 0, 8));
		player.containerMenu.broadcastChanges();
		marcarCriativo(player, false);
		if (motivo != Motivo.MODO_MUDOU) {
			player.setGameMode(sessao.modoAnterior());
		}
		if (motivo != Motivo.MORTE && !player.onGround()) {
			player.setAttached(ModAttachments.POUSO_SEGURO, true);
			player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, DURACAO_DO_POUSO, 0, false, false, true));
		}

		ServerLevel level = player.level();
		level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 1.2F);
		String chave = switch (motivo) {
			case PAUSA -> "gatocriativo.criativo.pausou";
			case FIM_DO_TEMPO -> "gatocriativo.criativo.acabou";
			case MORTE -> "gatocriativo.criativo.morreu";
			case MODO_MUDOU -> "gatocriativo.criativo.modo_mudou";
		};
		player.sendSystemMessage(Contratos.fala(Component.translatable(chave, Contratos.tempo(BancoDeTempo.ticks(player)))));
	}

	private static void tick(MinecraftServer server) {
		boolean segundo = server.getTickCount() % 20 == 0;
		for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
			if (emPouso(player) && (player.onGround() || player.isInWater() || player.isPassenger() || player.getAbilities().flying)) {
				player.removeAttached(ModAttachments.POUSO_SEGURO);
				player.removeEffect(MobEffects.SLOW_FALLING);
			}
			if (!ativa(player)) {
				continue;
			}
			if (player.gameMode() != GameType.CREATIVE) {
				encerrar(player, Motivo.MODO_MUDOU);
				continue;
			}
			if (!segundo) {
				continue;
			}
			long antes = BancoDeTempo.ticks(player);
			long depois = Math.max(0L, antes - 20L);
			BancoDeTempo.definir(player, depois);
			if (depois == 0L) {
				encerrar(player, Motivo.FIM_DO_TEMPO);
			} else if (antes > UM_MINUTO && depois <= UM_MINUTO) {
				avisar(player, Component.translatable("gatocriativo.criativo.um_minuto").withStyle(ChatFormatting.YELLOW), true);
			} else if (antes > DEZ_SEGUNDOS && depois <= DEZ_SEGUNDOS) {
				avisar(player, Component.translatable("gatocriativo.criativo.dez_segundos").withStyle(ChatFormatting.RED), true);
			} else if (depois < DEZ_SEGUNDOS) {
				avisar(player, Component.literal(String.valueOf(depois / 20L)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
			}
		}
	}

	private static void avisar(ServerPlayer player, Component texto, boolean noChat) {
		player.sendOverlayMessage(texto);
		if (noChat) {
			player.sendSystemMessage(Contratos.fala(texto));
		}
		player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.6F, noChat ? 1.0F : 1.6F);
	}
}

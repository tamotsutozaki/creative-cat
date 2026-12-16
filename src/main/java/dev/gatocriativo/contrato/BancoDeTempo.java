package dev.gatocriativo.contrato;

import dev.gatocriativo.registro.ModAttachments;
import net.minecraft.world.entity.player.Player;

/** O tempo de criativo que cada jogador juntou (em ticks). Sincronizado só com o próprio jogador. */
public final class BancoDeTempo {
	private BancoDeTempo() {}

	public static long ticks(Player player) {
		Long t = player.getAttached(ModAttachments.BANCO);
		return t == null ? 0L : t;
	}

	public static void definir(Player player, long ticks) {
		player.setAttached(ModAttachments.BANCO, Math.max(0L, ticks));
	}

	public static void somar(Player player, long ticks) {
		definir(player, ticks(player) + ticks);
	}

	public static int minutos(long ticks) {
		return (int) (ticks / 1200L);
	}
}

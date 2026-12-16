package dev.gatocriativo.criativo;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.level.GameType;

/**
 * Uma sessão de criativo em andamento: o inventário do sobrevivência guardado (todos os slots, armadura e mão secundária
 * incluídas), o modo de jogo de antes e o slot selecionado. Fica salvo no jogador, então sobrevive a logout e crash.
 */
public record Sessao(List<ItemStackWithSlot> inventario, GameType modoAnterior, int slotSelecionado) {
	public static final Codec<Sessao> CODEC = RecordCodecBuilder.create(i -> i.group(
		ItemStackWithSlot.CODEC.listOf().fieldOf("inventario").forGetter(Sessao::inventario),
		GameType.CODEC.fieldOf("modo_anterior").forGetter(Sessao::modoAnterior),
		Codec.INT.optionalFieldOf("slot_selecionado", 0).forGetter(Sessao::slotSelecionado)
	).apply(i, Sessao::new));
}

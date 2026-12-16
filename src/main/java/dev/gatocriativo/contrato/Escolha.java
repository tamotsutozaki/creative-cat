package dev.gatocriativo.contrato;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

/**
 * A conquista que o jogador escolheu no gato. Fica guardada nele (sobrevive à morte).
 * Com {@code avisada}, o gato já disse no chat que ela foi feita e só falta carimbar.
 */
public record Escolha(Identifier conquista, boolean avisada) {
	public static final Codec<Escolha> CODEC = RecordCodecBuilder.create(i -> i.group(
		Identifier.CODEC.fieldOf("conquista").forGetter(Escolha::conquista),
		Codec.BOOL.optionalFieldOf("avisada", false).forGetter(Escolha::avisada)
	).apply(i, Escolha::new));
}

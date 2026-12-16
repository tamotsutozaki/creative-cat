package dev.gatocriativo;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/**
 * O equilíbrio do gato, em config/gatocriativo.json (só vale o arquivo de quem hospeda o mundo). Lido quando o mundo
 * abre e com /gato recarregar. Valor faltando ou errado volta ao padrão; nada aqui derruba o jogo.
 */
public final class Config {
	public record Valores(int minutosPorConquista, int distanciaDoGato, List<String> itensLiberados, List<String> itensProibidos) {
		// chaves desconhecidas no arquivo (de versões antigas, por exemplo) são ignoradas
		static final Codec<Valores> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("minutos_por_conquista", 30).forGetter(Valores::minutosPorConquista),
			Codec.INT.optionalFieldOf("distancia_do_gato_em_blocos", 8).forGetter(Valores::distanciaDoGato),
			Codec.STRING.listOf().optionalFieldOf("itens_liberados_no_criativo", List.of()).forGetter(Valores::itensLiberados),
			Codec.STRING.listOf().optionalFieldOf("itens_proibidos_no_criativo", List.of()).forGetter(Valores::itensProibidos)
		).apply(i, Valores::new));
	}

	private static final String PADRAO = """
		{
			"_ajuda": "Config do Gato Criativo. Mude os números e use /gato recarregar (ou reabra o mundo). Itens: ids como minecraft:lapis_block, ou um mod inteiro como alexscaves:*.",
			"minutos_por_conquista": 30,
			"distancia_do_gato_em_blocos": 8,
			"itens_liberados_no_criativo": [],
			"itens_proibidos_no_criativo": []
		}
		""";

	private static volatile Valores atual = ler(PADRAO);

	private Config() {}

	public static Valores atual() {
		return atual;
	}

	public static Path arquivo() {
		return FabricLoader.getInstance().getConfigDir().resolve("gatocriativo.json");
	}

	/** Lê o arquivo (criando o padrão se não existir) e diz o que aconteceu, para o log e para /gato recarregar. */
	public static String carregar() {
		Path arquivo = arquivo();
		try {
			if (!Files.exists(arquivo)) {
				Files.createDirectories(arquivo.getParent());
				Files.writeString(arquivo, PADRAO, StandardCharsets.UTF_8);
			}
			atual = ler(Files.readString(arquivo, StandardCharsets.UTF_8));
			return "Config do gato carregada de " + arquivo;
		} catch (IOException | RuntimeException e) {
			GatoCriativo.LOGGER.warn("Config do gato com problema ({}); usando o que já estava valendo", e.getMessage());
			return "Problema na config do gato: " + e.getMessage() + " (continuei com a anterior)";
		}
	}

	private static Valores ler(String json) {
		return Valores.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow(IllegalArgumentException::new);
	}

	/** Quanto criativo cada conquista escolhida e carimbada rende. */
	public static long ticksPorConquista() {
		return Math.clamp(atual.minutosPorConquista(), 1, 600) * 60L * 20L;
	}

	public static double alcanceDoGatoAoQuadrado() {
		double d = Math.clamp(atual.distanciaDoGato(), 3, 64);
		return d * d;
	}
}

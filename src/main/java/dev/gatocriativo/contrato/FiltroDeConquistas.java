package dev.gatocriativo.contrato;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.gatocriativo.GatoCriativo;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Decide quais conquistas o gato oferece e com que nome cada mod aparece no pergaminho.
 *
 * <p>Os dados ficam em {@code data/<ns>/conquistas/<namespace>.json}, um arquivo por namespace de conquistas, e podem
 * ser sobrescritos por datapack: {@code {"mod": "Nome do mod", "excluidas": ["ns:caminho", ...]}}.
 */
public final class FiltroDeConquistas {
	/** A partir de tantos requisitos a conquista é uma coleção (todos os biomas, todas as comidas…) e fica de fora. */
	private static final int REQUISITOS_DE_COLECAO = 6;

	private static volatile Set<Identifier> excluidas = Set.of();
	private static volatile Map<String, String> nomesDosMods = Map.of();

	private FiltroDeConquistas() {}

	public enum Motivo {
		OFERECE("o gato oferece"),
		INVISIVEL("o gato não oferece: não tem tela (receita ou conquista interna)"),
		RAIZ("o gato não oferece: abre uma aba"),
		EXCLUIDA("o gato não oferece: está na lista de excluídas"),
		COLECAO("o gato não oferece: é uma coleção (" + REQUISITOS_DE_COLECAO + " requisitos ou mais)");

		public final String descricao;

		Motivo(String descricao) {
			this.descricao = descricao;
		}
	}

	public record Arquivo(Optional<String> mod, List<Identifier> excluidas) {
		public static final Codec<Arquivo> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.optionalFieldOf("mod").forGetter(Arquivo::mod),
			Identifier.CODEC.listOf().optionalFieldOf("excluidas", List.of()).forGetter(Arquivo::excluidas)
		).apply(i, Arquivo::new));
	}

	/** Recarrega junto com os datapacks. O caminho do arquivo é o namespace que ele descreve. */
	public static final class Carregador extends SimpleJsonResourceReloadListener<Arquivo> {
		public Carregador() {
			super(Arquivo.CODEC, FileToIdConverter.json("conquistas"));
		}

		@Override
		protected void apply(Map<Identifier, Arquivo> arquivos, ResourceManager manager, ProfilerFiller profiler) {
			Set<Identifier> novas = new HashSet<>();
			Map<String, String> nomes = new HashMap<>();
			arquivos.forEach((id, arquivo) -> {
				novas.addAll(arquivo.excluidas());
				arquivo.mod().ifPresent(nome -> nomes.put(id.getPath(), nome));
			});
			excluidas = Set.copyOf(novas);
			nomesDosMods = Map.copyOf(nomes);
			GatoCriativo.LOGGER.info("Filtro de conquistas: {} excluídas, {} nomes de mods", novas.size(), nomes.size());
		}
	}

	public static Motivo avaliar(AdvancementNode node) {
		if (node.advancement().display().isEmpty()) {
			return Motivo.INVISIVEL;
		}
		if (node.parent() == null) {
			return Motivo.RAIZ;
		}
		if (excluidas.contains(node.holder().id())) {
			return Motivo.EXCLUIDA;
		}
		if (node.advancement().requirements().size() >= REQUISITOS_DE_COLECAO) {
			return Motivo.COLECAO;
		}
		return Motivo.OFERECE;
	}

	public static boolean oferece(AdvancementNode node) {
		return avaliar(node) == Motivo.OFERECE;
	}

	/** O nome dos dados, senão o nome do mod instalado com esse id, senão o próprio namespace. */
	public static String nomeDoMod(String namespace) {
		String nome = nomesDosMods.get(namespace);
		if (nome != null) {
			return nome;
		}
		return FabricLoader.getInstance().getModContainer(namespace).map(m -> m.getMetadata().getName()).orElse(namespace);
	}
}

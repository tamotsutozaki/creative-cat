package dev.gatocriativo.criativo;

import dev.gatocriativo.GatoCriativo;
import dev.gatocriativo.registro.ModAttachments;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * O que vale no criativo do gato. Mesmas regras no servidor (que manda) e no cliente (que só esconde do menu).
 *
 * <p>Item permitido = bloco de construção:
 * <ul>
 *   <li>tag {@code gatocriativo:proibidos} sai sempre (valiosos, progresso, TNT, técnicos);</li>
 *   <li>tag {@code gatocriativo:permitidos} entra mesmo sem ser bloco (baldes de água e lava, quadros, molduras, suporte de armadura);</li>
 *   <li>fora disso só {@link BlockItem}, sem nome de progresso (minério, ovo, bomba, totem, cabeça…), sem ser explosivo;</li>
 *   <li>bloco com dados só se for do vanilla e não guardar itens (placa, estandarte, cama, sino, fogueira); de mod, nunca (máquinas, mochilas, armazéns).</li>
 * </ul>
 */
public final class Regras {
	public static final TagKey<Item> PROIBIDOS = TagKey.create(Registries.ITEM, GatoCriativo.id("proibidos"));
	public static final TagKey<Item> PERMITIDOS = TagKey.create(Registries.ITEM, GatoCriativo.id("permitidos"));
	public static final TagKey<Block> INQUEBRAVEIS = TagKey.create(Registries.BLOCK, GatoCriativo.id("inquebraveis"));

	/**
	 * Nomes que denunciam progresso, também em mods futuros: minério, ovo, explosivo, gerador de mob, portal, altar,
	 * totem, troféu, cabeça, fóssil, saque, armadilha, efígie de chefe, item de depuração.
	 */
	private static final Pattern NOME_PROIBIDO = Pattern.compile(
		"(^|_)(ores?|eggs?|tnt|bomb|nuclear|uranium|spawner|altar|portal|totem|trophy|skull|head|fossils?|loot|trap|effigy|debug)($|_)"
			+ "|^infested_");

	/** Mods inteiros fora: o Items Displayed vira em bloco qualquer item (diamante, netherita, moldes, discos). */
	private static final Set<String> MODS_PROIBIDOS = Set.of("items_displayed");

	/** Uma lista da config: ids de item e mods inteiros ("mod:*"). */
	private record Lista(Set<Identifier> itens, Set<String> mods) {
		static final Lista VAZIA = new Lista(Set.of(), Set.of());

		boolean tem(Identifier id) {
			return this.itens.contains(id) || this.mods.contains(id.getNamespace());
		}
	}

	private static final Map<Item, Boolean> CACHE = new ConcurrentHashMap<>();
	private static volatile Lista liberadosDaConfig = Lista.VAZIA;
	private static volatile Lista proibidosDaConfig = Lista.VAZIA;
	/** Muda sempre que as regras mudam (tags recarregadas, config), para o menu do criativo se remontar. */
	private static final AtomicInteger VERSAO = new AtomicInteger();

	private Regras() {}

	public static void init() {
		CommonLifecycleEvents.TAGS_LOADED.register((registros, cliente) -> esquecer());
	}

	public static int versao() {
		return VERSAO.get();
	}

	private static void esquecer() {
		CACHE.clear();
		VERSAO.incrementAndGet();
	}

	/** As listas "itens_liberados_no_criativo" e "itens_proibidos_no_criativo" da config de quem hospeda (vencem todas as outras regras). */
	public static void definirListas(List<String> liberados, List<String> proibidos) {
		liberadosDaConfig = ids(liberados);
		proibidosDaConfig = ids(proibidos);
		esquecer();
	}

	private static Lista ids(List<String> textos) {
		Set<Identifier> ids = new HashSet<>();
		Set<String> mods = new HashSet<>();
		for (String bruto : textos) {
			String texto = bruto.trim();
			if (texto.endsWith(":*") && Identifier.isValidNamespace(texto.substring(0, texto.length() - 2))) {
				mods.add(texto.substring(0, texto.length() - 2));
				continue;
			}
			Identifier id = Identifier.tryParse(texto);
			if (id == null) {
				GatoCriativo.LOGGER.warn("Config do gato: \"{}\" não é um id de item nem \"mod:*\"", texto);
			} else {
				ids.add(id);
			}
		}
		return new Lista(Set.copyOf(ids), Set.copyOf(mods));
	}

	/** No servidor, a sessão de verdade; no cliente, o aviso sincronizado. */
	public static boolean emSessao(Player player) {
		if (player instanceof ServerPlayer sp) {
			return SessaoCriativa.ativa(sp);
		}
		return Boolean.TRUE.equals(player.getAttached(ModAttachments.EM_CRIATIVO));
	}

	public static boolean permitido(ItemStack stack) {
		return stack.isEmpty() || permitido(stack.getItem());
	}

	public static boolean permitido(Item item) {
		return CACHE.computeIfAbsent(item, Regras::calcular);
	}

	private static boolean calcular(Item item) {
		Identifier id = BuiltInRegistries.ITEM.getKey(item);
		if (proibidosDaConfig.tem(id)) {
			return false;
		}
		if (liberadosDaConfig.tem(id)) {
			return true;
		}
		if (MODS_PROIBIDOS.contains(id.getNamespace())) {
			return false;
		}
		if (item.builtInRegistryHolder().is(PROIBIDOS)) {
			return false;
		}
		if (item.builtInRegistryHolder().is(PERMITIDOS)) {
			return true;
		}
		if (!(item instanceof BlockItem blockItem)) {
			return false;
		}
		if (NOME_PROIBIDO.matcher(id.getPath()).find()) {
			return false;
		}
		Block block = blockItem.getBlock();
		if (block instanceof TntBlock) {
			return false;
		}
		if (block instanceof EntityBlock comDados) {
			try {
				BlockEntity be = comDados.newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
				return be == null || dadosInofensivos(be);
			} catch (Throwable t) {
				return false; // não deu nem pra montar o bloco: melhor não arriscar
			}
		}
		return true;
	}

	/** Dados de bloco do vanilla que não guardam itens (placa, estandarte, cama, sino, fogueira…). De mod, nunca. */
	public static boolean dadosInofensivos(BlockEntity be) {
		if (be instanceof Container) {
			return false;
		}
		Identifier tipo = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType());
		return tipo != null && "minecraft".equals(tipo.getNamespace());
	}

	/**
	 * Tira do item os dados que poderiam trazer coisa do sobrevivência (Ctrl + botão do meio num baú cheio, placa escrita, nome).
	 * Só ficam os desenhos de estandarte e a pintura escolhida do quadro.
	 */
	public static ItemStack limpo(ItemStack stack) {
		if (stack.isEmpty() || stack.getComponentsPatch().isEmpty()) {
			return stack;
		}
		ItemStack limpo = new ItemStack(stack.getItem(), stack.getCount());
		copiar(stack, limpo, DataComponents.BANNER_PATTERNS);
		copiar(stack, limpo, DataComponents.PAINTING_VARIANT);
		return ItemStack.isSameItemSameComponents(stack, limpo) ? stack : limpo;
	}

	private static <T> void copiar(ItemStack de, ItemStack para, DataComponentType<T> tipo) {
		T valor = de.get(tipo);
		if (valor != null) {
			para.set(tipo, valor);
		}
	}

	/** Clique direito num bloco: nada que guarde itens, abra tela, vire adubo ou colha planta. */
	public static boolean usoBloqueado(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		Block block = state.getBlock();
		if (block instanceof ComposterBlock || block instanceof EnderChestBlock || block instanceof CropBlock
			|| block instanceof SweetBerryBushBlock || block instanceof CocoaBlock || block instanceof NetherWartBlock) {
			return true;
		}
		BlockEntity be = level.getBlockEntity(pos);
		if (be != null && !dadosInofensivos(be)) {
			return true;
		}
		return state.getMenuProvider(level, pos) != null;
	}

	/** Quebrar no criativo: não vale para o que guarda itens, máquinas de mod e blocos que não se recuperam (bedrock, geradores…). */
	public static boolean quebraBloqueada(BlockState state, @Nullable BlockEntity be) {
		return state.is(INQUEBRAVEIS) || (be != null && !dadosInofensivos(be));
	}
}

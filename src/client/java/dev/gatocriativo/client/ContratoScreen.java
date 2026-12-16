package dev.gatocriativo.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.gatocriativo.GatoCriativo;
import dev.gatocriativo.rede.AcaoContrato;
import dev.gatocriativo.rede.ConquistasDoMod;
import dev.gatocriativo.rede.EstadoContrato;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * O pergaminho do contrato, em três páginas: a lista de mods, as conquistas do mod aberto e a conquista escolhida
 * (com Trocar, ou Carimbar quando feita). O botão de ativar/pausar o criativo fica sempre no canto.
 */
public class ContratoScreen extends Screen {
	private static final Identifier TEXTURA = GatoCriativo.id("textures/gui/contrato.png");
	// pergaminho de 300×240 numa folha de 512×256; 240 de altura cabe em qualquer escala da interface
	private static final int LARGURA = 300, ALTURA = 240;
	private static final int FOLHA_L = 512, FOLHA_A = 256;
	private static final int MARGEM = 20;
	// a lista rolável ocupa de 46 a 178; embaixo vêm o recado, o banco e a fileira de botões (o rolo começa em 228)
	private static final int Y_LISTA = 46, ALTURA_DA_LISTA = 132;
	private static final int LINHA_MOD = 22, LINHA_CONQUISTA = 26;
	private static final int Y_RECADO = 181, Y_BANCO = 194, Y_BOTOES = 206;
	private static final int BOTAO_PEQUENO = 76, BOTAO_CRIATIVO = 100;
	private static final int TINTA = 0xFF5A3A1E;       // marrom escuro, "tinta" no papel
	private static final int TINTA_CLARA = 0xFF8A6A44;
	private static final int VERDE = 0xFF2E7D32;
	private static final int REALCE = 0x22000000;      // fundo da linha embaixo do mouse

	private EstadoContrato estado;
	/** Nome do mod aberto (página das conquistas), ou null na lista de mods. */
	private String modAberto;
	/** As conquistas do mod aberto; null enquanto o servidor não responde. */
	private List<EstadoContrato.Item> conquistas;
	private int rolagem;
	private int esq, topo;

	public ContratoScreen(EstadoContrato estado) {
		super(Component.translatable("gatocriativo.tela.titulo"));
		this.estado = estado;
	}

	/** O servidor mandou um estado novo (escolheu, trocou, conquista feita): redesenha sem fechar. */
	public void atualizar(EstadoContrato novo) {
		boolean tinhaEscolha = this.estado.escolhida().isPresent();
		this.estado = novo;
		if (novo.escolhida().isPresent() || tinhaEscolha) {
			this.modAberto = null; // escolheu (vai pra página dela) ou trocou (volta pra lista de mods)
			this.conquistas = null;
			this.rolagem = 0;
		}
		this.rolagem = Math.min(this.rolagem, this.rolagemMaxima());
		this.rebuildWidgets();
	}

	public void receberConquistas(ConquistasDoMod lista) {
		if (lista.mod().equals(this.modAberto)) {
			this.conquistas = lista.conquistas();
			this.rolagem = 0;
		}
	}

	private enum Pagina { MODS, CONQUISTAS, ESCOLHIDA }

	private Pagina pagina() {
		if (this.estado.escolhida().isPresent()) {
			return Pagina.ESCOLHIDA;
		}
		return this.modAberto == null ? Pagina.MODS : Pagina.CONQUISTAS;
	}

	@Override
	protected void init() {
		this.esq = (this.width - LARGURA) / 2;
		this.topo = (this.height - ALTURA) / 2;
		int x1 = this.esq + MARGEM, y = this.topo + Y_BOTOES;
		switch (this.pagina()) {
			case CONQUISTAS -> this.addRenderableWidget(Button.builder(Component.translatable("gatocriativo.tela.voltar"), b -> {
				this.modAberto = null;
				this.conquistas = null;
				this.rolagem = 0;
				this.rebuildWidgets();
			}).bounds(x1, y, BOTAO_PEQUENO, 20).build());
			case ESCOLHIDA -> {
				if (this.estado.pronta()) {
					this.addRenderableWidget(Button.builder(Component.translatable("gatocriativo.tela.carimbar").withStyle(ChatFormatting.BOLD), b -> {
						enviar(AcaoContrato.simples(AcaoContrato.Tipo.CARIMBAR));
						this.onClose();
					}).bounds(x1, y, BOTAO_PEQUENO, 20).build());
				} else {
					Button trocar = Button.builder(Component.translatable("gatocriativo.tela.trocar"),
						b -> enviar(AcaoContrato.simples(AcaoContrato.Tipo.TROCAR))).bounds(x1, y, BOTAO_PEQUENO, 20).build();
					trocar.setTooltip(Tooltip.create(Component.translatable("gatocriativo.tela.trocar_dica")));
					this.addRenderableWidget(trocar);
				}
			}
			default -> {}
		}
		this.botaoDoCriativo();
	}

	/** Ativar (gasta o banco) ou pausar o criativo; só funciona perto do gato. Fecha a tela para ver o efeito. */
	private void botaoDoCriativo() {
		boolean ligado = this.estado.emCriativo();
		AcaoContrato.Tipo tipo = ligado ? AcaoContrato.Tipo.PAUSAR : AcaoContrato.Tipo.ATIVAR;
		Button b = Button.builder(Component.translatable(ligado ? "gatocriativo.tela.pausar" : "gatocriativo.tela.ativar"), btn -> {
			enviar(AcaoContrato.simples(tipo));
			this.onClose();
		}).bounds(this.esq + LARGURA - MARGEM - BOTAO_CRIATIVO, this.topo + Y_BOTOES, BOTAO_CRIATIVO, 20).build();
		b.active = ligado || this.estado.banco() > 0;
		b.setTooltip(Tooltip.create(Component.translatable(ligado ? "gatocriativo.tela.pausar_dica" : "gatocriativo.tela.ativar_dica")));
		this.addRenderableWidget(b);
	}

	private static void enviar(AcaoContrato acao) {
		ClientPlayNetworking.send(acao);
	}

	@Override
	public void onClose() {
		enviar(AcaoContrato.simples(AcaoContrato.Tipo.FECHAR));
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private int alturaDaLinha() {
		return this.pagina() == Pagina.MODS ? LINHA_MOD : LINHA_CONQUISTA;
	}

	private int tamanhoDaLista() {
		return switch (this.pagina()) {
			case MODS -> this.estado.mods().size();
			case CONQUISTAS -> this.conquistas == null ? 0 : this.conquistas.size();
			case ESCOLHIDA -> 0;
		};
	}

	private int visiveis() {
		return ALTURA_DA_LISTA / this.alturaDaLinha();
	}

	private int rolagemMaxima() {
		return Math.max(0, this.tamanhoDaLista() - this.visiveis());
	}

	/** Índice da linha embaixo do mouse, ou -1. */
	private int linhaEm(double x, double y) {
		if (this.tamanhoDaLista() == 0 || x < this.esq + MARGEM - 4 || x >= this.esq + LARGURA - MARGEM + 2
			|| y < this.topo + Y_LISTA || y >= this.topo + Y_LISTA + this.visiveis() * this.alturaDaLinha()) {
			return -1;
		}
		int i = this.rolagem + (int) (y - this.topo - Y_LISTA) / this.alturaDaLinha();
		return i < this.tamanhoDaLista() ? i : -1;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (super.mouseClicked(evento, duplo)) {
			return true;
		}
		// no 26.x o mouse segue o SDL: o botão esquerdo é 1 (InputConstants.MOUSE_BUTTON_LEFT), não 0
		int i = evento.button() == InputConstants.MOUSE_BUTTON_LEFT ? this.linhaEm(evento.x(), evento.y()) : -1;
		if (i < 0) {
			return false;
		}
		if (this.pagina() == Pagina.MODS) {
			this.abrirMod(this.estado.mods().get(i).nome());
		} else if (this.pagina() == Pagina.CONQUISTAS) {
			enviar(AcaoContrato.escolher(this.conquistas.get(i).id()));
		}
		return true;
	}

	/** O mod aberto, ou null na lista de mods. */
	public String modAberto() {
		return this.modAberto;
	}

	/** Onde fica o centro da linha {@code k} da lista na tela, em coordenadas da interface. */
	public int[] centroDaLinha(int k) {
		return new int[] {this.esq + LARGURA / 2, this.topo + Y_LISTA + k * this.alturaDaLinha() + this.alturaDaLinha() / 2};
	}

	/** Abre a página das conquistas de um mod e pede a lista ao servidor. */
	public void abrirMod(String nome) {
		this.modAberto = nome;
		this.conquistas = null;
		this.rolagem = 0;
		enviar(AcaoContrato.verMod(nome));
		this.rebuildWidgets();
	}

	@Override
	public boolean mouseScrolled(double x, double y, double dx, double dy) {
		if (this.tamanhoDaLista() > this.visiveis() && dy != 0) {
			this.rolagem = Math.clamp(this.rolagem - (int) Math.signum(dy), 0, this.rolagemMaxima());
			return true;
		}
		return super.mouseScrolled(x, y, dx, dy);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.blit(RenderPipelines.GUI_TEXTURED, TEXTURA, this.esq, this.topo, 0, 0, LARGURA, ALTURA, FOLHA_L, FOLHA_A);
		this.centro(g, this.title.copy().withStyle(ChatFormatting.BOLD), this.topo + 18, TINTA);
		this.divisoria(g, this.topo + 29);
		Component valor = tempo(this.estado.minutosPorConquista() * 60);
		List<FormattedCharSequence> dica = null;
		switch (this.pagina()) {
			case MODS -> this.desenharMods(g, mouseX, mouseY, valor);
			case CONQUISTAS -> dica = this.desenharConquistas(g, mouseX, mouseY);
			case ESCOLHIDA -> this.desenharEscolhida(g, valor);
		}
		Component banco = this.estado.banco() > 0 ? tempo((int) (this.estado.banco() / 20L)) : Component.translatable("gatocriativo.tela.banco_vazio");
		Component linhaDoBanco = this.estado.emCriativo() ? Component.translatable("gatocriativo.tela.banco_criativo", banco)
			: Component.translatable("gatocriativo.tela.banco", banco);
		this.centro(g, linhaDoBanco, this.topo + Y_BANCO, this.estado.emCriativo() ? 0xFF1565C0 : TINTA_CLARA);
		super.extractRenderState(g, mouseX, mouseY, a);
		if (dica != null) {
			g.setTooltipForNextFrame(this.font, dica, mouseX, mouseY);
		}
	}

	private void desenharMods(GuiGraphicsExtractor g, int mouseX, int mouseY, Component valor) {
		this.centro(g, Component.translatable("gatocriativo.tela.mods").withStyle(ChatFormatting.BOLD), this.topo + 34, TINTA);
		List<EstadoContrato.Mod> mods = this.estado.mods();
		if (mods.isEmpty()) {
			this.centro(g, Component.translatable("gatocriativo.tela.nenhuma"), this.topo + 100, TINTA_CLARA);
		}
		int sobMouse = this.linhaEm(mouseX, mouseY);
		int xIcone = this.esq + MARGEM, xTexto = xIcone + 22, xDireita = this.esq + LARGURA - MARGEM - 6;
		for (int k = 0; k < this.visiveis() && this.rolagem + k < mods.size(); k++) {
			int i = this.rolagem + k;
			EstadoContrato.Mod mod = mods.get(i);
			int y = this.topo + Y_LISTA + k * LINHA_MOD;
			if (i == sobMouse) {
				g.fill(this.esq + MARGEM - 4, y, this.esq + LARGURA - MARGEM + 2, y + LINHA_MOD - 1, REALCE);
			}
			g.item(mod.icone(), xIcone, y + 3);
			String quantos = String.valueOf(mod.pendentes());
			int larguraDoNumero = this.font.width(quantos);
			g.text(this.font, this.cortar(Component.literal(mod.nome()), xDireita - larguraDoNumero - 8 - xTexto), xTexto, y + 7, TINTA, false);
			g.text(this.font, Component.literal(quantos), xDireita - larguraDoNumero, y + 7, TINTA_CLARA, false);
		}
		this.barraDeRolagem(g, LINHA_MOD);
		this.centro(g, Component.translatable("gatocriativo.tela.valor", valor), this.topo + Y_RECADO, TINTA);
	}

	private List<FormattedCharSequence> desenharConquistas(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		this.centro(g, Component.literal(this.modAberto).withStyle(ChatFormatting.BOLD), this.topo + 34, TINTA);
		if (this.conquistas == null) {
			this.centro(g, Component.translatable("gatocriativo.tela.carregando"), this.topo + 100, TINTA_CLARA);
			return null;
		}
		if (this.conquistas.isEmpty()) {
			this.centro(g, Component.translatable("gatocriativo.tela.nenhuma"), this.topo + 100, TINTA_CLARA);
			return null;
		}
		List<FormattedCharSequence> dica = null;
		int sobMouse = this.linhaEm(mouseX, mouseY);
		int xIcone = this.esq + MARGEM, xTexto = xIcone + 22, largura = this.esq + LARGURA - MARGEM - 6 - xTexto;
		for (int k = 0; k < this.visiveis() && this.rolagem + k < this.conquistas.size(); k++) {
			int i = this.rolagem + k;
			EstadoContrato.Item item = this.conquistas.get(i);
			int y = this.topo + Y_LISTA + k * LINHA_CONQUISTA;
			if (i == sobMouse) {
				g.fill(this.esq + MARGEM - 4, y, this.esq + LARGURA - MARGEM + 2, y + LINHA_CONQUISTA - 1, REALCE);
				List<FormattedCharSequence> linhas = new ArrayList<>();
				linhas.add(item.titulo().getVisualOrderText());
				linhas.addAll(this.font.split(item.descricao().copy().withStyle(ChatFormatting.GRAY), 240));
				dica = linhas;
			}
			g.item(item.icone(), xIcone, y + 5);
			g.text(this.font, this.cortar(item.titulo().copy().withStyle(ChatFormatting.BOLD), largura), xTexto, y + 3, TINTA, false);
			// a descrição numa linha só: algumas têm quebra de linha, que viraria um símbolo estranho
			g.text(this.font, this.cortar(Component.literal(item.descricao().getString().replace('\n', ' ')), largura), xTexto, y + 14, TINTA_CLARA, false);
		}
		this.barraDeRolagem(g, LINHA_CONQUISTA);
		this.centro(g, Component.translatable("gatocriativo.tela.clique"), this.topo + Y_RECADO, TINTA);
		return dica;
	}

	private void desenharEscolhida(GuiGraphicsExtractor g, Component valor) {
		EstadoContrato.Item item = this.estado.escolhida().orElseThrow();
		boolean pronta = this.estado.pronta();
		this.centro(g, Component.translatable("gatocriativo.tela.sua").withStyle(ChatFormatting.BOLD), this.topo + 34, TINTA);
		int xIcone = this.esq + MARGEM, xTexto = xIcone + 22, y = this.topo + 50;
		int xSelo = this.esq + LARGURA - MARGEM - 16;
		int largura = xSelo - 6 - xTexto;
		g.item(item.icone(), xIcone, y + 3);
		g.text(this.font, this.cortar(item.titulo().copy().withStyle(ChatFormatting.BOLD), largura), xTexto, y, TINTA, false);
		g.text(this.font, this.cortar(Component.literal(item.mod()), largura), xTexto, y + 11, TINTA_CLARA, false);
		// selo de cera quando feita, circulinho apagado quando falta
		g.blit(RenderPipelines.GUI_TEXTURED, TEXTURA, xSelo, y + 2, pronta ? 304 : 320, 0, 16, 16, FOLHA_L, FOLHA_A);
		this.divisoria(g, y + 25);
		g.textWithWordWrap(this.font, item.descricao(), this.esq + MARGEM, y + 32, LARGURA - 2 * MARGEM, TINTA, false);
		Component recado = pronta ? Component.translatable("gatocriativo.tela.pronto", valor) : Component.translatable("gatocriativo.tela.faltam");
		this.centro(g, recado, this.topo + Y_RECADO, pronta ? VERDE : TINTA);
	}

	/** Trilho fininho na direita da lista, só quando tem mais linhas do que cabe. */
	private void barraDeRolagem(GuiGraphicsExtractor g, int linha) {
		int total = this.tamanhoDaLista(), vis = this.visiveis();
		if (total <= vis) {
			return;
		}
		int x = this.esq + LARGURA - MARGEM, y0 = this.topo + Y_LISTA, altura = vis * linha - 1;
		g.fill(x, y0, x + 2, y0 + altura, 0x33000000);
		int alturaDoPolegar = Math.max(8, altura * vis / total);
		int yPolegar = y0 + (altura - alturaDoPolegar) * this.rolagem / this.rolagemMaxima();
		g.fill(x, yPolegar, x + 2, yPolegar + alturaDoPolegar, TINTA_CLARA);
	}

	private void centro(GuiGraphicsExtractor g, Component texto, int y, int cor) {
		Component cortado = this.cortar(texto, LARGURA - 2 * MARGEM);
		g.text(this.font, cortado, this.esq + (LARGURA - this.font.width(cortado)) / 2, y, cor, false);
	}

	private void divisoria(GuiGraphicsExtractor g, int y) {
		g.blit(RenderPipelines.GUI_TEXTURED, TEXTURA, this.esq + MARGEM, y, 0, 244, LARGURA - 2 * MARGEM, 2, FOLHA_L, FOLHA_A);
	}

	/** Corta um texto longo com "…" para caber na largura. */
	private Component cortar(Component texto, int largura) {
		if (this.font.width(texto) <= largura) {
			return texto;
		}
		String s = texto.getString();
		while (!s.isEmpty() && this.font.width(Component.literal(s + "…").withStyle(texto.getStyle())) > largura) {
			s = s.substring(0, s.length() - 1);
		}
		return Component.literal(s + "…").withStyle(texto.getStyle());
	}

	private static Component tempo(int segundos) {
		if (segundos < 60) {
			return Component.translatable("gatocriativo.tempo.segundos", segundos);
		}
		int minutos = segundos / 60;
		if (minutos < 60) {
			return Component.translatable("gatocriativo.tempo.minutos", minutos);
		}
		return Component.translatable("gatocriativo.tempo.horas", minutos / 60, String.format("%02d", minutos % 60));
	}
}

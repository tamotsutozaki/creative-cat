package dev.gatocriativo.rede;

import dev.gatocriativo.GatoCriativo;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Servidor → cliente: o que o pergaminho mostra para este jogador. Com abrir = true, abre a tela.
 * Sem conquista escolhida, vem a lista de mods que ainda têm conquista pra fazer.
 */
public record EstadoContrato(
	boolean abrir,
	long banco,
	boolean emCriativo,
	int minutosPorConquista,
	Optional<Item> escolhida,
	boolean pronta,
	List<Mod> mods
) implements CustomPacketPayload {
	public static final Type<EstadoContrato> TYPE = new Type<>(GatoCriativo.id("estado_contrato"));
	public static final StreamCodec<RegistryFriendlyByteBuf, EstadoContrato> CODEC =
		StreamCodec.ofMember(EstadoContrato::escrever, EstadoContrato::ler);

	/** Uma conquista, já com o que a tela precisa (o cliente pode não conhecer a conquista ainda). */
	public record Item(Identifier id, ItemStack icone, Component titulo, Component descricao, String mod) {
		void escrever(RegistryFriendlyByteBuf buf) {
			buf.writeIdentifier(this.id);
			ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, this.icone);
			ComponentSerialization.STREAM_CODEC.encode(buf, this.titulo);
			ComponentSerialization.STREAM_CODEC.encode(buf, this.descricao);
			buf.writeUtf(this.mod);
		}

		static Item ler(RegistryFriendlyByteBuf buf) {
			return new Item(buf.readIdentifier(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), ComponentSerialization.STREAM_CODEC.decode(buf),
				ComponentSerialization.STREAM_CODEC.decode(buf), buf.readUtf());
		}
	}

	/** Um mod na lista: o nome, um ícone e quantas conquistas dele o jogador ainda pode escolher. */
	public record Mod(String nome, ItemStack icone, int pendentes) {}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private void escrever(RegistryFriendlyByteBuf buf) {
		buf.writeBoolean(this.abrir);
		buf.writeVarLong(this.banco);
		buf.writeBoolean(this.emCriativo);
		buf.writeVarInt(this.minutosPorConquista);
		buf.writeOptional(this.escolhida, (b, i) -> i.escrever((RegistryFriendlyByteBuf) b));
		buf.writeBoolean(this.pronta);
		buf.writeVarInt(this.mods.size());
		for (Mod m : this.mods) {
			buf.writeUtf(m.nome());
			ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, m.icone());
			buf.writeVarInt(m.pendentes());
		}
	}

	private static EstadoContrato ler(RegistryFriendlyByteBuf buf) {
		boolean abrir = buf.readBoolean();
		long banco = buf.readVarLong();
		boolean emCriativo = buf.readBoolean();
		int minutos = buf.readVarInt();
		Optional<Item> escolhida = buf.readOptional(b -> Item.ler((RegistryFriendlyByteBuf) b));
		boolean pronta = buf.readBoolean();
		int n = buf.readVarInt();
		List<Mod> mods = new ArrayList<>(n);
		for (int k = 0; k < n; k++) {
			mods.add(new Mod(buf.readUtf(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readVarInt()));
		}
		return new EstadoContrato(abrir, banco, emCriativo, minutos, escolhida, pronta, mods);
	}
}

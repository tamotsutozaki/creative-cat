package dev.gatocriativo.rede;

import dev.gatocriativo.GatoCriativo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Servidor → cliente: as conquistas de um mod que o jogador ainda pode escolher (resposta ao VER_MOD). */
public record ConquistasDoMod(String mod, List<EstadoContrato.Item> conquistas) implements CustomPacketPayload {
	public static final Type<ConquistasDoMod> TYPE = new Type<>(GatoCriativo.id("conquistas_do_mod"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ConquistasDoMod> CODEC =
		StreamCodec.ofMember(ConquistasDoMod::escrever, ConquistasDoMod::ler);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private void escrever(RegistryFriendlyByteBuf buf) {
		buf.writeUtf(this.mod);
		buf.writeVarInt(this.conquistas.size());
		this.conquistas.forEach(i -> i.escrever(buf));
	}

	private static ConquistasDoMod ler(RegistryFriendlyByteBuf buf) {
		String mod = buf.readUtf();
		int n = buf.readVarInt();
		List<EstadoContrato.Item> lista = new ArrayList<>(n);
		for (int k = 0; k < n; k++) {
			lista.add(EstadoContrato.Item.ler(buf));
		}
		return new ConquistasDoMod(mod, lista);
	}
}

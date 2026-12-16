package dev.gatocriativo.rede;

import dev.gatocriativo.GatoCriativo;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** As listas de itens liberados e proibidos da config de quem hospeda, para o menu do criativo de quem entra bater com o servidor. */
public record RegrasDoServidor(List<String> liberados, List<String> proibidos) implements CustomPacketPayload {
	public static final Type<RegrasDoServidor> TYPE = new Type<>(GatoCriativo.id("regras_do_servidor"));
	public static final StreamCodec<RegistryFriendlyByteBuf, RegrasDoServidor> CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), RegrasDoServidor::liberados,
		ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), RegrasDoServidor::proibidos,
		RegrasDoServidor::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

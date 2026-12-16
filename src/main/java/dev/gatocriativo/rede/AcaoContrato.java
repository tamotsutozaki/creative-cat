package dev.gatocriativo.rede;

import dev.gatocriativo.GatoCriativo;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Cliente → servidor: um clique no pergaminho. O servidor confere tudo de novo antes de agir.
 * VER_MOD leva o nome do mod (a resposta é um {@link ConquistasDoMod}); ESCOLHER leva a conquista.
 */
public record AcaoContrato(Tipo tipo, Optional<String> mod, Optional<Identifier> conquista) implements CustomPacketPayload {
	public static final Type<AcaoContrato> TYPE = new Type<>(GatoCriativo.id("acao_contrato"));
	public static final StreamCodec<RegistryFriendlyByteBuf, AcaoContrato> CODEC = StreamCodec.ofMember(AcaoContrato::escrever, AcaoContrato::ler);

	public enum Tipo { VER_MOD, ESCOLHER, TROCAR, CARIMBAR, FECHAR, ATIVAR, PAUSAR }

	public static AcaoContrato simples(Tipo tipo) {
		return new AcaoContrato(tipo, Optional.empty(), Optional.empty());
	}

	public static AcaoContrato verMod(String mod) {
		return new AcaoContrato(Tipo.VER_MOD, Optional.of(mod), Optional.empty());
	}

	public static AcaoContrato escolher(Identifier conquista) {
		return new AcaoContrato(Tipo.ESCOLHER, Optional.empty(), Optional.of(conquista));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private void escrever(RegistryFriendlyByteBuf buf) {
		buf.writeEnum(this.tipo);
		buf.writeOptional(this.mod, (b, m) -> b.writeUtf(m));
		buf.writeOptional(this.conquista, (b, id) -> b.writeIdentifier(id));
	}

	private static AcaoContrato ler(RegistryFriendlyByteBuf buf) {
		return new AcaoContrato(buf.readEnum(Tipo.class), buf.readOptional(b -> b.readUtf()), buf.readOptional(b -> b.readIdentifier()));
	}
}

package dev.gatocriativo.registro;

import com.mojang.serialization.Codec;
import dev.gatocriativo.GatoCriativo;
import dev.gatocriativo.contrato.Escolha;
import dev.gatocriativo.criativo.Sessao;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ModAttachments {
	/** Guardado no Overworld: o UUID do único gato do mundo. */
	public static final AttachmentType<UUID> GATO_DO_MUNDO =
		AttachmentRegistry.createPersistent(GatoCriativo.id("gato_do_mundo"), UUIDUtil.CODEC);

	/** No jogador (sobrevive à morte): a conquista que ele escolheu no gato e ainda não carimbou. */
	public static final AttachmentType<Escolha> ESCOLHA = AttachmentRegistry.<Escolha>create(GatoCriativo.id("conquista_escolhida"),
		b -> b.persistent(Escolha.CODEC).copyOnDeath());

	/** No jogador (sobrevive à morte): o banco de tempo de criativo, em ticks. O jogador vê o próprio. */
	public static final AttachmentType<Long> BANCO = AttachmentRegistry.<Long>create(GatoCriativo.id("banco_de_tempo"),
		b -> b.persistent(Codec.LONG).copyOnDeath().syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.targetOnly()));

	/** No jogador: a sessão de criativo em andamento, com o inventário do sobrevivência guardado. */
	public static final AttachmentType<Sessao> SESSAO = AttachmentRegistry.<Sessao>create(GatoCriativo.id("sessao_criativa"),
		b -> b.persistent(Sessao.CODEC).copyOnDeath());

	/** No jogador: aviso leve de que o criativo do gato está ligado (o inventário guardado não vai para o cliente). Vai para
	 * todos os jogadores por perto: o dono mostra o relógio, e todos desenham a máscara, o brilho e as faíscas. */
	public static final AttachmentType<Boolean> EM_CRIATIVO = AttachmentRegistry.<Boolean>create(GatoCriativo.id("em_criativo"),
		b -> b.persistent(Codec.BOOL).copyOnDeath().syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

	/** No jogador: acabou o criativo no ar; sem dano de queda até encostar no chão. */
	public static final AttachmentType<Boolean> POUSO_SEGURO =
		AttachmentRegistry.createPersistent(GatoCriativo.id("pouso_seguro"), Codec.BOOL);

	private ModAttachments() {}

	public static void init() {}
}

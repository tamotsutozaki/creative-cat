package dev.gatocriativo.item;

import dev.gatocriativo.entity.GatoDoMundo;
import dev.gatocriativo.entity.GatoEntity;
import dev.gatocriativo.registro.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** Toca o sino: o gato do mundo vem até você (de qualquer dimensão) ou, se ainda não existe, aparece. */
public class SinoDoGatoItem extends Item {
	public SinoDoGatoItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.7F, 1.6F);
		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.SUCCESS;
		}

		Vec3 destino = destinoPerto(serverLevel, player);
		float yaw = player.getYRot() + 180.0F;
		GatoEntity gato = GatoDoMundo.achar(serverLevel.getServer());
		if (gato == null) {
			gato = ModEntities.GATO.create(serverLevel, EntitySpawnReason.MOB_SUMMONED);
			if (gato == null) {
				return InteractionResult.FAIL;
			}
			gato.snapTo(destino.x, destino.y, destino.z, yaw, 0.0F);
			serverLevel.addFreshEntity(gato);
			GatoDoMundo.registrar(serverLevel.getServer(), gato.getUUID());
			player.sendOverlayMessage(Component.translatable("message.gatocriativo.apareceu"));
		} else {
			Entity chegou = gato.teleport(new TeleportTransition(serverLevel, destino, Vec3.ZERO, yaw, 0.0F, TeleportTransition.DO_NOTHING));
			if (chegou instanceof GatoEntity novo) {
				gato = novo;
			}
			gato.getNavigation().stop();
			player.sendOverlayMessage(Component.translatable("message.gatocriativo.veio"));
		}
		gato.acordar();
		gato.brilhar(1.5F);
		serverLevel.sendParticles(ParticleTypes.POOF, gato.getX(), gato.getY() + 0.5, gato.getZ(), 14, 0.3, 0.4, 0.3, 0.02);
		serverLevel.sendParticles(ParticleTypes.ENCHANT, gato.getX(), gato.getY() + 1.4, gato.getZ(), 24, 0.4, 0.4, 0.4, 0.8);
		return InteractionResult.SUCCESS_SERVER;
	}

	/** Um pouco à frente do jogador, se couber; senão, no próprio lugar dele. */
	private static Vec3 destinoPerto(ServerLevel level, Player player) {
		Vec3 olhar = player.getLookAngle();
		Vec3 frente = new Vec3(olhar.x, 0.0, olhar.z);
		if (frente.lengthSqr() > 1.0E-4) {
			Vec3 tentativa = player.position().add(frente.normalize().scale(1.5));
			if (level.noCollision(ModEntities.GATO.getSpawnAABB(tentativa.x, tentativa.y, tentativa.z))) {
				return tentativa;
			}
		}
		return player.position();
	}
}

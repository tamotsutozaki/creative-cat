package dev.gatocriativo.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.jspecify.annotations.Nullable;

/** Como o FollowOwnerGoal do lobo, mas segue o jogador que mandou (o gato é de todo mundo). */
public class SeguirJogadorGoal extends Goal {
	private final GatoEntity gato;
	private final double velocidade;
	private final float distanciaInicio;
	private final float distanciaParada;
	private final PathNavigation navegacao;
	private @Nullable Player alvo;
	private int recalcular;

	public SeguirJogadorGoal(GatoEntity gato, double velocidade, float distanciaInicio, float distanciaParada) {
		this.gato = gato;
		this.velocidade = velocidade;
		this.distanciaInicio = distanciaInicio;
		this.distanciaParada = distanciaParada;
		this.navegacao = gato.getNavigation();
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		Player jogador = this.gato.getJogadorSeguido();
		if (jogador == null || jogador.isSpectator() || this.gato.isOcupado()) {
			return false;
		}
		if (this.gato.distanceToSqr(jogador) < this.distanciaInicio * this.distanciaInicio) {
			return false;
		}
		this.alvo = jogador;
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		if (this.alvo == null || this.navegacao.isDone() || this.gato.isOcupado()) {
			return false;
		}
		return this.gato.distanceToSqr(this.alvo) > this.distanciaParada * this.distanciaParada;
	}

	@Override
	public void start() {
		this.recalcular = 0;
	}

	@Override
	public void stop() {
		this.alvo = null;
		this.navegacao.stop();
	}

	@Override
	public void tick() {
		if (this.alvo == null) {
			return;
		}
		boolean longe = this.gato.distanceToSqr(this.alvo) >= 144.0;
		if (!longe) {
			this.gato.getLookControl().setLookAt(this.alvo, 10.0F, this.gato.getMaxHeadXRot());
		}
		if (--this.recalcular <= 0) {
			this.recalcular = this.adjustedTickDelay(10);
			if (longe) {
				this.teleportarPertoDe(this.alvo.blockPosition());
			} else {
				this.navegacao.moveTo(this.alvo, this.velocidade);
			}
		}
	}

	private void teleportarPertoDe(BlockPos centro) {
		for (int tentativa = 0; tentativa < 10; tentativa++) {
			int dx = this.gato.getRandom().nextIntBetweenInclusive(-3, 3);
			int dz = this.gato.getRandom().nextIntBetweenInclusive(-3, 3);
			if (Math.abs(dx) < 2 && Math.abs(dz) < 2) {
				continue;
			}
			int dy = this.gato.getRandom().nextIntBetweenInclusive(-1, 1);
			BlockPos pos = centro.offset(dx, dy, dz);
			if (this.podeFicarEm(pos)) {
				this.gato.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, this.gato.getYRot(), this.gato.getXRot());
				this.navegacao.stop();
				return;
			}
		}
	}

	private boolean podeFicarEm(BlockPos pos) {
		if (WalkNodeEvaluator.getPathTypeStatic(this.gato, pos) != PathType.WALKABLE) {
			return false;
		}
		if (this.gato.level().getBlockState(pos.below()).getBlock() instanceof LeavesBlock) {
			return false;
		}
		BlockPos delta = pos.subtract(this.gato.blockPosition());
		return this.gato.level().noCollision(this.gato, this.gato.getBoundingBox().move(delta));
	}
}

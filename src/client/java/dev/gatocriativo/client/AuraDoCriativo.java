package dev.gatocriativo.client;

import dev.gatocriativo.registro.ModAttachments;
import dev.gatocriativo.registro.ModParticulas;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

/**
 * Aura do criativo do gato: faíscas douradas, lilases e brancas sobem em volta de quem está com o criativo ligado.
 * Cada cliente cria as faíscas dos jogadores que vê (nada passa pela rede além do aviso EM_CRIATIVO).
 */
public final class AuraDoCriativo {
	private static final int[] CORES = {0xF5C443, 0xFFF2A8, 0xC9A8FF, 0xFFFFFF};
	/** Só desenha a aura de quem está a até 48 blocos da câmera. */
	private static final double ALCANCE = 48.0;

	private AuraDoCriativo() {}

	public static void init() {
		ParticleProviderRegistry.getInstance().register(ModParticulas.FAISCA, Faisca.Provider::new);
		ClientTickEvents.END_CLIENT_TICK.register(AuraDoCriativo::tick);
	}

	public static boolean emCriativo(Player player) {
		return Boolean.TRUE.equals(player.getAttached(ModAttachments.EM_CRIATIVO));
	}

	private static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.isPaused()) {
			return;
		}
		RandomSource random = level.getRandom();
		for (Player player : level.players()) {
			if (!emCriativo(player) || player.isInvisible() || player.isSpectator()
				|| player.distanceToSqr(mc.gameRenderer.mainCamera().position()) > ALCANCE * ALCANCE) {
				continue;
			}
			// em primeira pessoa, as faíscas do próprio jogador ficam abaixo dos olhos, para não passarem na frente da vista
			boolean primeiraPessoa = player == mc.player && mc.options.getCameraType().isFirstPerson();
			double altura = primeiraPessoa ? 1.1 : player.getBbHeight() * 1.05;
			int quantas = random.nextFloat() < 0.6F ? 1 : 2;
			for (int i = 0; i < quantas; i++) {
				double angulo = random.nextDouble() * Math.PI * 2.0;
				double raio = 0.45 + random.nextDouble() * 0.3;
				level.addParticle(ModParticulas.FAISCA, player.getX() + Math.cos(angulo) * raio, player.getY() + random.nextDouble() * altura,
					player.getZ() + Math.sin(angulo) * raio, 0.0, 0.012 + random.nextDouble() * 0.018, 0.0);
			}
		}
	}

	/** Cruzinha que sobe devagar, pisca e some. Sempre acesa, mesmo no escuro. */
	static final class Faisca extends SingleQuadParticle {
		private final float tamanho;
		private final float fase;

		Faisca(ClientLevel level, double x, double y, double z, double ya, SpriteSet sprites, RandomSource random) {
			super(level, x, y, z, sprites.first());
			this.xd = 0.0;
			this.yd = ya;
			this.zd = 0.0;
			this.gravity = 0.0F;
			this.friction = 1.0F;
			this.hasPhysics = false;
			this.lifetime = 18 + random.nextInt(18);
			this.tamanho = 0.045F + random.nextFloat() * 0.045F;
			this.quadSize = this.tamanho;
			this.fase = random.nextFloat() * 10.0F;
			int cor = CORES[random.nextInt(CORES.length)];
			this.setColor(((cor >> 16) & 0xFF) / 255.0F, ((cor >> 8) & 0xFF) / 255.0F, (cor & 0xFF) / 255.0F);
		}

		@Override
		public void tick() {
			super.tick();
			float resta = 1.0F - (float) this.age / this.lifetime;
			float pisca = 0.6F + 0.4F * (float) Math.sin(this.age * 0.9F + this.fase);
			this.setAlpha(Math.min(1.0F, resta * 2.0F) * pisca);
			this.quadSize = this.tamanho * (0.5F + 0.5F * resta);
		}

		@Override
		protected SingleQuadParticle.Layer getLayer() {
			return SingleQuadParticle.Layer.TRANSLUCENT;
		}

		@Override
		public int getLightCoords(float a) {
			return 15728880;
		}

		record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
			@Override
			public Particle createParticle(SimpleParticleType tipo, ClientLevel level, double x, double y, double z, double xa, double ya,
				double za, RandomSource random) {
				return new Faisca(level, x, y, z, ya, this.sprites, random);
			}
		}
	}
}

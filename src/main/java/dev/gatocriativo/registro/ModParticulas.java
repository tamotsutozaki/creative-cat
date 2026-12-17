package dev.gatocriativo.registro;

import dev.gatocriativo.GatoCriativo;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModParticulas {
	/** Faísca da aura do criativo do gato (a cor e o movimento ficam no cliente). */
	public static final SimpleParticleType FAISCA = Registry.register(BuiltInRegistries.PARTICLE_TYPE, GatoCriativo.id("faisca"),
		FabricParticleTypes.simple(true));

	private ModParticulas() {}

	public static void init() {}
}

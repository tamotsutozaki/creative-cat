package dev.gatocriativo.registro;

import dev.gatocriativo.GatoCriativo;
import dev.gatocriativo.entity.GatoEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
	private static final ResourceKey<EntityType<?>> GATO_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GatoCriativo.id("gato_mago"));

	public static final EntityType<GatoEntity> GATO = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		GATO_KEY,
		EntityType.Builder.of(GatoEntity::new, MobCategory.CREATURE)
			.sized(0.8F, 1.2F)
			.eyeHeight(0.85F)
			.clientTrackingRange(10)
			.build(GATO_KEY)
	);

	private ModEntities() {}

	public static void init() {
		FabricDefaultAttributeRegistry.register(GATO, GatoEntity.createAttributes());
	}
}

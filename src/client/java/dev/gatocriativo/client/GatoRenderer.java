package dev.gatocriativo.client;

import dev.gatocriativo.GatoCriativo;
import dev.gatocriativo.entity.GatoEntity;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Usa assets/gatocriativo/geckolib/{models,animations}/entity/gato_mago.* e textures/entity/gato_mago.png */
public class GatoRenderer extends GeoEntityRenderer<GatoEntity, LivingEntityRenderState> {
	public GatoRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(GatoCriativo.id("gato_mago")));
		this.shadowRadius = 0.55F;
	}
}

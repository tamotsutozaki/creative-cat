package dev.gatocriativo.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.gatocriativo.GatoCriativo;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Máscara do Gato Mago: aparece no rosto de quem está com o criativo do gato ligado. Fica presa na cabeça do modelo
 * do jogador (como as orelhas do deadmau5) e por fora do capacete, sem ocupar o slot dele.
 */
public final class MascaraDoGato {
	public static final RenderStateDataKey<Boolean> NO_CRIATIVO = RenderStateDataKey.create(() -> "gatocriativo:no_criativo");
	static final ModelLayerLocation CAMADA = new ModelLayerLocation(GatoCriativo.id("mascara_do_gato"), "main");
	private static final Identifier TEXTURA = GatoCriativo.id("textures/entity/mascara_do_gato.png");

	private MascaraDoGato() {}

	@SuppressWarnings("unchecked")
	public static void init() {
		ModelLayerRegistry.registerModelLayer(CAMADA, MascaraDoGato::criarCamada);
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((tipo, renderer, ajudante, contexto) -> {
			if (renderer instanceof AvatarRenderer<?> jogador) {
				ajudante.register(new Camada((RenderLayerParent<AvatarRenderState, PlayerModel>) jogador, contexto.getModelSet()));
			}
		});
	}

	/** Placa 8x8 na frente do rosto (um pouco maior que a cabeça, por fora do capacete) e duas orelhinhas em cima. */
	static LayerDefinition criarCamada() {
		MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
		PartDefinition root = mesh.getRoot().clearRecursively();
		root.getChild("head").addOrReplaceChild("mascara", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4.0F, -8.0F, -5.0F, 8.0F, 8.0F, 1.0F, new CubeDeformation(0.6F))
				.texOffs(18, 0).addBox(1.8F, -10.6F, -5.6F, 2.0F, 2.0F, 1.0F)
				.texOffs(24, 0).addBox(-3.8F, -10.6F, -5.6F, 2.0F, 2.0F, 1.0F),
			net.minecraft.client.model.geom.PartPose.ZERO);
		return LayerDefinition.create(mesh, 32, 16);
	}

	static final class Modelo extends PlayerModel {
		Modelo(ModelPart root) {
			super(root, false);
		}
	}

	static final class Camada extends RenderLayer<AvatarRenderState, PlayerModel> {
		private final Modelo modelo;

		Camada(RenderLayerParent<AvatarRenderState, PlayerModel> pai, EntityModelSet modelos) {
			super(pai);
			this.modelo = new Modelo(modelos.bakeLayer(CAMADA));
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector coletor, int luz, AvatarRenderState estado, float yRot, float xRot) {
			if (estado.isInvisible || !estado.getDataOrDefault(NO_CRIATIVO, false)) {
				return;
			}
			coletor.submitModel(this.modelo, estado, pose, RenderTypes.entityCutout(TEXTURA), luz,
				LivingEntityRenderer.getOverlayCoords(estado, 0.0F), estado.outlineColor);
		}
	}
}

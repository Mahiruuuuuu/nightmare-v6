package com.nightmare.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import com.nightmare.GiantEntity;
import com.nightmare.Nightmare;

public class GiantRenderer extends MobRenderer<GiantEntity, GiantState, GiantModel> {
	private static final Identifier TEXTURE = Nightmare.id("textures/entity/giant.png");

	public GiantRenderer(EntityRendererProvider.Context context) {
		super(context, new GiantModel(context.bakeLayer(GiantClient.LAYER)), 0.7F);
		RenderType eyes = RenderTypes.eyes(Nightmare.id("textures/entity/giant_eyes.png"));
		this.addLayer(new EyesLayer<GiantState, GiantModel>(this) {
			@Override
			public RenderType renderType() {
				return eyes;
			}
		});
	}

	@Override
	public GiantState createRenderState() {
		return new GiantState();
	}

	@Override
	public void extractRenderState(GiantEntity entity, GiantState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.chasing = entity.isChasing();
	}

	@Override
	public Identifier getTextureLocation(GiantState state) {
		return TEXTURE;
	}
}

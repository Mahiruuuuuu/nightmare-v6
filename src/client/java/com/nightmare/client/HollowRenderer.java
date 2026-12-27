package com.nightmare.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import com.nightmare.HollowEntity;
import com.nightmare.Nightmare;

public class HollowRenderer extends MobRenderer<HollowEntity, HollowState, HollowModel> {
	private static final Identifier TEXTURE = Nightmare.id("textures/entity/hollow.png");

	public HollowRenderer(EntityRendererProvider.Context context) {
		super(context, new HollowModel(context.bakeLayer(NightmareClient.LAYER)), 0.6F);
		RenderType eyes = RenderTypes.eyes(Nightmare.id("textures/entity/hollow_eyes.png"));
		this.addLayer(new EyesLayer<HollowState, HollowModel>(this) {
			@Override
			public RenderType renderType() {
				return eyes;
			}
		});
	}

	@Override
	public HollowState createRenderState() {
		return new HollowState();
	}

	@Override
	public Identifier getTextureLocation(HollowState state) {
		return TEXTURE;
	}
}

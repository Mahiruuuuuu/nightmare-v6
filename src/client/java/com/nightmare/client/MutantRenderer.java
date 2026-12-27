package com.nightmare.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import com.nightmare.MutantEntity;
import com.nightmare.Nightmare;

public class MutantRenderer extends MobRenderer<MutantEntity, MutantState, MutantModel> {
	private static final Identifier TEXTURE = Nightmare.id("textures/entity/mutant.png");

	public MutantRenderer(EntityRendererProvider.Context context) {
		super(context, new MutantModel(context.bakeLayer(MutantClient.LAYER)), 0.6F);
		RenderType eyes = RenderTypes.eyes(Nightmare.id("textures/entity/mutant_eyes.png"));
		this.addLayer(new EyesLayer<MutantState, MutantModel>(this) {
			@Override
			public RenderType renderType() {
				return eyes;
			}
		});
	}

	@Override
	public MutantState createRenderState() {
		return new MutantState();
	}

	@Override
	public void extractRenderState(MutantEntity entity, MutantState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		int morph = entity.morph();
		float smooth = morph > 0 && morph < MutantEntity.MORPH_TICKS ? morph + partialTick : morph;
		state.morph = Math.min(1.0F, smooth / MutantEntity.MORPH_TICKS);
	}

	@Override
	public Identifier getTextureLocation(MutantState state) {
		return TEXTURE;
	}
}

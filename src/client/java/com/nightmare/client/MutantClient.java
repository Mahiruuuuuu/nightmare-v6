package com.nightmare.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.Entity;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import com.nightmare.MutantEntity;
import com.nightmare.Nightmare;

public final class MutantClient {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Nightmare.id("mutant"), "main");

	private MutantClient() { }

	public static void init() {
		ModelLayerRegistry.registerModelLayer(LAYER, MutantModel::mesh);
		EntityRenderers.register(Nightmare.MUTANT, MutantRenderer::new);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Nightmare.id("blood"), MutantClient::overlay);
	}

	/** Slowly swaying blood while a transformed Mangled is close. No flashing. */
	private static void overlay(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null) return;
		boolean near = false;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof MutantEntity mutant && mutant.morph() > 0 && client.player.distanceTo(mutant) < 20) near = true;
		}
		if (!near) return;

		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		int sway = (int) (Math.sin(client.player.tickCount * 0.12) * 10);
		graphics.fill(0, 0, width, height, 0x28700000);
		for (int offset : new int[] {sway, -sway}) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, Nightmare.id("textures/gui/blood.png"),
					offset - 12, -8, 0, 0, width + 24, height + 16, width + 24, height + 16);
		}
	}
}

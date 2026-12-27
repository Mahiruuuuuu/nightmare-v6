package com.nightmare.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.world.entity.Entity;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import com.nightmare.GiantEntity;
import com.nightmare.Nightmare;

public final class GiantClient {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Nightmare.id("giant"), "main");

	private static boolean chased;
	private static int musicTimer;

	private GiantClient() { }

	public static void init() {
		ModelLayerRegistry.registerModelLayer(LAYER, GiantModel::mesh);
		EntityRenderers.register(Nightmare.GIANT, GiantRenderer::new);
		ClientTickEvents.END_CLIENT_TICK.register(GiantClient::tick);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Nightmare.id("glitch"), GiantClient::overlay);
	}

	private static void tick(Minecraft client) {
		if (client.isPaused()) return;
		boolean found = false;
		if (client.player != null && client.level != null) {
			for (Entity entity : client.level.entitiesForRendering()) {
				if (entity instanceof GiantEntity giant && giant.isChasing()) found = true;
			}
		}
		if (!found) {
			if (chased) client.getSoundManager().stop(Nightmare.id("giant_theme"), null);
			musicTimer = 0;
		} else if (--musicTimer <= 0) {
			client.getSoundManager().play(SimpleSoundInstance.forUI(Nightmare.GIANT_THEME, 1.0F, 0.8F));
			musicTimer = 20 * 12;
		}
		chased = found;
	}

	/** Torn bands that drift across the screen. Slow enough not to strobe. */
	private static void overlay(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		if (!chased || client.player == null) return;
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		int shift = (int) (Math.sin(client.player.tickCount * 0.15) * 24);
		graphics.fill(0, 0, width, height, 0x28200030);
		graphics.blit(RenderPipelines.GUI_TEXTURED, Nightmare.id("textures/gui/glitch.png"),
				shift - 30, 0, 0, 0, width + 60, height, width + 60, height);
	}
}

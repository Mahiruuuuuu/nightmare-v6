package com.nightmare.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.world.entity.Entity;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import com.nightmare.HollowEntity;
import com.nightmare.Nightmare;

public class NightmareClient implements ClientModInitializer {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Nightmare.id("hollow"), "main");


	private boolean present;
	private double distance;
	private int musicTimer;
	private int heartTimer;
	private int scareTicks;
	private boolean wasScaring;

	@Override
	public void onInitializeClient() {
		MutantClient.init();
		GiantClient.init();
		ModelLayerRegistry.registerModelLayer(LAYER, HollowModel::mesh);
		EntityRenderers.register(Nightmare.HOLLOW, HollowRenderer::new);
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Nightmare.id("overlay"), this::overlay);
	}

	private void tick(Minecraft client) {
		if (client.isPaused()) return;
		HollowEntity hollow = null;
		if (client.player != null && client.level != null) {
			for (Entity entity : client.level.entitiesForRendering()) {
				if (entity instanceof HollowEntity found && found.isAlive()) hollow = found;
			}
		}

		if (hollow == null) {
			if (present) client.getSoundManager().stop(Nightmare.id("theme"), null);
			present = false;
			musicTimer = 0;
			scareTicks = 0;
			wasScaring = false;
			return;
		}
		present = true;
		distance = client.player.distanceTo(hollow);

		// The theme loops inside the player's ears for as long as it is here.
		if (--musicTimer <= 0) {
			client.getSoundManager().play(SimpleSoundInstance.forUI(Nightmare.THEME, 1.0F, 0.9F));
			musicTimer = 20 * 30;
		}
		if (distance < 16 && --heartTimer <= 0) {
			client.player.playSound(Nightmare.HEARTBEAT, 1.0F, 1.0F);
			heartTimer = 9 + (int) distance;
		}

		if (hollow.isScaring() && !wasScaring && distance < 32) scareTicks = 14;
		wasScaring = hollow.isScaring();
		if (scareTicks > 0) scareTicks--;
	}

	private void overlay(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		if (!present) return;
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();

		graphics.fill(0, 0, width, height, 0x30100000);
		graphics.blit(RenderPipelines.GUI_TEXTURED, Nightmare.id("textures/gui/cracks.png"),
				0, 0, 0, 0, width, height, width, height);

		if (scareTicks > 0) {
			graphics.fill(0, 0, width, height, 0xD0000000);
			int shake = (scareTicks % 2) * 6 - 3;
			graphics.blit(RenderPipelines.GUI_TEXTURED, Nightmare.id("textures/gui/scare.png"),
					(width - height) / 2 + shake, 0, 0, 0, height, height, height, height);
		}
	}
}

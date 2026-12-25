package com.tranquoc.trimlight.client;

import com.tranquoc.trimlight.Trimlight;
import com.tranquoc.trimlight.network.TrimPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public final class TrimlightClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(TrimPayloads.Targets.TYPE, (payload, context) -> ClientPerks.targets = payload.ids());
		ClientPlayNetworking.registerGlobalReceiver(TrimPayloads.Respawn.TYPE, (payload, context) -> ClientPerks.respawn = payload.pos());
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> ClientPerks.reset());
		ClientTickEvents.END_CLIENT_TICK.register(TrimAura::clientTick);
		ClientTickEvents.END_CLIENT_TICK.register(ClientPerks::clientTick);
		ItemTooltipCallback.EVENT.register(TrimTooltip::append);
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, Trimlight.id("hud"), (graphics, delta) -> TrimHud.extract(graphics));
	}
}

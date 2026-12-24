package com.tranquoc.trimlight;

import com.tranquoc.trimlight.network.TrimPayloads;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Trimlight implements ModInitializer {
	public static final String MOD_ID = "trimlight";
	public static final Logger LOGGER = LoggerFactory.getLogger("Trimlight");
	public static final TagKey<EntityType<?>> STUN_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, id("stun_immune"));

	/** Đụn cát: đang vùi mình trong cát (đồng bộ để máy chơi vẽ người lún xuống). */
	public static final AttachmentType<Boolean> BURIED = AttachmentRegistry.create(
		id("buried"), builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
	);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		TrimlightConfig.load();
		TrimPayloads.register();
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(TrimPerks::allowDamage);
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> TrimPerks.afterDamage(entity, source, taken));
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> TrimPerks.afterBreak(level, player, pos, state, blockEntity));
	}
}

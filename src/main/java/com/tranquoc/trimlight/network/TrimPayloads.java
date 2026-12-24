package com.tranquoc.trimlight.network;

import com.tranquoc.trimlight.TrimPerks;
import com.tranquoc.trimlight.Trimlight;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class TrimPayloads {
	private TrimPayloads() {
	}

	/** Lính gác: id các quái đang nhắm vào người chơi. */
	public record Targets(List<Integer> ids) implements CustomPacketPayload {
		public static final Type<Targets> TYPE = new Type<>(Trimlight.id("targets"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Targets> CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Targets::ids, Targets::new);

		@Override
		public Type<Targets> type() {
			return TYPE;
		}
	}

	/** Người dò đường: điểm hồi sinh. */
	public record Respawn(GlobalPos pos) implements CustomPacketPayload {
		public static final Type<Respawn> TYPE = new Type<>(Trimlight.id("respawn"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Respawn> CODEC =
			StreamCodec.composite(GlobalPos.STREAM_CODEC, Respawn::pos, Respawn::new);

		@Override
		public Type<Respawn> type() {
			return TYPE;
		}
	}

	/** Xoắn ốc: nhảy lần hai. */
	public record AirJump() implements CustomPacketPayload {
		public static final AirJump INSTANCE = new AirJump();
		public static final Type<AirJump> TYPE = new Type<>(Trimlight.id("air_jump"));
		public static final StreamCodec<RegistryFriendlyByteBuf, AirJump> CODEC = StreamCodec.unit(INSTANCE);

		@Override
		public Type<AirJump> type() {
			return TYPE;
		}
	}

	/** Làn gió: bắt đầu / dừng lượn. */
	public record Glide(boolean gliding) implements CustomPacketPayload {
		public static final Type<Glide> TYPE = new Type<>(Trimlight.id("glide"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Glide> CODEC =
			StreamCodec.composite(ByteBufCodecs.BOOL, Glide::gliding, Glide::new);

		@Override
		public Type<Glide> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Targets.TYPE, Targets.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Respawn.TYPE, Respawn.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(AirJump.TYPE, AirJump.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Glide.TYPE, Glide.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AirJump.TYPE, (payload, context) -> TrimPerks.airJump(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(Glide.TYPE, (payload, context) -> TrimPerks.glide(context.player(), payload.gliding()));
	}
}

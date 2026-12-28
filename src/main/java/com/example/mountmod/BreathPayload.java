package com.example.mountmod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Sent by the client when the rider of a happy ghast presses the breath key. */
public record BreathPayload() implements CustomPacketPayload {
    public static final Type<BreathPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(MountMod.MODID, "breath"));
    static final StreamCodec<RegistryFriendlyByteBuf, BreathPayload> STREAM_CODEC = StreamCodec.unit(new BreathPayload());

    @Override
    public Type<BreathPayload> type() {
        return TYPE;
    }
}

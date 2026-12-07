package com.example.pigrailgun;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** ส่งให้ "คนยิงคนเดียว" เพื่อเล่นคัทซีน */
public record CutscenePayload(int skill, int x, int y, int z, float hx, float hz) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CutscenePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(PigRailgunMod.MOD_ID, "cutscene"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CutscenePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, CutscenePayload::skill,
            ByteBufCodecs.INT, CutscenePayload::x,
            ByteBufCodecs.INT, CutscenePayload::y,
            ByteBufCodecs.INT, CutscenePayload::z,
            ByteBufCodecs.FLOAT, CutscenePayload::hx,
            ByteBufCodecs.FLOAT, CutscenePayload::hz,
            CutscenePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

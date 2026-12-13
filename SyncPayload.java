package com.phobiamod;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Сервер -> клиент: сколько тиков до следующей фобии и какие сейчас активны. */
public record SyncPayload(int ticksLeft, List<String> ids) implements CustomPayload {
    public static final CustomPayload.Id<SyncPayload> ID =
            new CustomPayload.Id<>(Identifier.of(PhobiaMod.MOD_ID, "sync"));

    public static final PacketCodec<RegistryByteBuf, SyncPayload> CODEC =
            PacketCodec.of(SyncPayload::write, SyncPayload::read);

    private void write(RegistryByteBuf buf) {
        buf.writeVarInt(ticksLeft);
        buf.writeVarInt(ids.size());
        for (String s : ids) buf.writeString(s);
    }

    private static SyncPayload read(RegistryByteBuf buf) {
        int ticks = buf.readVarInt();
        int n = buf.readVarInt();
        List<String> l = new ArrayList<>();
        for (int i = 0; i < n; i++) l.add(buf.readString());
        return new SyncPayload(ticks, l);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}

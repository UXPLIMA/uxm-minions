package com.uxplima.minions.adapter.outbound.render;

import java.lang.reflect.Constructor;

import com.uxplima.uxmlib.packet.display.HologramPackets;
import com.uxplima.uxmlib.packet.npc.NpcPackets;
import com.uxplima.uxmlib.pipeline.ChannelResolver;
import com.uxplima.uxmlib.pipeline.PacketSender;

public final class NpcPacketFactory {

    static final String IMPLEMENTATION = "com.uxplima.uxmlib.packet.npc.internal.NmsNpcPackets";

    static final String HOLOGRAMS = "com.uxplima.uxmlib.packet.display.internal.NmsHologramPackets";

    private NpcPacketFactory() {}

    public static NpcPackets create() {
        return (NpcPackets) build(IMPLEMENTATION);
    }

    public static HologramPackets holograms() {
        return (HologramPackets) build(HOLOGRAMS);
    }

    private static Object build(String implementation) {
        try {
            Class<?> type = Class.forName(implementation);
            Constructor<?> constructor = type.getConstructor(PacketSender.class);
            return constructor.newInstance(new PacketSender(new ChannelResolver()));
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            throw new IllegalStateException(
                    "Cannot build the packet toolkit from " + implementation
                            + ". A minion is drawn with packets and nothing else, so the plugin will not start.",
                    unavailable);
        }
    }
}

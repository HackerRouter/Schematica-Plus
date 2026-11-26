package mekanism.common;

import java.util.ArrayList;
import io.netty.buffer.ByteBuf;

public final class PacketHandler {
    public static void encode(Object[] dataValues, ByteBuf output) {
        for (Object data : dataValues) {
            if (data instanceof Integer) {
                output.writeInt((Integer) data);
            } else if (data instanceof Boolean) {
                output.writeBoolean((Boolean) data);
            } else if (data instanceof Byte) {
                output.writeByte((Byte) data);
            } else if (data instanceof byte[]) {
                for (byte b : (byte[]) data) output.writeByte(b);
            } else if (data instanceof ArrayList) {
                encode(((ArrayList<?>) data).toArray(), output);
            }
        }
    }
}

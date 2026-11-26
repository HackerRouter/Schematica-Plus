package com.github.lunatrius.schematica.compat;

import java.lang.reflect.Method;
import java.util.ArrayList;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;

final class MekanismVisualAdapter implements ISchematicVisualAdapter {
    private static final String TILE_NETWORK = "mekanism.common.base.ITileNetwork";
    private static final String PACKET_HANDLER = "mekanism.common.PacketHandler";

    @Override public String id() { return "mekanism:tile_network"; }

    @Override public String protocol() { return VisualAdapters.environmentProtocol(); }

    @Override public boolean supports(TileEntity tile) {
        return Reflect.is(tile, TILE_NETWORK);
    }

    @Override public boolean replacesDescriptionPacket(TileEntity tile) { return true; }

    @Override public NBTTagCompound capture(TileEntity tile) throws Exception {
        Object values = Reflect.call(tile, "getNetworkedData", new Class<?>[] {ArrayList.class}, new ArrayList<Object>());
        if (!(values instanceof ArrayList)) return null;
        ArrayList<?> list = (ArrayList<?>) values;
        if (list.isEmpty()) return null;
        Class<?> handlerType = Class.forName(PACKET_HANDLER);
        Method encode = handlerType.getMethod("encode", Object[].class, ByteBuf.class);
        ByteBuf buffer = Unpooled.buffer();
        try {
            encode.invoke(null, list.toArray(), buffer);
            byte[] data = new byte[buffer.readableBytes()];
            buffer.readBytes(data);
            if (data.length == 0) return null;
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("Class", VisualAdapters.typeName(tile));
            tag.setByteArray("Data", data);
            return tag;
        } finally {
            buffer.release();
        }
    }

    @Override public void restore(TileEntity tile, NBTTagCompound tag) throws Exception {
        if (!tag.getString("Class").equals(VisualAdapters.typeName(tile)) || !tag.hasKey("Data", 7)) return;
        byte[] data = tag.getByteArray("Data");
        if (data.length == 0) return;
        ByteBuf buffer = Unpooled.wrappedBuffer(data);
        try {
            Reflect.call(tile, "handlePacketData", new Class<?>[] {ByteBuf.class}, buffer);
        } finally {
            buffer.release();
        }
    }
}

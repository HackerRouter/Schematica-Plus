package com.github.lunatrius.schematica.compat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;

final class EnderTechVisualAdapter implements ISchematicVisualAdapter {
    private static final String PACKET_HANDLER = "io.endertech.network.ITilePacketHandler";
    private static final String PACKET_BASE = "io.endertech.network.PacketETBase";
    private static final String PACKET_TILE = "io.endertech.network.PacketTile";

    @Override public String id() { return "endertech:tile_packet"; }

    @Override public String protocol() { return VisualAdapters.environmentProtocol(); }

    @Override public boolean supports(TileEntity tile) {
        return Reflect.is(tile, PACKET_HANDLER);
    }

    @Override public boolean replacesDescriptionPacket(TileEntity tile) { return true; }

    @Override public NBTTagCompound capture(TileEntity tile) throws Exception {
        Object packet = Reflect.call(tile, "getPacket");
        if (packet == null) return null;
        Object out = Reflect.get(packet, "arrayOut");
        if (!(out instanceof ByteArrayOutputStream)) return null;
        byte[] data = ((ByteArrayOutputStream) out).toByteArray();
        if (data.length < 12) return null;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Class", VisualAdapters.typeName(tile));
        tag.setByteArray("Data", data);
        return tag;
    }

    @Override public void restore(TileEntity tile, NBTTagCompound tag) throws Exception {
        if (!tag.getString("Class").equals(VisualAdapters.typeName(tile)) || !tag.hasKey("Data", 7)) return;
        byte[] data = tag.getByteArray("Data");
        if (data.length < 12) return;
        Class<?> baseType = Class.forName(PACKET_BASE);
        Class<?> tilePacketType = Class.forName(PACKET_TILE);
        Object packet = tilePacketType.getConstructor().newInstance();
        Reflect.field(packet.getClass(), "dataIn").set(packet, new DataInputStream(new ByteArrayInputStream(data)));
        Reflect.call(packet, "getInt");
        Reflect.call(packet, "getInt");
        Reflect.call(packet, "getInt");
        Reflect.call(tile, "handleTilePacket", new Class<?>[] {baseType, boolean.class}, packet, false);
    }
}

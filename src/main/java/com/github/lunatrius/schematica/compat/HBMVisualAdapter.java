package com.github.lunatrius.schematica.compat;

import java.lang.reflect.Field;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;

public final class HBMVisualAdapter implements ISchematicVisualAdapter {
    private static final String BUF_RECEIVER = "com.hbm.tileentity.IBufPacketReceiver";
    private static final String BLOCK_DUMMYABLE = "com.hbm.blocks.BlockDummyable";
    private static final Field SAFE_REM = findSafeRemField();

    private static Field findSafeRemField() {
        try {
            return Class.forName(BLOCK_DUMMYABLE).getField("safeRem");
        } catch (ClassNotFoundException | NoSuchFieldException | LinkageError absent) {
            return null;
        }
    }

    public static boolean isDummyFiller(Block block, int meta) {
        return block != null && Reflect.is(block, BLOCK_DUMMYABLE) && meta >= 0 && meta < 12;
    }

    static void withSafeDummyRemoval(Runnable action) {
        withSafeDummyRemoval(SAFE_REM, action);
    }

    static void withSafeDummyRemoval(Field field, Runnable action) {
        if (field == null) {
            action.run();
            return;
        }
        boolean previous = false;
        boolean set = false;
        try {
            previous = field.getBoolean(null);
            field.setBoolean(null, true);
            set = true;
        } catch (ReflectiveOperationException | RuntimeException ignored) {}
        try {
            action.run();
        } finally {
            if (set) {
                try {
                    field.setBoolean(null, previous);
                } catch (ReflectiveOperationException | RuntimeException ignored) {}
            }
        }
    }

    @Override public String id() { return "hbm:buf_packet"; }

    @Override public String protocol() { return VisualAdapters.environmentProtocol(); }

    @Override public boolean supports(TileEntity tile) {
        return Reflect.is(tile, BUF_RECEIVER);
    }

    @Override public boolean replacesDescriptionPacket(TileEntity tile) { return true; }

    @Override public NBTTagCompound capture(TileEntity tile) throws Exception {
        ByteBuf buffer = Unpooled.buffer();
        try {
            Reflect.call(tile, "serialize", new Class<?>[] {ByteBuf.class}, buffer);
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
            Reflect.call(tile, "deserialize", new Class<?>[] {ByteBuf.class}, buffer);
        } finally {
            buffer.release();
        }
    }
}

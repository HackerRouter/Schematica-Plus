package cofh.core.network;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public abstract class PacketCoFHBase {
    private final ByteArrayOutputStream arrayout = new ByteArrayOutputStream();
    private final DataOutputStream dataout = new DataOutputStream(arrayout);
    public DataInputStream datain;

    public PacketCoFHBase addInt(int value) {
        try { dataout.writeInt(value); } catch (IOException ignored) {}
        return this;
    }

    public PacketCoFHBase addByte(int value) {
        try { dataout.writeByte(value); } catch (IOException ignored) {}
        return this;
    }

    public PacketCoFHBase addBool(boolean value) {
        try { dataout.writeBoolean(value); } catch (IOException ignored) {}
        return this;
    }

    public PacketCoFHBase addByteArray(byte[] value) {
        try { dataout.write(value); } catch (IOException ignored) {}
        return this;
    }

    public int getInt() {
        try { return datain.readInt(); } catch (IOException e) { return 0; }
    }

    public byte getByte() {
        try { return datain.readByte(); } catch (IOException e) { return 0; }
    }

    public boolean getBool() {
        try { return datain.readBoolean(); } catch (IOException e) { return false; }
    }

    public void getByteArray(byte[] target) {
        try { datain.readFully(target); } catch (IOException ignored) {}
    }
}

package io.endertech.network;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public abstract class PacketETBase {
    public DataInputStream dataIn;
    private final ByteArrayOutputStream arrayOut = new ByteArrayOutputStream();
    private final DataOutputStream dataOut = new DataOutputStream(arrayOut);

    public PacketETBase addInt(int value) {
        try {
            dataOut.writeInt(value);
        } catch (IOException ignored) {}
        return this;
    }

    public int getInt() {
        try {
            return dataIn.readInt();
        } catch (IOException e) {
            return 0;
        }
    }
}

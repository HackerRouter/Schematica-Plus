package gregapi.network.packets.data;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import gregapi.network.INetworkHandler;
import gregapi.network.packets.PacketCoordinates;
import net.minecraft.world.IBlockAccess;

public class PacketSyncDataByte extends PacketCoordinates {
    public static int lastX;
    public static int lastY;
    public static int lastZ;
    public static byte lastData;
    public final byte mData;

    public PacketSyncDataByte(int decoderType) {
        super(decoderType);
        this.mData = 0;
    }

    public PacketSyncDataByte(int x, int y, int z, byte data) {
        super(x, y, z);
        this.mData = data;
    }

    @Override
    public ByteArrayDataOutput encode2(ByteArrayDataOutput data) {
        data.writeByte(mData);
        return data;
    }

    @Override
    public PacketCoordinates decode2(int x, int y, int z, ByteArrayDataInput data) {
        return new PacketSyncDataByte(x, y, z, data.readByte());
    }

    @Override
    public void process(IBlockAccess world, INetworkHandler handler) {
        lastX = mX;
        lastY = mY;
        lastZ = mZ;
        lastData = mData;
    }
}

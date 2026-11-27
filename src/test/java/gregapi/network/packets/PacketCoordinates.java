package gregapi.network.packets;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import gregapi.network.INetworkHandler;
import gregapi.network.IPacket;
import net.minecraft.world.IBlockAccess;

public abstract class PacketCoordinates implements IPacket {
    public final int mX;
    public final int mY;
    public final int mZ;

    public PacketCoordinates(int decoderType) {
        this.mX = 0;
        this.mY = 0;
        this.mZ = 0;
    }

    public PacketCoordinates(int x, int y, int z) {
        this.mX = x;
        this.mY = y;
        this.mZ = z;
    }

    @Override public byte getPacketID() { return 0; }
    @Override public ByteArrayDataOutput encode() { return encode2(ByteStreams.newDataOutput()); }
    @Override public IPacket decode(ByteArrayDataInput data) { return decode2(0, 0, 0, data); }
    @Override public abstract void process(IBlockAccess world, INetworkHandler handler);
    public abstract ByteArrayDataOutput encode2(ByteArrayDataOutput data);
    public abstract PacketCoordinates decode2(int x, int y, int z, ByteArrayDataInput data);
}

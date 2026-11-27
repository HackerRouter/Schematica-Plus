package gregapi.network;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import net.minecraft.world.IBlockAccess;

public interface IPacket {
    byte getPacketID();
    ByteArrayDataOutput encode();
    IPacket decode(ByteArrayDataInput data);
    void process(IBlockAccess world, INetworkHandler handler);
}

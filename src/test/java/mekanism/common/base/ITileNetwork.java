package mekanism.common.base;

import java.util.ArrayList;
import io.netty.buffer.ByteBuf;

public interface ITileNetwork {
    void handlePacketData(ByteBuf dataStream) throws Exception;

    ArrayList<Object> getNetworkedData(ArrayList<Object> data);
}

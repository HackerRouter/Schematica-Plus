package com.hbm.tileentity;

import io.netty.buffer.ByteBuf;
import net.minecraft.tileentity.TileEntity;

public class TileEntityLoadedBase extends TileEntity implements IBufPacketReceiver {
    public int energy;
    public boolean active;

    @Override
    public void serialize(ByteBuf buf) {
        buf.writeInt(energy);
        buf.writeBoolean(active);
    }

    @Override
    public void deserialize(ByteBuf buf) {
        energy = buf.readInt();
        active = buf.readBoolean();
    }
}

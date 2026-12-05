package com.github.lunatrius.schematica.compat;

import codechicken.lib.data.MCDataInput;
import codechicken.lib.data.MCDataOutput;
import codechicken.multipart.TileMultipart;
import mrtjp.projectred.expansion.TileMachine;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ForgeMultipartAndProjectRedCompatTest {
    public static final class ClassicPart {
        int value;

        ClassicPart(int value) {
            this.value = value;
        }

        public String getType() {
            return "pr_gate";
        }

        public void writeDesc(MCDataOutput out) {
            out.writeInt(value);
        }

        public void readDesc(MCDataInput in) {
            value = in.readInt();
        }
    }

    public static final class ClassicTileMultipart extends TileMultipart {
        boolean renderMarked;

        ClassicTileMultipart(Object... parts) {
            super(parts);
        }

        public void markRender() {
            renderMarked = true;
        }
    }

    @Test
    public void multipartRestoreFallsBackToMarkRenderOnClassicFmp() throws Exception {
        java.lang.reflect.Field protocolField = VisualAdapters.class.getDeclaredField("environmentProtocol");
        protocolField.setAccessible(true);
        Object previous = protocolField.get(null);
        protocolField.set(null, "test-env");
        try {
            MultipartVisualAdapter adapter = new MultipartVisualAdapter();
            ClassicTileMultipart source = new ClassicTileMultipart(new ClassicPart(77));
            NBTTagCompound captured = adapter.capture(source);

            ClassicPart targetPart = new ClassicPart(0);
            ClassicTileMultipart target = new ClassicTileMultipart(targetPart);
            adapter.restore(target, captured);

            assertEquals(77, targetPart.value);
            assertTrue(target.renderMarked);
        } finally {
            protocolField.set(null, previous);
        }
    }

    @Test
    public void projectRedMachineSyncsVisualsAndRotatesOrientation() throws Exception {
        MrTJPVisualAdapter visual = new MrTJPVisualAdapter();
        TileMachine source = new TileMachine();
        source.syncedState = 1234;
        assertTrue(visual.supports(source));
        assertTrue(visual.replacesDescriptionPacket(source));

        NBTTagCompound captured = visual.capture(source);
        TileMachine target = new TileMachine();
        visual.restore(target, captured);
        assertEquals(1234, target.syncedState);
        assertTrue(target.renderMarked);

        TileFacingAdapter facing = new TileFacingAdapter();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("rot", (byte) (2 << 2));
        facing.transformNBT(source, tag, 'Y');
        assertEquals((byte) (5 << 2), tag.getByte("rot"));
    }
}

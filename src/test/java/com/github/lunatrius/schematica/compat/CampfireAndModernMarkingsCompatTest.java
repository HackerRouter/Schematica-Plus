package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import connor135246.campfirebackport.common.blocks.BlockCampfire;
import modernmarkings.blocks.MarkingFloor;
import modernmarkings.blocks.MarkingWall;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class CampfireAndModernMarkingsCompatTest {
    @Test
    public void campfireAndModernMarkingsRotateAndMirror() {
        BlockCampfire campfire = new BlockCampfire();
        assertEquals(5, BlockMetaTransform.transform(campfire, 2, 'Y'));
        assertEquals(3, BlockMetaTransform.transform(campfire, 2, 'z'));

        MarkingWall wall = new MarkingWall();
        assertEquals(5, BlockMetaTransform.transform(wall, 2, 'Y'));
        assertEquals(4, BlockMetaTransform.transform(wall, 5, 'x'));

        MarkingFloor floor = new MarkingFloor();
        assertEquals(1, BlockMetaTransform.transform(floor, 0, 'Y'));
        assertEquals(3, BlockMetaTransform.transform(floor, 1, 'Y'));
        assertEquals(2, BlockMetaTransform.transform(floor, 3, 'Y'));
        assertEquals(0, BlockMetaTransform.transform(floor, 2, 'Y'));
        assertEquals(3, BlockMetaTransform.transform(floor, 0, 'z'));
        assertEquals(2, BlockMetaTransform.transform(floor, 1, 'x'));
    }
}

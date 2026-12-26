package com.silentvoicer.compat.jade;

import com.silentvoicer.compat.jade.JadeTargetIcon.BlockTarget;
import com.silentvoicer.compat.jade.JadeTargetIcon.EntityTarget;
import com.silentvoicer.compat.jade.JadeTargetIcon.Pick;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JadeTargetIconTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())
                .forEach(pending -> pending.apply());
    }

    @Test
    void wheelBoundaryDoesNotRequireAJadeRuntime() {
        JadeTargetIcon.clear();
        assertSame(ItemStack.EMPTY, JadeTargetIcon.capture(null));
    }

    @Test
    void blockRequiresRecentMatchingPositionAndState() {
        var pos = new BlockPos(12, 64, -8);
        var stone = Blocks.STONE.defaultBlockState();
        var target = new BlockTarget(pos, stone);
        var pick = new Pick(target, new ItemStack(Items.STONE), 1000);
        assertTrue(pick.forTarget(new BlockTarget(pos, stone), 1250).is(Items.STONE));
        assertTrue(pick.forTarget(new BlockTarget(pos.above(), stone), 1001).isEmpty());
        assertTrue(pick.forTarget(new BlockTarget(pos, Blocks.DIRT.defaultBlockState()), 1001).isEmpty());
        assertTrue(pick.forTarget(null, 1001).isEmpty());
        assertTrue(pick.forTarget(target, 999).isEmpty());
        assertTrue(pick.forTarget(target, 1251).isEmpty());
    }

    @Test
    void entityIdReuseAndUnrelatedHitsDoNotLeakIcons() {
        UUID uuid = UUID.randomUUID();
        var pick = new Pick(new EntityTarget(7, uuid), new ItemStack(Items.APPLE), 100);
        assertTrue(pick.forTarget(new EntityTarget(7, uuid), 101).is(Items.APPLE));
        assertTrue(pick.forTarget(new EntityTarget(7, UUID.randomUUID()), 101).isEmpty());
        assertTrue(pick.forTarget(new EntityTarget(8, uuid), 101).isEmpty());
        assertTrue(pick.forTarget(new BlockTarget(BlockPos.ZERO, Blocks.STONE.defaultBlockState()), 101).isEmpty());
    }

    @Test
    void pickAndWheelUseSeparateSingleItemSnapshots() {
        var mutablePos = new BlockPos.MutableBlockPos(1, 2, 3);
        var original = new ItemStack(Items.APPLE, 7);
        var state = Blocks.STONE.defaultBlockState();
        var pick = new Pick(new BlockTarget(mutablePos, state), original, 20);
        mutablePos.set(4, 5, 6);
        assertEquals(7, original.getCount());
        original.setCount(0);
        var target = new BlockTarget(new BlockPos(1, 2, 3), state);
        ItemStack wheel = pick.forTarget(target, 21);
        assertEquals(1, wheel.getCount());
        wheel.setCount(0);
        assertEquals(1, pick.forTarget(target, 22).getCount());
    }
}

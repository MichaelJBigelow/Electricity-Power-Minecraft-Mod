package io.github.michaeljbigelow.electricitypower.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

/** Proves that game tests are found, get an empty area and can place blocks in it. */
final class SmokeTests {
    private SmokeTests() {
    }

    static void gameTestsRun(GameTestHelper helper) {
        BlockPos corner = new BlockPos(ModGameTests.WIDTH - 1, ModGameTests.HEIGHT - 1, ModGameTests.WIDTH - 1);
        helper.assertBlockPresent(Blocks.AIR, corner);
        helper.setBlock(corner, Blocks.GOLD_BLOCK);
        helper.succeedWhenBlockPresent(Blocks.GOLD_BLOCK, corner);
    }
}

package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.DimmableLight;
import io.github.michaeljbigelow.electricitypower.block.ExteriorWallLampBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** The Exterior Wall Lamp: how it turns to its power source, and when it shines. */
final class ExteriorWallLampTests {
    private static final BlockPos LAMP = new BlockPos(7, 3, 7);
    private static final int SETTLE = NetworkTests.SETTLE;

    private ExteriorWallLampTests() {
    }

    private static BlockState facing(Direction front) {
        return ModBlocks.EXTERIOR_WALL_LAMP.get().defaultBlockState().setValue(ExteriorWallLampBlock.FACING, front);
    }

    private static void click(GameTestHelper helper, BlockPos clicked, Direction side, Direction look) {
        PlacementTests.click(helper, new ItemStack(ModItems.EXTERIOR_WALL_LAMP.get()), clicked, side, look.toYRot(), 0);
    }

    private static void assertLit(GameTestHelper helper, BlockPos pos, boolean lit, int power, int light) {
        helper.assertBlockProperty(pos, ExteriorWallLampBlock.LIT, lit);
        helper.assertBlockProperty(pos, DimmableLight.POWER, power);
        helper.assertValueEqual(helper.getBlockState(pos).getLightEmission(helper.getLevel(), helper.absolutePos(pos)), light, "light");
    }

    /** Clicks the floor next to a wire, no matter from where. The lamp turns its back to the wire and shines. */
    static void turnsToTheWireNextToIt(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Block wire : List.of(ModBlocks.WIRE.get(), WiredBlocks.ALL.getFirst().straight().block().get(),
                WiredBlocks.ALL.getFirst().junction().block().get())) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                sequence.thenExecute(() -> {
                    helper.setBlock(LAMP.below(), Blocks.STONE);
                    BlockState state = wire.defaultBlockState();
                    // Turned so that one end is at the lamp
                    helper.setBlock(LAMP.relative(side), side.getAxis() == Direction.Axis.Z
                            ? state : state.rotate(helper.getLevel(), helper.absolutePos(LAMP), Rotation.CLOCKWISE_90));
                    NetworkTests.source(helper, LAMP.relative(side, 2));
                    for (Direction look : Direction.Plane.HORIZONTAL) {
                        helper.setBlock(LAMP, Blocks.AIR);
                        click(helper, LAMP.below(), Direction.UP, look);
                        helper.assertBlockProperty(LAMP, ExteriorWallLampBlock.FACING, side.getOpposite());
                    }
                }).thenExecuteAfter(SETTLE, () -> {
                    assertLit(helper, LAMP, true, 10, 12);
                    helper.setBlock(LAMP.relative(side), Blocks.AIR);
                }).thenExecuteAfter(SETTLE, () -> {
                    assertLit(helper, LAMP, false, 10, 0);
                    helper.setBlock(LAMP, Blocks.AIR);
                    helper.setBlock(LAMP.relative(side, 2), Blocks.AIR);
                });
            }
        }
        sequence.thenSucceed();
    }

    /** The clicked wire comes before others. A clicked wall without a wire does not. */
    static void clickedWireComesFirst(GameTestHelper helper) {
        BlockState junction = ModBlocks.WIRE_JUNCTION.get().defaultBlockState();
        for (Direction clicked : Direction.Plane.HORIZONTAL) {
            for (Direction other : Direction.Plane.HORIZONTAL) {
                if (clicked != other) {
                    Direction.Plane.HORIZONTAL.forEach(side -> helper.setBlock(LAMP.relative(side), Blocks.AIR));
                    helper.setBlock(LAMP.relative(clicked), junction);
                    helper.setBlock(LAMP.relative(other), junction);
                    helper.setBlock(LAMP, Blocks.AIR);
                    click(helper, LAMP.relative(clicked), clicked.getOpposite(), other);
                    helper.assertBlockProperty(LAMP, ExteriorWallLampBlock.FACING, clicked.getOpposite());

                    helper.setBlock(LAMP.relative(clicked), Blocks.STONE);
                    helper.setBlock(LAMP, Blocks.AIR);
                    click(helper, LAMP.relative(clicked), clicked.getOpposite(), clicked);
                    helper.assertBlockProperty(LAMP, ExteriorWallLampBlock.FACING, other.getOpposite());

                    helper.setBlock(LAMP.relative(other), Blocks.AIR);
                    helper.setBlock(LAMP, Blocks.AIR);
                    click(helper, LAMP.relative(clicked), clicked.getOpposite(), other);
                    helper.assertBlockProperty(LAMP, ExteriorWallLampBlock.FACING, clicked.getOpposite());
                }
            }
        }
        helper.succeed();
    }

    /** Power only gets in at the back. */
    static void needsPowerAtTheBack(GameTestHelper helper) {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            BlockPos lamp = new BlockPos(2 + 4 * (front.ordinal() - 2), 3, 7);
            helper.setBlock(lamp, facing(front));
            for (Direction side : Direction.values()) {
                if (side != front.getOpposite()) {
                    NetworkTests.source(helper, lamp.relative(side));
                }
            }
        }
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    for (Direction front : Direction.Plane.HORIZONTAL) {
                        BlockPos lamp = new BlockPos(2 + 4 * (front.ordinal() - 2), 3, 7);
                        helper.assertBlockProperty(lamp, ExteriorWallLampBlock.LIT, false);
                        NetworkTests.source(helper, lamp.relative(front.getOpposite()));
                    }
                })
                .thenExecuteAfter(SETTLE, () -> {
                    for (Direction front : Direction.Plane.HORIZONTAL) {
                        helper.assertBlockProperty(new BlockPos(2 + 4 * (front.ordinal() - 2), 3, 7), ExteriorWallLampBlock.LIT, true);
                    }
                })
                .thenSucceed();
    }

    /** The lamp is directly behind the dimmer. */
    static void canBeDimmed(GameTestHelper helper) {
        BlockPos dimmer = LAMP.south();
        NetworkTests.source(helper, dimmer.south());
        helper.setBlock(LAMP, facing(Direction.NORTH));
        int[] light = {0, 1, 2, 4, 5, 6, 7, 8, 10, 11, 12};
        var sequence = helper.startSequence();
        for (int dial = 10; dial >= 0; dial--) {
            int step = dial;
            sequence.thenExecute(() -> helper.setBlock(dimmer, DimmerTests.state(Direction.UP, step)))
                    .thenExecuteAfter(SETTLE, () -> {
                        assertLit(helper, LAMP, step > 0, step > 0 ? step : 10, light[step]);
                        if (step > 0) {
                            helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(LAMP)).load(),
                                    (long) step, "load");
                        }
                    });
        }
        sequence.thenSucceed();
    }

    /** Ten lamps are as much as a generator can supply. With one more, all of them are dark. */
    static void countsAsLoad(GameTestHelper helper) {
        BlockPos generator = new BlockPos(1, 3, 7);
        PowerLimitTests.burningGenerator(helper, generator);
        for (int i = 1; i <= 11; i++) {
            helper.setBlock(generator.east(i), ModBlocks.WIRE_JUNCTION.get());
            if (i <= 10) {
                helper.setBlock(generator.east(i).north(), facing(Direction.NORTH));
            }
        }
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertLit(helper, generator.east(10).north(), true, 10, 12);
                    helper.setBlock(generator.east(11).north(), facing(Direction.NORTH));
                })
                .thenExecuteAfter(SETTLE, () -> {
                    for (int i = 1; i <= 11; i++) {
                        assertLit(helper, generator.east(i).north(), false, 10, 0);
                    }
                    helper.setBlock(generator.east(5).north(), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> assertLit(helper, generator.east(10).north(), true, 10, 12))
                .thenSucceed();
    }

    /** A command cannot turn it on without power. */
    static void correctsItsState(GameTestHelper helper) {
        helper.setBlock(LAMP, facing(Direction.NORTH));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> helper.setBlock(LAMP,
                        facing(Direction.NORTH).setValue(ExteriorWallLampBlock.LIT, true).setValue(DimmableLight.POWER, 3)))
                .thenExecuteAfter(SETTLE, () -> assertLit(helper, LAMP, false, 10, 0))
                .thenSucceed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        ItemStack glass = new ItemStack(Items.GLASS);
        CraftingInput input = CraftingInput.of(3, 3, List.of(copper, copper, copper, glass, new ItemStack(Items.GLOWSTONE_DUST),
                glass, ItemStack.EMPTY, new ItemStack(ModItems.WIRE.get()), ItemStack.EMPTY));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.EXTERIOR_WALL_LAMP.get()), "The recipe makes " + result);
        helper.succeed();
    }
}

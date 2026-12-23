package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.DimmableLight;
import io.github.michaeljbigelow.electricitypower.block.ElectricFireplaceBlock;
import io.github.michaeljbigelow.electricitypower.block.FireplaceStyle;
import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.menu.ElectricFireplaceMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The Electric Fireplace: where it takes power from, its light, its heat and its dialog. */
final class ElectricFireplaceTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    /** The fireplace faces north, so its back is in the south. */
    private static final BlockPos FIREPLACE = new BlockPos(7, 3, 9);
    private static final BlockPos DIMMER = FIREPLACE.south(2);

    private ElectricFireplaceTests() {
    }

    private static BlockState state() {
        return ModBlocks.ELECTRIC_FIREPLACE.get().defaultBlockState().setValue(ElectricFireplaceBlock.FACING, Direction.NORTH);
    }

    /** A source, a dimmer and a wire to the back of the fireplace. */
    private static void dimmedFireplace(GameTestHelper helper, int dial) {
        NetworkTests.source(helper, DIMMER.south());
        helper.setBlock(DIMMER, DimmerTests.state(Direction.UP, dial));
        NetworkTests.wire(helper, FIREPLACE.south(), Direction.NORTH);
        helper.setBlock(FIREPLACE, state());
    }

    /** Puts a source next to the block at a side, so that it has power if it can take any. */
    private static void assertPowers(GameTestHelper helper, GameTestSequence sequence, Direction side, BlockState block,
            boolean expected) {
        BlockPos pos = FIREPLACE.relative(side);
        sequence.thenExecute(() -> {
            helper.setBlock(FIREPLACE, state());
            helper.setBlock(pos, block);
            NetworkTests.source(helper, pos.relative(side));
        }).thenExecuteAfter(SETTLE, () -> {
            helper.assertTrue(helper.getBlockState(FIREPLACE).getValue(ElectricFireplaceBlock.LIT) == expected,
                    block + " at " + side + " should " + (expected ? "" : "not ") + "power the fireplace");
            helper.setBlock(pos.relative(side), Blocks.AIR);
            helper.setBlock(pos, Blocks.AIR);
        }).thenIdle(SETTLE);
    }

    /** A wire junction gives power to all sides. Only the back and the bottom of the fireplace take it. */
    static void takesPowerAtBackAndBottom(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction side : Direction.values()) {
            assertPowers(helper, sequence, side, ModBlocks.WIRE_JUNCTION.get().defaultBlockState(),
                    side == Direction.SOUTH || side == Direction.DOWN);
        }
        sequence.thenSucceed();
    }

    static void takesPowerOnlyFromWires(GameTestHelper helper) {
        WiredBlocks.Copies copies = WiredBlocks.ALL.getFirst();
        var sequence = helper.startSequence();
        for (Direction side : new Direction[] {Direction.SOUTH, Direction.DOWN}) {
            assertPowers(helper, sequence, side, copies.junction().block().get().defaultBlockState(), true);
            assertPowers(helper, sequence, side, ModBlocks.CREATIVE_POWER_SOURCE.get().defaultBlockState(), false);
            assertPowers(helper, sequence, side, ModBlocks.SWITCH.get().defaultBlockState().setValue(SwitchBlock.ON, true), false);
            // It works again with a wire at the same place.
            assertPowers(helper, sequence, side, ModBlocks.WIRE_JUNCTION.get().defaultBlockState(), true);
        }
        sequence.thenSucceed();
    }

    static void lightAndLoadFollowThePower(GameTestHelper helper) {
        dimmedFireplace(helper, 10);
        int[] light = {0, 1, 3, 4, 6, 7, 8, 10, 11, 13, 14};
        var sequence = helper.startSequence();
        for (int dial : new int[] {10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0, 1, 5, 10}) {
            sequence.thenExecute(() -> helper.setBlock(DIMMER, DimmerTests.state(Direction.UP, dial)))
                    .thenExecuteAfter(SETTLE, () -> {
                        BlockState state = helper.getBlockState(FIREPLACE);
                        helper.assertBlockProperty(FIREPLACE, ElectricFireplaceBlock.LIT, dial > 0);
                        helper.assertBlockProperty(FIREPLACE, DimmableLight.POWER, dial > 0 ? dial : 10);
                        helper.assertValueEqual(state.getLightEmission(helper.getLevel(), helper.absolutePos(FIREPLACE)),
                                light[dial], "light at " + dial);
                        if (dial > 0) {
                            helper.assertValueEqual(
                                    NetworkTests.network(helper).circuit(helper.absolutePos(FIREPLACE)).load(), 5L * dial, "load");
                        }
                    });
        }
        sequence.thenSucceed();
    }

    /** Snow in every column in front of the fireplace. The heat reaches 6 blocks at full power, and 1 block at a tenth of it. */
    private static void snow(GameTestHelper helper) {
        for (int distance = 1; distance <= 8; distance++) {
            helper.setBlock(FIREPLACE.north(distance).below(), Blocks.STONE);
            helper.setBlock(FIREPLACE.north(distance), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1));
        }
    }

    private static void assertSnow(GameTestHelper helper, int melted) {
        for (int distance = 1; distance <= 8; distance++) {
            helper.assertBlockPresent(distance <= melted ? Blocks.AIR : Blocks.SNOW, FIREPLACE.north(distance));
        }
    }

    static void heatMeltsSnow(GameTestHelper helper) {
        dimmedFireplace(helper, 1);
        snow(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertSnow(helper, 1))
                .thenIdle(200)
                .thenExecute(() -> {
                    assertSnow(helper, 1);
                    helper.setBlock(DIMMER, DimmerTests.state(Direction.UP, 10));
                })
                .thenWaitUntil(() -> assertSnow(helper, 6))
                .thenIdle(200)
                .thenExecute(() -> assertSnow(helper, 6))
                .thenSucceed();
    }

    static void heatDoesNotPassWalls(GameTestHelper helper) {
        dimmedFireplace(helper, 10);
        BlockPos ice = FIREPLACE.north(3);
        for (Direction side : Direction.values()) {
            helper.setBlock(ice.relative(side), Blocks.STONE);
        }
        helper.setBlock(ice, Blocks.ICE);
        helper.startSequence()
                .thenIdle(600)
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.ICE, ice);
                    helper.setBlock(ice.south(), Blocks.AIR);
                })
                // The water flows out of the opening.
                .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.WATER, ice))
                .thenSucceed();
    }

    /** With half of the power, half as much frost goes away. */
    static void heatThawsAnimals(GameTestHelper helper) {
        dimmedFireplace(helper, 5);
        BlockPos stand = FIREPLACE.north(2);
        helper.setBlock(stand.below(), Blocks.STONE);
        var cow = helper.spawnWithNoFreeWill(EntityTypes.COW, stand);
        var far = helper.spawnWithNoFreeWill(EntityTypes.COW, FIREPLACE.north(7));
        helper.setBlock(FIREPLACE.north(7).below(), Blocks.STONE);
        cow.setTicksFrozen(100_000);
        far.setTicksFrozen(100_000);
        helper.startSequence()
                .thenExecuteAfter(100, () -> {
                    // Without powder snow, everybody thaws by 2 ticks per tick anyway.
                    int thawed = far.getTicksFrozen() - cow.getTicksFrozen();
                    helper.assertTrue(thawed >= 4 * 20 && thawed <= 6 * 20, "thawed by " + thawed);
                })
                .thenSucceed();
    }

    static void dialogChangesTheStyle(GameTestHelper helper) {
        dimmedFireplace(helper, 7);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(FIREPLACE, ElectricFireplaceBlock.STYLE, FireplaceStyle.FLAMES);
                    ElectricFireplaceMenu menu = (ElectricFireplaceMenu) ModBlocks.ELECTRIC_FIREPLACE.get()
                            .dialog(helper.getLevel(), helper.absolutePos(FIREPLACE)).createMenu(1, player.getInventory(), player);
                    helper.assertValueEqual(menu.power(), 7, "power");
                    helper.assertValueEqual(menu.style(), FireplaceStyle.FLAMES, "style");
                    helper.assertFalse(menu.clickMenuButton(player, 0), "the flames are already chosen");
                    helper.assertTrue(menu.clickMenuButton(player, 1), "choosing the grid");
                    menu.broadcastChanges();
                    helper.assertValueEqual(menu.style(), FireplaceStyle.GRID, "style");
                    helper.assertBlockProperty(FIREPLACE, ElectricFireplaceBlock.STYLE, FireplaceStyle.GRID);
                    helper.assertBlockProperty(FIREPLACE, DimmableLight.POWER, 7);
                    helper.assertFalse(menu.clickMenuButton(player, -1) || menu.clickMenuButton(player, 2), "no such style");
                    helper.setBlock(DIMMER, DimmerTests.state(Direction.UP, 0));
                })
                .thenExecuteAfter(SETTLE, () -> {
                    // It keeps its style while it is off.
                    helper.assertBlockProperty(FIREPLACE, ElectricFireplaceBlock.LIT, false);
                    helper.assertBlockProperty(FIREPLACE, ElectricFireplaceBlock.STYLE, FireplaceStyle.GRID);
                })
                .thenSucceed();
    }

    static void rightClickOpensTheDialog(GameTestHelper helper) {
        helper.setBlock(FIREPLACE, state());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.useBlock(FIREPLACE, player);
        helper.assertTrue(player.containerMenu instanceof ElectricFireplaceMenu, "no dialog");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    static void goesOutInAnOverload(GameTestHelper helper) {
        BlockPos generator = new BlockPos(1, 3, 9);
        PowerLimitTests.burningGenerator(helper, generator);
        for (int i = 1; i <= 7; i++) {
            helper.setBlock(generator.east(i), ModBlocks.WIRE_JUNCTION.get());
        }
        for (int i = 2; i <= 6; i += 2) {
            helper.setBlock(generator.east(i).above(), state());
        }
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    // 3 x 50 W are too much for 100 W.
                    helper.assertBlockProperty(generator.east(2).above(), ElectricFireplaceBlock.LIT, false);
                    helper.setBlock(generator.east(6).above(), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(generator.east(2).above(), ElectricFireplaceBlock.LIT, true);
                    helper.assertBlockProperty(generator.east(4).above(), ElectricFireplaceBlock.LIT, true);
                })
                .thenSucceed();
    }

    static void turnsToTheClickedWire(GameTestHelper helper) {
        ItemStack fireplace = new ItemStack(ModItems.ELECTRIC_FIREPLACE.get());
        BlockPos wire = new BlockPos(10, 2, 8);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (Direction look : Direction.Plane.HORIZONTAL) {
                BlockPos pos = wire.relative(side);
                NetworkTests.wire(helper, wire, side);
                PlacementTests.click(helper, fireplace.copy(), wire, side, look.toYRot(), 0);
                helper.assertBlockProperty(pos, ElectricFireplaceBlock.FACING, side);
                helper.setBlock(pos, Blocks.AIR);
                // At any other block, it faces the player.
                helper.setBlock(wire, Blocks.STONE);
                PlacementTests.click(helper, fireplace.copy(), wire, side, look.toYRot(), 0);
                helper.assertBlockProperty(pos, ElectricFireplaceBlock.FACING, look.getOpposite());
                helper.setBlock(pos, Blocks.AIR);
            }
        }
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack planks = new ItemStack(Items.SPRUCE_PLANKS);
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        CraftingInput input = CraftingInput.of(3, 3, List.of(planks, planks, planks,
                copper, new ItemStack(Items.GLOWSTONE_DUST), copper, iron, new ItemStack(ModItems.WIRE.get()), iron));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.ELECTRIC_FIREPLACE.get()), "The recipe makes " + result);
        helper.succeed();
    }
}

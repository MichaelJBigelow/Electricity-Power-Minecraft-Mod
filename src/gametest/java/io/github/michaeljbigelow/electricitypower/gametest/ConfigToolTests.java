package io.github.michaeljbigelow.electricitypower.gametest;

import com.mojang.serialization.JsonOps;
import io.github.michaeljbigelow.electricitypower.block.BoosterBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.UvLightBlock;
import io.github.michaeljbigelow.electricitypower.menu.ConfigToolMenu;
import io.github.michaeljbigelow.electricitypower.power.FaceWirings;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.FaceWiring;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Config Tool: which sides it can change, and what the blocks do afterwards. */
final class ConfigToolTests {
    private static final BlockPos POS = new BlockPos(7, 4, 7);
    private static final int SETTLE = NetworkTests.SETTLE;

    private ConfigToolTests() {
    }

    static void choose(GameTestHelper helper, BlockPos pos, Direction side, FaceSetting setting) {
        helper.assertTrue(FaceWirings.choose(helper.getLevel(), helper.absolutePos(pos), side, setting),
                helper.getBlockState(pos) + " cannot have " + setting + " at " + side);
    }

    private static FaceWiring wiring(GameTestHelper helper) {
        return FaceWirings.at(helper.getLevel(), helper.absolutePos(POS));
    }

    /** A wire next to the block that leads away from it. It only has power if the block gives some at that side. */
    private static void probe(GameTestHelper helper, Direction side) {
        NetworkTests.wire(helper, POS.relative(side), side);
    }

    private static void assertProbe(GameTestHelper helper, Direction side, boolean expected) {
        NetworkTests.assertEnergized(helper, POS.relative(side), expected);
    }

    /** For every state of every block: a side with another job is locked, and the others can have what they do by default. */
    static void offersOnlyFreeSides(GameTestHelper helper) {
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!(block instanceof PowerNode node)) {
                continue;
            }
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                Direction front = node.front(state);
                NodeDescriptor descriptor = node.describeNode(state);
                boolean canChange = false;
                for (Direction side : Direction.values()) {
                    Set<FaceSetting> options = node.faceOptions(state, side);
                    canChange |= !options.isEmpty();
                    if (!options.isEmpty()) {
                        helper.assertTrue(options.contains(FaceSetting.DISABLED), state + " cannot be disabled at " + side);
                        helper.assertTrue(options.contains(FaceSetting.of(descriptor, Faces.face(side))),
                                state + " cannot go back to its default at " + side);
                        // An extended piston has no plate, but it still has the middle of each side, where the marker is.
                        helper.assertTrue(state.isFaceSturdy(helper.getLevel(), helper.absolutePos(POS), side)
                                        || block == ModBlocks.VARIABLE_PISTON.get() && hasMiddle(helper, state, side),
                                state + " can be changed at " + side + ", where there is no full side");
                    }
                }
                helper.assertValueEqual(node.isConfigurable(state), canChange, "whether something can be changed about " + state);
                if (front != null && (block instanceof OutletBlock || block == ModBlocks.DOORBELL.get()
                        || block == ModBlocks.COAL_GENERATOR.get() || block == ModBlocks.PORTABLE_REACTOR.get()
                        || block == ModBlocks.POWER_BANK.get() || block == ModBlocks.ENERGY_CONVERTER.get()
                        || block == ModBlocks.MOTION_SENSOR.get())) {
                    helper.assertTrue(node.faceOptions(state, front).isEmpty(), "the front of " + state + " is not locked");
                }
            }
        }
        for (Block light : List.of(ModBlocks.UV_LIGHT.get(), ModBlocks.RECESSED_LIGHT.get())) {
            for (Direction side : Direction.values()) {
                helper.assertValueEqual(((PowerNode) light).faceOptions(light.defaultBlockState(), side),
                        side == Direction.DOWN ? FaceSetting.LOCKED : FaceSetting.ANY, light + " at " + side);
            }
        }
        for (Block block : List.of(ModBlocks.WIRE.get(), ModBlocks.LAMP.get(), ModBlocks.POWER_METER.get(), ModBlocks.CHANDELIER.get())) {
            helper.assertFalse(block instanceof PowerNode node && node.isConfigurable(block.defaultBlockState()),
                    block + " is not a full block");
        }
        helper.succeed();
    }

    private static boolean hasMiddle(GameTestHelper helper, BlockState state, Direction side) {
        VoxelShape face = state.getCollisionShape(helper.getLevel(), helper.absolutePos(POS)).getFaceShape(side);
        return !Shapes.joinIsNotEmpty(face, Block.box(5, 5, 5, 11, 11, 11), BooleanOp.ONLY_SECOND);
    }

    /** Each setting at one side of a wired block, with a source at the opposite side and then at the side itself. */
    static void settingsDecideWherePowerFlows(GameTestHelper helper) {
        Block junction = WiredBlocks.ALL.getFirst().junction().block().get();
        Direction side = Direction.EAST;
        Direction other = Direction.WEST;
        var sequence = helper.startSequence();
        for (FaceSetting setting : FaceSetting.values()) {
            sequence.thenExecute(() -> {
                helper.setBlock(POS, junction);
                if (setting != FaceSetting.BOTH) {
                    choose(helper, POS, side, setting);
                }
                NetworkTests.source(helper, POS.relative(other));
                probe(helper, side);
            }).thenExecuteAfter(SETTLE, () -> {
                NetworkTests.assertEnergized(helper, POS, true);
                assertProbe(helper, side, setting.isOutput());
                NetworkTests.source(helper, POS.relative(side));
                probe(helper, other);
            }).thenExecuteAfter(SETTLE, () -> {
                NetworkTests.assertEnergized(helper, POS, setting.isInput());
                assertProbe(helper, other, setting.isInput());
                for (BlockPos pos : List.of(POS, POS.relative(side), POS.relative(other))) {
                    helper.setBlock(pos, Blocks.AIR);
                }
            }).thenIdle(SETTLE);
        }
        sequence.thenSucceed();
    }

    /** A light that takes power at the side and has an output uses its own power, and the rest goes on. */
    static void lightPassesPowerOn(GameTestHelper helper) {
        BlockPos next = POS.east();
        helper.setBlock(POS, ModBlocks.UV_LIGHT.get());
        helper.setBlock(next, ModBlocks.UV_LIGHT.get());
        NetworkTests.source(helper, POS.west());
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(POS, UvLightBlock.LIT, false);
                    choose(helper, POS, Direction.WEST, FaceSetting.INPUT);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(POS, UvLightBlock.LIT, true);
                    helper.assertBlockProperty(next, UvLightBlock.LIT, false);
                    choose(helper, POS, Direction.EAST, FaceSetting.OUTPUT);
                    choose(helper, next, Direction.WEST, FaceSetting.INPUT);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(POS, UvLightBlock.LIT, true);
                    helper.assertBlockProperty(next, UvLightBlock.LIT, true);
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(POS)).load(), 20L, "load");
                    choose(helper, POS, Direction.WEST, FaceSetting.DISABLED);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(POS, UvLightBlock.LIT, false);
                    helper.assertBlockProperty(next, UvLightBlock.LIT, false);
                })
                .thenSucceed();
    }

    static void generatorSideCanBeClosed(GameTestHelper helper) {
        NetworkTests.source(helper, POS);
        probe(helper, Direction.EAST);
        probe(helper, Direction.WEST);
        choose(helper, POS, Direction.EAST, FaceSetting.DISABLED);
        helper.assertFalse(FaceWirings.choose(helper.getLevel(), helper.absolutePos(POS), Direction.WEST, FaceSetting.INPUT),
                "a source takes power");
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            assertProbe(helper, Direction.EAST, false);
            assertProbe(helper, Direction.WEST, true);
        }).thenSucceed();
    }

    /** Broken blocks forget their settings. Painted and turned ones keep them, and a wrench turns them as well. */
    static void settingsStayWithTheBlock(GameTestHelper helper) {
        BlockState booster = ModBlocks.BOOSTER.get().defaultBlockState().setValue(BoosterBlock.FACING, Direction.EAST);
        helper.setBlock(POS, booster);
        choose(helper, POS, Direction.WEST, FaceSetting.DISABLED);
        BlockState reversed = WrenchTests.click(helper, POS, Direction.EAST, false);
        helper.assertValueEqual(reversed.getValue(BoosterBlock.FACING), Direction.WEST, "direction of the booster");
        helper.assertValueEqual(wiring(helper), FaceWiring.DEFAULT.with(Faces.face(Direction.EAST), FaceSetting.DISABLED),
                "settings after the wrench");

        helper.setBlock(POS, Blocks.AIR);
        helper.assertTrue(wiring(helper).isDefault(), "the settings are still there without the block");

        helper.setBlock(POS, WiredBlocks.ALL.getFirst().junction().block().get());
        choose(helper, POS, Direction.UP, FaceSetting.OUTPUT);
        FaceWiring before = wiring(helper);
        helper.setBlock(POS, WiredBlocks.ALL.getLast().junction().block().get());
        helper.assertValueEqual(wiring(helper), before, "settings after painting");
        choose(helper, POS, Direction.UP, FaceSetting.BOTH);
        helper.assertTrue(wiring(helper).isDefault(), "the default is stored");
        helper.succeed();
    }

    static void settingsAreSaved(GameTestHelper helper) {
        FaceWirings wirings = new FaceWirings(Map.of(
                new BlockPos(-5, 70, 3), new FaceWiring(0).with(Faces.face(Direction.DOWN), FaceSetting.DISABLED),
                new BlockPos(8, -12, 9), new FaceWiring(0).with(Faces.face(Direction.NORTH), FaceSetting.INPUT)
                        .with(Faces.face(Direction.EAST), FaceSetting.OUTPUT).with(Faces.face(Direction.UP), FaceSetting.BOTH)));
        var saved = FaceWirings.CODEC.codec().encodeStart(JsonOps.INSTANCE, wirings).getOrThrow();
        helper.assertValueEqual(FaceWirings.CODEC.codec().parse(JsonOps.INSTANCE, saved).getOrThrow(), wirings, "loaded from " + saved);
        helper.succeed();
    }

    /** Whether the tool opens its dialog when a player right-clicks a block. Otherwise, the block itself gets the click. */
    private static boolean opensDialog(GameTestHelper helper, Block block, boolean isSneaking, GameType mode) {
        helper.setBlock(POS, block);
        Player player = helper.makeMockPlayer(mode);
        // Mock players do not get this from their mode.
        mode.updatePlayerAbilities(player.getAbilities());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CONFIG_TOOL.get()));
        player.setShiftKeyDown(isSneaking);
        BlockPos pos = helper.absolutePos(POS);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5), Direction.UP, pos, false);
        return player.getMainHandItem().onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
    }

    static void opensOnARightClick(GameTestHelper helper) {
        // Some of them do something else on a right-click without the tool.
        for (Block block : List.of(ModBlocks.OUTLET.get(), ModBlocks.SWITCH.get(), ModBlocks.AUTOMATIC_TIMER.get(),
                ModBlocks.MOTION_SENSOR.get(), ModBlocks.DOORBELL.get(), ModBlocks.RECESSED_LIGHT.get(),
                ModBlocks.TELEPORTER.get(), ModBlocks.PORTABLE_REACTOR.get())) {
            helper.assertTrue(opensDialog(helper, block, false, GameType.SURVIVAL), "no dialog for " + block);
            helper.assertFalse(opensDialog(helper, block, true, GameType.SURVIVAL), "a dialog while sneaking for " + block);
            helper.assertFalse(opensDialog(helper, block, false, GameType.ADVENTURE), "a dialog in adventure mode for " + block);
        }
        helper.assertFalse(opensDialog(helper, Blocks.STONE, false, GameType.SURVIVAL), "a dialog for stone");
        helper.succeed();
    }

    static void buttonsChangeTheBlock(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.RECESSED_LIGHT.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.above())));
        ConfigToolMenu menu = new ConfigToolMenu(1, player.getInventory(), helper.absolutePos(POS));
        helper.assertValueEqual(menu.setting(Direction.UP), FaceSetting.BOTH, "the top at first");
        helper.assertTrue(menu.clickMenuButton(player, ConfigToolMenu.button(Direction.UP, FaceSetting.INPUT)), "the top");
        helper.assertValueEqual(menu.setting(Direction.UP), FaceSetting.INPUT, "the top after the click");
        helper.assertFalse(menu.clickMenuButton(player, ConfigToolMenu.button(Direction.UP, FaceSetting.INPUT)), "the same again");
        for (FaceSetting setting : FaceSetting.values()) {
            helper.assertFalse(menu.clickMenuButton(player, ConfigToolMenu.button(Direction.DOWN, setting)), "the locked bottom");
        }
        helper.assertFalse(menu.clickMenuButton(player, -1) || menu.clickMenuButton(player, 24), "no such button");
        helper.assertTrue(menu.stillValid(player), "the dialog closes");
        GameType.ADVENTURE.updatePlayerAbilities(player.getAbilities());
        helper.assertFalse(menu.clickMenuButton(player, ConfigToolMenu.button(Direction.UP, FaceSetting.BOTH)), "in adventure mode");
        GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
        for (Block block : List.of(Blocks.STONE, ModBlocks.WIRE.get())) {
            helper.setBlock(POS, block);
            helper.assertFalse(menu.stillValid(player), "the dialog stays open for " + block);
            helper.assertFalse(menu.clickMenuButton(player, ConfigToolMenu.button(Direction.UP, FaceSetting.INPUT)), "a click on " + block);
        }
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        CraftingInput input = CraftingInput.of(3, 3, List.of(copper, ItemStack.EMPTY, copper,
                iron, new ItemStack(Items.GLASS), iron, iron, new ItemStack(Items.REDSTONE), iron));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.CONFIG_TOOL.get()), "The recipe makes " + result);
        helper.succeed();
    }
}

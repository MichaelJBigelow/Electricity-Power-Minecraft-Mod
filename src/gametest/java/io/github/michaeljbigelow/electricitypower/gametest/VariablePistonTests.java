package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.VariablePistonArmBlock;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonBlock;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonBlockEntity.Status;
import io.github.michaeljbigelow.electricitypower.menu.VariablePistonMenu;
import io.github.michaeljbigelow.electricitypower.piston.PistonSettings;
import io.github.michaeljbigelow.electricitypower.piston.PistonSettings.Setting;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The Variable Piston: where it takes its power, how it moves, what it pushes, and the dialog. */
final class VariablePistonTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    /** It pushes to the east, and the power comes from below. */
    private static final BlockPos PISTON = new BlockPos(2, 3, 8);
    private static final BlockPos SOURCE = PISTON.below();
    private static final int FAST = PistonSettings.SPEEDS;

    private VariablePistonTests() {
    }

    private static VariablePistonBlockEntity piston(GameTestHelper helper) {
        return helper.getBlockEntity(PISTON, VariablePistonBlockEntity.class);
    }

    private static BlockState state(Direction facing) {
        return ModBlocks.VARIABLE_PISTON.get().defaultBlockState().setValue(VariablePistonBlock.FACING, facing);
    }

    private static void place(GameTestHelper helper, PistonSettings settings) {
        helper.setBlock(PISTON, state(Direction.EAST));
        piston(helper).setSettings(settings);
    }

    private static BlockPos inFront(int distance) {
        return PISTON.east(distance);
    }

    private static boolean isResting(GameTestHelper helper, int extension) {
        return !piston(helper).isMoving() && piston(helper).extension() == extension;
    }

    private static void waitFor(GameTestSequence sequence, GameTestHelper helper, int extension) {
        sequence.thenWaitUntil(() -> helper.assertTrue(isResting(helper, extension),
                "The piston is at " + piston(helper).extension() + " and not at " + extension));
    }

    /** Checks every block of the arm, and that there is nothing of it behind its end. */
    private static void assertArm(GameTestHelper helper, int extension) {
        helper.assertBlockProperty(PISTON, VariablePistonBlock.EXTENDED, extension > 0);
        for (int distance = 1; distance <= PistonSettings.MAX_DISTANCE; distance++) {
            BlockPos pos = inFront(distance);
            if (distance > extension) {
                helper.assertBlockNotPresent(ModBlocks.VARIABLE_PISTON_ARM.get(), pos);
            } else {
                helper.assertBlockPresent(ModBlocks.VARIABLE_PISTON_ARM.get(), pos);
                helper.assertBlockProperty(pos, VariablePistonArmBlock.FACING, Direction.EAST);
                helper.assertBlockProperty(pos, VariablePistonArmBlock.HEAD, distance == extension);
            }
        }
        assertNothingMoves(helper);
    }

    private static void assertNothingMoves(GameTestHelper helper) {
        for (int x = 0; x < ModGameTests.WIDTH; x++) {
            helper.assertBlockNotPresent(ModBlocks.VARIABLE_PISTON_MOVING.get(), new BlockPos(x, PISTON.getY(), PISTON.getZ()));
        }
    }

    static void extendsAsFarAsChosen(GameTestHelper helper) {
        place(helper, PistonSettings.DEFAULT);
        GameTestSequence sequence = helper.startSequence();
        for (int distance = 1; distance <= PistonSettings.MAX_DISTANCE; distance++) {
            int chosen = distance;
            sequence.thenExecute(() -> {
                piston(helper).setSettings(new PistonSettings(chosen, FAST, FAST));
                NetworkTests.source(helper, SOURCE);
            });
            waitFor(sequence, helper, chosen);
            // It stays there.
            sequence.thenExecuteAfter(10, () -> {
                assertArm(helper, chosen);
                helper.setBlock(SOURCE, Blocks.AIR);
            });
            waitFor(sequence, helper, 0);
            sequence.thenExecuteAfter(10, () -> assertArm(helper, 0));
        }
        sequence.thenSucceed();
    }

    static void worksInAllDirections(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 4, 8);
        GameTestSequence sequence = helper.startSequence();
        for (Direction facing : Direction.values()) {
            sequence.thenExecute(() -> {
                helper.setBlock(pos, state(facing));
                helper.getBlockEntity(pos, VariablePistonBlockEntity.class).setSettings(new PistonSettings(2, FAST, FAST));
                helper.setBlock(pos.relative(facing), Blocks.STONE);
                NetworkTests.source(helper, pos.relative(facing.getOpposite()));
            }).thenExecuteAfter(SETTLE + 10, () -> {
                helper.assertBlockPresent(ModBlocks.VARIABLE_PISTON_ARM.get(), pos.relative(facing, 2));
                helper.assertBlockPresent(Blocks.STONE, pos.relative(facing, 3));
                helper.setBlock(pos.relative(facing, 3), Blocks.AIR);
                helper.setBlock(pos, Blocks.AIR);
                helper.setBlock(pos.relative(facing.getOpposite()), Blocks.AIR);
                helper.assertBlockPresent(Blocks.AIR, pos.relative(facing, 1));
                helper.assertBlockPresent(Blocks.AIR, pos.relative(facing, 2));
            });
        }
        sequence.thenSucceed();
    }

    /** Both ways take exactly as long as chosen, without a break between two blocks. */
    static void bothSpeedsAreIndependent(GameTestHelper helper) {
        long[] start = new long[1];
        place(helper, PistonSettings.DEFAULT);
        GameTestSequence sequence = helper.startSequence();
        for (int[] speeds : new int[][] {{3, 6}, {6, 3}, {FAST, 4}}) {
            PistonSettings settings = new PistonSettings(3, speeds[0], speeds[1]);
            sequence.thenExecute(() -> {
                piston(helper).setSettings(settings);
                NetworkTests.source(helper, SOURCE);
            });
            time(sequence, helper, start, 3, 3 * settings.ticksPerBlock(true));
            sequence.thenExecute(() -> helper.setBlock(SOURCE, Blocks.AIR));
            time(sequence, helper, start, 0, 3 * settings.ticksPerBlock(false));
        }
        sequence.thenSucceed();
    }

    private static void time(GameTestSequence sequence, GameTestHelper helper, long[] start, int extension, long expected) {
        sequence.thenWaitUntil(() -> helper.assertTrue(piston(helper).isMoving(), "The piston does not move"))
                .thenExecute(() -> start[0] = helper.getLevel().getGameTime());
        waitFor(sequence, helper, extension);
        sequence.thenExecute(() -> helper.assertValueEqual(helper.getLevel().getGameTime() - start[0], expected, "ticks"));
    }

    static void takesPowerOnAllSidesButTheFront(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        for (boolean isWiredBlock : new boolean[] {false, true}) {
            for (Direction side : Direction.values()) {
                boolean works = side != Direction.EAST;
                BlockPos wire = PISTON.relative(side);
                sequence.thenExecute(() -> {
                    place(helper, PistonSettings.DEFAULT);
                    if (isWiredBlock) {
                        helper.setBlock(wire, WiredBlocks.ALL.getFirst().junction().block().get());
                    } else {
                        NetworkTests.wire(helper, wire, side);
                    }
                    NetworkTests.source(helper, wire.relative(side));
                }).thenExecuteAfter(SETTLE + 6, () -> {
                    NetworkTests.assertEnergized(helper, wire, true);
                    helper.assertValueEqual(piston(helper).status(helper.getLevel()), works ? Status.POWERED : Status.NO_POWER,
                            "status with power at the side " + side);
                    helper.assertValueEqual(piston(helper).extension(), works ? 1 : 0, "extension with power at the side " + side);
                    helper.setBlock(PISTON, Blocks.AIR);
                    helper.setBlock(wire, Blocks.AIR);
                    helper.setBlock(wire.relative(side), Blocks.AIR);
                });
            }
        }
        sequence.thenSucceed();
    }

    /** What the Config Tool has changed also counts while it is extended. */
    static void keepsTheSidesOfTheConfigTool(GameTestHelper helper) {
        BlockPos next = PISTON.north();
        place(helper, new PistonSettings(2, FAST, FAST));
        helper.setBlock(next, state(Direction.UP));
        ConfigToolTests.choose(helper, PISTON, Direction.NORTH, FaceSetting.OUTPUT);
        NetworkTests.source(helper, SOURCE);
        GameTestSequence sequence = helper.startSequence();
        waitFor(sequence, helper, 2);
        sequence.thenExecuteAfter(SETTLE + 10, () -> {
            assertArm(helper, 2);
            helper.assertBlockProperty(next, VariablePistonBlock.EXTENDED, true);
            ConfigToolTests.choose(helper, PISTON, Direction.DOWN, FaceSetting.DISABLED);
        });
        waitFor(sequence, helper, 0);
        sequence.thenExecuteAfter(SETTLE + 10, () -> {
            assertArm(helper, 0);
            helper.assertBlockProperty(next, VariablePistonBlock.EXTENDED, false);
        }).thenSucceed();
    }

    /** Also while it does not move. */
    static void usesPowerAllTheTime(GameTestHelper helper) {
        place(helper, PistonSettings.DEFAULT);
        int load = NetworkTests.network(helper).settings().variablePistonLoad();
        NetworkTests.source(helper, SOURCE);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> helper.assertValueEqual(
                NetworkTests.network(helper).circuit(helper.absolutePos(PISTON)).load(), (long) load, "load")).thenSucceed();
    }

    static void pushesBlocksAndLeavesThemThere(GameTestHelper helper) {
        place(helper, new PistonSettings(5, FAST, FAST));
        helper.setBlock(inFront(1), Blocks.STONE);
        // It picks this one up on the way.
        helper.setBlock(inFront(4), Blocks.GOLD_BLOCK);
        // This one breaks.
        helper.setBlock(inFront(5).below(), Blocks.GRASS_BLOCK);
        helper.setBlock(inFront(5), Blocks.DANDELION);
        NetworkTests.source(helper, SOURCE);
        GameTestSequence sequence = helper.startSequence();
        waitFor(sequence, helper, 5);
        sequence.thenExecute(() -> {
            assertArm(helper, 5);
            helper.assertBlockPresent(Blocks.STONE, inFront(6));
            helper.assertBlockPresent(Blocks.GOLD_BLOCK, inFront(7));
            helper.assertItemEntityCountIs(Items.DANDELION, inFront(5), 8, 1);
            helper.setBlock(SOURCE, Blocks.AIR);
        });
        waitFor(sequence, helper, 0);
        sequence.thenExecute(() -> {
            assertArm(helper, 0);
            helper.assertBlockPresent(Blocks.STONE, inFront(6));
            helper.assertBlockPresent(Blocks.GOLD_BLOCK, inFront(7));
        }).thenSucceed();
    }

    /** All the way out and back, at different speeds, together with what sticks to a slime block. */
    static void stickyPullsBlocksBack(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        for (int distance : new int[] {1, 2, 5}) {
            sequence.thenExecute(() -> {
                place(helper, new PistonSettings(distance, FAST, 5, true));
                helper.setBlock(inFront(1), Blocks.SLIME_BLOCK);
                helper.setBlock(inFront(1).above(), Blocks.GOLD_BLOCK);
                helper.setBlock(inFront(2), Blocks.STONE);
                NetworkTests.source(helper, SOURCE);
            });
            waitFor(sequence, helper, distance);
            sequence.thenExecute(() -> {
                assertArm(helper, distance);
                assertSlime(helper, distance);
                helper.setBlock(SOURCE, Blocks.AIR);
            });
            waitFor(sequence, helper, 0);
            sequence.thenExecuteAfter(2, () -> {
                assertArm(helper, 0);
                assertSlime(helper, 0);
                for (int at = 3; at <= 8; at++) {
                    helper.assertBlockPresent(Blocks.AIR, inFront(at));
                    helper.assertBlockPresent(Blocks.AIR, inFront(at).above());
                }
            });
        }
        sequence.thenSucceed();
    }

    private static void assertSlime(GameTestHelper helper, int extension) {
        helper.assertBlockPresent(Blocks.SLIME_BLOCK, inFront(extension + 1));
        helper.assertBlockPresent(Blocks.GOLD_BLOCK, inFront(extension + 1).above());
        helper.assertBlockPresent(Blocks.STONE, inFront(extension + 2));
    }

    /** It goes back without what the Sticky Piston of the game cannot pull either. */
    static void stickyLeavesWhatItCannotPull(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        for (Block block : List.of(Blocks.OBSIDIAN, Blocks.GLAZED_TERRACOTTA.pick(DyeColor.WHITE), Blocks.CHEST)) {
            sequence.thenExecute(() -> {
                place(helper, new PistonSettings(3, FAST, FAST, true));
                NetworkTests.source(helper, SOURCE);
            });
            waitFor(sequence, helper, 3);
            sequence.thenExecute(() -> {
                helper.setBlock(inFront(4), block);
                helper.setBlock(SOURCE, Blocks.AIR);
            });
            waitFor(sequence, helper, 0);
            sequence.thenExecute(() -> {
                assertArm(helper, 0);
                helper.assertBlockPresent(block, inFront(4));
                helper.setBlock(inFront(4), Blocks.AIR);
            });
        }
        sequence.thenSucceed();
    }

    /** In the middle of a block on the way back: loading the world, and breaking the piston. */
    static void stickyLosesNothingOnTheWayBack(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        for (boolean isBroken : new boolean[] {false, true}) {
            sequence.thenExecute(() -> {
                place(helper, new PistonSettings(3, FAST, 3, true));
                helper.setBlock(inFront(1), Blocks.STONE);
                NetworkTests.source(helper, SOURCE);
            });
            waitFor(sequence, helper, 3);
            sequence.thenExecute(() -> helper.setBlock(SOURCE, Blocks.AIR))
                    .thenWaitUntil(() -> helper.assertTrue(piston(helper).isMoving() && piston(helper).extension() == 2, "not there yet"))
                    .thenExecuteAfter(5, () -> {
                        helper.assertBlockPresent(ModBlocks.VARIABLE_PISTON_MOVING.get(), inFront(2));
                        helper.assertBlockPresent(Blocks.AIR, inFront(3));
                        if (isBroken) {
                            helper.setBlock(PISTON, Blocks.AIR);
                            assertNothingMoves(helper);
                            helper.assertBlockPresent(Blocks.AIR, inFront(1));
                            helper.assertBlockPresent(Blocks.STONE, inFront(2));
                        } else {
                            reload(helper, helper.absolutePos(PISTON));
                            reload(helper, helper.absolutePos(inFront(2)));
                        }
                    });
            if (!isBroken) {
                waitFor(sequence, helper, 0);
                sequence.thenExecute(() -> {
                    assertArm(helper, 0);
                    helper.assertBlockPresent(Blocks.STONE, inFront(1));
                });
            }
        }
        sequence.thenSucceed();
    }

    /** The plate changes its look right away, retracted and extended, and what is there follows the new setting. */
    static void switchMakesItSticky(GameTestHelper helper) {
        place(helper, new PistonSettings(2, FAST, FAST));
        helper.setBlock(inFront(1), Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        VariablePistonMenu menu = (VariablePistonMenu) ModBlocks.VARIABLE_PISTON.get()
                .dialog(helper.getLevel(), helper.absolutePos(PISTON)).createMenu(1, player.getInventory(), player);
        helper.assertFalse(menu.clickMenuButton(player, VariablePistonMenu.NOT_STICKY_BUTTON), "it is not sticky at first");
        helper.assertTrue(menu.clickMenuButton(player, VariablePistonMenu.STICKY_BUTTON), "the switch does nothing");
        helper.assertValueEqual(menu.settings(), new PistonSettings(2, FAST, FAST, true), "settings in the dialog");
        helper.assertValueEqual(piston(helper).settings(), new PistonSettings(2, FAST, FAST, true), "settings of the block");
        helper.assertBlockProperty(PISTON, VariablePistonBlock.STICKY, true);
        helper.assertTrue(menu.clickMenuButton(player, VariablePistonMenu.button(Setting.DISTANCE, 3)), "the distance");
        helper.assertTrue(piston(helper).settings().sticky(), "a different setting has changed the switch");
        NetworkTests.source(helper, SOURCE);
        GameTestSequence sequence = helper.startSequence();
        waitFor(sequence, helper, 3);
        sequence.thenExecute(() -> {
            helper.assertBlockProperty(inFront(3), VariablePistonArmBlock.STICKY, true);
            helper.assertBlockProperty(inFront(2), VariablePistonArmBlock.STICKY, false);
            helper.assertTrue(menu.clickMenuButton(player, VariablePistonMenu.NOT_STICKY_BUTTON), "the switch does not go back");
            helper.assertBlockProperty(PISTON, VariablePistonBlock.STICKY, false);
            helper.assertBlockProperty(inFront(3), VariablePistonArmBlock.STICKY, false);
            helper.setBlock(SOURCE, Blocks.AIR);
        });
        waitFor(sequence, helper, 0);
        sequence.thenExecute(() -> {
            assertArm(helper, 0);
            helper.assertBlockPresent(Blocks.STONE, inFront(4));
        }).thenSucceed();
    }

    static void waitsUntilTheWayIsFree(GameTestHelper helper) {
        place(helper, new PistonSettings(4, FAST, FAST));
        helper.setBlock(inFront(3), Blocks.OBSIDIAN);
        NetworkTests.source(helper, SOURCE);
        GameTestSequence sequence = helper.startSequence();
        waitFor(sequence, helper, 2);
        sequence.thenExecuteAfter(20, () -> {
            assertArm(helper, 2);
            helper.assertBlockPresent(Blocks.OBSIDIAN, inFront(3));
            helper.assertValueEqual(piston(helper).status(helper.getLevel()), Status.BLOCKED, "status");
            helper.setBlock(inFront(3), Blocks.AIR);
        });
        waitFor(sequence, helper, 4);
        sequence.thenExecuteAfter(1, () -> {
            assertArm(helper, 4);
            helper.assertValueEqual(piston(helper).status(helper.getLevel()), Status.POWERED, "status");
        }).thenSucceed();
    }

    /** Twelve blocks, like a normal piston. */
    static void pushesTwelveBlocksAtMost(GameTestHelper helper) {
        place(helper, new PistonSettings(1, FAST, FAST));
        for (int distance = 1; distance <= 13; distance++) {
            helper.setBlock(inFront(distance), Blocks.STONE);
        }
        NetworkTests.source(helper, SOURCE);
        GameTestSequence sequence = helper.startSequence().thenExecuteAfter(20, () -> {
            assertArm(helper, 0);
            helper.setBlock(inFront(13), Blocks.AIR);
        });
        waitFor(sequence, helper, 1);
        sequence.thenExecute(() -> {
            for (int distance = 2; distance <= 13; distance++) {
                helper.assertBlockPresent(Blocks.STONE, inFront(distance));
            }
        }).thenSucceed();
    }

    static void turnsBackWhenThePowerIsGone(GameTestHelper helper) {
        place(helper, new PistonSettings(5, 4, FAST));
        NetworkTests.source(helper, SOURCE);
        GameTestSequence sequence = helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(piston(helper).extension() == 3, "not there yet"))
                .thenExecute(() -> helper.setBlock(SOURCE, Blocks.AIR));
        waitFor(sequence, helper, 0);
        sequence.thenExecute(() -> assertArm(helper, 0)).thenSucceed();
    }

    static void newDistanceCountsRightAway(GameTestHelper helper) {
        place(helper, new PistonSettings(5, FAST, FAST));
        NetworkTests.source(helper, SOURCE);
        GameTestSequence sequence = helper.startSequence();
        for (int distance : new int[] {5, 2, 4}) {
            sequence.thenExecute(() -> piston(helper).setSettings(new PistonSettings(distance, FAST, FAST)));
            waitFor(sequence, helper, distance);
            sequence.thenExecute(() -> assertArm(helper, distance));
        }
        sequence.thenSucceed();
    }

    /** Whichever part is broken, all of it is gone, and it drops once. */
    static void breaksAsAWhole(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        for (int part = 0; part <= 3; part++) {
            BlockPos broken = inFront(part);
            sequence.thenExecute(() -> {
                place(helper, new PistonSettings(3, FAST, FAST));
                NetworkTests.source(helper, SOURCE);
            });
            waitFor(sequence, helper, 3);
            sequence.thenExecute(() -> {
                helper.getLevel().destroyBlock(helper.absolutePos(broken), true);
                for (int distance = 0; distance <= 3; distance++) {
                    helper.assertBlockPresent(Blocks.AIR, inFront(distance));
                }
                helper.assertItemEntityCountIs(ModItems.VARIABLE_PISTON.get(), PISTON, 8, 1);
                helper.killAllEntities();
                helper.setBlock(SOURCE, Blocks.AIR);
            });
        }
        sequence.thenSucceed();
    }

    /** What it is pushing at that moment is not lost. */
    static void canBreakWhileItMoves(GameTestHelper helper) {
        place(helper, new PistonSettings(3, 2, 2));
        helper.setBlock(inFront(1), Blocks.STONE);
        NetworkTests.source(helper, SOURCE);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(piston(helper).extension() == 2, "not there yet"))
                .thenExecuteAfter(5, () -> {
                    helper.assertBlockPresent(ModBlocks.VARIABLE_PISTON_MOVING.get(), inFront(2));
                    helper.assertBlockPresent(ModBlocks.VARIABLE_PISTON_MOVING.get(), inFront(3));
                    helper.setBlock(PISTON, Blocks.AIR);
                    assertNothingMoves(helper);
                    helper.assertBlockPresent(Blocks.AIR, inFront(1));
                    helper.assertBlockPresent(Blocks.AIR, inFront(2));
                    helper.assertBlockPresent(Blocks.STONE, inFront(3));
                }).thenSucceed();
    }

    static void pushesEntities(GameTestHelper helper) {
        place(helper, new PistonSettings(4, 4, 4));
        for (int distance = 1; distance <= 6; distance++) {
            helper.setBlock(inFront(distance).below(), Blocks.STONE);
        }
        Entity stand = helper.spawn(EntityTypes.ARMOR_STAND, inFront(1));
        NetworkTests.source(helper, SOURCE);
        GameTestSequence sequence = helper.startSequence();
        waitFor(sequence, helper, 4);
        sequence.thenExecute(() -> {
            double plate = helper.absolutePos(inFront(5)).getX();
            helper.assertTrue(stand.getBoundingBox().minX >= plate - 1e-3 && stand.getBoundingBox().minX < plate + 0.5,
                    "The armor stand is at " + stand.position() + " and the plate at " + plate);
        }).thenSucceed();
    }

    /** Somebody on top goes up with it, also slowly. Higher up, the ceiling of the test would be in the way. */
    static void liftsEntities(GameTestHelper helper) {
        helper.setBlock(PISTON, state(Direction.UP));
        piston(helper).setSettings(new PistonSettings(2, 3, 3));
        Entity stand = helper.spawn(EntityTypes.ARMOR_STAND, PISTON.above());
        NetworkTests.source(helper, SOURCE);
        GameTestSequence sequence = helper.startSequence();
        waitFor(sequence, helper, 2);
        sequence.thenExecuteAfter(5, () -> {
            double height = stand.getY() - helper.absolutePos(PISTON).getY();
            helper.assertTrue(Math.abs(height - 3) < 0.05, "The armor stand is " + height + " blocks above the piston");
            helper.setBlock(SOURCE, Blocks.AIR);
        });
        waitFor(sequence, helper, 0);
        sequence.thenExecuteAfter(10, () -> {
            double height = stand.getY() - helper.absolutePos(PISTON).getY();
            helper.assertTrue(Math.abs(height - 1) < 0.05, "The armor stand is " + height + " blocks above the piston");
        }).thenSucceed();
    }

    static void dialogChangesTheSettings(GameTestHelper helper) {
        place(helper, PistonSettings.DEFAULT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        VariablePistonMenu menu = (VariablePistonMenu) ModBlocks.VARIABLE_PISTON.get()
                .dialog(helper.getLevel(), helper.absolutePos(PISTON)).createMenu(1, player.getInventory(), player);
        helper.assertValueEqual(menu.settings(), PistonSettings.DEFAULT, "settings at first");
        helper.assertValueEqual(menu.status(), Status.NO_POWER, "status");
        for (Setting setting : Setting.values()) {
            for (int value = setting.first(); value <= setting.last(); value++) {
                PistonSettings before = menu.settings();
                boolean isNew = before.get(setting) != value;
                helper.assertTrue(menu.clickMenuButton(player, VariablePistonMenu.button(setting, value)) == isNew, setting + " " + value);
                helper.assertValueEqual(menu.settings(), before.with(setting, value), "settings in the dialog");
                helper.assertValueEqual(piston(helper).settings(), before.with(setting, value), "settings of the block");
            }
            helper.assertFalse(menu.clickMenuButton(player, VariablePistonMenu.button(setting, 0)), "too little");
            helper.assertFalse(menu.clickMenuButton(player, VariablePistonMenu.button(setting, setting.last() + 1)), "too much");
        }
        for (int button : new int[] {-1, VariablePistonMenu.STICKY_BUTTON + 1}) {
            helper.assertFalse(menu.clickMenuButton(player, button), "button " + button + " changes something");
        }
        // Somebody else changes it.
        piston(helper).setSettings(new PistonSettings(2, 3, 4));
        menu.broadcastChanges();
        helper.assertValueEqual(menu.settings(), new PistonSettings(2, 3, 4), "settings");
        helper.setBlock(PISTON, Blocks.STONE);
        helper.assertFalse(menu.clickMenuButton(player, VariablePistonMenu.button(Setting.DISTANCE, 5)), "the block is gone");
        helper.succeed();
    }

    static void sneakingOpensTheDialog(GameTestHelper helper) {
        place(helper, new PistonSettings(2, FAST, FAST));
        NetworkTests.source(helper, SOURCE);
        GameTestSequence sequence = helper.startSequence();
        waitFor(sequence, helper, 2);
        sequence.thenExecute(() -> {
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            try {
                player.setPos(Vec3.atCenterOf(helper.absolutePos(PISTON.north(2))));
                click(helper, player, PISTON);
                helper.assertFalse(player.containerMenu instanceof VariablePistonMenu, "a dialog without sneaking");
                player.setShiftKeyDown(true);
                for (ItemStack stack : List.of(ItemStack.EMPTY, new ItemStack(Items.IRON_SWORD))) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    for (BlockPos pos : List.of(PISTON, inFront(1), inFront(2))) {
                        click(helper, player, pos);
                        helper.assertTrue(player.containerMenu instanceof VariablePistonMenu, "no dialog at " + pos + " with " + stack);
                        helper.assertTrue(player.containerMenu.stillValid(player), "the dialog closes again");
                        player.closeContainer();
                    }
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
                click(helper, player, PISTON);
                helper.assertFalse(player.containerMenu instanceof VariablePistonMenu, "a dialog with a block in the hand");
                helper.assertBlockPresent(Blocks.STONE, PISTON.north());
            } finally {
                helper.getLevel().getServer().getPlayerList().remove(player);
            }
        }).thenSucceed();
    }

    private static void click(GameTestHelper helper, ServerPlayer player, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.NORTH, 0.5), Direction.NORTH, pos, false));
    }

    /** As if the world had been closed in the middle of a block, with the power on and with the power gone afterwards. */
    static void goesOnAfterLoading(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        for (boolean staysPowered : new boolean[] {true, false}) {
            sequence.thenExecute(() -> {
                place(helper, new PistonSettings(3, 4, 4));
                helper.setBlock(inFront(1), Blocks.STONE);
                NetworkTests.source(helper, SOURCE);
            }).thenWaitUntil(() -> helper.assertTrue(piston(helper).extension() == 2, "not there yet")).thenExecuteAfter(4, () -> {
                if (!staysPowered) {
                    helper.setBlock(SOURCE, Blocks.AIR);
                }
                for (BlockPos pos : List.of(PISTON, inFront(2), inFront(3))) {
                    reload(helper, helper.absolutePos(pos));
                }
                helper.assertTrue(piston(helper).isMoving(), "The piston has forgotten that it moves");
            });
            waitFor(sequence, helper, staysPowered ? 3 : 0);
            sequence.thenExecute(() -> {
                assertArm(helper, staysPowered ? 3 : 0);
                BlockPos stone = inFront(staysPowered ? 4 : 3);
                helper.assertBlockPresent(Blocks.STONE, stone);
                helper.setBlock(stone, Blocks.AIR);
                helper.setBlock(PISTON, Blocks.AIR);
                helper.setBlock(SOURCE, Blocks.AIR);
            });
        }
        sequence.thenSucceed();
    }

    private static void reload(GameTestHelper helper, BlockPos pos) {
        BlockEntity old = helper.getLevel().getBlockEntity(pos);
        BlockEntity loaded = BlockEntity.loadStatic(pos, old.getBlockState(),
                old.saveWithFullMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        helper.getLevel().removeBlockEntity(pos);
        helper.getLevel().setBlockEntity(loaded);
    }

    static void keepsItsSettings(GameTestHelper helper) {
        place(helper, new PistonSettings(4, 2, 6, true));
        var saved = piston(helper).saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.assertValueEqual(List.of(saved.getIntOr("distance", -1), saved.getIntOr("outward", -1), saved.getIntOr("inward", -1)),
                List.of(4, 2, 6), "saved settings");
        helper.assertTrue(saved.getBooleanOr("sticky", false), "It has forgotten that it is sticky");
        helper.succeed();
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        for (Direction look : Direction.values()) {
            BlockPos pos = new BlockPos(2 * look.ordinal() + 2, 2, 8);
            WireTests.placeLooking(helper, new ItemStack(ModItems.VARIABLE_PISTON.get()), pos, look);
            helper.assertBlockProperty(pos, VariablePistonBlock.FACING, look.getOpposite());
        }
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(iron, iron, iron,
                new ItemStack(Items.REDSTONE), new ItemStack(Blocks.PISTON), new ItemStack(Items.REDSTONE),
                iron, new ItemStack(ModItems.WIRE.get()), iron)), ModItems.VARIABLE_PISTON.get());
        helper.succeed();
    }
}

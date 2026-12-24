package io.github.michaeljbigelow.electricitypower.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import io.github.michaeljbigelow.electricitypower.block.TeleporterBlock;
import io.github.michaeljbigelow.electricitypower.block.TeleporterBlockEntity;
import io.github.michaeljbigelow.electricitypower.menu.TeleporterMenu;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.teleporter.TeleporterDirectory;
import io.github.michaeljbigelow.electricitypower.teleporter.TeleporterTrips;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.jspecify.annotations.Nullable;

/** The Teleporter: where it takes its power, when a trip starts and where it ends, and the dialog. */
final class TeleporterTests {
    private static final BlockPos HERE = new BlockPos(3, 3, 7);
    private static final BlockPos THERE = new BlockPos(12, 3, 7);
    private static final int SETTLE = NetworkTests.SETTLE;

    private TeleporterTests() {
    }

    private static void teleporter(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.TELEPORTER.get());
    }

    private static TeleporterBlockEntity blockEntity(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, TeleporterBlockEntity.class);
    }

    private static GlobalPos place(GameTestHelper helper, BlockPos pos) {
        return GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(pos));
    }

    /** Two of them. Only the first one has power, and it leads to the second one. */
    private static void pair(GameTestHelper helper) {
        teleporter(helper, HERE);
        teleporter(helper, THERE);
        NetworkTests.source(helper, HERE.below());
        blockEntity(helper, HERE).setDestination(place(helper, THERE));
    }

    private static void assertPowered(GameTestHelper helper, BlockPos pos, boolean expected) {
        helper.assertBlockProperty(pos, TeleporterBlock.POWERED, expected);
        helper.assertValueEqual(helper.getBlockState(pos).getLightEmission(helper.getLevel(), helper.absolutePos(pos)),
                expected ? TeleporterBlock.LIGHT : TeleporterBlock.LIGHT_WITHOUT_POWER, "light");
    }

    /**
     * A player with a client that does not exist. The one of {@link GameTestHelper#makeMockServerPlayerInLevel()} cannot open a
     * dialog that sends more to the client than its title.
     */
    private static ServerPlayer join(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommonListenerCookie cookie =
                CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "teleporter-test"), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override
            public OptionalInt openMenu(@Nullable MenuProvider provider) {
                containerMenu = provider.createMenu(1, getInventory(), this);
                return OptionalInt.of(1);
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    /** Runs a test with a player on the server, who leaves in the end. */
    private static void withPlayer(GameTestHelper helper, Consumer<ServerPlayer> test) {
        ServerPlayer player = join(helper);
        try {
            test.accept(player);
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    private static Vec3 onTopOf(GameTestHelper helper, BlockPos pos) {
        return Vec3.atBottomCenterOf(helper.absolutePos(pos.above()));
    }

    private static void stand(ServerPlayer player, Vec3 place) {
        player.setPos(place);
        player.setOnGround(true);
    }

    private static void holdSneakKey(ServerPlayer player, boolean isDown) {
        player.setLastClientInput(new Input(false, false, false, false, false, isDown, false));
        TeleporterTrips.tick(player);
    }

    private static void pressSneakKey(ServerPlayer player) {
        holdSneakKey(player, false);
        holdSneakKey(player, true);
    }

    private static void assertIsAt(GameTestHelper helper, ServerPlayer player, Vec3 expected, String when) {
        helper.assertTrue(player.position().distanceTo(expected) < 0.01,
                when + ", the player is at " + player.position() + " and not at " + expected);
    }

    static void takesPowerOnAllSidesButTheTop(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction side : Direction.values()) {
            boolean works = side != Direction.UP;
            BlockPos wire = HERE.relative(side);
            sequence.thenExecute(() -> {
                teleporter(helper, HERE);
                NetworkTests.wire(helper, wire, side);
                NetworkTests.source(helper, wire.relative(side));
            }).thenExecuteAfter(SETTLE, () -> {
                NetworkTests.assertEnergized(helper, wire, true);
                assertPowered(helper, HERE, works);
                helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(wire)).load(),
                        works ? 200L : 0L, "load with a wire at the side " + side);
                helper.setBlock(wire.relative(side), Blocks.AIR);
            }).thenExecuteAfter(SETTLE, () -> {
                assertPowered(helper, HERE, false);
                helper.setBlock(wire, Blocks.AIR);
            });
        }
        sequence.thenSucceed();
    }

    /** A burning Coal Generator supplies 100 W, so it takes two of them. */
    static void needs200Watts(GameTestHelper helper) {
        teleporter(helper, HERE);
        PowerLimitTests.burningGenerator(helper, HERE.east());
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            assertPowered(helper, HERE, false);
            helper.assertTrue(NetworkTests.network(helper).isOverloaded(helper.absolutePos(HERE)), "100 W should be too little");
            PowerLimitTests.burningGenerator(helper, HERE.west());
        }).thenExecuteAfter(SETTLE, () -> assertPowered(helper, HERE, true)).thenSucceed();
    }

    /** With an output that was chosen with the Config Tool, one Teleporter feeds the next one. */
    static void passesPowerOnWithTheConfigTool(GameTestHelper helper) {
        BlockPos next = HERE.east();
        teleporter(helper, HERE);
        teleporter(helper, next);
        NetworkTests.source(helper, HERE.west());
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            assertPowered(helper, HERE, true);
            assertPowered(helper, next, false);
            ConfigToolTests.choose(helper, HERE, Direction.EAST, FaceSetting.OUTPUT);
        }).thenExecuteAfter(SETTLE, () -> {
            assertPowered(helper, next, true);
            ConfigToolTests.choose(helper, HERE, Direction.WEST, FaceSetting.DISABLED);
        }).thenExecuteAfter(SETTLE, () -> {
            assertPowered(helper, HERE, false);
            assertPowered(helper, next, false);
        }).thenSucceed();
    }

    /** The one at the other end leads back, but only after the player lets go of the key. It gets power for that later. */
    static void takesThePlayerThereAndBack(GameTestHelper helper) {
        pair(helper);
        blockEntity(helper, THERE).setDestination(place(helper, HERE));
        Vec3 here = onTopOf(helper, HERE);
        Vec3 there = onTopOf(helper, THERE);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> withPlayer(helper, player -> {
            stand(player, here.add(0.3, 0, -0.2));
            player.setYRot(37);
            holdSneakKey(player, false);
            assertIsAt(helper, player, here.add(0.3, 0, -0.2), "Without the key");
            holdSneakKey(player, true);
            assertIsAt(helper, player, there, "After the key");
            helper.assertValueEqual(player.getYRot(), 37F, "direction of the player");
            player.setOnGround(true);
            pressSneakKey(player);
            assertIsAt(helper, player, there, "Without power for the way back");
            NetworkTests.source(helper, THERE.below());
        })).thenExecuteAfter(SETTLE, () -> withPlayer(helper, player -> {
            stand(player, here);
            pressSneakKey(player);
            for (int i = 0; i < 5; i++) {
                player.setOnGround(true);
                holdSneakKey(player, true);
                assertIsAt(helper, player, there, "While the key is down");
            }
            pressSneakKey(player);
            assertIsAt(helper, player, here, "After pressing the key again");
        })).thenSucceed();
    }

    /** Next to it, in the air above it, or on a block above it. */
    static void onlyWorksWhileStandingOnIt(GameTestHelper helper) {
        pair(helper);
        helper.setBlock(HERE.east(), Blocks.STONE);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> withPlayer(helper, player -> {
            Vec3 beside = onTopOf(helper, HERE.east());
            stand(player, beside);
            pressSneakKey(player);
            assertIsAt(helper, player, beside, "Next to it");
            Vec3 jump = onTopOf(helper, HERE).add(0, 0.1, 0);
            stand(player, jump);
            player.setOnGround(false);
            pressSneakKey(player);
            assertIsAt(helper, player, jump, "During a jump");
            helper.setBlock(HERE.above(), Blocks.STONE);
            Vec3 higher = onTopOf(helper, HERE.above());
            stand(player, higher);
            pressSneakKey(player);
            assertIsAt(helper, player, higher, "On a block above it");
            helper.setBlock(HERE.above(), Blocks.CARPET.white());
            stand(player, onTopOf(helper, HERE).add(0, 1 / 16.0, 0));
            pressSneakKey(player);
            assertIsAt(helper, player, onTopOf(helper, THERE), "On a carpet");
        })).thenSucceed();
    }

    static void staysWithoutPowerOrDestination(GameTestHelper helper) {
        teleporter(helper, HERE);
        teleporter(helper, THERE);
        Vec3 here = onTopOf(helper, HERE);
        blockEntity(helper, HERE).setDestination(place(helper, THERE));
        helper.startSequence().thenExecuteAfter(SETTLE, () -> withPlayer(helper, player -> {
            stand(player, here);
            pressSneakKey(player);
            assertIsAt(helper, player, here, "Without power");
            NetworkTests.source(helper, HERE.below());
            blockEntity(helper, HERE).setDestination(null);
        })).thenExecuteAfter(SETTLE, () -> withPlayer(helper, player -> {
            assertPowered(helper, HERE, true);
            stand(player, here);
            pressSneakKey(player);
            assertIsAt(helper, player, here, "Without a destination");
        })).thenSucceed();
    }

    /** The player needs two free blocks. A carpet is fine, and the player stands on it. */
    static void staysIfThereIsNoRoom(GameTestHelper helper) {
        pair(helper);
        Vec3 here = onTopOf(helper, HERE);
        Vec3 there = onTopOf(helper, THERE);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> withPlayer(helper, player -> {
            for (BlockPos blocked : List.of(THERE.above(), THERE.above(2))) {
                helper.setBlock(blocked, Blocks.STONE);
                stand(player, here);
                pressSneakKey(player);
                assertIsAt(helper, player, here, "With a stone at " + blocked);
                helper.setBlock(blocked, Blocks.AIR);
            }
            helper.setBlock(THERE.above(), Blocks.CARPET.white());
            stand(player, here);
            pressSneakKey(player);
            assertIsAt(helper, player, there.add(0, 1 / 16.0, 0), "With a carpet");
            helper.setBlock(THERE, Blocks.STONE);
            stand(player, here);
            pressSneakKey(player);
            assertIsAt(helper, player, here, "After the destination was removed");
        })).thenSucceed();
    }

    static void worksBetweenDimensions(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether != null, "there is no Nether");
        BlockPos far = new BlockPos(40, 60, -25);
        for (BlockPos pos : BlockPos.betweenClosed(far.offset(-1, 0, -1), far.offset(1, 3, 1))) {
            nether.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        nether.setBlockAndUpdate(far, ModBlocks.TELEPORTER.get().defaultBlockState());
        teleporter(helper, HERE);
        NetworkTests.source(helper, HERE.below());
        blockEntity(helper, HERE).setDestination(GlobalPos.of(Level.NETHER, far));
        helper.startSequence().thenExecuteAfter(SETTLE, () -> withPlayer(helper, player -> {
            stand(player, onTopOf(helper, HERE));
            pressSneakKey(player);
            helper.assertValueEqual(player.level().dimension(), Level.NETHER, "dimension after the trip");
            assertIsAt(helper, player, Vec3.atBottomCenterOf(far.above()), "After the trip");
            nether.setBlockAndUpdate(far, Blocks.AIR.defaultBlockState());
        })).thenSucceed();
    }

    private static TeleporterMenu dialog(GameTestHelper helper, Player player) {
        return new TeleporterMenu.Provider(Component.empty(), helper.getLevel(), blockEntity(helper, HERE))
                .createMenu(1, player.getInventory(), player);
    }

    /** The index of a Teleporter in the list, or -1. Other tests have Teleporters as well. */
    private static int find(TeleporterMenu menu, GlobalPos place) {
        return menu.destinations().stream().map(TeleporterMenu.Destination::place).toList().indexOf(place);
    }

    /** A new Teleporter is in the list from the next tick on. */
    static void dialogChoosesTheDestination(GameTestHelper helper) {
        BlockPos third = HERE.south(2);
        List.of(HERE, THERE, third).forEach(pos -> teleporter(helper, pos));
        blockEntity(helper, THERE).setName("Mine");
        helper.startSequence().thenExecuteAfter(1, () -> chooseBetween(helper, THERE, third)).thenSucceed();
    }

    private static void chooseBetween(GameTestHelper helper, BlockPos farOne, BlockPos nearOne) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        TeleporterMenu menu = dialog(helper, player);
        helper.assertValueEqual(menu.place(), place(helper, HERE), "place in the dialog");
        helper.assertValueEqual(find(menu, place(helper, HERE)), -1, "index of itself");
        helper.assertValueEqual(menu.chosen(), TeleporterMenu.NONE, "destination of a new one");
        int far = find(menu, place(helper, farOne));
        int near = find(menu, place(helper, nearOne));
        helper.assertTrue(near >= 0 && near < far, "the nearest one comes first, but " + near + " and " + far);
        helper.assertValueEqual(menu.destinations().get(far).name(), "Mine", "name in the list");
        for (int index : new int[] {far, near}) {
            helper.assertTrue(menu.clickMenuButton(player, index), "choosing " + index);
            helper.assertValueEqual(menu.chosen(), index, "chosen index");
            helper.assertValueEqual(blockEntity(helper, HERE).destination(), menu.destinations().get(index).place(), "destination");
        }
        helper.assertTrue(menu.clickMenuButton(player, near), "a click on the chosen one");
        helper.assertValueEqual(menu.chosen(), TeleporterMenu.NONE, "chosen index after that");
        helper.assertTrue(blockEntity(helper, HERE).destination() == null, "the destination should be forgotten");
        helper.assertFalse(menu.clickMenuButton(player, -1) || menu.clickMenuButton(player, menu.destinations().size()),
                "no such Teleporter");
        // Two players can have the dialog open.
        blockEntity(helper, HERE).setDestination(place(helper, farOne));
        menu.broadcastChanges();
        helper.assertValueEqual(menu.chosen(), far, "chosen index after somebody else has changed it");
        helper.setBlock(HERE, Blocks.AIR);
        helper.assertFalse(menu.clickMenuButton(player, near), "a click after the block was removed");
    }

    /** One that was removed is still in the list if it is the destination, but not otherwise. */
    static void dialogShowsAMissingDestination(GameTestHelper helper) {
        pair(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(THERE, Blocks.AIR);
        TeleporterMenu menu = dialog(helper, player);
        int index = find(menu, place(helper, THERE));
        helper.assertTrue(index >= 0 && !menu.destinations().get(index).exists(), "the missing one should be in the list");
        helper.assertValueEqual(menu.chosen(), index, "chosen index");
        menu.clickMenuButton(player, index);
        helper.assertValueEqual(find(dialog(helper, player), place(helper, THERE)), -1, "index after it was forgotten");
        helper.succeed();
    }

    /** The client gets the same list as the server. Otherwise, a button would choose the wrong one. */
    static void dialogIsTheSameOnTheClient(GameTestHelper helper) {
        pair(helper);
        blockEntity(helper, HERE).setName("Home");
        blockEntity(helper, THERE).setName("Mine");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        TeleporterMenu.Provider provider =
                new TeleporterMenu.Provider(Component.empty(), helper.getLevel(), blockEntity(helper, HERE));
        TeleporterMenu server = provider.createMenu(1, player.getInventory(), player);
        RegistryFriendlyByteBuf buffer =
                new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        try {
            provider.writeClientSideData(server, buffer);
            TeleporterMenu client = new TeleporterMenu(1, player.getInventory(), buffer);
            helper.assertValueEqual(buffer.readableBytes(), 0, "bytes left");
            helper.assertValueEqual(client.place(), server.place(), "place");
            helper.assertValueEqual(client.name(), "Home", "name");
            helper.assertValueEqual(client.destinations(), server.destinations(), "list");
            helper.assertValueEqual(client.chosen(), find(client, place(helper, THERE)), "chosen index");
        } finally {
            buffer.release();
        }
        helper.succeed();
    }

    private static @Nullable String nameInDirectory(GameTestHelper helper, BlockPos pos) {
        return TeleporterDirectory.get(helper.getLevel().getServer()).entries().stream()
                .filter(entry -> entry.place().equals(place(helper, pos)))
                .map(TeleporterDirectory.Entry::name).findAny().orElse(null);
    }

    static void directoryKnowsAllTeleporters(GameTestHelper helper) {
        helper.assertTrue(nameInDirectory(helper, HERE) == null, "there is none yet");
        teleporter(helper, HERE);
        helper.startSequence().thenExecuteAfter(1, () -> {
            helper.assertValueEqual(nameInDirectory(helper, HERE), "", "name of a new one");
            TeleporterMenu menu = dialog(helper, helper.makeMockPlayer(GameType.SURVIVAL));
            menu.rename("  My \u00a7chouse\n" + "x".repeat(60));
            String name = blockEntity(helper, HERE).name();
            helper.assertValueEqual(name, "My chouse" + "x".repeat(TeleporterBlockEntity.MAX_NAME_LENGTH - 9), "cleaned name");
            helper.assertValueEqual(nameInDirectory(helper, HERE), name, "name in the directory");
            // The block stays the same one while its circle changes its color.
            NetworkTests.source(helper, HERE.below());
        }).thenExecuteAfter(SETTLE, () -> {
            assertPowered(helper, HERE, true);
            helper.assertTrue(!blockEntity(helper, HERE).name().isEmpty(), "the name is lost");
            var saved = TeleporterDirectory.CODEC.encodeStart(JsonOps.INSTANCE,
                    TeleporterDirectory.get(helper.getLevel().getServer())).getOrThrow();
            helper.assertTrue(TeleporterDirectory.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow().entries()
                    .contains(new TeleporterDirectory.Entry(place(helper, HERE), blockEntity(helper, HERE).name())), "loaded from " + saved);
            helper.setBlock(HERE, Blocks.AIR);
            helper.assertTrue(nameInDirectory(helper, HERE) == null, "it was removed");
        }).thenSucceed();
    }

    static void settingsAreSaved(GameTestHelper helper) {
        teleporter(helper, HERE);
        TeleporterBlockEntity teleporter = blockEntity(helper, HERE);
        teleporter.setName("Home");
        teleporter.setDestination(GlobalPos.of(Level.END, new BlockPos(1, 2, 3)));
        var registries = helper.getLevel().registryAccess();
        BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(HERE), helper.getBlockState(HERE),
                teleporter.saveWithFullMetadata(registries), registries);
        helper.assertTrue(loaded instanceof TeleporterBlockEntity copy && copy.name().equals("Home")
                && teleporter.destination().equals(copy.destination()), "the settings are lost when the world is saved");
        helper.succeed();
    }

    /** With empty hands or a tool. A block in the hand is placed instead, and without sneaking nothing happens. */
    static void sneakingOpensTheDialog(GameTestHelper helper) {
        teleporter(helper, HERE);
        withPlayer(helper, player -> {
            player.setPos(Vec3.atCenterOf(helper.absolutePos(HERE.north(2))));
            click(helper, player, Direction.UP);
            helper.assertFalse(player.containerMenu instanceof TeleporterMenu, "a dialog without sneaking");
            player.setShiftKeyDown(true);
            for (ItemStack stack : List.of(ItemStack.EMPTY, new ItemStack(Items.IRON_SWORD), new ItemStack(ModItems.CONFIG_TOOL.get()))) {
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                for (Direction side : Direction.values()) {
                    click(helper, player, side);
                    helper.assertTrue(player.containerMenu instanceof TeleporterMenu, "no dialog at " + side + " with " + stack);
                    helper.assertTrue(player.containerMenu.stillValid(player), "the dialog closes again");
                    player.closeContainer();
                }
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
            click(helper, player, Direction.NORTH);
            helper.assertFalse(player.containerMenu instanceof TeleporterMenu, "a dialog with a block in the hand");
            helper.assertBlockPresent(Blocks.STONE, HERE.north());
        });
        helper.succeed();
    }

    private static void click(GameTestHelper helper, ServerPlayer player, Direction side) {
        BlockPos pos = helper.absolutePos(HERE);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false));
    }

    static void correctsAWrongState(GameTestHelper helper) {
        helper.setBlock(HERE, ModBlocks.TELEPORTER.get().defaultBlockState().setValue(TeleporterBlock.POWERED, true));
        helper.startSequence().thenExecuteAfter(SETTLE, () -> assertPowered(helper, HERE, false)).thenSucceed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        ItemStack redstone = new ItemStack(Items.REDSTONE);
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(copper, new ItemStack(Items.ENDER_PEARL), copper,
                redstone, new ItemStack(ModItems.WIRE.get()), redstone, iron, iron, iron)), ModItems.TELEPORTER.get());
        helper.succeed();
    }
}

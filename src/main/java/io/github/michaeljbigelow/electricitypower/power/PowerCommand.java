package io.github.michaeljbigelow.electricitypower.power;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.PowerBankBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerMeterBlock;
import io.github.michaeljbigelow.electricitypower.power.core.Circuit;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * {@code /electricitypower}, for finding out why something has no power. Wires do not show whether they are energized.
 *
 * <p>The messages are for testing, so they are not translated.
 */
final class PowerCommand {
    private PowerCommand() {
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(ElectricityPower.MOD_ID)
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(Commands.literal("network").executes(context -> showNetwork(context.getSource())))
                .then(Commands.literal("probe").then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(
                        context -> probe(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "pos"))))));
    }

    private static int showNetwork(CommandSourceStack source) {
        PowerNetwork network = PowerNetwork.get(source.getLevel());
        String text = String.format(Locale.ROOT,
                "Emitters: %d, listeners: %d, energized nodes: %d, evaluations: %d, last one took %.2f ms",
                network.emitterCount(), network.listenerCount(), network.energizedCount(), network.evaluationCount(),
                network.lastEvaluationNanos() / 1e6);
        source.sendSuccess(() -> Component.literal(text), false);
        return network.energizedCount();
    }

    /** Returns 1 to commands and command blocks if the block is energized or receives power, and 0 if not. */
    private static int probe(CommandSourceStack source, BlockPos pos) throws CommandSyntaxException {
        BlockState state = source.getLevel().getBlockState(pos);
        if (!(state.getBlock() instanceof PowerNode block)) {
            source.sendFailure(Component.literal("Not part of the power network: ").append(state.getBlock().getName()));
            return 0;
        }
        PowerNetwork network = PowerNetwork.get(source.getLevel());
        NodeDescriptor node = block.describeNode(state, FaceWirings.at(source.getLevel(), pos));
        Set<Direction> poweredInputs = network.poweredInputs(pos);
        boolean energized = network.isEnergized(pos);
        String text = ": " + (energized ? "energized, hops " + network.hops(pos) : "not energized")
                + (network.isOutOfRange(pos) ? " because the maximum range is " + network.settings().maxRange() : "")
                + ", powered inputs " + names(poweredInputs)
                + (poweredInputs.isEmpty() ? "" : ", power level " + network.powerLevel(pos) * 100 / PowerLevel.STEPS + " %")
                + ", inputs " + names(Faces.directions(node.inputs()))
                + ", outputs " + names(Faces.directions(node.outputs()))
                + describe(network.circuit(pos))
                + (block instanceof PowerMeterBlock ? ", flow " + network.flow(pos) + " W" : "")
                + (block instanceof PowerBankBlock ? String.format(Locale.ROOT, ", charging with %.1f W", network.storedWatts(pos)) : "");
        source.sendSuccess(() -> Component.empty().append(state.getBlock().getName()).append(text), false);
        return energized || !poweredInputs.isEmpty() ? 1 : 0;
    }

    private static String describe(@Nullable Circuit circuit) {
        if (circuit == null) {
            return "";
        }
        return ", supply " + (circuit.isUnlimited() ? "unlimited" : circuit.supply() + " W") + ", load " + circuit.load() + " W"
                + (circuit.isOverloaded() ? ", overloaded" : "");
    }

    private static String names(Set<Direction> directions) {
        return directions.stream().map(Direction::getSerializedName).collect(Collectors.joining(" ", "[", "]"));
    }
}

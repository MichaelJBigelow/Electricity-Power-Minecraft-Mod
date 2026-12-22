package io.github.michaeljbigelow.electricitypower.catalog;

import com.google.gson.FormattingStyle;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.serialization.JsonOps;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlockEntry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Writes the catalog of wired blocks and a report about it. {@code ./gradlew runWiredBlockCatalog} starts a server for it,
 * because the block tags are only known there. This class is not part of the released mod.
 */
@EventBusSubscriber(modid = ElectricityPower.MOD_ID)
public final class CatalogTool {
    /** Set by the Gradle run to the folder of the project. */
    private static final String PROJECT_PROPERTY = "electricitypower.updateWiredBlockCatalog";
    private static final String CATALOG = "src/main/resources/electricitypower/wired_blocks.json";
    private static final String REPORT = "docs/wired-blocks-report.md";
    /** The report is generated up to this line. What is below is kept. */
    private static final String END_OF_GENERATED = "<!-- The tool keeps everything below this line. -->";

    /** The tags that decide how fast a tool is and whether the block drops something. */
    private static final String MINING_TAGS = "mineable/.*|needs_.*_tool|shears_.*_breaking_speed|sword_efficient|sword_instantly_mines";

    private CatalogTool() {
    }

    @SubscribeEvent
    static void onServerStarted(ServerStartedEvent event) throws IOException {
        String project = System.getProperty(PROJECT_PROPERTY);
        if (project != null) {
            update(Path.of(project));
            event.getServer().halt(false);
            // The game test server would report the tests that did not run as a failure.
            Runtime.getRuntime().halt(0);
        }
    }

    private static void update(Path project) throws IOException {
        List<WiredBlockEntry> catalog = new ArrayList<>();
        Map<String, List<String>> included = new TreeMap<>();
        Map<String, List<String>> excluded = new TreeMap<>();
        List<String> sometimesFull = new ArrayList<>();
        int neverFull = 0;
        List<Block> blocks = BuiltInRegistries.BLOCK.stream()
                .filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Identifier.DEFAULT_NAMESPACE))
                .sorted(Comparator.comparing(BuiltInRegistries.BLOCK::getKey)).toList();
        for (Block block : blocks) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            CatalogRules.Decision decision = CatalogRules.decide(block);
            if (decision.included()) {
                try {
                    catalog.add(new WiredBlockEntry(id, VanillaModels.ofDefaultState(block), miningTags(block)));
                } catch (VanillaModels.UnusableException e) {
                    decision = new CatalogRules.Decision(false, e.getMessage());
                }
            }
            if (decision.included()) {
                included.computeIfAbsent(decision.reason(), group -> new ArrayList<>()).add(id.getPath());
            } else if (CatalogRules.isAlwaysFull(block)) {
                excluded.computeIfAbsent(decision.reason(), reason -> new ArrayList<>()).add(id.getPath());
            } else if (CatalogRules.isSometimesFull(block)) {
                sometimesFull.add(id.getPath());
            } else {
                neverFull++;
            }
        }
        writeCatalog(project.resolve(CATALOG), catalog);

        List<String> report = new ArrayList<>();
        report.add("# Which vanilla blocks have wired copies");
        report.add("");
        report.add("Written by `./gradlew runWiredBlockCatalog`. The rules are explained in [wired-blocks.md](wired-blocks.md).");
        report.add("");
        report.add("| | Blocks |");
        report.add("|---|---|");
        report.add("| Vanilla blocks | " + blocks.size() + " |");
        report.add("| Never a full cube | " + neverFull + " |");
        report.add("| A full cube in some states only | " + sometimesFull.size() + " |");
        report.add("| Always a full cube, excluded | " + count(excluded) + " |");
        report.add("| Always a full cube, **included** | **" + catalog.size() + "** |");
        report.add("| Wired blocks (three for each) | " + 3 * catalog.size() + " |");
        report.add("");
        report.add("## Included");
        included.forEach((group, names) -> {
            report.add("");
            report.add("### " + group + " (" + names.size() + ")");
            report.add("");
            report.add(list(names));
        });
        report.add("");
        report.add("## Excluded");
        report.add("");
        report.add("| Reason | Blocks |");
        report.add("|---|---|");
        excluded.forEach((reason, names) -> report.add("| " + reason + " | " + list(names) + " |"));
        report.add("");
        report.add("### A full cube in some states only (" + sometimesFull.size() + ")");
        report.add("");
        report.add(list(sometimesFull));
        report.add("");
        report.add(END_OF_GENERATED);
        writeReport(project.resolve(REPORT), String.join("\n", report) + "\n");
        ElectricityPower.LOGGER.info("The catalog has {} of {} vanilla blocks", catalog.size(), blocks.size());
    }

    private static List<Identifier> miningTags(Block block) {
        return block.builtInRegistryHolder().tags().map(TagKey::location)
                .filter(tag -> tag.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && tag.getPath().matches(MINING_TAGS))
                .sorted().toList();
    }

    private static int count(Map<String, List<String>> groups) {
        return groups.values().stream().mapToInt(Collection::size).sum();
    }

    private static String list(List<String> names) {
        return names.stream().map(name -> "`" + name + "`").collect(Collectors.joining(", "));
    }

    /** One line per block, so that changes are easy to see. */
    private static void writeCatalog(Path file, List<WiredBlockEntry> catalog) throws IOException {
        Gson gson = new GsonBuilder().disableHtmlEscaping()
                .setFormattingStyle(FormattingStyle.COMPACT.withSpaceAfterSeparators(true)).create();
        String lines = WiredBlockEntry.CATALOG_CODEC.encodeStart(JsonOps.INSTANCE, catalog).getOrThrow().getAsJsonArray().asList()
                .stream().map(entry -> "  " + gson.toJson(entry)).collect(Collectors.joining(",\n"));
        Files.writeString(file, "[\n" + lines + "\n]\n");
    }

    private static void writeReport(Path file, String generated) throws IOException {
        String old = Files.exists(file) ? Files.readString(file) : "";
        int end = old.indexOf(END_OF_GENERATED);
        String kept = end < 0 ? "" : old.substring(end + END_OF_GENERATED.length()).stripLeading();
        Files.writeString(file, kept.isEmpty() ? generated : generated + "\n" + kept);
    }
}

package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registers the in-game tests that {@code ./gradlew runGameTestServer} runs.
 *
 * <p>To add a test, write a method that takes a {@link GameTestHelper} and list it in {@link #collect}. Every test gets
 * its own empty area of {@value #WIDTH} x {@value #HEIGHT} x {@value #WIDTH} blocks and places what it needs from code.
 */
@EventBusSubscriber(modid = ElectricityPower.MOD_ID)
public final class ModGameTests {
    public static final int WIDTH = 16;
    public static final int HEIGHT = 8;
    /** Hand-made structure of the size above, all air. */
    private static final Identifier EMPTY_STRUCTURE = ElectricityPower.id("empty");
    private static final int DEFAULT_MAX_TICKS = 100;

    private static final Map<String, Test> TESTS = collect();

    private record Test(int maxTicks, Consumer<GameTestHelper> function) {
    }

    private ModGameTests() {
    }

    private static Map<String, Test> collect() {
        Map<String, Test> tests = new LinkedHashMap<>();
        add(tests, "smoke", SmokeTests::gameTestsRun);
        return tests;
    }

    private static void add(Map<String, Test> tests, String name, Consumer<GameTestHelper> function) {
        add(tests, name, DEFAULT_MAX_TICKS, function);
    }

    private static void add(Map<String, Test> tests, String name, int maxTicks, Consumer<GameTestHelper> function) {
        if (tests.put(name, new Test(maxTicks, function)) != null) {
            throw new IllegalStateException("Two game tests are called " + name);
        }
    }

    @SubscribeEvent
    static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper ->
                TESTS.forEach((name, test) -> helper.register(ElectricityPower.id(name), test.function())));
    }

    @SubscribeEvent
    static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(ElectricityPower.id("default"));
        TESTS.forEach((name, test) -> event.registerTest(ElectricityPower.id(name), new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, ElectricityPower.id(name)),
                new TestData<>(environment, EMPTY_STRUCTURE, test.maxTicks(), 0, true))));
    }
}

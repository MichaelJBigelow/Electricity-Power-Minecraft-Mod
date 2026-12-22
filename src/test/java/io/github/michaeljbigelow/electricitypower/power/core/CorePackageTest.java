package io.github.michaeljbigelow.electricitypower.power.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class CorePackageTest {
    @Test
    void doesNotUseMinecraftOrNeoForge() throws IOException {
        Path sources = Path.of("src/main/java", getClass().getPackageName().replace('.', '/'));
        try (Stream<Path> files = Files.list(sources)) {
            List<Path> javaFiles = files.filter(file -> file.toString().endsWith(".java")).toList();
            assertTrue(javaFiles.size() > 5, "looked in the wrong folder: " + sources.toAbsolutePath());
            for (Path file : javaFiles) {
                String code = Files.readString(file);
                assertFalse(code.contains("net.minecraft") || code.contains("net.neoforged"), file + " uses game classes");
            }
        }
    }
}

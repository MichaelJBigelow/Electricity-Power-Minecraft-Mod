package io.github.michaeljbigelow.electricitypower;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Proves that JUnit is wired into the build. Unit tests are plain Java and must not start Minecraft. */
class ProjectSetupTest {
    @Test
    void modIdIsValid() {
        // A compile-time constant, so reading it does not load the mod class.
        assertTrue(ElectricityPower.MOD_ID.matches("[a-z][a-z0-9_]{1,63}"));
    }
}

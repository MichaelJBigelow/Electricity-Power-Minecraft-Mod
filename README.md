# Electricity-Power-Minecraft-Mod
Kiran and I make our first Java Minecraft mod called Electricity Power. Kiran named it as well. 🥰

The mod adds blocks that treat electricity in a more realistic way: wiring, switching, signal boosting, logic gates, power generation and power consumption. It is for Minecraft **26.4.1** with the [NeoForge](https://neoforged.net) mod loader.

## What you need

- **IntelliJ IDEA.** Download the normal installer from [jetbrains.com/idea](https://www.jetbrains.com/idea/download/). There is no separate Community Edition download any more; the free mode of the normal installer replaces it, and nothing here needs a paid subscription.
- **A Java 25 JDK**, for example [Eclipse Temurin 25](https://adoptium.net/temurin/releases/?version=25). Choose the package type **JDK**, not JRE: a JRE can run Java programs but not compile them. The project itself is always compiled with the Temurin 25 JDK, which Gradle downloads if you installed a different one.
- About 5 GB of free disk space and an internet connection for the first build, which downloads Minecraft.

## Open the project in IntelliJ

1. Choose **File > Open** and select this folder (the one that contains `build.gradle`). Trust the project when asked.
2. IntelliJ imports the Gradle project. The first import takes several minutes. Progress is shown in the **Build** window at the bottom.
3. If the import complains about the Java version, open **Settings > Build, Execution, Deployment > Build Tools > Gradle** and set **Gradle JVM** to a Java 25. Also check **File > Project Structure > Project > SDK**: it should be a 25 JDK.
4. When the import is done, the run menu at the top right contains **Client**, **Server**, **Data** and **GameTestServer**. Pick **Client** and press the green arrow to play with the mod.

If the run configurations are missing, open the **Gradle** window on the right and press the reload button.

## Start the game with a double-click

You need a Java 25 JDK for this, but not IntelliJ. The first start takes several minutes, because it downloads Minecraft.

| System | Double-click |
|---|---|
| Mac | `Electricity Power.app` |
| Windows | `Electricity Power.cmd` |

Both do the same as `./gradlew --no-configuration-cache runClient` and have to stay in this folder. To start the game from somewhere else, drag the app to the Dock on a Mac, or make a shortcut to the `.cmd` file on Windows. If the game does not start, they offer to open the log, which is `run/launcher.log`.

## Commands

Run these in a terminal in this folder. On Windows, use `gradlew.bat` instead of `./gradlew`.

| Command | What it does |
|---|---|
| `./gradlew runClient` | Starts Minecraft with the mod |
| `./gradlew runServer` | Starts a dedicated server with the mod |
| `./gradlew runData` | Regenerates block states, models, loot tables, recipes, tags and names in `src/generated/resources` |
| `./gradlew runWiredBlockCatalog` | Updates the list of vanilla blocks that have [wired copies](docs/wired-blocks.md), for example after a Minecraft update |
| `./gradlew test` | Runs the unit tests (plain Java, no Minecraft) |
| `./gradlew runGameTestServer` | Runs the game tests in a real Minecraft world, without a window |
| `./gradlew build` | Compiles everything, runs the unit tests and builds the mod |

The finished mod is `build/libs/electricitypower-<version>.jar`. To use it, put it in the `mods` folder of a Minecraft installation that has NeoForge.

## Where things are

| Folder | Contents |
|---|---|
| `src/main/java` | The mod's code |
| `src/main/resources` | Files that `runData` does not make, such as textures |
| `src/generated/resources` | Files made by `runData`. Commit them, but do not edit them by hand: change the code in the `datagen` package and run `runData` again |
| `src/test/java` | Unit tests |
| `src/gametest` | Game tests. They are not part of the released jar |
| `docs` | How the [power network](docs/power-network.md) and the [blocks](docs/blocks.md) work, and the [wired copies](docs/wired-blocks.md) of vanilla blocks |
| `tools` | A Python script that draws the textures. See the comment at the top of it |

## Add a game test

1. In `src/gametest/java`, write a method that takes a `GameTestHelper`. Place blocks with `helper.setBlock(...)`, check them with the `helper.assert...` methods, and finish with `helper.succeed()` or `helper.succeedWhen(...)`. `SmokeTests` is a short example.
2. Add one line for it to `collect()` in `ModGameTests`.
3. Run `./gradlew runGameTestServer`.

Each test gets its own empty area of 16 x 8 x 16 blocks. Positions are relative to the corner of that area.

## If the NeoForge beta causes trouble

NeoForge for Minecraft 26.4.1 is still a beta. To fall back to the newest finished version, open `gradle.properties` and set `minecraft_version=26.3`, `minecraft_version_range=[26.3]` and `neo_version` to the newest `26.3.0.x` version listed at [projects.neoforged.net](https://projects.neoforged.net/neoforged/neoforge). Some code may need small changes, because parts of the game's code differ between versions.

## License

All rights reserved. The build setup started from the [NeoForge template](https://github.com/NeoForgeMDKs/MDK-26.4.1-ModDevGradle), which is under the MIT license in `TEMPLATE_LICENSE.txt`.

# NeoForge for Minecraft 1.20.1

This build uses NeoForge `1.20.1-47.1.106` with the legacy ModDevGradle plugin. This version of NeoForge still uses the `net.minecraftforge` packages, `forge` mod ID and `META-INF/mods.toml`. Its optional settings screen uses Cloth Config for Forge 1.20.1.

Install JDK 17 for the game toolchain. From the repository root, run these commands with the Gradle wrapper.

```powershell
.\gradlew.bat -p ports/neo1201 releaseJar
.\gradlew.bat -p ports/neo1201 -PgameTests runGameTestServer runClientTest
.\gradlew.bat -p ports/neo1201 -PgameTests -PwithCloth runClientTest
```

If the JDK is installed in a custom directory, pass `"-Porg.gradle.java.installations.paths=C:\path\to\jdk-17"` to the wrapper.

The game tests run in isolated folders under `ports/neo1201/build/run`. The release task copies the reobfuscated JAR, including its mixin reference map, to `work/neo1201/releases/1.20.1`. The JAR under `build/devlibs` uses development names and cannot be distributed as the release.

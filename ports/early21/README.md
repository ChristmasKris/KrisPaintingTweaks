# Minecraft 1.20 to 1.21.4

From the repository root, use JDK 21 or newer to run Gradle with a JDK 21 toolchain available.

```powershell
.\gradlew.bat -p ports/early21 "-Pmc=1.21.1" "-Ploader=fabric" releaseJar
.\gradlew.bat -p ports/early21 "-Pmc=1.21.1" "-Ploader=neoforge" releaseJar
```

The `fabric` JAR supports Fabric and Quilt. The production files are in `work/early21/releases/<minecraft-version>`. See [build.gradle](build.gradle) for the exact loader and dependency pins. These builds share the root placement logic, config, translations, icon and lighting calculations.

## Game tests

The test creates two fake players in an isolated test world. It checks one full painting cycle, the first placement after the cycle, player independence, the disabled toggle and a round trip through the save codec.

Use the following command for Fabric or NeoForge 1.20.6 and newer. It also works on older Fabric releases.

```powershell
.\gradlew.bat -p ports/early21 "-Pmc=1.21.1" "-Ploader=neoforge" -PgameTests runGameTestServer
```

For NeoForge 1.20.2 through 1.20.5, the build compiles against Mojang names and the published NeoForge API. The PowerShell 7 test runner uses the matching NeoForge installer and launches its patched game through the developer GameTest target. Use JDK 17 for 1.20.2 through 1.20.4 and JDK 21 for 1.20.5. Set `$jdk` to the appropriate JDK folder.

```powershell
.\gradlew.bat -p ports/early21 "-Pmc=1.20.4" "-Ploader=neoforge" -PgameTests serverTestJar
.\ports\early21\Test-LegacyNeoForge.ps1 -Minecraft 1.20.4 -JavaHome $jdk -Install
```

Omit `-Install` after the first run. The runner stores dependencies, worlds and logs under `work/early21/neo-<minecraft-version>`. The test JAR contains fixtures and belongs only in this isolated environment.

For an isolated client check on NeoForge 1.21.4, run the following. The test creates the optional settings screen and compares the front, frame and back lighting with smoothing enabled and disabled.

```powershell
.\gradlew.bat -p ports/early21 "-Pmc=1.21.4" "-Ploader=neoforge" -PgameTests -PclientTest runClientTest
```

For concurrent builds, pass a distinct `--project-cache-dir` for every loader and version. This keeps Gradle from cleaning the compiled output of a test that is still running.

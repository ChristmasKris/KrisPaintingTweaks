# Minecraft Java 1.21.5 to 1.21.11

These ports share the painting actions, placement preview, lighting, debug information, settings and resources with 26.3. Gradle adapts the newer APIs for each release. The preview uses the vanilla wide-line shader through 1.21.10 and per-vertex widths on 1.21.11. Both loaders save the per-player history in the overworld's `data/krispaintingtweaks_painting_rotation.dat`.

Run the repository's Gradle wrapper with JDK 21 installed. From the repository root in PowerShell, select one exact release.

```powershell
.\gradlew.bat -p ports/late21 "-Pmc=1.21.5" releaseJar :fabric:runGameTest :neoforge:runGameTestServer
```

The two production JARs go to `work/late21/releases/<minecraft-version>/`. The Fabric file is also used on Quilt. For a single loader, add `-Ploader=fabric` or `-Ploader=neoforge` and omit the other loader's test task.

The server tests cover permissions, per-player history, in-place changes, preservation, repeat placement and vanilla item drops. To check the overlays and interactions in an isolated Fabric world, run the client suite. It tests the default sneak gestures and rebound keys, compares screenshots with valid and blocked previews, checks the F3 lines and verifies lighting on paintings and maps.

```powershell
.\gradlew.bat -p ports/late21 "-Pmc=1.21.5" -Ploader=fabric -PclientChecks :fabric:runClientGameTest
```

The NeoForge client test verifies all six keybindings, painting vertex light and framed and held map lighting, then exits.

```powershell
.\gradlew.bat -p ports/late21 "-Pmc=1.21.5" -Ploader=neoforge :neoforge:runClientCheck
```

For the extra 1.21.11 graphics check, put matching NeoForge builds of Sodium, Iris, More Culling and Cloth Config under `work/late21/1.21.11/neoforge/compat/`. Add `-Pcompat` to the client command. This checks the four front vertices in More Culling's mesh as well as the vanilla renderer. No shader pack is needed.

Iris 1.10.8 expects a plain OpenGL device. In the isolated test file `work/late21/1.21.11/neoforge/client/config/neoforge-client.toml`, set `enableB3DValidationLayer = false` for this check. This matches NeoForge 21.11.48's production default. Its development launcher enables the extra validation wrapper by default.

All game directories for these checks are inside `work/late21/`. The Minecraft releases are final. The available NeoForge builds for 1.21.6, 1.21.7 and 1.21.9 use beta version numbers.

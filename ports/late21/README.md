# Minecraft Java 1.21.5 to 1.21.11

These ports share the main painting rotation, lighting, configuration and resource files. Gradle adapts the mapped names for 1.21.x, the older debug overlay and the renderer change in 1.21.9. Both loaders save the per-player history in the overworld's `data/krispaintingtweaks_painting_rotation.dat`.

Run the repository's Gradle wrapper with JDK 21 installed. From the repository root in PowerShell, select one exact release.

```powershell
.\gradlew.bat -p ports/late21 "-Pmc=1.21.5" releaseJar :fabric:runGameTest :neoforge:runGameTestServer
```

The two production JARs go to `work/late21/releases/<minecraft-version>/`. The Fabric file is also used on Quilt. For a single loader, add `-Ploader=fabric` or `-Ploader=neoforge` and omit the other loader's test task.

The server checks use isolated GameTest worlds. An additional renderer check opens a temporary NeoForge client, verifies the lights emitted by both tiles with smoothing on and off, then exits.

```powershell
.\gradlew.bat -p ports/late21 "-Pmc=1.21.5" -Ploader=neoforge :neoforge:runClientCheck
```

For the extra 1.21.11 graphics check, put matching NeoForge builds of Sodium, Iris, More Culling and Cloth Config under `work/late21/1.21.11/neoforge/compat/`. Add `-Pcompat` to the client command. This checks the four front vertices in More Culling's mesh as well as the vanilla renderer. No shader pack is needed.

Iris 1.10.8 expects a plain OpenGL device. In the isolated test file `work/late21/1.21.11/neoforge/client/config/neoforge-client.toml`, set `enableB3DValidationLayer = false` for this check. This matches NeoForge 21.11.48's production default. Its development launcher enables the extra validation wrapper by default.

All game directories for these checks are inside `work/late21/`. The Minecraft releases are final. The available NeoForge builds for 1.21.6, 1.21.7 and 1.21.9 use beta version numbers.

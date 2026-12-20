# Minecraft 26.1 through 26.2

Use JDK 25 and the wrapper from the repository root. Choose `26.1`, `26.1.1`, `26.1.2`, or `26.2`. The Minecraft version is pinned separately for each pair of JARs. The Fabric JAR is also used on Quilt.

```powershell
.\gradlew.bat -p ports/early26 "-Pmc=26.1.2" releaseJars
.\gradlew.bat -p ports/early26 "-Pmc=26.1.2" :fabric:runGameTest :fabric:runClientGameTest
.\gradlew.bat -p ports/early26 "-Pmc=26.1.2" :neoforge:runGameTestServer :neoforge:runClientTest
```

The release task copies the JARs to `work/early26/releases/<mc>/`. Client tests start the game in an isolated directory, then close it automatically. Keep test runs for a given loader sequential. Add `-PnoCloth` and, for Fabric, `-PnoMenu` to test without the optional config screen. For graphics compatibility tests, put compatible Sodium, Iris and More Culling JARs in `work/early26/compat/<mc>/<loader>/` and add `-Pcompat`.

The 26.1 and 26.1.1 releases use the last NeoForge builds available for their exact Minecraft versions. These NeoForge builds are labeled beta. All Minecraft targets are releases.

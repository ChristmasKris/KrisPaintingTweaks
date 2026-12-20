param(
    [Parameter(Mandatory)][ValidateSet('1.20.2', '1.20.3', '1.20.4', '1.20.5')][string]$Minecraft,
    [Parameter(Mandatory)][string]$JavaHome,
    [switch]$Install
)
# Run the test-only jar on the libraries produced by the matching NeoForge installer.
# No server EULA or game settings are edited. The development launcher runs GameTests only.
$ErrorActionPreference = 'Stop'
$java = (Get-Item -LiteralPath "$JavaHome/bin/java.exe").FullName
$server = [IO.Path]::GetFullPath("$PSScriptRoot/../../work/early21/neo-$Minecraft")
$releases = @{
    '1.20.2' = @('20.2.93', 'F2BADD12F9E5D0CEF4D2C9143D1AE2E008345FA7438E89CEE629C13E33DE00C7')
    '1.20.3' = @('20.3.8-beta', 'D59BA6F0C867DDAAFE0247BA7DDF527389897806795B9BD543A2C4313695F9D7')
    '1.20.4' = @('20.4.253', '8F1413379067059ACC0151444B17536CFAD97756D99FC70E45587BF229C986FA')
    '1.20.5' = @('20.5.21-beta', 'A7161D984A5F72395C53557E546E555290F1E2F4A7E4B3B701A0F9A21509B66E')
}
$version, $sha256 = $releases[$Minecraft]
$test = (Get-Item -Path "$PSScriptRoot/neoforge/build/$Minecraft/testing/KrisPaintingTweaks-NeoForge-*-test.jar").FullName
if (!$test) { throw 'Build serverTestJar first' }
if ($Install) { New-Item -ItemType Directory -Path $server -Force | Out-Null }
$previousModClasses = $env:MOD_CLASSES
Push-Location -LiteralPath $server
try {
    if ($Install) {
        $url = "https://maven.neoforged.net/releases/net/neoforged/neoforge/$version/neoforge-$version-installer.jar"
        if (!(Test-Path installer.jar)) { Invoke-WebRequest $url -OutFile installer.jar }
        if ((Get-FileHash -Algorithm SHA256 installer.jar).Hash -ne $sha256) {
            throw 'NeoForge installer hash mismatch'
        }
        & $java "-Duser.home=$server" '-XX:ActiveProcessorCount=3' '-Xmx1400m' -jar installer.jar --installServer *> install.log
        if ($LASTEXITCODE) { throw "NeoForge installer failed. See $server/install.log" }
    }
    if ($Minecraft -eq '1.20.2') {
        # The 1.20.2 GameTest server also looks for unqualified templates in gameteststructures.
        New-Item -Type Directory -Path gameteststructures -Force | Out-Null
        Set-Content -Encoding utf8NoBOM -LiteralPath gameteststructures/empty.snbt -Value '{DataVersion:3465,size:[5,5,5],palette:[{Name:"minecraft:air"}],blocks:[],entities:[]}'
    }
    $neo = (Get-Item "libraries/net/neoforged/neoforge/$version/win_args.txt").DirectoryName
    $patched = (Get-Item "$neo/*-server.jar").FullName
    $universal = (Get-Item "$neo/*-universal.jar").FullName
    $vanilla = (Get-Item 'libraries/net/minecraft/server/*/*-srg.jar').FullName
    $extra = Get-Item 'libraries/net/minecraft/server/*/*-extra.jar'
    # FML's development launcher looks for the resource archive using the client-extra name.
    Copy-Item -LiteralPath $extra.FullName -Destination 'client-extra.jar' -Force
    $arguments = Get-Content "$neo/win_args.txt" | ForEach-Object {
        $_.Replace('--launchTarget forgeserver', '--launchTarget forgeserverdev').Replace(
            ('libraries/net/minecraft/server/' + $extra.Directory.Name + '/' + $extra.Name), 'client-extra.jar')
    }
    if ($arguments -notcontains '--launchTarget forgeserverdev') { throw 'Unknown launch target' }
    Set-Content dev.args -Value $arguments -Encoding utf8NoBOM
    $env:MOD_CLASSES = "minecraft%%$vanilla;minecraft%%$patched;minecraft%%$universal;krispaintingtweaks%%$test"
    & $java "-Duser.home=$server" '-XX:ActiveProcessorCount=3' '-Xmx1400m' '-Dneoforge.enableGameTest=true' '-Dneoforge.gameTestServer=true' '-Dneoforge.enabledGameTestNamespaces=krispaintingtweaks' '@dev.args' *> result.log
    if ($LASTEXITCODE -or !(Select-String -Path result.log -SimpleMatch 'Verified independent cycles and NBT' -Quiet)) {
        Get-Content result.log -Tail 20
        throw "NeoForge $Minecraft game test failed"
    }
    Write-Output "NeoForge $Minecraft game test passed"
} finally {
    Pop-Location
    $env:MOD_CLASSES = $previousModClasses
}

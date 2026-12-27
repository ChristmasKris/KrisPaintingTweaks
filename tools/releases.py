"""Build and validate uploadable release JARs. Requires Python 3.11+."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tomllib
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
MOD_ID = 'krispaintingtweaks'
VERSION = '1.3.0'
RELEASES = ROOT / 'build' / 'releases' / VERSION
WRAPPER = ROOT / ('gradlew.bat' if os.name == 'nt' else 'gradlew')
FAMILIES = {
    'legacy': ['1.16.5', '1.17.1', '1.18', '1.18.1', '1.18.2', '1.19', *(f'1.19.{n}' for n in range(1, 5))],
    'early21': ['1.20', *(f'1.20.{n}' for n in range(1, 7)), '1.21', *(f'1.21.{n}' for n in range(1, 5))],
    'late21': [f'1.21.{n}' for n in range(5, 12)],
    'early26': ['26.1', '26.1.1', '26.1.2', '26.2'],
    'root': ['26.3', '26.4', '26.4.1']
}
TARGETS = {mc: family for family, versions in FAMILIES.items() for mc in versions}


def filename(mc, loader):
    label = {'fabric': 'Fabric-Quilt', 'neoforge': 'NeoForge', 'forge': 'Forge'}[loader]
    return f'KrisPaintingTweaks-{label}-{VERSION}+{mc}.jar'


def build(mc, loader, family):
    command = [str(WRAPPER), '--console=plain', '--max-workers', '3', f'-Pmc={mc}',
               '--project-cache-dir', str(ROOT / '.gradle/matrix' / family / mc / loader)]
    if family == 'neo1201' or loader == 'forge':
        jdks = sorted((ROOT / 'work/early21/temurin').glob('jdk-17*'))
        if mc == '1.17.1':
            jdks.extend(sorted((ROOT / 'work/legacy130/temurin16').glob('jdk-16*')))
        if jdks:
            command.append('-Porg.gradle.java.installations.paths=' + ','.join(map(str, jdks)))
    if family == 'neo1201':
        command.extend(['-p', str(ROOT / 'ports' / family), 'releaseJar'])
    elif family != 'root':
        command.extend(['-p', str(ROOT / 'ports' / family), f'-Ploader={loader}', f':{loader}:releaseJar'])
    else:
        command.append(f':{loader}:jar')
    subprocess.run(command, cwd=ROOT, check=True)


def source_file(mc, loader, family, collect):
    if family == 'legacy':
        directory = ROOT / 'work' / 'legacy130' / 'releases' / mc
    elif family != 'root':
        directory = ROOT / 'work' / family / 'releases' / mc
    elif collect:
        directory = ROOT / 'build/libs' if mc == '26.3' else ROOT / 'build/matrix' / mc
    else:
        directory = ROOT / loader / 'build'
        if mc != '26.3':
            directory /= mc
        directory /= 'libs'
    return directory / filename(mc, loader)


def require(condition, message):
    if not condition:
        raise ValueError(message)


def validate(path, mc, loader):
    release = f'{VERSION}+{mc}'
    java17 = mc in FAMILIES['legacy'] or mc in ('1.20', '1.20.1', '1.20.2', '1.20.3', '1.20.4')
    major = 60 if mc == '1.17.1' else 69 if mc.startswith('26.') else 61 if java17 else 65
    with ZipFile(path) as jar:
        names = jar.namelist()
        require(len(names) == len(set(names)) and jar.testzip() is None, 'Corrupt archive or duplicate entry')
        icon = f'assets/{MOD_ID}/icon.png'
        require(jar.read(icon) == (ROOT / 'common/src/main/resources' / icon).read_bytes(), 'Wrong icon')
        require(jar.read('LICENSE').splitlines() == (ROOT / 'LICENSE').read_bytes().splitlines(), 'Wrong license')
        require(not any(name.endswith(('.java', 'Test.class', 'TestThreadStartMixin.class')) or
                        '/gametest/' in name for name in names), 'Tests or sources in release')
        mixins = json.loads(jar.read(f'{MOD_ID}.mixins.json'))
        require({'client.EntityRenderDispatcherMixin', 'client.ItemFrameRendererMixin',
                 'client.MapRendererMixin'} <= set(mixins['client']),
                'Missing map lighting mixins')
        require('kris/paintingtweaks/client/MapLighting.class' in names, 'Missing map lighting')
        require('kris/paintingtweaks/client/MapLightCache.class' in names, 'Missing map lighting cache')
        config = jar.read('kris/paintingtweaks/config/PaintingTweaksConfig.class')
        lang = json.loads(jar.read(f'assets/{MOD_ID}/lang/en_us.json'))
        require(b'smoothMapLighting' in config and lang.get(f'config.{MOD_ID}.mapLighting') == 'Smooth map lighting',
                'Missing map lighting setting')
        require({'PaintingPlacementMixin', 'PaintingInteractionMixin', 'PaintingDamageMixin',
                 'PaintingDropMixin'} <= set(mixins['mixins']), 'Missing painting interaction mixins')
        if java17 and loader != 'fabric':
            require('kris/paintingtweaks/client/PreviewLabel.class' in names, 'Missing HUD event listener')
        else:
            require('client.PreviewLabelMixin' in mixins['client'], 'Missing preview label')
        require({'client.PlacementPreviewMixin', 'client.ActionInputMixin',
                 'client.ActionUseMixin', 'client.DebugScreenOverlayMixin', 'client.ArtSlotsMixin',
                 'client.ArtTooltipMixin', 'client.ArtReloadMixin'} <= set(mixins['client']),
                'Missing preview, artwork, input or debug mixins')
        for cls in ('ActionNetwork', 'ActionPacket', 'PlayerActions', 'client/ActionClient', 'client/TweakKeys',
                    'client/SettingsScreen', 'client/PlacementPreview', 'client/PreviewShape', 'client/PreviewSizes',
                    'client/ArtGraphics', 'client/ArtCache', 'client/ArtPng', 'client/ArtTextures',
                    'client/ArtMetadata', 'client/ArtTooltip', 'client/ArtBrand', 'client/InteractionGuard'):
            require(f'kris/paintingtweaks/{cls}.class' in names, f'Missing {cls}')
        for field in ('cyclePaintings', 'preservePainting', 'repeatPainting', 'showPaintingDimensions',
                      'showFramedMapInfo', 'placementPreview', 'preview3D', 'brushCycling', 'brushItem',
                      'brushDurability', 'brushParticles', 'inventoryArt', 'artResolution', 'tooltipArt',
                      'tooltipResolution', 'paintingProtection', 'mapRemovalProtection', 'mapRotationProtection',
                      'protectionItems', 'confirmMillis'):
            require(field.encode() in config, f'Missing setting {field}')
        for key in ('cycle', 'preserve', 'repeat', 'dimensions', 'maps', 'preview', 'guard', 'artHover'):
            require(lang.get(f'key.{MOD_ID}.{key}'), f'Missing key name {key}')
        for mixin in mixins['mixins'] + mixins['client']:
            name = (mixins['package'] + '.' + mixin).replace('.', '/') + '.class'
            require(name in names, f'Missing {mixin}')
        classes = [n for n in names if n.startswith('kris/') and n.endswith('.class')]
        for cls in classes:
            bytecode = jar.read(cls)
            require(int.from_bytes(bytecode[6:8], 'big') == major, f'Incorrect Java target for {cls}')
        require('kris/paintingtweaks/PaintingTweaks.class' in classes, 'Missing entrypoint')
        require('kris/paintingtweaks/PaintingRotation.class' in classes, 'Missing rotation')
        if loader == 'fabric':
            data = json.loads(jar.read('fabric.mod.json'))
            require(data['version'] == release and data['id'] == MOD_ID and data['environment'] == '*',
                    'Incorrect Fabric ID, version or environment')
            require(data['depends']['minecraft'] in ([mc, '~26.3'] if mc == '26.3' else [mc]),
                    'Incorrect Fabric game requirement')
            api = 'fabric' if mc in ('1.16.5', '1.17.1', '1.18', '1.18.1', '1.19', '1.19.1') else 'fabric-api'
            require((api in data['depends']) == (not mc.startswith('26.4')), 'Incorrect API requirement')
            if mc.startswith('26.4'):
                require({'ActionCodecMixin', 'ActionJoinMixin', 'ServerActionPacketMixin'} <= set(mixins['mixins'])
                        and {'client.ActionKeysMixin', 'client.ClientActionPacketMixin'} <= set(mixins['client']),
                        'Missing standalone networking or keys')
            else:
                require('kris.paintingtweaks.ActionNetwork' in data['entrypoints']['main'] and
                        'kris.paintingtweaks.client.ActionClient' in data['entrypoints']['client'],
                        'Missing Fabric networking or client entrypoint')
            if mc.startswith('1.'):
                require(b'net/minecraft/class_' in jar.read('kris/paintingtweaks/PaintingRotation.class'),
                        'Development JAR supplied instead of a remapped Fabric JAR')
        else:
            meta = 'META-INF/neoforge.mods.toml'
            if meta not in names:
                meta = 'META-INF/mods.toml'
            data = tomllib.loads(jar.read(meta).decode('utf-8'))
            mod = data['mods'][0]
            require(mod['modId'] == MOD_ID and mod['version'] == release, f'Incorrect {loader} ID or version')
            deps = {d['modId']: d.get('versionRange') for d in data['dependencies'][MOD_ID]}
            require(deps['minecraft'] == ('[26.3,26.4)' if mc == '26.3' else f'[{mc}]'),
                    f'Incorrect {loader} game requirement')
    return hashlib.sha256(path.read_bytes()).hexdigest()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('versions', nargs='*', help='Exact Minecraft releases, for example 1.21.5 26.4.1')
    parser.add_argument('--all', action='store_true', help='Process every supported release')
    parser.add_argument('--loader', choices=['fabric', 'neoforge', 'forge'], help='Fabric also supplies Quilt')
    parser.add_argument('--collect', action='store_true', help='Validate and copy existing build results')
    args = parser.parse_args()
    if args.all == bool(args.versions):
        parser.error('Choose either exact versions or --all')
    versions = list(TARGETS) if args.all else list(dict.fromkeys(args.versions))
    unknown = set(versions) - TARGETS.keys()
    if unknown:
        parser.error(f'Unknown releases: {sorted(unknown)}')
    sums = []
    for mc in versions:
        loaders = ['fabric']
        if mc in FAMILIES['legacy']:
            if mc != '1.16.5':
                loaders.append('forge')
        elif mc != '1.20':
            loaders.append('neoforge')
        if args.loader and args.loader not in loaders:
            if not args.all:
                parser.error(f'{args.loader} is not supported for {mc}')
            continue
        for loader in ([args.loader] if args.loader else loaders):
            family = TARGETS[mc]
            if loader == 'neoforge' and mc == '1.20.1':
                family = 'neo1201'
            if not args.collect:
                build(mc, loader, family)
            source = source_file(mc, loader, family, args.collect)
            digest = validate(source, mc, loader)
            # The two 26.4 releases use the Fabric label on Modrinth.
            name = source.name
            if mc.startswith('26.4') and loader == 'fabric':
                name = name.replace('Fabric-Quilt', 'Fabric')
            destination = RELEASES / mc / name
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(source, destination)
            require(hashlib.sha256(destination.read_bytes()).hexdigest() == digest, 'Copy failed')
            sums.append(f'{digest}  {mc}/{name}\n')
            print(digest, destination.relative_to(ROOT), flush=True)
    if args.all and not args.loader:
        (RELEASES / 'SHA256SUMS.txt').write_text(''.join(sums), encoding='ascii', newline='\n')


if __name__ == '__main__':
    main()

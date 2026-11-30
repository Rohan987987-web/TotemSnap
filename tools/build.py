#!/usr/bin/env python3
"""Builds TotemSnap for Minecraft 1.21.x (Fabric, Java 21).

The source in src/yarn is written with Yarn names. This script compiles it against small stub classes,
remaps it to Fabric intermediary with the real Yarn mappings of each version, checks every member
against that version's intermediary mappings, and writes dist/totemsnap-<version>-mc<mc>.jar.

Usage:  python3 tools/build.py 1.21.1 1.21.4 1.21.11     (default: all 1.21.1 .. 1.21.11)
Needs:  JDK 21+ (javac), zip, internet, and asm-9.7.1 / asm-commons-9.7.1 / asm-tree-9.7.1 jars in tools/lib/
"""
import subprocess, sys, os, shutil, re, urllib.request, json, glob

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__))) + '/'
T = ROOT + 'tools/'
B = ROOT + 'build/'
DIST = ROOT + 'dist/'
MOD_VERSION = '1.0.0'
ALL = ['1.21.1', '1.21.2', '1.21.3', '1.21.4', '1.21.5', '1.21.6', '1.21.7', '1.21.8', '1.21.9', '1.21.10', '1.21.11']
FILES = ('client/MinecraftClient client/network/ClientPlayerInteractionManager client/network/ClientPlayerEntity '
         'client/network/AbstractClientPlayerEntity entity/player/PlayerEntity entity/LivingEntity entity/Entity '
         'screen/ScreenHandler screen/slot/Slot screen/slot/SlotActionType item/ItemStack item/Item '
         'client/gui/screen/ingame/HandledScreen client/gui/screen/ingame/InventoryScreen client/gui/screen/Screen '
         'client/gui/widget/ButtonWidget client/gui/widget/PressableWidget client/gui/widget/ClickableWidget '
         'text/Text text/MutableText client/gui/Element').split()


def get(url):
    return urllib.request.urlopen(url, timeout=60).read().decode()


def run(cmd):
    return subprocess.run(cmd, shell=True, capture_output=True, text=True)


def setup():
    jars = glob.glob(T + 'lib/asm*.jar')
    if len(jars) < 3:
        sys.exit('Put asm-9.7.1.jar, asm-commons-9.7.1.jar and asm-tree-9.7.1.jar into tools/lib/ (Maven Central: org.ow2.asm)')
    cp = ':'.join(jars)
    shutil.rmtree(B + 'tools', ignore_errors=True)
    os.makedirs(B + 'stubs'); os.makedirs(B + 'tools')
    r = run(f'javac --release 21 -nowarn -d {B}stubs $(find {T}stubs -name "*.java")')
    if 'error' in r.stderr: sys.exit(r.stderr)
    r = run(f'javac -cp {cp} -d {B}tools {T}YarnRemap.java')
    if 'error' in r.stderr: sys.exit(r.stderr)
    return cp


def build(v, cp):
    d = B + v + '/'
    shutil.rmtree(d, ignore_errors=True)
    os.makedirs(d + 'ymap')
    for f in FILES:
        open(d + 'ymap/' + os.path.basename(f) + '.mapping', 'w').write(
            get(f'https://raw.githubusercontent.com/FabricMC/yarn/{v}/mappings/net/minecraft/{f}.mapping'))

    def find(file, pat):
        m = re.search(pat, open(d + 'ymap/' + file + '.mapping').read(), re.M)
        return m.group(1) if m else None

    tick = find('MinecraftClient', r'METHOD (\w+) tick \(\)V')
    focused = find('HandledScreen', r'FIELD (\w+) focusedSlot ')
    init = find('Screen', r'METHOD (\w+) init \(\)V')
    if not (tick and focused and init):
        return 'FAIL: could not find tick/focusedSlot/init in the mappings'
    src = d + 'src'
    shutil.copytree(ROOT + 'src/yarn', src)
    for root, _, fs in os.walk(src):
        for fn in fs:
            p = os.path.join(root, fn)
            t = open(p).read().replace('@@TICK@@', tick).replace('@@FOCUSED@@', focused).replace('@@INIT@@', init)
            open(p, 'w').write(t)
    os.makedirs(d + 'cls'); os.makedirs(d + 'out')
    r = run(f'javac --release 21 -nowarn -cp {B}stubs -d {d}cls $(find {src} -name "*.java")')
    if 'error' in r.stderr: return 'FAIL compile: ' + r.stderr[-400:]
    r = run(f'java -cp {cp}:{B}tools YarnRemap {d}ymap {d}cls {d}out {d}log.txt')
    if 'unmapped: 0' not in r.stdout: return 'FAIL remap: ' + r.stdout[-600:]
    if run(f'grep -rlE "net/minecraft/(client|entity|item|screen|text)/" {d}out').stdout.strip():
        return 'FAIL: leftover Yarn names'
    # every method_/field_ we use must exist in this version's intermediary mappings
    tiny = get(f'https://raw.githubusercontent.com/FabricMC/intermediary/master/mappings/{v}.tiny').splitlines()
    int2off = {}; mem = set()
    for l in tiny:
        t = l.split('\t')
        if t[0] == 'CLASS': int2off[t[2]] = t[1]
        elif t[0] in ('FIELD', 'METHOD'): mem.add((t[1], t[4]))
    bad = []
    for l in open(d + 'log.txt').read().split('\n'):
        if not l.strip(): continue
        cls, m = l.split(' ')
        if not (m.startswith('method_') or m.startswith('field_')): continue
        if cls not in int2off or (int2off[cls], m) not in mem: bad.append(l)
    if bad: return 'FAIL: not in intermediary: ' + str(bad[:5])
    pk = d + 'pkg'
    os.makedirs(pk + '/META-INF')
    shutil.copytree(d + 'out/hovertotem', pk + '/hovertotem')
    shutil.copytree(ROOT + 'resources/assets', pk + '/assets')
    open(pk + '/META-INF/MANIFEST.MF', 'w').write('Manifest-Version: 1.0\n')
    json.dump({"required": True, "package": "hovertotem.mixin", "compatibilityLevel": "JAVA_21",
               "client": ["ContainerScreenAccessor", "MinecraftMixin", "HandledScreenMixin"],
               "injectors": {"defaultRequire": 1}}, open(pk + '/hovertotem.mixins.json', 'w'), indent=2)
    json.dump({"schemaVersion": 1, "id": "hovertotem", "version": MOD_VERSION, "name": "TotemSnap",
               "description": "Hover a totem in your inventory and it snaps into your offhand. Created by _____rohan1.",
               "authors": ["_____rohan1"], "license": "MIT", "icon": "assets/hovertotem/icon.png",
               "environment": "client", "mixins": ["hovertotem.mixins.json"],
               "depends": {"java": ">=21", "minecraft": v, "fabricloader": ">=0.16.0"}},
              open(pk + '/fabric.mod.json', 'w'), indent=2)
    os.makedirs(DIST, exist_ok=True)
    jar = f'{DIST}totemsnap-{MOD_VERSION}-mc{v}.jar'
    if os.path.exists(jar): os.remove(jar)
    r = run(f'cd {pk} && zip -q -X -r {jar} META-INF/MANIFEST.MF . -x META-INF/MANIFEST.MF && unzip -tq {jar}')
    return 'OK -> ' + jar


if __name__ == '__main__':
    cp = setup()
    for v in (sys.argv[1:] or ALL):
        print(v, build(v, cp), flush=True)

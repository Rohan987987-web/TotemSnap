# TotemSnap

Client-side Fabric mod for Minecraft. Open your inventory, hover over a **Totem of Undying**, and it snaps into your offhand.

Created by **_____rohan1**.

## Features

- Hover a totem in any inventory/chest screen: it moves to the offhand.
- If the offhand already has a totem, the next one goes to a hotbar slot you choose (**Refill Slot**, 1-9 or OFF).
- Two vanilla-style buttons above the survival inventory: **TotemSnap: ON/OFF** and **Refill Slot: N**.
- Settings are saved in `config/hovertotem.properties` (`enabled`, `delay`, `hotbarSlot`).

> This mod automates an inventory action. Some servers do not allow that, so check the server rules before using it.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) (0.16 or newer).
2. Download the jar that matches your exact Minecraft version from **Releases**, for example `totemsnap-1.0.0-mc1.21.4.jar` for Minecraft 1.21.4.
3. Put it in your `mods` folder. Fabric API is **not** required.

| Minecraft | Java | File |
|-----------|------|------|
| 1.21.1 - 1.21.11 | 21 | `totemsnap-1.0.0-mc<version>.jar` |

Each jar works only with the Minecraft version in its name.

## Build from source

`src/yarn` holds the source for 1.21.x, written with Yarn names. `tools/build.py` compiles it against small stub classes,
remaps it to Fabric intermediary using the real Yarn mappings of each Minecraft version, checks every Minecraft
method/field it uses against that version's intermediary mappings, and writes the jars to `dist/`.

Requirements: JDK 21+, Python 3, `zip`, internet access, and the ASM 9.7.1 jars (`asm`, `asm-commons`, `asm-tree`) in `tools/lib/`
(from [Maven Central](https://central.sonatype.com/artifact/org.ow2.asm/asm)).

```bash
python3 tools/build.py              # all 1.21.1 .. 1.21.11
python3 tools/build.py 1.21.4       # one version
```

`src/mojmap-26.3` is the same mod for Minecraft 26.3 (unobfuscated names, Java 25). It is not built by `build.py`;
build it with a normal Fabric Loom project.

## Status

The 1.21.x jars were checked against the Yarn and intermediary mappings of every version, but they have not been
tested in-game by the author of the build script. If a button is missing or the game crashes, open an issue with your `latest.log`.

## License

[MIT](LICENSE). Minecraft is a trademark of Mojang/Microsoft; this project is not affiliated with them.
Mappings come from [FabricMC/yarn](https://github.com/FabricMC/yarn) and [FabricMC/intermediary](https://github.com/FabricMC/intermediary) (CC0).

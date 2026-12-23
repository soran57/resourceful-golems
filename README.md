<p align="center">
  <img src="docs/icon.png" width="128" alt="">
</p>

<h1 align="center">Resourceful Golems</h1>

<p align="center">
  Little golems that gather resources for you.<br>
  NeoForge · Minecraft 26.1, 26.2 and 26.3
</p>

![Golems at work](docs/golems.jpg)

## Features

- **50 golem types.** 30 for vanilla resources in four tiers, and 20 for metals, gems and dusts of other mods (tin, lead, osmium, uranium, ruby, titanium and so on), which show up only if an installed mod has the resource.
- **Your own types without code.** A `.json` in `config/resourcefulgolems/golems/` with a colour, a tier, a resource and a few traits is enough: items, textures, names and recipes are made from it. The `README.txt` in that folder has an example. Server and players need the same files.
- **Build, find, fuse.** Basic golems are built or found, rarer ones are fused from two others at a Golem Forge, under conditions such as depth, weather, biome or blocks nearby.
- **Shards.** A golem gathers from a source block, carries a shard home and may change the block under its feet on the way.
- **Care.** Joints wear out, grease protects them and can lend a golem a trait, lightning charges the golems that conduct.
- **Depots and machines.** Depots in four tiers, an FE generator, energy cell and pipes, smelter, slag processor, auto forge and a Shard Vault.
- **Multiblocks.** Golem Foundry, Great Foundry and Golem Guild Hall, shown layer by layer in the Codex, in JEI and as a hologram in the world.
- **Golem Codex.** An in-game guide that reads its numbers from the config and its recipes from the server.

JEI and Jade are optional and supported.

## Screenshots

| | |
|---|---|
| ![All golems of vanilla resources](docs/all-golems.jpg) | ![Depots and FE machines](docs/workshop.jpg) |
| ![Golem Foundry and Great Foundry](docs/foundries.jpg) | ![Golem Guild Hall](docs/guild-hall.jpg) |
| ![Building hologram](docs/hologram.jpg) | ![Golem Foundry screen](docs/foundry-screen.jpg) |
| ![Golem Codex: a golem](docs/codex-golem.jpg) | ![Golem Codex: a multiblock](docs/codex-multiblock.jpg) |
| ![Shard Vault screen](docs/shard-vault-screen.jpg) | |

The shaders in the screenshots are Complementary Reimagined and are not part of the mod.

## Building

You need Java 25.

```bash
./gradlew build
```

This builds all supported versions. The jars are in `versions/<version>/build/libs/`.

To start the game:

```bash
./gradlew runClient          # 26.3
./gradlew :26.2:runClient    # or any other version
```

All versions share one source tree, managed by [Stonecutter](https://stonecutter.kikugie.dev). The code is written for 26.3, and the parts that differ on older versions are in `//?` comment blocks. To edit for an older version, switch to it, and switch back before committing:

```bash
./gradlew "Set active project to 26.1"
./gradlew "Reset active project"
```

## Project layout

```
src/main/java/ua/soran57/resourcefulgolems/
  golem/        the golem itself; ai/ its goals, data/ golem types and their files
  golemforge/   Golem Forge and Auto Golem Forge
  depot/        depots and their upgrades
  energy/       generator, energy cell, pipes
  smelter/      smelter and slag processor
  foundry/      Golem Foundry multiblock
  guild/        Golem Guild Hall
  vault/        Shard Vault
  machine/      what the machines and multiblocks share
  item/         tools and consumables
  client/       screens, rendering and the Codex
  compat/       JEI and Jade
src/main/resources/resourcefulgolems/
  golems/       the 50 default golem types
  multiblocks/  multiblock blueprints
  textures/     grayscale textures that get each golem's colour
```

## License

[MIT](LICENSE). Borrowed work is listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

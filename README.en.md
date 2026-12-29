[日本語](README.md) | **English**

# Astral Singularity Processing

A Minecraft 1.20.1 (Forge) mod that compresses 2,147,483,647 of the same item into one compressed singularity, and lets Mekanism machines process it without unpacking.

![A compressed singularity on the ground between the Singularity Compressor and the Singularity Expander](.github/images/world.png)

## Requirements

| | Version |
|---|---|
| Minecraft / Forge | 1.20.1 / 47 or later |
| [Mekanism](https://www.curseforge.com/minecraft/mc-mods/mekanism) (required) | 10.4.16 or later |
| [Applied Energistics 2](https://www.curseforge.com/minecraft/mc-mods/applied-energistics-2) (optional, for the ME Singularity Cell) | 15.4 or later |
| [Astral Mekanism & Energistics](https://www.curseforge.com/minecraft/mc-mods/astral-mekanism) (optional) | 1.8.2 or later recommended |
| [InsaneAE](https://www.curseforge.com/minecraft/mc-mods/insaneae) (optional) | 1.1.6 or later |

## Features

### Compressed Singularity

One compressed singularity holds 2,147,483,647 items. Compressing 2,147,483,647 of them gives one singularity of the next tier, up to tier 2,147,483,647.

Items with NBT or durability and items that do not stack cannot be compressed. Neither can items in the `astral_singularity:uncompressible` tag.

### Singularity Compressor and Singularity Expander

![The Singularity Expander screen](.github/images/expander.png)

The compressor packs items up to the target tier. The expander turns singularities back into a lower tier or the original items. Type the tier directly on the screen. Neither machine uses energy.

Both machines exchange more than one stack at a time with adjacent Mekanism machines and ME Interfaces.

### Singularity Processing Upgrade

Install one in a Mekanism machine to process compressed singularities as they are. The ratio is the same as in the original recipe: 3 Compressed Raw Iron Singularities become 4 Compressed Iron Dust Singularities.

- Works in the Crusher, Enrichment Chamber, Energized Smelter, Precision Sawmill, Combiner and their factories.
- Machines that use chemicals are supported only if their tank holds at least 2,147,483,647 mB, such as the astral machines from Astral Mekanism & Energistics. They process tier 1 only.
- Processing one singularity uses 2,147,483,647 times the energy the machine uses per tick. The amount is the same for every tier.

### ME Singularity Cell

A storage cell for the AE2 ME Drive. With 10 billion iron ingots inside, the ME Terminal shows both 10 billion iron ingots and 4 Compressed Iron Ingot Singularities, and you can insert or extract either form.

- Holds up to 63 types with no limit on the amount.
- Can be partitioned in the Cell Workbench. The Inverter Card is supported.
- Sneak + right-click with the cell in hand to change the tiers shown in the ME Terminal.

The Hyperdimensional ME Storage Cell from InsaneAE works the same way for tiers up to 10.

## Configuration

`config/astral_singularity-common.toml`

| Option | Default | Description |
|---|---|---|
| `maxCompressionTier` | 2147483647 | Highest tier that can be made |
| `processingEnergyMultiplier` | 1.0 | Multiplier for the energy used to process singularities. 0 makes it free |

## Building

Requires JDK 17 or later. The jar is written to `build/libs/`.

```
./gradlew build
```

`tools/gametest.sh` runs the game tests for the given sets of mods: `base` (Mekanism and AE2), `noae2` (Mekanism only) and `astral` (adds Astral Mekanism & Energistics).

```
tools/gametest.sh base noae2 astral
```

## License

[MIT License](LICENSE), except for the ME Singularity Cell texture (`item/singularity_cell.png`), which is derived from AE2 assets and licensed under CC BY-NC-SA 3.0. See [CREDITS.md](CREDITS.md) for the textures based on other mods and their licenses.

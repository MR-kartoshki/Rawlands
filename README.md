
[![Rawlands](banner.png)](https://modrinth.com/mod/rawlands)

---

## Features
Rawlands adds 32 Overworld biomes to Minecraft Java Edition 26.4 on Fabric. It uses TerraBlender to place them alongside vanilla biomes.
<details>
<summary><b>Biomes</b></summary>

- Salt Flat 
- Shrubland
- Subalpine Meadow
- Mediterranean Scrubland
- Karst Highlands
- Dragonblood Woodland
- Salt Caverns
- Flooded Delta
- Dead Forest
- Temperate Rainforest
- Gravel Flats
- Alpine Forest
- Rocky Fields
- Coral Forest
- Abyssal Trenches
- Mosswood Forest
- Mist Coast
- Rocky Shrubland
- Azalea Forest
- Prairie
- Monsoon Forest
- Teak Woodland
- Banyan Grove
- Flooded Forest
- Bamboo Thicket
- Amber Steppe
- Glacial Flats
- The Alps
- Fungi Forest
- Fjords
- Dune Sea
- Sequoia Forest

</details>

<details>
<summary><b>Blocks</b></summary>

### Block sets

| Set | Blocks and variants |
|-----|---------------------|
| Olive, Dragonblood, Bottle Tree, Sequoia, Teak, and Banyan wood | Logs, wood, stripped variants, planks, stairs, slabs, fences, gates, doors, trapdoors, buttons, pressure plates, shelves, signs, and hanging signs |
| Limestone | Layered, weathered, mossy, cut, polished, and chiseled limestone, plus rubble, pillars, tiles, brick variants, limestone dripstone blocks, and pointed limestone dripstone. Stairs, slabs, and walls come in limestone and limestone brick. |
| Travertine | Cut, polished, and chiseled travertine, plus pillars, tiles, bricks, and cracked bricks. Stairs, slabs, and walls come in travertine and travertine brick. |
| Salt | Coarse, fine, layered, and pink salt, plus polished and chiseled salt, pillars, tiles, bricks, and cracked bricks. Salt bricks also have stairs, slabs, and walls. The set includes halite blocks, salt dripstone blocks, pointed salt dripstone, and small, medium, and large salt crystal clusters. |
| Gneiss | Banded, weathered, frost-cracked, and polished gneiss, plus gneiss bricks and cracked gneiss bricks. |
| Hollow logs | Eighteen hollow logs and stems with open interiors. Place them end to end to form tunnels. |
| Hydrothermal chimneys | Sulfide and carbonate chimneys, porous and layered variants, oxidized and inactive sulfide chimneys, and active vents. |
| Dragonblood resin | Resin blocks, polished and chiseled resin, and resin bricks with stairs, slabs, and walls. |

</details>


<details>
<summary><b>Mobs</b></summary>

### Passive mobs

| Mob | Spawns in | Behavior |
|-----|-----------|----------|
| Forest Snail | Shaded areas in Fungi Forest, Temperate Rainforest, and Monsoon Forest | Crawls slowly and retracts into its shell when threatened or attacked. It emerges when safe. |
| Jerboa | Dune Sea, Salt Flat, Amber Steppe, and Desert | Hops around at night, rests during the day, and bounds away from threats. Seeds attract and breed it. |
| Raven | Dead Forest, Alpine Forest, Fjords, Taiga, and Old Growth Pine Taiga | Forages for seeds and berries, calls in flight, and roosts on logs and fences at night. |
| Stag Beetle | Dead Forest near wood and hollow fallen trees across the Overworld | Crawls around logs and through hollow tunnels, where it rests and shelters. Males may wrestle. |

</details>

---
## Other Stuff


<details> <summary><b>Compatibility</b></summary>

This mod works with most biome and worldgen mods.

If a “Feature order cycle found” error includes this mod, the cause comes from feature ordering conflicts between multiple mods or datapacks. 
This is a Minecraft worldgen limitation and not caused by this mod alone.
This mod strictly follows vanilla Minecraft feature ordering rules.

Please attach latest.log, a crash report and full mod list when reporting issues.

</details>

<details>
<summary><b>Installation and requirements</b></summary>

| Dependency    | Tested version |
|---------------|----------------|
| Minecraft     | 26.4 |
| Java          | 25 |
| Fabric Loader | 0.20.1 |
| Fabric API    | 0.169.4+26.4 |
| TerraBlender  | 26.4-26.3.0.0.10 |
| GeckoLib      | 5.6 |

</details>

<details>
<summary><b>Building from Source</b></summary>


```bash
./gradlew build
```
Pushes and pull requests build the mod automatically.

```bash
./gradlew runDatagen
```

On Windows, use `gradlew.bat` in place of `./gradlew`. Generated data is written to `build/generated/rawlands/`. The output JAR is in `build/libs/`.

</details>

<details>
<summary><b>License</b></summary>

[AGPL-3.0-only](LICENSE)

</details>

<details>
<summary><b>Credits</b></summary>

- MR-Kartoshki (Lead Developer, Biome Designer, Artist)
- thecreeper3326 (Artist, Insignificant Developer)
- RadicalRadiation (Artist)

</details>

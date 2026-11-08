
[![Rawlands](banner.png)](https://modrinth.com/mod/rawlands)

---

## Features
Rawlands adds overworld biomes shaped by distinctive terrain, geology, and vegetation. It uses TerraBlender to place its biomes alongside vanilla biomes.

- **Karst Highlands** has limestone cliffs, pinnacles, arches, sinkholes, and travertine springs.
- **Dragonblood Woodland** has rocky plateaus, umbrella-shaped Dragonblood trees, flowering Bottle Trees, and renewable resin.
- **Salt Caverns** has underground galleries, crystalline chambers, halite clusters, salt columns, and brine lakes.
- **Salt Flat** has broad polygonal crust, pink salt deposits, shallow brine pools, and sparse limestone islands.
- **Mediterranean Scrubland** has limestone hills, dry meadows, and olive groves. Fruiting leaves can be harvested for olives.
- Olive, Dragonblood, and Bottle Tree have full wood sets, including signs, hanging signs, boats, and chest boats.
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
- Amber Steppe
- Glacial Flats
- The Alps
- Fungi Forest
- Fjords
- Dune Sea
- Sequoia Forest

</details>

<details>
<summary><b>Selected blocks</b></summary>

| Block | Generates in |
|-------|--------------|
| Salt Block, Coarse Salt, Fine Salt, and Pink Salt | Salt Flat, Salt Caverns |
| Halite and Salt Crystal Clusters | Salt Caverns |
| Limestone | Karst Highlands, Mediterranean Scrubland, Salt Flat |
| Travertine | Karst Highlands |
| Dragonblood Resin Clump | Resin-coated Dragonblood logs |
| Dry Scrub | Dead Forest, Shrubland, Mediterranean Scrubland, Gravel Flats, Amber Steppe |
| Olive Leaves | Mediterranean Scrubland |
| Olive Sapling | Mediterranean Scrubland |
| Broadleaf Lupine | Subalpine Meadow |
| Nightshade | Alpine Forest, Temperate Rainforest |
| Short Cattail | Flooded Delta |
| Tall Cattail | Flooded Delta |
| Delta Lily | Flooded Delta, Mosswood Forest |

</details>

<details>
<summary><b>Misc</b></summary>

- **Coarse salt** falls faster than sand or gravel
- **Abyssal Trenches** has custom ambient sounds and particles
- **Azalea Trees** have a 10% chance to get replaced by the mod's new **Large Azalea Tree**

</details>

---
## Other Stuff


<details> <summary><b>Compatibility</b></summary>

This mod works with most biome and worldgen mods.

If a “Feature order cycle found” error includes this mod, the cause comes from feature ordering conflicts between multiple mods or datapacks. 
This is a Minecraft worldgen limitation and not caused by this mod alone.
This mod strictly follows vanilla Minecraft feature ordering rules.

Please attach latest.log, a crash report and full mod list when reporting issues.

---

Known issues:

[**CliffTree**](https://modrinth.com/datapack/clifftree) (as of version 3.2.1)  
Feature order cycle errors have been seen when used together with this version of CliffTree. 

</details>

<details>
<summary><b>Requirements</b></summary>

| Dependency    | Tested version |
|---------------|----------------|
| Minecraft     | 26.3 |
| Java          | 25 |
| Fabric Loader | 0.20.1 |
| Fabric API    | 0.169.0+26.3 |
| TerraBlender  | 26.3-26.3.0.0.9 |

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

- MR-Kartoshki (Lead Developer, Biome Designer)
- thecreeper3326 (Artist, Insignificant Developer)
- RadicalRadiation (Artist)

</details>

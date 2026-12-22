# Wired blocks

A wired block is a copy of a vanilla block with a wire inside. There are copies of 342 blocks, see the [list](wired-blocks-report.md). It looks like the original, apart from the round markers where power gets in and out, so that wires can run through walls, floors and ceilings.

![A wall of nine kinds of blocks, half of them wired, and the wired blocks in the creative inventory](images/wired-blocks.png)

Every original has three copies: a straight one, a corner and a junction. They work like the thin wires in [blocks.md](blocks.md): the same markers, the same way to place them, the same range.

| Block | Recipe (no pattern) | Input | Outputs |
|---|---|---|---|
| Wired Stone | Stone and Wire | one side | the opposite side |
| Wired Stone (Corner) | Stone and Corner Wire | one side | one of the four sides next to it |
| Wired Stone (Junction) | Stone and Wire Junction | one side | all five other sides |

Things to know:

- A copy is as hard as the original, needs the same tool and makes the same sounds. It always drops itself, also where the original drops something else, such as cobblestone from stone.
- A copy is only a building block. It does nothing else that the original does, and it is not in the item and block tags of the original, except for the ones about tools and about being solid. So it cannot be used in the recipes of the original.
- It looks like the original in its default state. A log, for example, always stands upright, no matter where the wire goes.
- A white outline is hard to see on white blocks, and a black one on black blocks. The colour of the circle helps: gray is always an output. On a junction, the one circle that looks different is the input.

## How it works

There is no code, model or translation for a single block. Everything comes from the catalog [wired_blocks.json](../src/main/resources/electricitypower/wired_blocks.json):

| Part | Where it comes from |
|---|---|
| Blocks and items | `WiredBlocks` registers three of each per entry, with the properties of the original |
| Behaviour | the classes of the thin wires, with `WiringBlock.Form.copyOf(original)` |
| Look | a multipart block state: the vanilla model from the catalog, plus a marker on the sides with a connection. All blocks share the marker models. Blocks that one can see through use a second set, which is drawn after them |
| Item | a composite of the vanilla model and the markers |
| Name | "Wired %s", "Wired %s (Corner)" or "Wired %s (Junction)" with the translated name of the original |
| Drops, recipes and tags | generated from the catalog |

## The catalog

The mod reads the file while the game registers its blocks, so it is part of the jar and data packs cannot change it. The order of the entries is the order in the creative tab. An entry looks like this:

```json
{
  "source": "minecraft:stone",
  "base_model": [
    {"model": "minecraft:block/stone"},
    {"model": "minecraft:block/stone", "y": 180}
  ],
  "mining_tags": ["minecraft:mineable/pickaxe"]
}
```

- `source`: the id of the vanilla block. The ids of the copies are made from it: `electricitypower:wired_stone`, `wired_stone_corner` and `wired_stone_junction`. **Never remove an entry that was in a release**, or these blocks disappear from the worlds of players.
- `base_model`: what the block looks like in its default state, copied from its vanilla block state file. If there are several models, the game picks one at random for each position. Only `model` is required.
  - `x`, `y`, `z`: the rotation, 0, 90, 180 or 270
  - `uvlock`: whether the texture stays in place when the model is rotated
  - `weight`: how often this model is picked, compared to the others
  - The item uses the first model without a rotation.
- `mining_tags`: the block tags of the original that say which tools work on it. These are `minecraft:mineable/*`, `minecraft:needs_*_tool`, `minecraft:shears_*_breaking_speed` and `minecraft:sword_*`.

## Which blocks are in it

The catalog is written by a tool. It goes through all vanilla blocks and takes the ones that are certain to be plain building blocks. The result is in the [report](wired-blocks-report.md), with the reason for every block that was left out. A block is included if

1. it is a vanilla block with an item, a full cube in every state, drawn as a normal model and has no block entity,
2. its Java class is in the list `PLAIN_CLASSES` in [CatalogRules](../src/gametest/java/io/github/michaeljbigelow/electricitypower/catalog/CatalogRules.java), or the block is in the list `force_include`,
3. it is not in the list `force_exclude` and does not only differ from another block by its wax,
4. its model is a cube, and its colour does not depend on the biome.

The two lists are in [wired_block_overrides.json](../src/gametest/resources/electricitypower/wired_block_overrides.json), with a reason for each block. To change the decision for a block, add it there and refresh the catalog. `force_include` skips only the second rule and the one about wax.

### Refreshing the catalog

After a Minecraft update, or after a change to the rules or lists:

1. `./gradlew runWiredBlockCatalog` writes the catalog and the report.
2. Look at the changes with `git diff`. New blocks are fine. **A line that is gone removes blocks from the worlds of players**, so put it into `force_include` if the block still exists.
3. `./gradlew runData` writes the block states, items, drops, recipes and tags.
4. `./gradlew runGameTestServer`: the tests `wired_block_*` check every block of the catalog, for example whether the copy takes as long to mine as the original with different tools.

If Minecraft renames or removes a block, the mod stops at the start with "The catalog of wired blocks contains an unknown block". Remove that line from the catalog by hand and start again.

The tool is part of the game tests, so it is not in the released mod.

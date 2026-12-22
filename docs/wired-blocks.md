# Wired blocks

A wired block is a copy of a vanilla block with a wire inside. It looks like the original, apart from the round markers where power gets in and out, so that wires can run through walls, floors and ceilings.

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
| Look | a multipart block state: the vanilla model from the catalog, plus a marker on the sides with a connection. All blocks share the marker models |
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
  - The item uses the first model without a rotation, so there has to be one.
- `mining_tags`: the block tags of the original that say which tools work on it. These are `minecraft:mineable/*`, `minecraft:needs_*_tool` and `minecraft:shears_*_breaking_speed`.

To add a block, add an entry, run `./gradlew runData` and commit the generated files. The game tests `wired_block_*` check every entry, for example whether the copy takes as long to mine as the original with different tools.

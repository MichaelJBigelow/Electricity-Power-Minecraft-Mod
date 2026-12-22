# The blocks

How the blocks look and how they are placed. How power gets from one block to the next is described in [The power network](power-network.md).

## Wiring

| Block | Power gets in | Power gets out |
|---|---|---|
| Wire | one side | the opposite side |
| Corner Wire | one side | one of the four sides next to it |
| Wire Junction | one side | all five other sides |

![Wire, Corner Wire and Wire Junction, seen from both sides](images/wires.png)

### Markers

A round marker on a side shows that power gets through there. Its **outline** tells the direction, and that is always the same:

- **black outline**: input
- **white outline**: output

The inside of the circle is copper or gray:

| Block | Input | Output |
|---|---|---|
| Wire, Corner Wire | copper, black outline | gray, white outline |
| Wire Junction | copper, black outline | copper, white outline |

When two wires are connected, a white rim touches a black one. Two white or two black rims next to each other mean that no power gets through.

The scheme is defined in one place, `WiringModels.Marker` in the `datagen` package. The pictures are drawn by `tools/generate_textures.py`.

### Placing them

- The **input faces you**. Power flows the way you look, so walk from the generator to the outlet while you build.
- The output of a **Corner Wire** is on the side that you look at second most. Aim a little towards the side where the power should leave: slightly to the right for a bend to the right, slightly up for a bend upwards.
- Looking down counts too, and on the floor you nearly always do. If you look steeply down, a wire points into the floor, and a corner on the floor often leads down instead of to the side. Step back, turn further to the side, or place the block against the side of another one.

### In the code

`StraightWiringBlock`, `CornerWiringBlock` and `JunctionWiringBlock` decide where power gets in and out, how the block is placed and how it is rotated. `WiringBlock.Form` decides whether the block is a thin wire or a full cube. The two are independent of each other:

```java
properties -> new CornerWiringBlock(WiringBlock.Form.WIRE, properties)         // the Corner Wire
properties -> new CornerWiringBlock(WiringBlock.Form.FULL_BLOCK, properties)   // the same as a full block
```

## Switch

Right-click it to connect or cut a line. It is off when you place it, and its front faces you.

- While it is **on**, power that arrives on any side except the front leaves through all the other sides except the front. It works like a junction in every direction.
- While it is **off**, no power gets through.
- The five sides have the marker of a junction output, because power can leave through each of them. Power can also get in there.
- It ignores redstone.

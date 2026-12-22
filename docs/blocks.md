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

If there is **power** where you place a wire, the wire connects to it by itself:

- When the block that you click delivers power to the new wire, the **input is on that side**, no matter where you look. The block can be a burning generator, a gate with an output, a switch that is on, or the end of a line that has power.
- When a different block next to the new wire delivers power there, the wire connects to that one. So you can also click the floor in front of the end of a line. If there are several, the one in the direction you come from counts.
- A **Corner Wire** then leads to a block that takes power, such as an outlet or the start of another wire. If there is none, the output is on the side that you look at most, but not in a wall or the floor.

So the easiest way to build a line is to start the generator first and add one wire after the other. To place something against a switch, sneak, because a normal click turns it on or off.

**Without power**, the direction depends only on where you look. A generator that is not burning and a line without power do not count:

- The **input faces you**. Power flows the way you look, so walk from the generator to the outlet while you build.
- The output of a **Corner Wire** is on the side that you look at second most. Aim a little towards the side where the power should leave: slightly to the right for a bend to the right, slightly up for a bend upwards.
- Looking down counts too, and on the floor you nearly always do. If you look steeply down, a wire points into the floor, and a corner on the floor often leads down instead of to the side. Step back, turn further to the side, or place the block against the side of another one.

### Turning them with the Wrench

Use a **Wrench** if a wire points in the wrong direction. It works on all wires, on the Booster and on the [wired copies](wired-blocks.md) of vanilla blocks.

| Click | What it does |
|---|---|
| Right-click | Turns the wire by 90 degrees, clockwise around the side that you click |
| Right-click the input or the opposite side of a Wire, a Booster or a Junction | Lets the power flow the other way, because turning it would change nothing |
| Sneak and right-click | Lets the power flow the other way: input and output change places. The input of a Junction moves to the opposite side |

It is made of three iron ingots and a copper ingot, and it never breaks:

```text
#   #
  #        # = iron ingot, C = copper ingot
  C
```

### In the code

`StraightWiringBlock`, `CornerWiringBlock` and `JunctionWiringBlock` decide where power gets in and out, and which block state has its input or output on a certain side. `WiringBlock` does the rest: it finds the input for a new block and turns placed ones. `WiringBlock.Form` decides whether the block is a thin wire, a full cube or a [copy of a vanilla block](wired-blocks.md). The two are independent of each other:

```java
properties -> new CornerWiringBlock(WiringBlock.Form.WIRE, properties)         // the Corner Wire
properties -> new CornerWiringBlock(WiringBlock.Form.FULL_BLOCK, properties)   // the same as a full block
properties -> new CornerWiringBlock(WiringBlock.Form.copyOf(stone), properties)  // the same inside of stone
```

## Switch

Right-click it to connect or cut a line. It is off when you place it, and its front faces you.

- While it is **on**, power that arrives on any side except the front leaves through all the other sides except the front. It works like a junction in every direction.
- While it is **off**, no power gets through.
- The five sides have the marker of a junction output, because power can leave through each of them. Power can also get in there.
- It ignores redstone.

## Booster

Power crosses 64 wires at most. A **Booster** in the line lets it travel the full range again from there.

```text
[generator] > > > ... > [booster] > > > ... > [outlet]
            64 wires              64 wires
```

- It is placed like a Wire, and the Wrench turns it like one. Both ends are copper. A black outline is the input, a white one the output.
- It needs no fuel and no supply of its own.
- It works anywhere within the range, also directly behind the 64th wire.
- Every block that power passes through counts as one wire: corners, junctions and switches too.
- Generators and logic gates start a new line, so the count begins there as well.

If a line goes dead for no obvious reason, `/electricitypower probe <position>` shows how far the power has travelled there. The maximum range is a setting, see [the rule about the range](power-network.md#7-range).

## Coal Generator, Outlet and Lamp

A burning **Coal Generator** supplies 100 W, and a **Lamp** uses 10 W, so one generator is enough for ten lamps. If there are more in the same circuit, it is overloaded and all its lamps go dark. [The rule about supply and load](power-network.md#9-supply-and-load) explains what a circuit is and what you can do.

The light on the front of an **Outlet** shows its state:

| Light | Meaning |
|---|---|
| dark | No power arrives |
| green | The lamps next to it get power |
| red, with a red bar at the top | Overloaded |

A click with a wire in your hand places it next to the generator. Any other click that adds no fuel shows how much fuel is left.

Right-click an outlet with empty hands to see the supply and the load of its circuit.

## Logic gates

A gate combines two signals. It lies flat, and all gates are connected in the same way. Seen from above:

```text
              output
                ^
           +---------+
  signal > |   AND   | < signal
           +---------+
                ^
              supply
```

- The **output** points the way you look when you place the gate.
- The **supply** at the back needs power all the time. Without it, there is never an output.
- The **signals** on the left and on the right decide whether there is an output.
- Nothing connects at the top and at the bottom.

With supply, the output is:

| Left | Right | NOT Gate | AND Gate | OR Gate |
|---|---|---|---|---|
| no power | no power | **power** | no power | no power |
| power | no power | no power | no power | **power** |
| no power | power | no power | no power | **power** |
| power | power | no power | **power** | **power** |

To turn a single signal around, connect it to either side of a NOT Gate and leave the other side open.

The output follows a change of the inputs after **2 game ticks** (a tenth of a second). A gate starts a new line: the range of the power counts from there.

### Example: a lamp that needs two switches

The lamp shines only while both switches are on. `G` is a generator, `S` a switch, `J` a junction, `L` the outlet with the lamp.

```text
            L
            ^
   S > > > AND < < < S
   ^        ^        ^
   G        G        G
```

One generator is enough if you use junctions to lead its power to all three places.

### Example: a loop that blinks

Lead the output of a NOT Gate back to one of its sides. It changes every 2 ticks: 2 ticks on, 2 ticks off. This does no harm, because the gate waits before it changes and the network is worked out at most once per tick.

### Example: a latch that remembers

Two NOT Gates that switch each other off:

```text
                  supply
                     v
          > > > >  NOT B  < pulse for B
          ^          v
pulse  > NOT A  < < <
for A     ^
        supply
```

The output of A leads to one side of B, and the output of B to one side of A. The other sides are free for a pulse.

Power at the free side of one gate turns it off and the other one on. They stay like that when the power is gone again, until the other gate gets a pulse. Two things to know:

- A pulse has to last at least **3 ticks**. A switch that you turn on and off by hand is slow enough. The pulses of a blinking NOT Gate last only 2 ticks: they turn a gate off, but the other one does not take over in time.
- The latch forgets its state when both gates lose their supply. When the supply comes back, both gates turn on and off at the same time, and the latch blinks. This also happens right after building it. A pulse at one of the gates ends it.

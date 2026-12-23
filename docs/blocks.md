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

Use a **Wrench** if a wire points in the wrong direction. It works on all wires, on the Booster, on the [Redstone Relay](#redstone-relay) and on the [wired copies](wired-blocks.md) of vanilla blocks. On a [Redstone Converter](#redstone-converter), it opens a dialog instead.

| Click | What it does |
|---|---|
| Right-click | Turns the wire by 90 degrees, clockwise around the side that you click |
| Right-click the input or the opposite side of a Wire, a Booster, a Redstone Relay or a Junction | Lets the power flow the other way, because turning it would change nothing |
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

Right-click it to connect or cut a line. It is off when you place it, and its front faces you. To do the same with redstone, use a [Redstone Relay](#redstone-relay).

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
- Every block that power passes through counts as one wire: corners, junctions, switches, Redstone Relays and outlets too.
- Generators, logic gates and Redstone Converters start a new line, so the count begins there as well.

If a line goes dead for no obvious reason, `/electricitypower probe <position>` shows how far the power has travelled there. The maximum range is a setting, see [the rule about the range](power-network.md#7-range).

## Redstone Converter

It connects electricity with the redstone of the game. One side is for electricity and another one for redstone. Nothing connects to the other four.

| Direction | Input | Output |
|---|---|---|
| Electricity to redstone, as placed | power from a wire or another block | a redstone signal of strength 15 |
| Redstone to electricity | a redstone signal of any strength | power without any watts, see below |

The [markers](#markers) show the sides. The circle for electricity is copper and the one for redstone is red. A black outline is the input, a white one the output. The red circle is bright while there is a signal.

- When you place it, the **electricity side faces you** and the redstone side is opposite to it.
- Right-click it with the **Wrench** to open a dialog. There you choose the side for electricity and the side for redstone, and you can swap input and output. The names of the sides are as you see them: the front is the side that faces you. If you choose a side that is already taken, the two change places.
- The redstone signal also goes through a solid block, like that of a repeater.
- It uses no power, and it keeps its signal if the circuit is overloaded.

It is made of six iron ingots, a wire, a copper ingot and redstone dust:

```text
# # #
W C R        # = iron ingot, W = Wire, C = copper ingot, R = redstone dust
# # #
```

### Turning a lamp on with a lever

The electricity that comes out of a converter is only a **signal**. It adds 0 W, because a lever would be an endless source of power otherwise. An outlet that gets nothing else is overloaded as soon as a lamp is next to it.

The easiest way is a [Redstone Relay](#redstone-relay) in the line from the generator to the lamp, without a converter.

To combine redstone with other signals, use the converter to switch a [logic gate](#logic-gates) that has a generator as its supply. `C` is a converter from redstone to electricity, `G` a generator, `L` the outlet with the lamp:

```text
                    L
                    ^
[lever] C > > > >  OR
                    ^
                    G
```

## Redstone Relay

It is a switch for redstone. Power goes straight through it, but only while there is a **redstone signal**.

- It is placed like a Wire, and the Wrench turns it like one. Both ends are copper. A black outline is the input, a white one the output.
- The four sides with a red circle are for the redstone signal. A signal of any strength at any one of them is enough. Redstone at the two ends does nothing.
- While there is a signal, the red circles are bright and the copper bar behind them is closed.
- The signal only switches the relay. The watts come from the generators of the line, so a lever and a relay can turn lamps on and off.
- Without a signal, the line ends there, as at a Switch that is off.

It is made of six iron ingots, two wires and redstone dust:

```text
# # #
W R W        # = iron ingot, W = Wire, R = redstone dust
# # #
```

## Coal Generator, Outlet and Lamp

A burning **Coal Generator** supplies 100 W, and a **Lamp** uses 10 W, so one generator is enough for ten lamps. If there are more in the same circuit, it is overloaded and all its lamps go dark. [The rule about supply and load](power-network.md#9-supply-and-load) explains what a circuit is and what you can do.

The light on the front of an **Outlet** shows its state:

| Light | Meaning |
|---|---|
| dark | No power arrives |
| green | The lamps and machines next to it get power |
| red, with a red bar at the top of the outlet | Overloaded |

A click with a wire or a Charging Station in your hand places it next to the generator. A click with coal, charcoal or a coal block adds it right away. Any other click opens the dialog:

- The slot holds the **fuel**. You can add some and take it out again. The piece that is already burning cannot be taken out.
- The **flame** burns down with the current piece, like in a furnace, and the time that it still lasts is next to it.
- The **output** is what the generator supplies right now: 100 W while it burns, and 0 W while it does not.

A burning generator crackles like a furnace.

An outlet also passes power on, so you can put several of them in a line:

- Power that arrives on one of the four sides leaves on the **opposite side**: from left to right, from the top to the bottom, or the other way round.
- The **back** is an input if a power source is connected to it, and that power only goes to the front. Otherwise, the back is an output for power from the sides.
- The **front** is always an output, never an input.

An outlet counts as one wire for the [range](power-network.md#7-range). When it is overloaded, it still passes power on, but everything behind it is in the same circuit and overloaded too.

Right-click an outlet with empty hands to see the supply and the load of its circuit.

## Small Wind Turbine

It supplies 20 W all the time, day and night, and needs no fuel. During a thunderstorm it supplies 40 W.

- The power comes out at the **bottom** only, so put it on a wire or on an outlet.
- The blades turn while the block below takes the power, and twice as fast during a thunderstorm. If they stand still, the turbine is not connected.

## Machines

The Washing Machine, the Microwave Oven and the Charging Station have a few things in common:

- The Washing Machine and the Microwave Oven take power from an **outlet** next to them, like a lamp. The Charging Station takes it straight from the **block below** it.
- A right-click opens the dialog. It also says if there is no power.
- They use power only while they have something to do. If the power goes out, they pause and continue later. A machine that waits for power still counts as load.
- Hoppers can fill them and take out what is finished.

| Machine | Where the power comes from | Power |
|---|---|---|
| Washing Machine | an outlet behind it | 50 W |
| Microwave Oven | an outlet on any side except the front | 50 W |
| Charging Station | any block below it with an output at the top, such as a wire or a generator | 10 W |

### Washing Machine

It repairs armor. Put in a damaged helmet, chestplate, leggings or boots and a **Washing Detergent**, and press **Start**. It never starts by itself.

- Every point of durability takes 2 game ticks, so 10 points take a second. This is the setting `washTicksPerDurability`.
- Every wash uses up one detergent, no matter how damaged the armor is.
- If you take the armor out early, it keeps what is repaired so far, but the detergent is gone.

### Microwave Oven

It cooks all food that a furnace can cook, with the same result, in half the time: 5 seconds. It starts by itself. Anything that is not food stays out.

It also cooks **Rotten Flesh**, which a furnace cannot, and makes **Zombie Jerky** out of it. That is half as good as a steak.

### Charging Station

It is as high as a slab and charges one tool at a time. The bar in the dialog shows the charge. An empty Flashlight is full after a minute.

Put it on any block that has an **electricity output at the top**:

- a burning Coal Generator or a Creative Power Source, without any wire,
- a Switch that is on, unless its front points up (sneak to place the station on a switch),
- a Wire, a Corner Wire, a Wire Junction, a Booster, a Redstone Relay or a [wired copy](wired-blocks.md) of a vanilla block with an output that points up,
- an [Outlet](#coal-generator-outlet-and-lamp) that passes power on to its top, for example one whose front points up.

A [Redstone Converter](#redstone-converter) supplies 0 W, which is not enough to charge anything.

Every item with the component `battery` can be charged. For now, that is only the Flashlight.

## Flashlight

A right-click turns it on and off. While it is on **and selected in the hotbar**, it lights up what you look at, up to 24 blocks away, and everybody can see the light. In the other hand it does nothing.

A full battery lasts 10 minutes. It only loses charge while it shines. The bar below the icon shows what is left.

### In the code

Light in the game always comes from a block. `FlashlightBeams` therefore places invisible `BeamLightBlock`s along the beam in every tick and removes the old ones. They only take the place of air and still water, which they put back afterwards. If one is left over, for example because the game was closed, it removes itself.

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

# The blocks

How the blocks look and how they are placed. How power gets from one block to the next is described in [The power network](power-network.md).

## Handbook

The **Electricity Power Handbook** explains all of this in the game. Right-click with it to open it.

![The contents of the handbook, and three of its pages](images/handbook.png)

- The first page has links to the eight chapters, and every chapter begins with links to its pages. The button **Contents** leads back.
- It shows the watts and the range that are set in the [settings](power-network.md#9-supply-and-load) of the world.
- It opens again on the page where you stopped reading, until you close the game.

Every player gets one when they join a world with the mod for the first time, also in a world that is older than the mod. If the inventory is full, it drops on the ground.

Another one is made of a book and a copper ingot, in any order.

### In the code

`Handbook` in the `handbook` package lists the chapters and what each page is about, and `HandbookText` in the `datagen` package has the English text. `HandbookPages` splits it into pages, so a text can have any length. After adding a block, add it to both: the game test `handbook_covers_every_item` fails until then. `HandbookGift` gives the book to new players, and the attachment `got_handbook` remembers who has one.

## Wiring

Wires carry power **in both directions**. A wire has no input or output, only ends, and it does not matter which way round you place it.

| Block | Ends |
|---|---|
| Wire | two opposite sides |
| Corner Wire | two sides next to each other |
| Wire Junction | all six sides |

![Wire, Corner Wire and Wire Junction, seen from both sides](images/wires.png)

Two wires are connected if both have an end where they touch. A line of them looks like one long cable. At an open end, you see the copper inside. Lines that lie side by side stay separate, because a wire only connects at its ends.

Power also flows back through a junction. If two lines meet there, each of them feeds the other one. To keep signals apart, combine them with a [logic gate](#logic-gates), or let one of them through a [Booster](#booster), which works in one direction only.

### Markers

On full blocks, a square marker shows the sides where power gets through. Its **outline** tells the direction, and that is always the same:

- **no outline**: both directions, for example on a Switch, an Automatic Timer, a Daylight Sensor, the four sides of a Motion Sensor, a Power Meter, a Power Bank, an Energy Converter, a Redstone Relay or a [wired copy](wired-blocks.md) of a vanilla block
- **black outline**: input
- **white outline**: output

On a full block, the [Config Tool](#choosing-the-sides-with-the-config-tool) changes them.

The scheme is defined in one place, `WiringModels.Marker` in the `datagen` package. The pictures are drawn by `tools/generate_textures.py`.

### Placing them

A wire connects to the blocks around it by itself. Whether they have power right now makes no difference:

- If the block that you click has a connection on that side, one end of the wire is there, no matter where you look. The block can be a generator, an outlet, a gate, a switch or the end of a line.
- If a different block next to the new wire has a connection there, the wire connects to that one. So you can also click the floor in front of the end of a line. If there are several, the one in the direction you come from counts.
- The other end of a **Corner Wire** then goes to a block that power can flow to or from. If there is none, it is on the side that you look at most, but not in a wall or the floor.

So the easiest way to build a line by hand is to add one wire after the other. To place something against a switch, sneak, because a normal click turns it on or off.

If there is **nothing to connect to**, the direction depends on where you look:

- One end **faces you**, so a Wire lies in the direction you look.
- The other end of a **Corner Wire** is on the side that you look at second most. Aim a little towards the side where the line should go on: slightly to the right for a bend to the right, slightly up for a bend upwards.
- Looking down counts too, and on the floor you nearly always do. If you look steeply down, a wire points into the floor, and a corner on the floor often leads down instead of to the side. Step back, turn further to the side, or place the block against the side of another one.

### Building a line with the Wire Tool

With the **Wire Tool**, you pick the two ends of a line, and it places all the wires between them:

1. Right-click the side of the first block, for example a generator.
2. Look at the side of the second block, for example an outlet. You see the wires before they are there: **green** if the line can be built, **red** if it cannot. The reason and the number of wires are above the hotbar.
3. Right-click to build the line.

To start over, press Esc, or sneak and right-click. Esc only opens the game menu if there is no line to cancel.

- It makes no difference which end you click first.
- It uses the Wires and Corner Wires in your inventory. It does not matter which of the two you have, because they can be crafted into each other. In creative mode, you need none.
- You can also click the floor or a wall. The line then connects to a block next to that place, or goes straight on if there is none. A click anywhere on a thin wire means its open end.
- The line takes the shortest way, with as few corners as possible, and goes around other blocks. It has 64 wires at most, or fewer if the [range](#booster) is shorter.
- While you hold the tool, a click does not open a generator or turn on a switch.

It is made of two wires, an iron ingot and a copper ingot, and it never breaks:

```text
W   W
  #        W = Wire, # = iron ingot, C = copper ingot
  C
```

### Turning them with the Wrench

Use a **Wrench** if a wire connects to the wrong sides. It works on Wires and Corner Wires, on the Booster, on the [Redstone Relay](#redstone-relay) and on the [wired copies](wired-blocks.md) of vanilla blocks. A junction connects to all sides, so there is nothing to turn. On a [Redstone Converter](#redstone-converter), it opens a dialog instead.

| Click | What it does |
|---|---|
| Right-click | Turns the block by 90 degrees, clockwise around the side that you click |
| Sneak and right-click | Turns it the other way |
| Right-click an end of a straight wire | Turns that end to a different side |

A **Booster** is the only one with a direction. To let its power flow the other way, sneak and right-click it, or right-click one of its ends.

It is made of three iron ingots and a copper ingot, and it never breaks:

```text
#   #
  #        # = iron ingot, C = copper ingot
  C
```

### Choosing the sides with the Config Tool

With the **Config Tool**, you choose for each side of a block whether power goes in, comes out, does both or neither. Right-click a block with it to open a dialog that shows the block unwrapped, as if it was a paper box:

![The dialog of the Config Tool for a wired block, with the settings Disabled, Input, Output and Both](images/config-tool.png)

- While you hold the tool, a right-click does not use the block itself: it does not turn a Switch on or off, for example. While you sneak, the tool does nothing.
- **Click** a side to go to its next setting: Disabled, Input, Output, Both. A **right-click** goes back. The block changes right away, and its [marker](#markers) as well.
- The front of a block is what the block itself has as its front. On blocks without one, it is the side facing you.
- **Gray** sides are locked, because the block needs them for something else: the socket of an Outlet, the lever of a Switch, the bottom of a light, the top of a Teleporter, the plate of a Variable Piston, or the front and the back of a Motion Sensor. If power gets through a locked side, it still says how, for example Input.
- It works on every block that fills its whole space, such as Outlets, Switches, Dimmer Switches, Automatic Timers, [Motion Sensors](#motion-sensor), Doorbells, Coal Generators, Portable Reactors, Power Banks, Energy Converters, UV Lights, [Recessed Lights](#recessed-light), [Teleporters](#teleporter), [Variable Pistons](#variable-piston) and the [wired copies](wired-blocks.md) of vanilla blocks. On a Charging Station, which is only half as high, it only works on the bottom.
- A generator can only have outputs. On a logic gate, a Booster and a Redstone Converter, each side keeps its job, but you can disable it. On a Redstone Relay, only the two copper ends can be changed.
- If a block that only uses power, like a UV Light, gets an **output**, it passes on what arrives. It then counts like a wire for the [range](power-network.md#7-range).

The settings stay when you paint the block, and turn with it when you use the Wrench. They are lost when the block is broken or pushed by a piston, and `/clone` and structure blocks do not copy them.

It is made of two copper ingots, four iron ingots, glass and redstone dust:

```text
C   C
# G #        # = iron ingot, C = copper ingot, G = glass, R = redstone dust
# R #
```

### Painting them with the Paintbrush

With the **Paintbrush**, you change which vanilla block a [wired copy](wired-blocks.md#changing-the-look-with-the-paintbrush) looks like. It also works on Outlets, Switches and [Doorbells](#doorbell), but not on thin wires.

### In the code

`StraightWiringBlock`, `CornerWiringBlock` and `JunctionWiringBlock` decide which sides are connected, and which block state has its ends on certain sides. `WiringBlock` does the rest: it finds the sides for a new block and turns placed ones. `BoosterBlock` is a straight one with a direction. `WirePlan` in the `wiring` package decides where the Wire Tool puts its wires, and `WireRoute` finds the way. The client draws the same plan as a preview. `WireToolEscKey` notices the Esc key and sends a `CancelWirePayload`. `WiringBlock.Form` decides whether the block is a thin wire, a full cube or a [copy of a vanilla block](wired-blocks.md). The two are independent of each other:

```java
properties -> new CornerWiringBlock(WiringBlock.Form.WIRE, properties)         // the Corner Wire
properties -> new CornerWiringBlock(WiringBlock.Form.FULL_BLOCK, properties)   // the same as a full block
properties -> new CornerWiringBlock(WiringBlock.Form.copyOf(stone), properties)  // the same inside of stone
```

`PowerNode.faceOptions(state, side)` says what the Config Tool offers for a side. What a player has chosen is not in the block state, because that would need 4096 times as many of them. `FaceWirings` saves it with the chunk and sends it to the clients. There, `FaceWiringModel` replaces the markers: it takes the texture with `_blank` at the end of its name, if there is one, and puts the new marker on top.

Wires used to have a direction, and worlds are still saved with it: `facing` of a Wire and a Junction, and `bend` of a Corner Wire. That is why several block states mean the same, for example `north_to_east` and `east_to_north`. Do not remove these properties or their values, or placed wires lose their sides.

## Switch

Right-click it to connect or cut a line. It is off when you place it, and its front faces you. To do the same with redstone, use a [Redstone Relay](#redstone-relay). There are also switches that [look like vanilla blocks](wired-blocks.md).

- While it is **on**, power that arrives on any side except the front leaves through all the other sides except the front. It works like a junction in every direction.
- While it is **off**, no power gets through.
- The five sides have the marker without an outline, because power gets in and out through each of them.
- It ignores redstone.

## Dimmer Switch

It lets only a part of the power through, from 100 % down to 0 %, so that the lights behind it shine weaker.

![The dialog of the Dimmer Switch, and wall lamps with 100, 80, 60, 40, 20, 10 and 0 percent](images/dimmer-switch.png)

- Right-click it to open the **dial**. Click a tick mark, or hold the mouse button and drag. The knob always snaps to the tick mark that is closest to the mouse, in steps of 10 %. The left and right arrow keys turn it too.
- It is at 100 % when you place it, and its front faces you. The knob on the front shows how it is set.
- Power gets in and out through all five sides except the front, in both directions, as in a [Switch](#switch). At **0 %**, no power gets through.
- [Lamps](#coal-generator-outlet-and-lamp), [Floor Lamps](#floor-lamp), [Chandeliers](#chandelier), [Exterior Wall Lamps](#exterior-wall-lamp), [Recessed Lights](#recessed-light), [UV Lights](#uv-light) and [Electric Fireplaces](#electric-fireplace) get darker and use fewer watts. A [Ceiling Fan](#ceiling-fan) turns more slowly. At 50 %, a Lamp uses 5 W instead of 10 W, so a generator can supply more of them.
- [Machines](#machines), the [Vintage TV](#vintage-tv), the [Doorbell](#doorbell) and logic gates cannot be dimmed. They work as usual at every position except 0 %.
- Two dimmers in a line multiply: 50 % behind 50 % is 25 %. [The rule about dimmed power](power-network.md#11-dimmed-power) has the details.

It is made of a copper ingot, redstone dust and a Wire Junction:

```text
C
R        C = copper ingot, R = redstone dust, J = Wire Junction
J
```

### In the code

`Dial` in the `menu` package knows the angle of each tick mark and finds the closest one. `DialWidget` draws it, also for the [Motion Sensor](#motion-sensor). The dialog only sends the number of a tick mark, and `DimmerSwitchMenu` on the server ignores everything else.

## Automatic Timer

It turns the power on and off at two times of the day, for example for the lights around a house.

![An Automatic Timer in a line, and its dialog](images/automatic-timer.png)

- Right-click it to open the dialog. Each of the two **sliders** sets a time in steps of 15 minutes, and the buttons next to it move the time by one step. The left and right arrow keys do the same.
- The orange part of the bar below them shows when the power is on. The white line is the time right now.
- When you place it, it turns on at 6 PM and off at 6 AM. The on time can be later than the off time, and then it stays on over midnight. If both times are the same, it is always off.
- Power gets in and out through all five sides except the front, in both directions, as in a [Switch](#switch). The light in the corner of the front is green while power gets through.
- A day of the game starts at 6 AM and lasts 20 minutes, so an hour of the game is 50 seconds. If somebody sleeps, the timer skips the time as well.
- In the Nether and the End, there is no day. The timer follows the clock of the Overworld there.

It is made of a clock, redstone dust and a Wire Junction:

```text
C
R        C = clock, R = redstone dust, J = Wire Junction
J
```

### In the code

`TimerSchedule` in the `timer` package works out whether a timer is on at a time. `AutomaticTimerBlockEntity` stores the two times and looks at the clock once per second.

## Daylight Sensor

It lets power through while the sun shines on it, or only while it does not.

![Two Daylight Sensors by day, one for each position of the toggle switch, and the dialog](images/daylight-sensor.png)

- Right-click it to open the dialog with a **toggle switch**. On the **left**, which is the default, power flows while there is sunlight. On the **right**, it flows while there is none. The front shows a sun or a moon for the two positions, and a green light while power gets through.
- Power gets in and out only on the **left** and the **right** side, in both directions, like through a [Wire](#wiring).
- The front faces you when you place it. If the wire that you click would not be connected then, or if there is only a wire in front of it or behind it, it turns to that line.
- It detects sunlight during the day if nothing but air or glass is above it. Rain makes no difference, but during a thunderstorm it is too dark.
- It looks at the sky once per second.

It is made of a block of glass, two wires, a piece of lapis lazuli and three iron ingots:

```text
  G
W L W        G = glass, W = Wire, L = lapis lazuli, # = iron ingot
# # #
```

## Motion Sensor

It lets power through when something moves in front of it, for example to turn on a light when somebody comes.

![The dialog of the Motion Sensor, with a dial for the time and a slider for each direction](images/motion-sensor.png)

- The **back** needs power, or the sensor does not work. While it is on, that power leaves through the **left, right, top and bottom**. These four sides also let power through between each other, in both directions, like a [Switch](#switch). While it is off, nothing gets through.
- With the [Config Tool](#choosing-the-sides-with-the-config-tool), you can change the four sides. The back is always an input, and nothing connects at the front.
- It detects players, mobs and objects, such as items, minecarts and arrows. It ignores what stands still, and players in spectator mode.
- Right-click it to open the dialog. The **dial** sets how long it stays on after the last movement: 2, 5, 10, 15, 20, 30 or 45 seconds, or 1, 2 or 5 minutes.
- The three **sliders** set how far it sees: 1 to 16 blocks forward, and up to 8 blocks up and down, counted from its own height. To the left and to the right, it sees 45 degrees. It never sees anything behind its front.
- It uses 1 W for each block of its range, forward, up and down together. That is 10 W when you place it, and 32 W at most. It always uses that much, also while nothing moves.
- It needs a **line of sight**. Walls, closed doors and other blocks are in the way, as far as their shape goes. It sees through glass, grass, flowers and water, but not through leaves.
- Its front faces you when you place it. The lens turns reddish and the light below it green while power gets through.
- Without power at the back, it turns off right away. In an [overloaded](power-network.md#9-supply-and-load) circuit, it does not detect anything, and turns off when its time is over. If the overload comes from what it turns on, it turns on and off again and again.

It is made of a spider eye, redstone dust and a Wire Junction:

```text
E
R        E = spider eye, R = redstone dust, J = Wire Junction
J
```

### In the code

`SensorSettings` in the `sensor` package has the limits, and works out the space that the sensor watches. `MotionDetector` compares where everything in it is with where it was before. `MotionSensorBlockEntity` asks it five times per second.

Only for something that has moved, the detector looks for blocks in between. It tries up to seven points of it and stops at the first one that it can see. Something that is almost completely hidden, for example behind a narrow gap, can therefore be missed.

The range is also in the block state, as `reach`, because the network only gets the state to work out the load.

## Booster

Power crosses 64 wires at most. A **Booster** in the line lets it travel the full range again from there.

```text
[generator] > > > ... > [booster] > > > ... > [outlet]
            64 wires              64 wires
```

- **It has a direction**: a black outline is the input, a white one the output. Power does not flow back through it.
- If power arrives where you place it, its input is on that side. Otherwise the input faces you, so that power flows the way you look. To reverse it, sneak and right-click it with the [Wrench](#turning-them-with-the-wrench).
- It needs no fuel and no supply of its own.
- It works anywhere within the range, also directly behind the 64th wire.
- Every block that power passes through counts as one wire: corners, junctions, switches, Power Meters, Redstone Relays and outlets too.
- Generators, Power Banks, Energy Converters, logic gates and Redstone Converters start a new line, so the count begins there as well.

If a line goes dead for no obvious reason, `/electricitypower probe <position>` shows how far the power has travelled there. The maximum range is a setting, see [the rule about the range](power-network.md#7-range).

## Power Meter

It shows how many watts flow through it right now, like the meter at the wall of a house.

![A Power Meter in the line to three lamps](images/power-meter.png)

- Put it into a line. It lets power through in both directions, like a wire, and shows what everything behind it uses together. What is connected before the meter does not count.
- **Only two wires** can be connected at the same time. They can be at the top, on the left, on the right, at the bottom and at the back, in any combination. Nothing connects at the front.
- The display faces you when you place the meter.

A [marker](#markers) shows each side where a wire can still be connected. A connected side has a pipe instead. Once there are two connections, the markers are gone and the meter ignores every other wire next to it. If you break one of the two, the next one takes its place.

Not only wires count as a connection, but every block that power can get in or out of, such as a generator, a Switch or an outlet next to the meter. The block that you click when you place the meter is connected first.

| Display | Meaning |
|---|---|
| Delivered | Power arrives. The number is what flows through the meter, and 0 W if nothing behind it is in use |
| Overload | The circuit is [overloaded](power-network.md#9-supply-and-load). Nothing runs, so it shows 0 W |
| No power | No power arrives |

From 10,000 W on, the number is in kilowatts. If there are generators on both sides, or several ways around the meter, [the rule about the power flow](power-network.md#10-power-flow) says what it shows. The meter uses no power and counts as one wire for the range.

It is made of five iron ingots, two wires, a block of glass and redstone dust:

```text
# G #
W R W        # = iron ingot, G = glass, W = Wire, R = redstone dust
# # #
```

### In the code

`MeterConnections` is the block state property with the connected sides. While fewer than two are connected, `PowerMeterBlock` describes itself as open on all five sides, so wires and the Wire Tool find it like any other block. `PowerMeterRenderer` writes on the display, and `PowerMeterModels` makes the rest.

## Redstone Converter

It connects electricity with the redstone of the game. One side is for electricity and another one for redstone. Nothing connects to the other four.

| Direction | Input | Output |
|---|---|---|
| Electricity to redstone, as placed | power from a wire or another block | a redstone signal of strength 15 |
| Redstone to electricity | a redstone signal of any strength | power without any watts, see below |

The [markers](#markers) show the sides. The square for electricity is copper and the one for redstone is red. A black outline is the input, a white one the output. The red square is bright while there is a signal.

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

The electricity that comes out of a converter is only a **signal**. It adds 0 W, because a lever would be an endless source of power otherwise. An outlet that gets nothing else is overloaded as soon as a lamp is in front of it.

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

- It is placed like a Wire, and the Wrench turns it like one. The two ends are copper. Like a wire, it works in both directions.
- The four sides with a red square are for the redstone signal. A signal of any strength at any one of them is enough. Redstone at the two ends does nothing.
- While there is a signal, the red squares are bright and the copper bar behind them is closed.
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

An **Outlet** supplies the lamp or machine **in front of it**, where the socket is. A lamp at the back or at one of the four sides stays dark and does not count as load. So every appliance needs an outlet of its own.

The light on the front of the outlet shows its state:

| Light | Meaning |
|---|---|
| dark | No power arrives |
| green | The lamp or machine in front of it gets power |
| red, with a red bar at the top of the outlet | Overloaded |

A click with a wire or a Charging Station in your hand places it next to the generator. A click with coal, charcoal or a coal block adds it right away. Any other click opens the dialog:

- The slot holds the **fuel**. You can add some and take it out again. The piece that is already burning cannot be taken out.
- The **flame** burns down with the current piece, like in a furnace, and the time that it still lasts is next to it.
- The **output** is what the generator supplies right now: 100 W while it burns, and 0 W while it does not.

A burning generator crackles like a furnace.

An outlet also passes power on, like a [Wire Junction](#wiring), so you can put several of them in a line or lead the power around a corner:

- Power that arrives at the back or on one of the four sides leaves on **all other sides**. If it arrives on the right, for example, it leaves on the left, at the top, at the bottom, at the back and at the front.
- What the appliance in front does not use is left for everything behind the outlet.
- The **front** is always an output, never an input.

Outlets next to each other are connected, unless one faces the other with its front, and belong to the same circuit. To keep two lines apart, leave a gap between their outlets.

An outlet counts as one wire for the [range](power-network.md#7-range). When it is overloaded, it still passes power on, but everything behind it is in the same circuit and overloaded too.

Right-click an outlet with empty hands to see the supply and the load of its circuit.

There are also outlets that [look like vanilla blocks](wired-blocks.md). They work in the same way.

### How bright the lights are

Behind a [Dimmer Switch](#dimmer-switch), a light gets only a part of the power. Its light level and its watts get smaller in the same proportion. The highest light level depends on what the light is for:

| Light | Full power | 50 % | 10 % | Made for |
|---|---|---|---|---|
| Lamp, Floor Lamp, Chandelier, Recessed Light | 15 | 8 | 2 | a whole room |
| Electric Fireplace | 14 | 7 | 1 | a room, and to keep it warm |
| Exterior Wall Lamp | 12 | 6 | 1 | the ground around a door or a path |
| UV Light | 4 | 2 | 1 | plants, not for seeing |

A light that is on never gets darker than 1. An overload does not dim anything: all lights of the circuit go out.

## Floor Lamp

A [Lamp](#coal-generator-outlet-and-lamp) on a long pole, two blocks tall. The shade is in the upper block, so the light comes from there.

![Floor Lamps next to a Lamp, by day and by night](images/floor-lamp.png)

- It needs an **outlet**, and the front of the outlet has to face the **lower block**. That can be from one of the four sides or from the floor below. An outlet that faces the upper block does nothing.
- It needs room for both blocks. If one of them is broken, the other one goes too, and you get one lamp back.
- It uses 10 W, like a Lamp, and can be [dimmed](#how-bright-the-lights-are). The setting `lampLoad` is for both.

It is made of a Lamp, a copper ingot and planks:

```text
L
C        L = Lamp, C = copper ingot, P = any planks
P
```

## Chandelier

Four electric candles that hang from the ceiling and light up a whole room.

![A row of Chandeliers at night with 100, 80, 60, 40, 20 and 0 percent, and two of them from below](images/chandelier.png)

- It takes power only at the **top**, and only from a [wire](#wiring) that ends there or a [wired copy](wired-blocks.md) of a vanilla block. It needs no outlet, and a generator or a switch directly above it does not work: put a wire between them.
- For a clean ceiling, replace the block above it with a wired copy of the same kind.
- It uses 10 W. With less power, it gets [darker](#how-bright-the-lights-are).

It is made of a Wire, three copper ingots, two blocks of glass and glowstone dust:

```text
  W
C C C        W = Wire, C = copper ingot, G = glass, D = glowstone dust
G D G
```

## Ceiling Fan

Five wooden blades below a white base that is as big as a slab.

![Ceiling Fans below a ceiling, and the marker on top where the wire goes](images/ceiling-fan.png)

- It takes power only at the **top** and only from wires, like the [Chandelier](#chandelier).
- The more power it gets, the **faster** it turns: twice per second at full power, and once in 5 seconds at 10 %. A [Dimmer Switch](#dimmer-switch) in the line sets that. The blades are heavy, so they take a few seconds to speed up and to stop.
- It uses 20 W at full power, and fewer watts when it turns more slowly. If the circuit is overloaded, it stops.
- The blades reach 6 pixels into the blocks around the fan. Leave one block of space on each side, or they go through the walls. Nobody can bump into them.
- It is only for the looks, and gives no light.

It is made of two iron ingots, a Wire, a copper ingot and three planks:

```text
# W #
  C          # = iron ingot, W = Wire, C = copper ingot, P = any planks
P P P
```

### In the code

`CeilingFanBlock` and `ChandelierBlock` extend `CeilingBlock`, for everything that takes power from wires at the top. Its property `top_open` is false while the block above gives power but is not a wire, like the ones of the [Electric Fireplace](#electric-fireplace). The network treats the fan like a light: its property `lit` means that it runs, and `power` how fast. `CeilingFanBlockEntity` turns the blades on the client, and `CeilingFanRenderer` draws them.

## Exterior Wall Lamp

A bronze lantern for the outside of a house. It needs **no outlet**: it hangs directly at a wire.

![An Exterior Wall Lamp by day and by night](images/exterior-wall-lamp.png)

- It takes power only at its **back**. The block there can be a wire, a [wired copy](wired-blocks.md) of a vanilla block, or anything else that power comes out of, such as a switch or a generator.
- It **turns to the power by itself**. If you click a block that can give it power, its back is there. Otherwise it looks for such a block on the other three sides, so you can also click the floor or the wall next to a wire. Whether there is power right now makes no difference.
- Without a wire next to it, it hangs at the wall that you click and stays dark. It lights up when you replace the block behind it with a [wired copy](wired-blocks.md) that has power.
- It uses 10 W, like a Lamp, and can be [dimmed](#how-bright-the-lights-are).

It is made of three copper ingots, two blocks of glass, glowstone dust and a Wire:

```text
C C C
G D G        C = copper ingot, G = glass, D = glowstone dust, W = Wire
  W
```

## Recessed Light

A light that is a part of the ceiling. It lights up the room below as brightly as a Lamp.

![A row of Recessed Lights in a ceiling, with power from the block next to them](images/recessed-light.png)

- It needs **no outlet**. Power gets in and out on **all sides but the bottom**, so several of them can be next to each other without a wire in between. Each one on the way counts like a wire for the [range](power-network.md#7-range).
- It uses 10 W, like a Lamp.
- It only shines **downwards**. Above the ceiling, it stays dark.
- With the [Config Tool](#choosing-the-sides-with-the-config-tool), you can disable sides, for example to keep two rows of lights apart.

It is made of four iron ingots, three Wires, glowstone dust and glass:

```text
# W #
W D W        # = iron ingot, W = Wire, D = glowstone dust, G = glass
# G #
```

## UV Light

The crop **directly below it** grows twice as fast while the light is on. If the light is [dimmed](#dimmer-switch), it helps less: at 50 %, the crop grows one and a half times as fast.

![A row of UV Lights above crops with a row of Wire Junctions on top, and a lit and a dark one from below and from above](images/uv-light.png)

- It needs **no outlet**. It takes power directly from a wire that ends at it, a [wired copy](wired-blocks.md) of a vanilla block, or anything else that power comes out of. Power only gets in at the **top**, where the marker is. It uses 10 W, like a Lamp.
- It does not pass power on to the next light, unless you give it an output with the [Config Tool](#choosing-the-sides-with-the-config-tool). For a row of crops, put a row of UV Lights above them and a row of Wire Junctions or wired junction blocks on top. A straight Wire only gives power at its two ends, so it does not feed the lights below it.
- It works on wheat, carrots, potatoes, beetroots, melon and pumpkin stems, torchflowers and pitcher plants: everything in the block tag `minecraft:crops`. A crop from another mod counts too if it has that tag.
- There must be no gap between the light and the crop. A pitcher plant gets two blocks high in the end, so it cannot finish growing directly below a light.

It shines only **downwards**, and weakly: its light level is 4, and that of a torch is 14. This is **not enough light for crops**, which need a level of 9. In the dark, they also need a Lamp or a torch nearby. Outdoors, the daylight from the sides is enough.

It is made of three iron ingots, two pieces of lapis lazuli, glowstone dust and three blocks of glass:

```text
# # #
L D L        # = iron ingot, L = lapis lazuli, D = glowstone dust, G = glass
G G G
```

### In the code

Crops grow when the game picks them for a random tick. It picks every block equally often, so `UvLightBlock` gets as many random ticks as the crop below it, and passes them on. That makes exactly twice as many, no matter what the game rule for the speed of random ticks says. A dimmed light only passes on a part of them, chosen at random.

The light of the game has no color. The blue comes from the model: glowing tubes, and a faint shaft of light in the block below. `UvLightBlock.HOUSING` keeps the light from getting out at the top and at the sides.

## Doorbell

Press the button at its **front**, and it rings. You can hear it up to 32 blocks away, and choose between four chimes.

![A plain doorbell on the left, then bricks, oak planks, glass, ice, stone and a diamond block below a line of wired blocks. In front, the markers at the top of two more](images/doorbell.png)

- Power only gets in at the **top** and at the **bottom**, where the markers with the black outline are. It comes from a wire that ends there, a [wired copy](wired-blocks.md) of a vanilla block, or anything else that gives power. One of the two sides is enough.
- It does not pass power on, so a line does not go on behind it.
- The ring around the button shines while there is enough power. It uses 5 W, whether it rings or not.
- Without power, or if the circuit is overloaded, the button still moves, but there is no sound. You see the reason above the hotbar.
- The front faces you when you place it, and it is always one of the four sides. A click on any other side does not ring, so you can place blocks there. To place one at the front, sneak.
- **Sneak and right-click** any side to open the dialog with the [chimes](#the-chimes). That also works with a tool in your hand, but not with a block, because sneaking places it.
- To hide it in a wall, give it the look of a vanilla block with the [Paintbrush](#painting-them-with-the-paintbrush), or craft it together with that block. Only the plate with the button is left, and the markers at the top and at the bottom.
- It ignores redstone.

It is made of a stone button, a note block and a Wire:

```text
B
N        B = stone button, N = note block, W = Wire
W
```

### The chimes

![The dialog with the four chimes. Big Ben is chosen](images/doorbell-chimes.png)

A click on a chime in the dialog chooses it and plays it, but only you hear it then. The doorbell keeps its chime when you paint it, and forgets it when you break it.

| Chime | What you hear |
|---|---|
| Ding-dong, the default | Two metal bars, first E and then C |
| Three notes | C, E and G, soft like a vibraphone |
| Electric bell | A hammer that hits a steel bell again and again, twice |
| Big Ben | A recording of the real bells in London: the eight notes of half past, and one stroke of the hour. It takes 11 seconds |

If you press the button again while the chime still plays, it does not start from the beginning.

`tools/make_doorbell_chimes.py` calculates the first three, so nobody else has rights to them.

**Big Ben** is made of two recordings from the app Pretend Big Ben, `big_ben_westminster_chime_pixabay_30.mp3` and `big_ben_chime_pixabay_single_strike.mp3`, with the stroke right after the notes. They come from [Pixabay](https://pixabay.com/en/service/license/), so they are not in the public domain. Its license allows them as a part of something larger, such as a game, but not to sell or share them on their own.

### In the code

`DoorbellChime` lists the chimes, and `ModSounds` has their sounds, because the server plays them for everybody who is near. `DoorbellBlockEntity` keeps the chime. It is not in the block state, because all 343 looks of the doorbell would then have four times as many states.

The Paintbrush turns the block into a different one. The block entity stays (`shouldChangedStateKeepBlockEntity`), and so does the chime. But the game forgets that the button has to come out again, so `DoorbellBlock.onPlace` reminds it.

When a player sneaks with something in the hands, the game does not tell the block about the click. `SneakClicks` changes that for the doorbell, the [Teleporter](#teleporter) and the [Variable Piston](#variable-piston).

To change a chime, edit `tools/make_doorbell_chimes.py`, run it and compare the lengths with `DoorbellChime`.

## Small Wind Turbine

It supplies 20 W all the time, day and night, and needs no fuel. During a thunderstorm it supplies 40 W.

- The power comes out at the **bottom** only, so put it on a wire or on an outlet.
- The blades turn while the block below takes the power, and twice as fast during a thunderstorm. If they stand still, the turbine is not connected.

It is made of four iron ingots, a copper ingot and a Wire:

```text
#   #
  C          # = iron ingot, C = copper ingot, W = Wire
# W #
```

## Large Wind Turbine

It is two blocks tall and supplies **twice as much** as a [Small Wind Turbine](#small-wind-turbine): 40 W all the time, and 80 W during a thunderstorm.

- The power comes out at the **bottom** of the lower block, so put it on a wire or on an outlet. Its blades show whether it is connected, in the same way as those of the small one.
- It needs room for both blocks. If one of them is broken, the other one goes too, and you get one turbine back.
- The blades go a little further than the block, to the sides and to the top. They turn through other blocks, so leave some room if you care about how it looks.

It is made of five iron ingots, a block of copper and a Wire:

```text
# # #
  B          # = iron ingot, B = block of copper, W = Wire
# W #
```

### In the code

`WindTurbineBlock` has everything that the two turbines have in common, and `WindTurbineRenderer` draws the blades of both. In the large one, the lower half does all the work: it is the node of the power network, and only it has a block entity. `TwoBlocksTall` has the rules for the two halves, which the Floor Lamp uses too.

## Solar Panel

It supplies 40 W while the sun shines on it, enough for four lamps, and needs no fuel. It is as big as a slab.

- **The sun is out** during the day, when it does not rain and there is no thunderstorm. The sky above the panel must be free. Glass does not matter, but any block that casts a shadow does. The panel looks at the sky once a second.
- The power comes out at the **bottom** only, and only into a **wire**: a Wire, a Corner Wire, a Wire Junction or a Booster that takes power at its top, or a [wired copy](wired-blocks.md) of a vanilla block. A straight Wire has to stand upright. An Outlet, a Switch or a machine directly below the panel gets nothing, so put a wire in between.

At night it supplies nothing. A [Power Bank](#power-bank) in the same circuit bridges the time until morning.

It is made of three blocks of glass, three pieces of lapis lazuli, two iron ingots and a wire:

```text
G G G
L L L        # = iron ingot, G = glass, L = lapis lazuli, W = Wire
# W #
```

### In the code

`SolarPanelBlock` has two properties: `sunny`, and `connected` if a suitable wire is below it. It only emits power if both are true. Commands place a block without looking at the one below, so the check of the sky corrects both.

## Portable Reactor

It supplies **1000 W**, as much as ten Coal Generators, and needs no fuel. But it is dangerous to be close to it.

![A Portable Reactor that is off, one that runs and shines green, a Small and a Large Wind Turbine](images/reactor-and-turbines.png)

- **Right-click** it to turn it on or off. A click with a wire or a Charging Station in your hand places it next to the reactor. To place any other block there, sneak. It ignores redstone.
- While it runs, its window glows green, and it hums.
- The power comes out on **all sides except the front**, where the window is. The front faces you when you place it. With the [Config Tool](#choosing-the-sides-with-the-config-tool), you can disable sides.

**Radiation**: while the reactor runs, it hurts every player who is less than **3 blocks** away, by **one and a half hearts** per second.

- Only the [Hazmat Suit](#hazmat-suit) helps. Other armor does not, not even with enchantments, and walls do not either.
- Only the distance counts, also to the top and to the bottom.
- You can just reach the reactor from a safe place, so step back before you turn it on.
- Several reactors together do not hurt more than one.
- In peaceful mode, the game heals about half of that right away. A player who is not hungry survives there for about 15 seconds.
- Animals, monsters and players in creative mode are safe.

It is made of four blocks of iron, two blocks of redstone, glowstone, a diamond and a Wire:

```text
B G B
R D R        B = block of iron, G = glowstone, R = block of redstone, D = diamond, W = Wire
B W B
```

### In the code

`PortableReactorBlock` only has a ticker while it is on. All reactors hurt in the same game tick, so the game itself makes sure that two of them do not count twice. The kind of damage is `ModDamageTypes.RADIATION`, and `ModDamageTypeTagsProvider` says that armor and enchantments do not help against it.

## Hazmat Suit

With this suit, you can work at a running [Portable Reactor](#portable-reactor) without getting hurt. It has four parts: the **Hazmat Hood**, the **Hazmat Jacket**, the **Hazmat Pants** and the **Hazmat Boots**.

![A player in a hazmat suit next to a running Portable Reactor](images/hazmat-suit.png)

- Each part takes **a quarter** of the radiation. With all four, you lose no health at all:

| Parts that you wear | Hearts that you lose per second |
|---|---|
| 0 | 1 1/2 |
| 1 | 1 1/8 |
| 2 | 3/4 |
| 3 | 3/8 |
| 4 | none |

- Every part that you wear **wears out** while you are less than **4 blocks** away from a running reactor. That is one block further than the radiation hurts, so step back a little more to save the suit.
- A new suit lasts for **10 minutes** at a reactor. All parts wear out equally fast. Several reactors together do not wear it out faster than one.
- Repair the parts with **slimeballs** in an anvil, or in the [Washing Machine](#washing-machine). They can also be enchanted and trimmed like any other armor, and Unbreaking makes them last longer.
- Against everything else, the suit is as good as leather armor, and hits wear it out too.

Each part is made of the same part of leather armor, two iron ingots, two slimeballs and yellow dye. The hood needs a block of glass as well:

```text
# Y #
S L S        # = iron ingot, Y = yellow dye, S = slimeball, L = leather armor, G = glass (only for the hood)
  G
```

### In the code

`HazmatSuit` in the `item` package has the material of the armor, how much radiation gets through, and how it wears out. `PortableReactorBlock.radiate` uses it once a second. The attachment `last_irradiated` makes sure that several reactors only count once.

## Power Bank

It stores the power that nobody uses, and gives it back when the generators are too weak, run out of fuel or are gone.

![A Solar Panel, a Power Bank and a lamp: the bank charges during the day and supplies the lamp at night](images/power-bank.png)

- Put it anywhere into the circuit. Power gets in and out on **all sides except the front**, and passes through like in a [Wire Junction](#wiring). The front faces you when you place the bank.
- It **charges** with what the generators of its circuit have left over, up to 100 W. The lamps and machines always come first.
- It **supplies** what the generators are short of, up to 100 W. That happens without a gap: the lamps do not even flicker when a generator goes out.
- A full bank holds 1000 watt-minutes. That is 100 W for 10 minutes, or five lamps for 20 minutes.
- It takes over at any time, not just after a failure. Six lamps on one Solar Panel use 60 W, so the bank adds 20 W all day, and never charges.

The front shows how much is left, as a number and as ten bars, and what the bank does right now:

| Display | Meaning |
|---|---|
| Charging | More power goes in than out |
| In use | It supplies power |
| Standby | It has power, but none goes in or out, for example because the circuit is [overloaded](power-network.md#9-supply-and-load) |
| Full | Nothing more fits in |
| Empty | It supplies nothing |

An empty bank first stores 1 % before it supplies power again. Otherwise the lamps would blink if the generators are too weak.

Several banks in a circuit share the work equally. The [rule about stored power](power-network.md#stored-power) has the details. A bank also restarts the [range](power-network.md#7-range), like a Booster. **If you break a bank, the power in it is lost.**

It is made of five iron ingots, two copper ingots, a wire and a block of redstone:

```text
# W #
C R C        # = iron ingot, W = Wire, C = copper ingot, R = block of redstone
# # #
```

### In the code

The block state only has the number of bars, from 0 to 10, because the network is worked out again whenever it changes. 0 means that the bank emits nothing, and 10 that it takes nothing in. `PowerBankBlockEntity` has the exact amount. `PowerBankRenderer` writes the number and the text on the front, with the help of `DisplayWriter`, which the Power Meter uses too.

## Energy Converter

It exchanges power with other mods. Most of them use the energy system of NeoForge, which is called **FE** (Forge Energy). An Energy Converter turns watts into FE, or FE into watts.

![A generator lights a lamp in another circuit through two Energy Converters, and the dialog](images/energy-converter.png)

- The side with the letters **FE** is for other mods. It faces you when you place the converter, and can point in all six directions. Wires and wired blocks go to the **other five sides**, and power also passes through them like in a [Wire Junction](#wiring).
- **Right-click** it to open a dialog with a switch for the direction. At first, it turns watts into FE.
- **1 W is worth 1 FE per tick.** A Coal Generator with 100 W makes 100 FE per tick, for example. Nothing is lost on the way.
- It converts up to 1000 W.

| Direction | What it does | Marker for FE |
|---|---|---|
| Watts to FE | Takes the power that the generators have left over, and gives the FE to the block in front of it, for example a machine or a cable. | white outline |
| FE to watts | Waits until a block in front of it gives it FE. It supplies what the generators are short of, and uses only as much FE as that. | black outline |

It works like a [Power Bank](#power-bank) in its circuit. So the lamps and machines always come first, and it never overloads a circuit. It also means that

- it makes no FE of the power in a Power Bank, only of that of generators, and
- FE does not charge Power Banks. Store it in a battery of the other mod instead.

It stores the FE of one second, which is 20,000. If nothing takes the FE, it fills up, stops, and goes on when it is half empty. An empty one first needs 5 % before it supplies watts. **If you break it, the FE in it is lost.**

The settings `fePerWatt` and `energyConverterLimit` are in the [list of settings](power-network.md#stored-power).

It is made of four iron ingots, two copper ingots, a gold ingot, a wire and redstone dust:

```text
# W #
C G C        # = iron ingot, W = Wire, C = copper ingot, G = gold ingot, R = redstone dust
# R #
```

### In the code

For the network, `EnergyConverterBlock` is a storage. `EnergyConverterBlockEntity` turns the watts of each tick into FE or back, and offers its FE to other mods as the capability `Capabilities.Energy.BLOCK`, but only at the front. While it makes FE, others can only take some out, and while it makes watts, they can only put some in. The block state says whether it is ready, because the network is only worked out again when the state changes.

## Machines

The Washing Machine, the Microwave Oven and the Charging Station have a few things in common:

- The Washing Machine and the Microwave Oven take power from an **outlet** whose front faces them, like a lamp. The Charging Station takes it straight from the **block below** it.
- A right-click opens the dialog. It also says if there is no power, or if the circuit is overloaded.
- They use power only while they have something to do. If the power goes out, they pause and continue later. A machine that waits for power still counts as load.
- Hoppers can fill them and take out what is finished.

| Machine | Where the power comes from | Power |
|---|---|---|
| Washing Machine | an outlet behind it, with its front to the machine | 50 W |
| Microwave Oven | an outlet on any side except the one with the door, with its front to the oven | 50 W |
| Charging Station | any block below it with an output at the top, such as a wire or a generator | 10 W |

### Washing Machine

It repairs armor. Put in a damaged helmet, chestplate, leggings or boots and a **Washing Detergent**, and press **Start**. It never starts by itself.

- Every point of durability takes 2 game ticks, so 10 points take a second. This is the setting `washTicksPerDurability`.
- Every wash uses up one detergent, no matter how damaged the armor is.
- If you take the armor out early, it keeps what is repaired so far, but the detergent is gone.

The machine is made of five iron ingots, a bucket, glass, a copper ingot and a Wire:

```text
# # #
G B C        # = iron ingot, G = glass, B = bucket, C = copper ingot, W = Wire
# W #
```

A Washing Detergent is made of a glass bottle, a slimeball, bone meal and blue dye, in any order.

### Microwave Oven

A Small Wind Turbine alone is too weak for it: it supplies 20 W, and the oven needs 50 W.

It cooks all food that a furnace can cook, with the same result, in half the time: 5 seconds. It starts by itself. Anything that is not food stays out.

It also cooks **Rotten Flesh**, which a furnace cannot, and makes **Zombie Jerky** out of it. That is half as good as a steak.

It is made of five iron ingots, glass, glowstone dust, redstone dust and a Wire:

```text
# # #
G D R        # = iron ingot, G = glass, D = glowstone dust, R = redstone dust, W = Wire
# W #
```

### Charging Station

It is as high as a slab and charges one tool at a time. The bar in the dialog shows the charge. An empty Flashlight or [Navigation Tablet](#navigation-tablet) is full after a minute.

A [Robot Lawnmower](#robot-lawnmower) or a [Robotic Vacuum](#robotic-vacuum) drives onto the station and charges there, also while there is a tool inside.

The station also has a **dust bin** with 27 slots, three times as many as a robot. Whenever a Robotic Vacuum or a Robot Lawnmower stops on the station, it leaves everything that it has collected there, even if the station has no power. You take the items out in the dialog. A hopper below the station can do that too, but then the station gets no power there. Only a robot can put something in.

Put it on any block that has an **electricity output at the top**:

- a burning Coal Generator or a Creative Power Source, without any wire,
- a Switch that is on, or a Dimmer Switch, unless its front points up (sneak to place the station on one of them),
- a Wire, a Corner Wire, a Wire Junction, a Redstone Relay, a Booster whose output points up or a [wired copy](wired-blocks.md) of a vanilla block with an end at the top,
- an [Outlet](#coal-generator-outlet-and-lamp) with power.

A [Redstone Converter](#redstone-converter) supplies 0 W, which is not enough to charge anything.

Every item with the component `battery` can be charged. Those are the Flashlight, the Navigation Tablet, the Robot Lawnmower and the Robotic Vacuum.

It is made of two copper ingots, redstone dust, two iron ingots and a Wire:

```text
C R C        C = copper ingot, R = redstone dust, # = iron ingot, W = Wire
# W #
```

## Vintage TV

A wooden TV from the time when a remote control was still a luxury. It has ten channels.

- **Channel 1 only shows static** and its number.
- **All other channels play a video** with picture and sound, again and again until you change the channel or turn the TV off. The videos are a part of the mod. Channels 3 to 10 show scenes from movies of the 1930s.

| Channel | Video | Scene | Published |
|---|---|---|---|
| 2 | Potato Jetpacks | The whole video | |
| 3 | [Fiddlesticks](https://archive.org/details/FLIP_FROG-FIDDLESTICKS) | Flip the Frog hops across a pond, a cartoon by Ub Iwerks in color | 1930 |
| 4 | [Animal Crackers](https://archive.org/details/animal-crackers-1930) | Groucho Marx tells how he shot an elephant in his pajamas | 1930 |
| 5 | [Hog Wild](https://archive.org/details/hog-wild_1930) | Laurel and Hardy put a radio antenna on a roof | 1930 |
| 6 | [The Big Trail](https://archive.org/details/the-big-trail) | A wagon train crosses a river | 1930 |
| 7 | [White Zombie](https://archive.org/details/white_zombie) | A coach meets Bela Lugosi and his zombies at night | 1932 |
| 8 | [Disorder in the Court](https://archive.org/details/disorder_in_the_court) | Curly of the Three Stooges is sworn in as a witness | 1936 |
| 9 | [The Little Princess](https://archive.org/details/the-little-princess-1939) | Shirley Temple and Arthur Treacher sing and dance, in color | 1939 |
| 10 | [Gulliver's Travels](https://archive.org/details/gullivers_travels1939) | Gulliver wakes up tied to a wagon, a cartoon by Fleischer Studios in color | 1939 |

A right-click turns the TV on, and every further one goes to the next channel. After channel 10, the TV is off.

- It takes power only at its **back**, where the plug is. An [Outlet](#coal-generator-outlet-and-lamp) has to be directly behind it, and the front of the outlet has to face the TV. The front of the TV faces you when you place it.
- It uses 30 W while it is on, and nothing while it is off. A Small Wind Turbine alone is too weak for it.
- If the power goes out, the screen goes dark, and the same channel comes back with the power. In the meantime, a right-click turns the TV off or on.
- A video starts from the beginning whenever the TV comes on or somebody changes the channel. All players see the same part of it, also those who come later.
- The sound comes from the TV and can be heard up to 16 blocks away. The slider **Jukebox/Note Blocks** in the sound settings changes how loud it is.
- A new TV starts on channel 1.
- A [VCR](#vcr-and-vhs-tapes) next to it or on top of it shows a tape instead of the channel.

It is made of five planks, a block of glass, redstone dust, a copper ingot and a wire:

```text
P P P
G R C        P = any planks, G = glass, R = redstone dust, C = copper ingot, W = Wire
P W P
```

### Where the movies come from

All eight movies are in the public domain in the United States, for one of two reasons:

- **Published in 1930:** Fiddlesticks, Animal Crackers, Hog Wild and The Big Trail. Their copyright ended after 95 years ([17 U.S.C. § 304](https://www.law.cornell.edu/uscode/text/17/304)), so they are free since January 1, 2026.
- **Copyright not renewed:** [White Zombie](https://en.wikipedia.org/wiki/White_Zombie_(film)), [Disorder in the Court](https://en.wikipedia.org/wiki/Disorder_in_the_Court), [The Little Princess](https://en.wikipedia.org/wiki/The_Little_Princess_(1939_film)) and [Gulliver's Travels](https://en.wikipedia.org/wiki/Gulliver%27s_Travels_(1939_film)). At that time, the owner had to renew the copyright after 28 years, and nobody did.

A song in a movie can have a copyright of its own that was renewed. The scenes were therefore chosen without the songs that were written for the later movies. The song in The Little Princess, "Knocked 'em in the Old Kent Road", is from 1891. **Other countries have other rules.**

### In the code

`VintageTvBlock` has the properties `on`, `powered` and `channel`. Everything that the TV has in common with the [Vintage Radio](#vintage-radio) is in `ChannelMachineBlock` and `ChannelMachineBlockEntity`.

The static is an animated texture. `VintageTvRenderer` draws the picture of a video and the number of the channel in front of it.

The videos of the mod are in `TvVideo`. The game has nothing that can play a video file, so `tools/convert_tv_video.py` makes two files that it can read: all pictures as JPEG files, one after the other, and the sound as Ogg Vorbis. The server only knows when the video started, in `ChannelMachineBlockEntity`. Everything else happens on the client, in the package `client`: `TvPlayers` has a `TvPlayer` for every TV that plays, `LoopingAudioStream` starts the sound at the right place, and `PlaybackClock` makes the pictures follow the sound.

To add another video, run the script and give it an entry with its channel in `TvVideo`. Then run `./gradlew runData`. One minute needs about 5 MB. With `--start` and `--length`, the script only keeps a part of a video, `--louder` adds decibels to the sound, and `--crop` cuts off black bars. These commands made the files of the movies:

```bash
python3 tools/convert_tv_video.py https://archive.org/download/FLIP_FROG-FIDDLESTICKS/FLIP_FROG-FIDDLESTICKS_DVD.mpeg fiddlesticks --start 1.5 --length 68.6
python3 tools/convert_tv_video.py https://archive.org/download/animal-crackers-1930/Animal%20Crackers%201930.mp4 animal_crackers --start 2972.1 --length 81.7 --louder 9
python3 tools/convert_tv_video.py https://archive.org/download/hog-wild_1930/hog-wild_1930.ia.mp4 hog_wild --start 716.5 --length 74.1 --louder 6
python3 tools/convert_tv_video.py https://archive.org/download/the-big-trail/THE%20BIG%20TRAIL.mp4 the_big_trail --start 2688.2 --length 82.6 --louder 5
python3 tools/convert_tv_video.py https://archive.org/download/white_zombie/white_zombie.mp4 white_zombie --start 155.8 --length 99.3 --louder 5
python3 tools/convert_tv_video.py https://archive.org/download/disorder_in_the_court/disorder_in_the_court.mp4 disorder_in_the_court --start 194.9 --length 106.1 --louder 6
python3 tools/convert_tv_video.py https://archive.org/download/the-little-princess-1939/The%20Little%20Princess%20%281939%29.mp4 the_little_princess --start 3488.4 --length 65.2
python3 tools/convert_tv_video.py https://archive.org/download/gullivers_travels1939/gullivers_travels1939.mp4 gullivers_travels --start 2100.8 --length 73.3 --louder 9
```

## VCR and VHS Tapes

A video cassette recorder that shows cartoons on the [Vintage TV](#vintage-tv).

![VCRs on top of a Vintage TV, on its left and on its right, each with another cartoon](images/vcr.png)

The VCR has to touch the TV, and it only works in three places: **on top** of the TV, or directly on its **left** or **right**. Behind, below or in front of the TV, nothing happens. The front of the VCR can face any way.

1. Select a VHS Tape in the hotbar and right-click the VCR. The tape goes in and starts.
2. Turn on the TV. It shows the tape instead of its channel, whichever channel that is.
3. Right-click the VCR again to take the tape out. With another tape in your hand, you swap the two.

- The VCR takes power only at its **back**, where the plug is, so it needs an [Outlet](#coal-generator-outlet-and-lamp) of its own directly behind it. The front of the outlet has to face the VCR. The front of the VCR faces you when you place it.
- It uses 15 W while there is a tape in it, and nothing while it is empty.
- The display shows a blinking 12:00 while the VCR is empty and a green arrow while it plays. Without power, it is dark.
- A tape starts from the beginning when you put it in, when the power comes back and after its last picture. All players see the same part of it.
- While a tape plays, a right-click on the TV only turns it off and on. The channel stays the same.
- If there is a VCR with a tape on several sides, the one on top comes first, then the left one, as you see them from the front.
- One VCR between two TVs plays on both of them.
- The tape drops when the VCR breaks.

The VCR is made of five iron ingots, a block of glass, redstone dust, a copper ingot and a wire:

```text
I I I
G R C        I = iron ingot, G = glass, R = redstone dust, C = copper ingot, W = Wire
I W I
```

### The tapes

There are ten tapes. Each holds a scene of one to one and a half minutes from a cartoon in color:

| Tape | Scene | Made by | Dye |
|---|---|---|---|
| [The Sunshine Makers](https://archive.org/details/the-sunshine-makers-1935) | Gnomes catch the sunshine and fill it into bottles | Van Beuren Studios, 1935 | Yellow |
| [Balloon Land](https://archive.org/details/ComicolorBalloonLand1935UbIwerksCartoon) | Two children are made of balloons and hear about the Pincushion Man | Ub Iwerks, 1935 | Red |
| [The Goose That Laid the Golden Egg](https://archive.org/details/felix_the_cat_the_goos_that_laid_the_golden_egg) | Felix the Cat fights a pirate captain, and it rains gold | Van Beuren Studios, 1936 | Orange |
| [The Cobweb Hotel](https://archive.org/details/the-cobweb-hotel-1936_202501) | The guests of the hotel, all of them flies, defeat the spider | Fleischer Studios, 1936 | Purple |
| [Play Safe](https://archive.org/details/Play_Safe_1936) | A boy dreams that he drives a train | Fleischer Studios, 1936 | Blue |
| [Christmas Comes But Once a Year](https://archive.org/details/christmas-comes-but-once-a-year-1936_202501) | Professor Grampy makes toys out of things from the kitchen | Fleischer Studios, 1936 | Green |
| [Pigs in a Polka](https://archive.org/details/PigsInAPolka1943) | The three little pigs build their houses to a dance by Brahms | Warner Bros., 1943 | Pink |
| [The Friendly Ghost](https://archive.org/details/casper-the-friendly-ghost-1945_202609) | Casper leaves home and looks for friends | Famous Studios, 1945 | White |
| [Doggone Tired](https://archive.org/details/DoggoneTired) | A rabbit keeps a hunting dog awake all night | Tex Avery, MGM, 1949 | Brown |
| [A Is for Atom](https://archive.org/details/0159_A_is_for_Atom_01_00_48_00) | How a nuclear power plant makes electricity | John Sutherland, 1953 | Lime |

A tape is made of two iron nuggets, two dried kelp, paper and a dye. The dye gives the label its color and decides which cartoon it is:

```text
N D N        N = iron nugget, D = dye, K = dried kelp, P = paper
K P K
```

### Where the cartoons come from

All ten cartoons are in the public domain in the United States. At that time, the owner had to renew the copyright after 28 years, and nobody did:

- Eight of them are in Wikipedia's [list of such cartoons](https://en.wikipedia.org/wiki/List_of_animated_films_in_the_public_domain_in_the_United_States). There is more in the articles on [Color Classics](https://en.wikipedia.org/wiki/Color_Classics), [Pigs in a Polka](https://en.wikipedia.org/wiki/Pigs_in_a_Polka) and [Doggone Tired](https://en.wikipedia.org/wiki/Doggone_Tired).
- [The Friendly Ghost](https://en.wikipedia.org/wiki/The_Friendly_Ghost) was not renewed either. A court looked at that in *Harvey Cartoons v. Columbia Pictures* (645 F. Supp. 1564).
- [A Is for Atom](https://en.wikipedia.org/wiki/A_Is_for_Atom) is in the public domain according to Wikipedia, which does not say why.

As with the [movies of the TV](#where-the-movies-come-from), the music can have a copyright of its own. The characters can too, and names like Casper and Felix the Cat are trademarks. **Other countries have other rules.**

### In the code

`VcrBlock` has the properties `on` (there is a tape in it) and `powered`, and `VcrBlockEntity` holds the tape. A `VhsTapeItem` knows its `TvVideo`. The tapes are the entries of `TvVideo` without a channel.

The TV looks for the tape, not the other way round: `VintageTvBlockEntity.program()` asks the VCRs on the sides from `VintageTvBlock.vcrSides()` and then its own channel. The `TvProgram` that it returns has the video and the block entity that knows when it started. `PlayingBlockEntity` is the part that the TV, the radio and the VCR have in common.

To add another tape, convert a video as described for the [Vintage TV](#vintage-tv) and give it an entry with a color in `TvVideo`, a title in `ModLanguageProvider` and a label in `tools/generate_textures.py`. These commands made the files of the ten cartoons:

```bash
python3 tools/convert_tv_video.py https://archive.org/download/the-sunshine-makers-1935/The%20Sunshine%20Makers%20%281935%29.mp4 the_sunshine_makers --start 68 --length 60.9
python3 tools/convert_tv_video.py https://archive.org/download/ComicolorBalloonLand1935UbIwerksCartoon/Comicolor%20-%20Balloon%20Land%20%281935%29%20-%20Ub%20Iwerks%20Cartoon.mp4 balloon_land --start 53.5 --length 74.1 --louder 5
python3 tools/convert_tv_video.py https://archive.org/download/felix_the_cat_the_goos_that_laid_the_golden_egg/felix_the_cat_the_goos_that_laid_the_golden_egg.mpeg the_golden_egg --start 327 --length 93.3 --louder 4 --crop 704:476
python3 tools/convert_tv_video.py https://archive.org/download/the-cobweb-hotel-1936_202501/The%20Cobweb%20Hotel%20%281936%29.mp4 the_cobweb_hotel --start 374.9 --length 90 --louder -5
python3 tools/convert_tv_video.py https://archive.org/download/Play_Safe_1936/Play_Safe_1936.mpg play_safe --start 247.3 --length 101.6 --louder -8
python3 tools/convert_tv_video.py https://archive.org/download/christmas-comes-but-once-a-year-1936_202501/Christmas%20Comes%20But%20Once%20a%20Year%20%281936%29.mp4 christmas_once_a_year --start 242.45 --length 94.5 --louder 3 --crop 472:354
python3 tools/convert_tv_video.py https://archive.org/download/PigsInAPolka1943/Pigs%20in%20a%20Polka%20%281943%29.mp4 pigs_in_a_polka --start 57.5 --length 74.8 --louder 6
python3 tools/convert_tv_video.py https://archive.org/download/casper-the-friendly-ghost-1945_202609/Casper%20The%20Friendly%20Ghost%20%281945%29.mp4 the_friendly_ghost --start 172.2 --length 78 --louder -5
python3 tools/convert_tv_video.py https://archive.org/download/DoggoneTired/Doggone%20Tired.mp4 doggone_tired --start 98.7 --length 98.3 --louder 8 --crop 480:360
python3 tools/convert_tv_video.py https://archive.org/download/0159_A_is_for_Atom_01_00_48_00/0159_A_is_for_Atom_01_00_48_00.mp4 a_is_for_atom --start 635.6 --length 67 --louder -2
```

## Vintage Radio

A radio in a wooden cabinet, with a dial, three knobs and cloth in front of the speaker. It has ten channels, and each of them plays a recording from the 1920s again and again.

A right-click turns the radio on, and every further one goes to the next channel. After channel 10, the radio is off. The needle of the dial moves with the channel, and the title appears above the hotbar.

| Channel | Recording | Who and what | Published |
|---|---|---|---|
| 1 | [Night Hawk Blues](https://archive.org/details/loc-jukebox-69817-night-hawk-blues) | Coon-Sanders Original Nighthawk Orchestra, a dance band known for its radio show | Victor, 1924 |
| 2 | [Tuning In on the Radio](https://archive.org/details/78_tuning-in-on-the-radio_broadway-comedy-players_gbia0468885a) | Broadway Comedy Players, a sketch about radio stations | Nadsco, 1924 |
| 3 | [Babe Ruth's Home Run Story](https://archive.org/details/78_babe-ruths-home-run-story_babe-ruth_gbia0293255a) | Babe Ruth, a baseball story | Actuelle, 1920 |
| 4 | [The Night Before Christmas](https://archive.org/details/78_the-night-before-christmas-part-2_lewis-james-moore-van-vollenhoven_gbia0081159) | Lewis James, a story, both sides of the record | Vocalion, 1923 |
| 5 | [Rhapsody in Blue](https://archive.org/details/loc-jukebox-70342-rhapsody-in-blue-part-1) | Paul Whiteman and George Gershwin, both sides of the record ([part 2](https://archive.org/details/loc-jukebox-70335-rhapsody-in-blue-part-2)) | Victor, 1924 |
| 6 | [Americanism](https://archive.org/details/1920-americanism-fdr-nations-forum-series) | Franklin D. Roosevelt, a speech in an election year | Nation's Forum, 1920 |
| 7 | [The Story of Peter Rabbit](https://archive.org/details/78_the-story-of-peter-rabbit_lewis-james-roberts_gbia0079644a) | Lewis James, a story as a song | Vocalion, 1923 |
| 8 | [Barney Google](https://archive.org/details/loc-jukebox-670636-barney-google) | Billy Jones and Ernest Hare, who were stars of early radio | 1923 |
| 9 | [League of Nations](https://archive.org/details/78_league-of-nations_warren-g-harding-united-states-senator_gbia0293119b) | Warren G. Harding, a speech | Nation's Forum, 1920 |
| 10 | [Turn On Your Radio](https://archive.org/details/78_turn-on-your-radio-you-can-listen-in-on-your-home-town_vernon-dalhart-and-ed-sma_gbia0362447b) | Vernon Dalhart and Ed Smalle | Perfect, 1924 |

- It takes power only at its **back**, like the [Vintage TV](#vintage-tv). An [Outlet](#coal-generator-outlet-and-lamp) has to be directly behind it, and the front of the outlet has to face the radio.
- It uses 20 W while it is on, and nothing while it is off. One Small Wind Turbine is enough for it.
- If the power goes out, the same channel comes back with the power.
- A recording starts from the beginning whenever the radio comes on or somebody changes the channel. All players hear the same part of it, also those who come later.
- The sound can be heard up to 16 blocks away. The slider **Jukebox/Note Blocks** in the sound settings changes how loud it is.

It is made of five planks, a block of wool, redstone dust, a copper ingot and a wire:

```text
P P P
F R C        P = any planks, F = any wool, R = redstone dust, C = copper ingot, W = Wire
P W P
```

### Where the recordings come from

These are records, not recordings of broadcasts. In the United States, a recording is in the public domain at the end of the hundredth year after it was published ([17 U.S.C. § 1401](https://www.law.cornell.edu/uscode/text/17/1401)), so since January 1, 2026, that is true for everything that was published until 1925. Hardly any broadcast of that time was recorded, and those recordings were not published. Such recordings can be protected until February 15, 2067. **Other countries have other rules**, for the music and texts as well.

### In the code

`VintageRadioBlock` shares its channels and its power with the TV in `ChannelMachineBlock`. The programs are in `RadioProgram`, in the order of the channels. `RadioPlayers` plays them on the client, with the same `BlockSoundPlayer` as the TV.

To replace a recording, run `tools/convert_radio_recording.py` and change the entry in `RadioProgram`, the title in `ModLanguageProvider` and the table above. Then run `./gradlew runData`. One minute needs about 0.25 MB.

## Computer

A computer from the 1980s in a silver case, with a big screen, two floppy drives and a keyboard.

![Two Computers with a Printer between them, which is printing. Above it hangs a printed map with a house](images/computer-and-printer.png)

A right-click opens its screen, which fills the whole window. The power button is at the lower right. Click an icon on the desktop to open a program, and the small box at the top left of its window to close it. Esc closes the whole dialog, and the Computer stays on.

![The desktop with the Paint program and a painting of a house](images/computer-paint.png)

- **Weather** shows the weather at the place of the Computer: clear, cloudy, rain, snow or a thunderstorm. It is cloudy where it never rains, such as in a desert, while it rains elsewhere. There is no weather in the Nether and in the End.
- **Paint** has a canvas of 128 × 128 pixels, exactly like a map. The toolbar on the right has three tips (1, 3 and 7 pixels wide) and ten colors, which are all colors of vanilla maps: black, gray, white, red, orange, yellow, green, blue, purple and brown. **Clear** makes the canvas white again. **Print** needs a [Printer](#printer).
- The Computer keeps the painting, also while it is off and when the world is saved. If somebody breaks the Computer, the painting is gone. Everybody who looks at the same Computer sees and changes the same painting.
- It takes power only at its **back**, like the [Vintage TV](#vintage-tv). An [Outlet](#coal-generator-outlet-and-lamp) has to be directly behind it, and the front of the outlet has to face the Computer.
- It uses 40 W while it is on, and nothing while it is off. If the power goes out, it is on again as soon as the power is back.

It is made of three iron ingots, glass, redstone dust, a copper ingot, two stone buttons and a wire:

```text
# # #        # = iron ingot, G = glass, R = redstone dust, C = copper ingot
G R C        B = stone button, W = Wire
B W B
```

### In the code

`ComputerBlock` has the properties `on` and `powered`, and `ComputerBlockEntity` holds the `Canvas`. The canvas stores the same color numbers as a map, so that printing only has to copy them. `PaintColor` has the ten colors, and `PaintTip` the three tips.

`PaintCanvasWidget` paints at once on the client and sends its strokes in a `PaintPayload`, at most once per tick. The server paints the same strokes on its own canvas and passes them on to the other players who look at this Computer.

To add another program, extend `ComputerProgram` and add it to the desktop in `ComputerScreen`. `WeatherProgram` is a short example. The icon is drawn in `tools/generate_textures.py`.

## Printer

A printer from the 1980s that prints the painting of a [Computer](#computer) onto an empty map.

- It has to be directly on the **left or right** of the Computer, as you see it from the front of the Computer. Between two Computers, it prints for both of them. A Computer with a Printer on each side has the buttons **Print left** and **Print right**.
- Right-click it with empty maps to put them in, up to 64. With anything else in the hand, or with nothing, a right-click opens its dialog. The dialog has one slot, which only takes empty maps. Hoppers can put empty maps in too, but not take them out.
- One print takes 4 seconds and uses up one empty map. The printed map comes out at the front, or at the top if there is a block in front of the Printer.
- The printed map is a normal vanilla map. It can be copied and hung up in an item frame. It is locked, so it never changes into a map of the land.
- It prints the painting as it was at the click. Without power or without empty maps, it pauses and goes on later.
- It takes power only at its **back**, from an [Outlet](#coal-generator-outlet-and-lamp) whose front faces it, like the Computer. It uses 20 W while it prints, and nothing otherwise.

It is made of four iron ingots, paper, a copper ingot, black dye, redstone dust and a wire:

```text
# P #        # = iron ingot, P = paper, C = copper ingot, I = black dye
C I R        R = redstone dust, W = Wire
# W #
```

### In the code

`PrinterBlockEntity` is a `MachineBlockEntity` like that of the [Microwave Oven](#microwave-oven). `print(colors)` starts a print, and `status()` tells the Computers whether it is ready. `ComputerBlockEntity.Side` knows where the left and the right side of a Computer are.

## Electric Fireplace

A white mantel with a fire that is not real, so nothing can burn down. It gives light and heat, and the more power it gets, the more of both.

![Electric Fireplaces with 100, 80, 60, 40, 20 and 0 percent in both styles, and the dialog](images/electric-fireplace.png)

- It takes power only at the **back** and at the **bottom**, and only from a [wire](#wiring) or a [wired copy](wired-blocks.md) of a vanilla block. It needs no outlet, and a generator or a switch directly next to it does not work: put a wire between them.
- Its front faces you when you place it. If you click a wire, its back is there.
- Right-click it to open the dialog, and click a picture to choose the look of the fire:
  - **Flames**, the default: flames above logs that crackle. They get taller and brighter with more power.
  - **Red grid**: hot metal behind a black grid, without a sound. With more power, it goes from a dark red to a bright one.
- It uses 50 W, so a Coal Generator is enough for two of them. A [Dimmer Switch](#dimmer-switch) in the line sets how strong it is, and it then uses fewer watts too. If the circuit is overloaded, the fire goes out.

The **heat** reaches as far to the front as the power allows. It does not get through walls:

| Power | Reaches |
|---|---|
| 100 % | 6 blocks |
| 50 % | 3 blocks |
| 10 % | 1 block |

- **Snow layers and ice** melt there. At full power, that takes about 8 seconds for a layer of snow or a block of ice. Blocks of snow, packed ice and blue ice stay.
- **Players and animals** thaw faster. From half of the power on, nobody freezes in powder snow there.
- The heat never hurts anybody.

It is made of three planks, two copper ingots, glowstone dust, two iron ingots and a wire:

```text
P P P
C D C        P = any planks, C = copper ingot, D = glowstone dust, # = iron ingot, W = Wire
# W #
```

### In the code

`ElectricFireplaceBlock` is a [light](power-network.md#how-to-add-a-new-kind-of-block-to-the-network) that also has a dialog and heat. A node may only depend on its block state, so the properties `back_open` and `bottom_open` say whether power can get in there. They are false while the block there gives power but is not a wire. `FireplaceHeat` has everything that the heat does.

## Teleporter

Stand on it and press the key to **sneak**, and you are on another Teleporter. It does not matter how far away that one is, and it can also be in a different dimension.

![Teleporters with a blue and with a red circle, and the dialog with a list of destinations](images/teleporter.png)

- It needs **200 W**, all the time and not only during a trip. That is as much as two burning Coal Generators supply. It needs no outlet: power gets in on **all sides but the top**.
- The circle at the top glows **blue** while there is enough power. Otherwise it is **red** and much fainter, and you cannot leave.
- Only the Teleporter that you **leave** needs power. You can also arrive at one with a red circle, but then you have to walk home.
- One press of the key is one trip. To go back, let go of the key and press it again. That needs a destination and power at the other end as well.
- You need room for standing there: the two blocks above the destination have to be free. A carpet is fine.
- If something is wrong, you stay where you are and see the reason above the hotbar.
- With the [Config Tool](#choosing-the-sides-with-the-config-tool), you can disable sides, or let it pass power on to the next Teleporter.

### Choosing the destination

**Sneak and right-click** a Teleporter to open its dialog. That also works with a tool in your hand, but not with a block, because sneaking places it. Stand **next to** it for that: if you stand on it, you are gone as soon as you sneak, unless it has no destination yet.

- The **identifier** of a Teleporter are its coordinates, so no two of them have the same one in a dimension.
- You can also give it a **name** with up to 32 characters. It is only there to help you find it in the list, so two of them may have the same name.
- Below that, there is a list of **all other Teleporters** of the world with their names and coordinates. The nearest ones come first, and those in other dimensions last. A click chooses the destination, which has an orange frame, and a click on the chosen one forgets it.
- Every Teleporter has its own destination. If A leads to B, B can lead to A, to C or to nowhere.

If the destination was broken, the list still shows it in red until you choose a different one. A new Teleporter at the same place works again. The name and the destination are lost when you break a Teleporter.

It is made of an ender pearl, two copper ingots, two pieces of redstone dust, a Wire and three iron ingots:

```text
C E C
R W R        C = copper ingot, E = ender pearl, R = redstone dust, W = Wire, # = iron ingot
# # #
```

### In the code

`TeleporterBlockEntity` keeps the name and the destination. `TeleporterDirectory` in the `teleporter` package is saved with the world and lists all Teleporters, because the dialog also has to know those in chunks that are not loaded. Every Teleporter adds itself when its chunk is loaded, so the list repairs itself after `/clone`, for example.

`TeleporterTrips` notices when a player presses the key, and decides whether the trip can start. It asks for the key and not for whether the player sneaks, because the game does not update that while a player waits for a different dimension to load.

The server sends the list once, when the dialog opens. A click only sends the index, like in the other dialogs. The name is a text, so it has a message of its own: `RenameTeleporterPayload`.

The model puts the circle on top of the block as a second layer, which glows. `TeleporterBlock.HOUSING` lets the light only out at the top.

## Variable Piston

A piston that runs on power instead of redstone. You choose how far it extends, how fast it moves out and back in, and whether it is sticky.

![Variable Pistons that extend by 1 to 5 blocks, and the dialog](images/variable-piston.png)

- It extends **while it has power** and goes back in when the power is gone. A Switch in front of it is enough to control it.
- It uses **50 W**, all the time and not only while it moves. It needs no outlet: power gets in from a wire or a wired block on **all sides but the top**, which is the copper plate that pushes.
- The plate faces you when you place it, like that of a normal piston. It can point in all six directions.
- It pushes up to **12 blocks**, and the same ones as a normal piston. They stay where they are when it goes back, unless it is **sticky**.
- It moves one block at a time. If something is in the way that it cannot push, it waits there and goes on as soon as the way is free.
- It also pushes and lifts players, animals and items.
- If you break any part of it, all of it is gone, and you get the piston back.
- With the [Config Tool](#choosing-the-sides-with-the-config-tool), you can disable sides, or let it pass power on.

**Sneak and right-click** any part of it to open its dialog. That also works with a tool in your hand, but not with a block, because sneaking places it.

- **Extends by**: 1 to 5 blocks. If it is already extended, it moves to the new distance right away.
- **Speed on the way out** and **Speed on the way in**: 0.25, 0.5, 1, 2, 4, 5 or 10 blocks per second. A change counts from the next block on. A new one has the highest speed both ways.
- **Sticky**: a switch that is off at first. With it, the plate is green and pulls the block in front of it back, all the way in. It takes the same blocks along as the game's Sticky Piston. What it cannot pull stays there, and the piston goes back without it.
- The last line says whether it has power, and whether something is in the way.

It is made of a piston, two pieces of redstone dust, a Wire and five iron ingots:

```text
# # #
R P R        # = iron ingot, R = redstone dust, P = piston, W = Wire
# W #
```

### In the code

`VariablePistonBlockEntity` moves the piston. For each block of the way, it asks the game's own `PistonStructureResolver` what is in front of the plate, and turns all of that into `VariablePistonMovingBlock`s, which move for as many ticks as the speed says. The game's own moving block always takes two ticks, so it is no use here. A sticky piston asks the same on the way back. The first block that it pulls comes to where the plate still is, so the `VariablePistonMovingBlockEntity` there carries both. `PistonSettings` in the `piston` package has everything that a player can choose. A player cannot be pushed by more than half a block per tick, so 10 blocks per second is the limit.

What sticks out is made of `VariablePistonArmBlock`s: rods, and a plate at the end. The piston changes them without telling the blocks around, because an arm that disappears in any other way takes the whole piston with it.

The client moves the blocks by itself and draws them with `VariablePistonMovingRenderer`, so the server only sends something when the next block of the way begins.

## Flashlight

A right-click turns it on and off. While it is on **and selected in the hotbar**, it lights up what you look at, up to 24 blocks away, and everybody can see the light. In the other hand it does nothing.

A full battery lasts 10 minutes. It only loses charge while it shines. The bar below the icon shows what is left.

It is made of glass, glowstone dust, redstone dust and two iron ingots:

```text
  G
# D #        G = glass, # = iron ingot, D = glowstone dust, R = redstone dust
  R
```

### In the code

Light in the game always comes from a block. `FlashlightBeams` therefore places invisible `BeamLightBlock`s along the beam in every tick and removes the old ones. They only take the place of air and still water, which they put back afterwards. If one is left over, for example because the game was closed, it removes itself.

## Navigation Tablet

A right-click opens a map of the land around you. For that, the tablet has to be **selected in the hotbar**. In the other hand it does nothing.

![The map of the Navigation Tablet at two places, with the charge of the battery at the top right](images/navigation-tablet.png)

- **You are always in the middle.** The arrow points to where you look, and north is at the top.
- The map shows **160 x 160 blocks**, with one pixel for each block and the colors of the map of the game. It is up to date: it follows you in a boat or a minecart, and shows what somebody builds after a second at most.
- Dark places are too far away, because the game has not loaded them. That depends on the render distance.
- In the **Nether**, a map from above would only show bedrock. There, the tablet shows the caves around you, seen from the height of your head. Walls are darker.
- The **charge** of the battery is at the top right, and your coordinates are below the map.

A full battery lasts 10 minutes. It only loses charge while the map is open. When it is empty, the dialog closes, and you have to put the tablet into a [Charging Station](#charging-station) for a while. The bar below the icon shows the charge as well.

It is made of a compass, four iron ingots, two redstone dust, glass and a wire:

```text
# G #
R C R        # = iron ingot, G = glass, R = redstone dust, C = compass, W = Wire
# W #
```

### In the code

`TerrainMap` in the `navigation` package draws the map from the chunks that the client has anyway, so the server does not have to send anything. `NavigationTabletScreen` puts it into a texture. The server only counts the seconds in `NavigationTabletMenu`, and closes the dialog when the battery is empty.

## Robot Lawnmower

An electric mower as large as a slab. Put it on your lawn, and it starts right away.

![The Robot Lawnmower at work and on a Charging Station, and its dialog](images/robot-lawnmower.png)

- It mows the **20 x 20 blocks** around the place where you put it down: 10 blocks to the west and to the north of it, and 9 to the east and to the south. It goes up and down in lanes, and drives around obstacles.
- It cuts short and tall grass, ferns and dry grass. **Flowers, saplings and crops stay**, unless you [choose them](#plants).
- What the plants drop goes into its **collector**, which has 9 slots, and so do the **items that lie on its way**.
- It gets up and down a single block, but not through doors, fences or water. The lawn can be up to 8 blocks higher or lower than the starting point.
- **Right-click** turns it off and on, and shows the charge.
- **Sneak and right-click** opens the dialog, where you choose when it works:
  - **Always**, the default: day and night.
  - **Daytime**: from 6 AM to 6 PM.
  - **Schedule**: from one time to another, in steps of 15 minutes. It can go past midnight.
- **Hit it once** to pick it up. The item keeps the charge, the settings and the plants, but the lawn is wherever you put it down next. What was in the collector drops.

### Plants

![The settings, the plants and the collector in the dialog of the Robot Lawnmower](images/robot-lawnmower-dialog.png)

The button **Plants** in the dialog shows all plants that the mower can cut: grass, bushes, flowers, mushrooms, saplings and crops. Click one to choose whether the mower cuts it. The ones that it leaves alone are pale. **All**, **None** and **Default** change all of them at once.

It cuts crops and saplings no matter how far they have grown, so think twice before you choose them.

### Collector

The button **Collector** in the dialog shows what the mower has collected, and you can take it out there. The mower also **empties the collector into the [Charging Station](#charging-station)** every time it stops there. When something does not fit any more, it drives to the station right away and then goes on. If the bin of the station is full as well, or if there is no station, it waits with a red light until you make room.

### Battery

A full battery lasts **5 minutes** of driving. Once over the whole lawn takes about 4 minutes.

At 20 %, the mower drives to the nearest [Charging Station](#charging-station) and waits there until the battery is **full**, which takes a minute at most. Then it goes on where it stopped. It also goes there to rest when it is not time to mow.

- The station can be up to 32 blocks away, and the mower has to be able to drive onto it.
- A station with power comes first, even if one without power is closer. Every mower needs one of its own while it charges.
- If there is no station, the mower stops and keeps the rest of its charge, so it still gets to one that you build later.

The light at the top shows what it is doing:

| Light | Meaning |
|---|---|
| green | mowing, or on the way to a station |
| orange | charging, or waiting until it is time to mow |
| red | it needs help. The dialog says why, for example because it finds no station |
| none | turned off |

Like everything else in the game, it only works while its part of the world is loaded.

It is made of three iron ingots, two redstone dust, shears, two copper ingots and a wire:

```text
# # #
R S R        # = iron ingot, R = redstone dust, S = shears, C = copper ingot, W = Wire
C W C
```

### In the code

`Robot` in the `robot` package has everything that the mower shares with the [Robotic Vacuum](#robotic-vacuum): the battery, the way to a station, the settings and the dialog. It is an entity, and a mob only because mobs can move through the world. They also share the bin. `RobotLawnmower` adds the mowing, `MowingPattern` is the order of the 400 blocks, and `RobotSettings` knows when a robot works. The block tag `electricitypower:mowable` lists what the mower cuts by default, and `electricitypower:mowable_on_request` what it only cuts if a player chooses it. The dialog shows both, so a data pack can add plants of other mods. `MowerPlants` is the choice of the player. The renderer draws the model of the item, and `custom_model_data` chooses the color of the light.

## Robotic Vacuum

A flat, round robot that cleans your house. Put it on the floor, and it starts right away.

![The Robotic Vacuum at work and on a Charging Station, and the two pages of its dialog](images/robotic-vacuum.png)

- It goes to every place in the house that it can reach, up to **20 blocks in every direction** from where you put it down: to the sides, up and down. When it has been everywhere, it starts again.
- **It stays indoors.** It only drives where there is a roof above, no matter how high. Glass counts as a roof, but leaves do not. If you put it down outside, its light turns red.
- It **cannot open doors**. It drives through the ones that are open, so a closed door keeps it out of a room. It needs a way of one block in width.
- It gets up and down **stairs, slabs and carpets**, so one vacuum is enough for several floors. It does not climb on furniture or fall from a ledge, and does not set off pressure plates.
- It is a quarter of a block high, and also cleans below things that leave that much space.
- It collects the **items that lie on the floor** in its dust bin, which has 9 slots.

It works in the same way as the [Robot Lawnmower](#robot-lawnmower): **right-click** turns it off and on, **sneak and right-click** opens the dialog with **Always**, **Daytime** and **Schedule**, and **one hit** picks it up. The item keeps the charge and the settings, and what was in the bin drops.

The button **Dust bin** in the dialog shows the second page, with what is in the bin, and you can take it out there. You rarely have to: the vacuum **empties its bin into the [Charging Station](#charging-station)** every time it stops there. When something does not fit any more, it drives to the station right away and then goes on. If the bin of the station is full as well, or if there is no station, it waits with a red light until you make room.

### Battery

A full battery lasts **5 minutes** of driving. At 20 %, the vacuum drives to the nearest [Charging Station](#charging-station) with power that it can reach, and goes on when the battery is **full**. The station has to be indoors as well, and within the same 20 blocks. The vacuum drives onto it from the floor, because the station is as low as a slab. A closed door between the two is in the way.

The colors of the light mean the same as those of the mower. Red can also mean that there is no roof, or that the dust bin is full.

It is made of three iron ingots, two redstone dust, a hopper, two copper ingots and a wire:

```text
# # #
R H R        # = iron ingot, R = redstone dust, H = hopper, C = copper ingot, W = Wire
C W C
```

### In the code

`RoboticVacuum` does not use the pathfinding of the game. `HouseMap` looks from block to block for the closest place that has not been cleaned, and the vacuum drives from the middle of one block to the middle of the next one.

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

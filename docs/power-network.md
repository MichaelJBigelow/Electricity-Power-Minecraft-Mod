# The power network

This page describes how the mod decides which blocks have power. Every block that has to do with electricity relies on these rules. If the code and this page disagree, one of them has a bug.

The rules are implemented in the package `power.core`. It is plain Java without any Minecraft classes, so it can be tested in a few seconds with `./gradlew test`.

## The rules

### 1. Nodes

Every electric block is a **node**. A node has a set of **input faces**, where power can get in, and a set of **output faces**, where power leaves. A face can be both: that is how a wire lets power through in both directions. There are three switches on top of that:

- **emitting**: the node pushes power out of its outputs no matter what it receives. A burning generator does this.
- **conducting**: when power arrives at any input, it leaves through all outputs. A wire does this, and so does an [outlet](#outlets).
- **boosting**: the node restarts the range counter (rule 7). Only a conducting node can boost.

A **storage**, which is what a [Power Bank](blocks.md#power-bank) and an [Energy Converter](blocks.md#energy-converter) are, always conducts and boosts. While it has power, it emits as well.

A [Recessed Light](blocks.md#recessed-light) conducts too, and uses power itself.

Players can change the faces of full blocks with the [Config Tool](blocks.md#choosing-the-sides-with-the-config-tool). A receiver that gets an output that way conducts from then on, and still uses power.

A node with inputs that neither emits nor conducts is a **receiver**, such as a Charging Station, an Exterior Wall Lamp, a UV Light, a Chandelier, a Ceiling Fan, an Electric Fireplace, a Doorbell, a Teleporter or a Variable Piston.

### 2. Connections have a direction

Power flows from block A into the block B next to it only if

- the side of A that touches B is an output of A,
- the side of B that touches A is an input of B, and
- both blocks are in loaded chunks.

An output that only touches an output is not connected, and neither is an input that only touches an input. The ends of a **wire** are inputs and outputs at the same time, so power flows through it both ways. So do junctions, switches, Dimmer Switches, Automatic Timers, Daylight Sensors, the four sides of a Motion Sensor, Power Meters, Power Banks, Redstone Relays and the wired copies of vanilla blocks. Boosters, logic gates, converters and generators have a direction, and power never flows backwards through them.

In these pictures, `-` is a wire that lies in the direction of the line, `|` one that lies across it, and `B>` and `<B` are boosters.

```text
[generator] - - - [outlet]      The outlet has power.
[outlet] - - - [generator]      So does this one.

[generator] - | - [outlet]      The second wire has no end where it touches the
                                first one. The line is dead from there on.

[generator] - <B - [outlet]     The booster faces the wrong way: its output is at
                                the first wire. The line is dead from there on.
```

#### Outlets

An outlet conducts like a Wire Junction, with one difference: its front is not an input. Power that arrives on any other side leaves on all sides, also at the front.

Only the block at the front can be an appliance that the outlet supplies. The other outputs just pass power on.

### 3. Energized nodes and powered inputs

A node is **energized** if it is emitting, or if it is conducting and an energized node is connected into it.

Every node also knows its **powered inputs**: the input faces that an energized node is connected into. A receiver only has powered inputs. It is never energized, because it does not pass power on.

### 4. The network has no memory

Power is worked out from scratch every time, starting at the emitting nodes. A node is energized only if you can follow connections from an emitting node to it, and every node on the way is energized and within range.

```text
+ - +
|   |       A ring of wires without a generator is dead,
+ - +       even if it had power a moment ago.
```

This also holds if there is a booster in the ring: nodes that only feed each other are dead. If several emitting nodes reach the same wire, it stays energized until the last one is gone.

The only things that remember anything are a Power Bank and an Energy Converter. They count how much power or FE they have, and for the network they are emitting nodes until nothing is left.

### 5. Chunks that are not loaded

Working out the network never loads a chunk. Nothing connects into a block that is not loaded, so the line ends there. The result lists the places where this happened (the **unloaded frontier**), so that the network can be worked out again when those chunks load.

### 6. The order does not matter

The result is always the same for the same blocks, no matter in which order they were placed or loaded.

### 7. Range

Every energized node has a **hop count**. It is 0 for an emitting node, for a booster and for a Power Bank. For every other node it is one more than the smallest hop count among the nodes that feed it.

```text
[generator] -  -  -  [booster] -  -
     0      1  2  3      0     1  2
```

If there is a maximum range, a conducting node that would need a higher count is not energized. A few details:

- A booster can be placed directly behind the last wire in range, because its own count is always 0.
- A receiver has power whenever an energized node is connected into it. It does not count as a hop.
- The range starts again behind a Power Bank, whether it is empty or not. Otherwise the end of a long line would go dead at the moment when the bank runs out, even if a generator still works.
- An outlet counts as a hop for the power that it passes on. Out of range, it still supplies the appliance in front of it, but passes nothing on.

In the game, the maximum range is 64: power crosses 64 wires, and the 65th has none. This is the setting `maxWireRange` in the file `electricitypower-synced.toml` in the `config` folder, which can also be changed in the list of mods with **Config**. A maximum range of 0 means that power travels any distance. A change takes effect right away.

### 8. Timing

The network of a dimension is worked out at most once per game tick, at the end of the tick, and only if something changed.

A block can decide what it emits depending on its own powered inputs. Logic gates work like that. Such a block may change its output only in a **later tick**, never while the network is being worked out. That is why a gate connected to itself blinks instead of freezing the game.

### 9. Supply and load

Power has an amount, measured in **watts**. A **circuit** is everything with power that is connected: energized nodes, and the outlets, Charging Stations, Exterior Wall Lamps, UV Lights, Chandeliers, Ceiling Fans, Electric Fireplaces, Doorbells, Teleporters, Variable Pistons and Motion Sensors that they feed. The direction of the connections does not matter for this. If two generators feed the same outlet, for example, everything on both sides is one circuit.

- The **supply** of a circuit is what its generators make together. A burning Coal Generator supplies 100 W, a Small Wind Turbine 20 W, or 40 W during a thunderstorm, a Large Wind Turbine twice as much as a small one, a running [Portable Reactor](blocks.md#portable-reactor) 1000 W, and a Solar Panel 40 W while the sun shines on it. A Power Bank adds the 100 W that it can supply, unless it is empty. A Creative Power Source is unlimited. A [Redstone Converter](blocks.md#redstone-converter) that turns redstone into electricity supplies 0 W, so its power can switch a gate but not run a lamp.
- The **load** is what the appliances in front of its outlets use together. A Lamp or a [Floor Lamp](blocks.md#floor-lamp) uses 10 W. It counts whether it shines or not, and only once per circuit, even if several outlets of it face the lamp. A lamp between outlets of two circuits counts in both. An [Exterior Wall Lamp](blocks.md#exterior-wall-lamp) a [Recessed Light](blocks.md#recessed-light) and a [UV Light](blocks.md#uv-light) use 10 W too, but take them directly from a block next to them. An [Electric Fireplace](blocks.md#electric-fireplace) does the same with 50 W, a [Chandelier](blocks.md#chandelier) with 10 W, a [Ceiling Fan](blocks.md#ceiling-fan) with 20 W, a [Doorbell](blocks.md#doorbell) with 5 W, a [Teleporter](blocks.md#teleporter) with 200 W and a [Variable Piston](blocks.md#variable-piston) with 50 W. A [Motion Sensor](blocks.md#motion-sensor) uses 1 W for each block of its range, on or off, and always from the circuit at its back.
- A light that is [dimmed](#11-dimmed-power) counts with fewer watts.
- A [machine](blocks.md#machines) counts while it has something to do, also if it waits because of an overload. Otherwise it would turn on and off all the time. It only counts at the outlets that it can be plugged into. The Charging Station is not plugged in and counts in the circuit of the block below it. It pauses during an overload, like everything at the outlets.
- What a Power Bank charges with is not part of the load, so a bank never overloads a circuit. The same is true of what an Energy Converter turns into FE.
- Wires, junctions, switches, Dimmer Switches, Automatic Timers, Daylight Sensors, Power Meters, boosters, logic gates, Redstone Converters and Redstone Relays use nothing.

If the load is bigger than the supply, the circuit is **overloaded**. All its outlets then turn off and show a red light, its Exterior Wall Lamps, UV Lights, Chandeliers and Electric Fireplaces go dark, its Ceiling Fans stop, its Teleporters do not take anybody anywhere, its Variable Pistons go back in, and its Motion Sensors do not detect anything. The wires keep their power, also behind an outlet, and the generators keep burning.

An example with one generator and eleven lamps:

```text
10 lamps:  load 100 W, supply 100 W    All lamps shine.
11 lamps:  load 110 W, supply 100 W    Overloaded. All eleven are dark.
```

![Ten lamps shining, and eleven dark lamps](images/overload.png)

There are three ways out:

- Remove a lamp.
- Connect a second generator or a charged Power Bank to the same circuit. The supply is 200 W then, but a bank only helps until it is empty. An outlet takes power on several sides, so the second line can end at an outlet that already has one.
- Split the circuit: give some of the outlets a line and a generator of their own.

A logic gate with an output joins the circuit at its back, where its supply comes from, with the circuit at its front. It adds no supply of its own. The circuits that its two signals come from stay separate. While the gate has no output, nothing is joined. A gate keeps its output for a moment after its supply is gone; the outlets behind it turn off right away then, and do not show an overload.

An appliance in a chunk that is not loaded does not count.

#### Stored power

The generators always go first. A Power Bank only takes what they have left over, and only gives what they are short of:

- **Surplus**: if the generators of the circuit supply more than the load, the banks that are not full share the rest equally. Each of them takes 100 W at most. A bank only charges if the power of a generator can get to it, so one in front of a booster gets nothing from a generator behind it.
- **Shortage**: if the load is bigger than what the generators supply, the banks that are not empty share the difference equally. That is the whole load if there is no generator left.
- Banks do not charge each other, and a Redstone Converter does not charge them, because it supplies 0 W.
- In an overloaded circuit, nothing runs. So nothing is taken out of a bank or stored in it either.

```text
Generator 100 W, lamps 30 W, two banks:     Each bank charges with 35 W.
Generator 20 W, lamps 50 W, two banks:      Each bank gives 15 W.
No generator, lamps 50 W, one bank:         The bank gives 50 W.
```

An Energy Converter that turns watts into FE counts as a bank that only charges, and one that turns FE into watts as a bank that only supplies. Both do so with 1000 W at most.

This is the same without the setting `enablePowerLimits`, except that nothing is ever overloaded.

These settings are in the same file as the range (rule 7):

| Setting | Default | |
|---|---|---|
| `enablePowerLimits` | `true` | With `false`, circuits are never overloaded |
| `coalGeneratorSupply` | 100 | What a burning Coal Generator supplies, in watts |
| `smallWindTurbineSupply` | 20 | What a Small Wind Turbine supplies, in watts. Twice as much during a thunderstorm |
| `largeWindTurbineSupply` | 40 | What a Large Wind Turbine supplies, in watts. Twice as much during a thunderstorm |
| `portableReactorSupply` | 1000 | What a running Portable Reactor supplies, in watts |
| `solarPanelSupply` | 40 | What a Solar Panel supplies while the sun shines on it, in watts |
| `powerBankSupply` | 100 | What a Power Bank supplies at most, and also the most that it charges with, in watts |
| `powerBankCapacity` | 1000 | How much a Power Bank stores, in watt-minutes. 1000 are 100 W for 10 minutes |
| `energyConverterLimit` | 1000 | What an Energy Converter converts at most, in either direction, in watts |
| `fePerWatt` | 1 | How much FE, the energy of other mods, one watt is worth in each game tick |
| `lampLoad` | 10 | What a Lamp or a Floor Lamp uses, in watts |
| `washingMachineLoad` | 50 | What a Washing Machine uses while it washes, in watts |
| `microwaveLoad` | 50 | What a Microwave Oven uses while it cooks, in watts |
| `chargingStationLoad` | 10 | What a Charging Station uses while it charges a tool or a robot, in watts |
| `recessedLightLoad` | 10 | What a Recessed Light uses, in watts |
| `uvLightLoad` | 10 | What a UV Light uses, in watts |
| `exteriorWallLampLoad` | 10 | What an Exterior Wall Lamp uses, in watts |
| `vintageTvLoad` | 30 | What a Vintage TV uses while it is on, in watts |
| `vcrLoad` | 15 | What a VCR uses while there is a tape in it, in watts |
| `vintageRadioLoad` | 20 | What a Vintage Radio uses while it is on, in watts |
| `computerLoad` | 40 | What a Computer uses while it is on, in watts |
| `printerLoad` | 20 | What a Printer uses while it prints, in watts |
| `electricFireplaceLoad` | 50 | What an Electric Fireplace uses, in watts |
| `ceilingFanLoad` | 20 | What a Ceiling Fan uses, in watts |
| `chandelierLoad` | 10 | What a Chandelier uses, in watts |
| `doorbellLoad` | 5 | What a Doorbell uses, whether it rings or not, in watts |
| `teleporterLoad` | 200 | What a Teleporter uses, whether somebody travels or not, in watts |
| `motionSensorLoadPerBlock` | 1 | What a Motion Sensor uses for each block of its range, in watts |
| `variablePistonLoad` | 50 | What a Variable Piston uses, whether it moves or not, in watts |

The watts of the lights, the Electric Fireplace and the Ceiling Fan are for full power.

### 10. Power flow

A [Power Meter](blocks.md#power-meter) shows how many watts flow through it. The appliances of its circuit decide that:

- Each appliance gets its watts from all generators that can reach it. The bigger the supply of a generator, the bigger its share. Next to an unlimited one, the others give nothing.
- A Power Bank that charges counts as an appliance here. One that supplies power counts as a generator, but only with the watts that it gives at the moment.
- The power of each generator takes the **shortest way** to the appliance. If there are several shortest ways, they share it.
- An appliance in front of several outlets of the circuit takes the same from each of them.
- Power that would flow through the meter in opposite directions cancels out. The display does not show the direction.

With one generator and a single line, this is just the sum of everything behind the meter. `M` is a meter, and each outlet has an appliance with the given load in front of it:

```text
[generator] - [outlet 20 W] - M - [outlet 30 W]                     M shows 30 W.

[100 W] - [outlet 20 W] - M - [outlet 60 W] - [100 W]               Each generator gives 40 W. The left one needs 20 W
                                                                    on its own side, so M shows 20 W.
```

In an overloaded circuit, nothing flows. Without the setting `enablePowerLimits`, the flow is worked out in the same way, but there are no overloads.

### 11. Dimmed power

Power has a **level**: how much of the full power arrives at a node. It is 100 % at every emitting node, and only a [Dimmer Switch](blocks.md#dimmer-switch) lowers it.

- A dimmer that is set to 30 % passes on 30 % of the level that arrives. Dimmers in a row multiply.
- At 0 %, a dimmer does not conduct, like a switch that is off. At any other position, some power always arrives behind it.
- If power arrives in several ways, the **highest** level counts. A way around the dimmer makes it useless, and so does a second generator behind it.
- The level never goes up on the way. A booster restarts the range, but not the level.
- A Power Bank sends out full power until it is empty, like a generator, also if it was charged behind a dimmer. So put the dimmer between the bank and the lights. An empty bank passes on the level that arrives.
- A logic gate or a Redstone Relay passes on the level of its supply. The level of a signal makes no difference.

```text
[generator] - [dimmer 50 %] - [dimmer 50 %] - [outlet]     The outlet has 25 %.

[generator] - + - [dimmer 50 %] - + - [outlet]             The outlet has 100 %, because of the way around the dimmer.
              |                   |
              + - - - - - - - - - +
```

Lights, Electric Fireplaces and Ceiling Fans are the only blocks that use the level. They get it in steps of 10 %, rounded up, and use their watts multiplied by the level, rounded up too. The dimmer itself uses nothing. Everything else needs its full watts at every level, and works as usual.

A dimmer does not split a circuit: supply and load are added up on both sides of it. It also does not change the way that the power takes (rule 10).

### 12. Not part of these rules

Wires and Power Banks do not lose any power, and a generator burns its fuel at the same speed no matter how big the load is. Other mods use a different system, FE, where blocks store an amount of energy and pass it on. Only an [Energy Converter](blocks.md#energy-converter) connects the two.

## The code

| Class | What it is for |
|---|---|
| `Face` | One side of a block. Sets of faces are an `int` with one bit per face: `Face.mask(...)`, `Face.allExcept(...)`, `Face.ALL` |
| `PackedPos` | Block positions packed into a `long`, in the same layout as Minecraft's `BlockPos.asLong()` |
| `NodeDescriptor` | What a node does. Create it with `emitter`, `conductor`, `dimmer`, `booster`, `receiver`, `consumer`, `outlet` or `storage` |
| `FaceSetting`, `FaceWiring` | What a player can choose for a face with the Config Tool, and the choices for the six faces of a block |
| `PowerLevel` | Calculates with the level of dimmed power (rule 11) |
| `NodeLookup` | Tells the evaluator which node is at a position, and whether that position is loaded |
| `PowerEvaluator` | `evaluate(lookup, emitters, maxRange, loads, meters)` works out the network |
| `LoadLookup` | Tells the evaluator what the emitters supply, what a storage can take in and which appliances are at a receiver |
| `FlowTracer` | Works out the power flow (rule 10). It only runs if there are meters |
| `FlowGraph` | Makes the circuits smaller for the `FlowTracer`, without changing what the meters show |
| `Circuit` | Supply and load of a circuit, and `isOverloaded()` |
| `Evaluation` | The result: `isEnergized(pos)`, `hops(pos)`, `level(pos)`, `poweredInputs(pos)`, `energized()`, `withPoweredInputs()`, `unloadedFrontier()`, `circuit(pos)`, `flow(pos)` and `storedWatts(pos)` |

The time an evaluation takes grows with the number of nodes that power reaches, not with the size of the world. 50,000 nodes take around 10 to 35 milliseconds. A Power Meter adds little to that: a circuit with 5,000 wires, 200 generators and a meter takes around 2 milliseconds. Only if the meter is part of a loop, the time also grows with the number of generators: 500 of them in a loop of 4,000 wires take around 10 to 20 milliseconds.

### In the Minecraft world

These classes are in the package `power`, next to `power.core`:

| Class | What it is for |
|---|---|
| `PowerNode` | Interface for every block in the network. `describeNode(state)` returns its `NodeDescriptor`, and `PowerNode.at(level, pos)` the one of a placed block with the choices of the player |
| `FaceWirings` | What players have chosen with the Config Tool for the blocks of a chunk. It is saved with the chunk |
| `PowerListener` | A `PowerNode` that is told when its powered inputs or the level of its power change, or when its circuit becomes overloaded or is no longer. A Power Meter is also told when its flow changes |
| `Appliance` | Interface for blocks that use power from an outlet, such as the lamp. `load(state, settings)` returns the watts, and `plugsInto(state, side)` whether an outlet on that side counts, if its front faces the block |
| `PowerSettings` | The settings that a network is worked out with |
| `PowerNodeBlockEntity` | Tells the network where a block is that emits or listens. Wires do not have one |
| `PowerNetwork` | The network of one dimension. `PowerNetwork.get(level)` has the queries `isEnergized(pos)`, `poweredInputs(pos)`, `poweredOutputs(pos)`, `powerLevel(pos)`, `hops(pos)`, `circuit(pos)`, `flow(pos)`, `storedWatts(pos)`, `canSupplyAppliances(pos)` and `isOverloaded(pos)`, and `markDirty()` |
| `Faces` | Converts between `Direction` and `Face` |

At the end of a tick, a `PowerNetwork` that was marked dirty is worked out again from the loaded emitters. Then every listener whose powered inputs are different from last time is told once, and so is every listener whose power level is different, or whose circuit has become overloaded or is no longer. If it changes its block, that is worked out in the next tick. Nothing is saved: after loading a world, everything is worked out again from the blocks. Only a Power Bank and an Energy Converter save something, which is the power or the FE in them.

A chunk that loads or unloads marks the network dirty only if power reached it, or would have.

## Finding out why something has no power

Wires do not show whether they have power. As an operator you can use:

- `/electricitypower probe <pos>` shows whether the block at a position is energized, its inputs and outputs, the level of its power, and the supply and load of its circuit. For a Power Meter, it also shows the flow, and for a Power Bank or an Energy Converter the watts that it takes in. A negative number means that it supplies them.
- `/electricitypower network` shows the totals of the dimension you are in and how long it took to work them out.

## How to add a new kind of block to the network

1. Decide what the block does and pick the matching `NodeDescriptor`:

   | The block... | Descriptor |
   |---|---|
   | makes power | `NodeDescriptor.emitter(outputs)`, and `idleEmitter(outputs)` while it is off |
   | passes power on | `NodeDescriptor.conductor(inputs, outputs)`; with the same faces for both, power flows both ways |
   | passes a part of the power on | `NodeDescriptor.dimmer(faces, percent)` |
   | passes power on and restarts the range | `NodeDescriptor.booster(inputs, outputs)` |
   | stores power and passes it on | `NodeDescriptor.storage(sides, hasPower)` |
   | only uses power | `NodeDescriptor.receiver(inputs)` |
   | uses power and passes it on | `NodeDescriptor.consumer(inputs, outputs)` |

2. Extend `PowerNodeBlock`, which implements `PowerNode`, and return the descriptor from `describeNode(state)`. It may only depend on the block state; what players change with the Config Tool is added afterwards. If the block is a full cube, override `faceOptions(state, side)` as well, so that the Config Tool works on it, and `front(state)` if it has a front. Create the descriptors once, for example in a map with one entry for each `facing`, because this method is called often. `Faces.mask(...)` and `Faces.allExcept(...)` build the sets of faces.

3. If the block only passes power on, you are done. `StraightWiringBlock` is an example.

4. If the block emits power or reacts to it, it needs a block entity, so implement `EntityBlock`:

   - If there is nothing else to store, return a `PowerNodeBlockEntity` and add the block to `ModBlocks.withPowerNodeBlockEntity()`. `CreativePowerSourceBlock` is an example.
   - Otherwise extend `PowerNodeBlockEntity` and register a block entity type of its own in `ModBlockEntityTypes`. `CoalGeneratorBlock` is an example.

5. If the block reacts to power, implement `PowerListener` too. `onPowerChanged` gets the faces that power arrives at. It is called when they or the power level change, when the circuit becomes overloaded or is no longer, and once after the block was placed or loaded, so set the state of your block from what you are given and do not count calls. `TestListenerBlock` in the game tests is an example.

6. If the block emits power, override `supply(state, settings)` to say how many watts it adds. It may depend on the block state, as in `WindTurbineBlock`. Without that, it is unlimited. A block that takes the power it emits from another circuit, such as a logic gate, adds 0 and uses `NodeDescriptor.relay(inputs, supplyInputs, outputs)`. `RedstoneConverterBlock` also adds 0, but it is an emitter, because its input is redstone and not a circuit.

A block that stores power overrides `supply(state, settings)` with the most that it can give, and `intake(state, settings)` with the most that it can take in, or 0 if it is full. Both only depend on the block state. In every tick, its block entity asks `PowerNetwork.storedWatts(pos)` how many watts go in or out. `PowerBankBlock` and `PowerBankBlockEntity` are the example. `EnergyConverterBlock` is one that only takes in or only gives.

A block that uses power directly from a wire is a receiver. Override `load(state, settings)` to say how many watts it uses. A light extends `WiredLightBlock`, like `ExteriorWallLampBlock`, `RecessedLightBlock`, `UvLightBlock` and `ElectricFireplaceBlock`. If it hangs from the ceiling, it extends `CeilingBlock`, like `ChandelierBlock` and `CeilingFanBlock`. `DoorbellBlock`, `TeleporterBlock` and `VariablePistonBlock` are examples that are not lights, `MotionSensorBlock` is one that also passes power on, and `ChargingStationBlock` is another one. That one has a block entity with items, so instead of extending `PowerNodeBlockEntity`, that one calls `PowerNetwork.track` and `untrack` itself.

A block that uses power from an outlet is not part of the network. It implements `Appliance`, and the outlet that faces it notices when it is placed or removed. `LampBlock` is an example. For an appliance that holds items and has a dialog, extend `FacingMachineBlock`, `MachineBlockEntity`, `MachineMenu` and `MachineScreen`. `MicrowaveBlock` is an example. `VintageTvBlock` and `ComputerBlock` extend `FacingMachineBlock` too, but have no items. `VcrBlock` holds one item, but has no dialog.

A light that can be dimmed also implements `DimmableLight` and has its properties `lit` and `power`. It then uses fewer watts behind a dimmer without any more code. A light that is a receiver extends `WiredLightBlock`, which reads the level from `PowerNetwork.powerLevel(pos)` in `onPowerChanged`. A lamp at an outlet extends `LampBlock`, which the outlet tells about a new level. `FloorLampBlock` is an example with two halves.

You do not have to tell the network about changes: it notices when one of these blocks is placed, removed or changes its state. Commands and structure blocks in `strict` mode are the exception, because they skip all reactions to a change.

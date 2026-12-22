# The power network

This page describes how the mod decides which blocks have power. Every block that has to do with electricity relies on these rules. If the code and this page disagree, one of them has a bug.

The rules are implemented in the package `power.core`. It is plain Java without any Minecraft classes, so it can be tested in a few seconds with `./gradlew test`.

## The rules

### 1. Nodes

Every electric block is a **node**. A node has a set of **input faces**, where power can get in, and a set of **output faces**, where power leaves. A face can be both. There are three switches on top of that:

- **emitting**: the node pushes power out of its outputs no matter what it receives. A burning generator does this.
- **conducting**: when power arrives at any input, it leaves through all outputs. A wire does this.
- **boosting**: the node restarts the range counter (rule 7). Only a conducting node can boost.

A node with inputs that neither emits nor conducts is a **receiver**, such as an outlet.

### 2. Connections have a direction

Power flows from block A into the block B next to it only if

- the side of A that touches B is an output of A,
- the side of B that touches A is an input of B, and
- both blocks are in loaded chunks.

Two outputs that touch are not connected, and neither are two inputs. Power never flows backwards.

In these pictures, a wire `>` takes power in on its left side and lets it out on its right side.

```text
[generator] > > > [outlet]      The outlet has power.

[generator] > < > [outlet]      The second wire faces the wrong way: its output
                                touches the output of the first wire. The line
                                is dead from there on.
```

### 3. Energized nodes and powered inputs

A node is **energized** if it is emitting, or if it is conducting and an energized node is connected into it.

Every node also knows its **powered inputs**: the input faces that an energized node is connected into. A receiver only has powered inputs. It is never energized, because it does not pass power on.

### 4. The network has no memory

Power is worked out from scratch every time, starting at the emitting nodes. A node is energized only if you can follow connections from an emitting node to it, and every node on the way is energized and within range.

```text
> > v
^   v       A ring of wires without a generator is dead,
^ < <       even if it had power a moment ago.
```

This also holds if there is a booster in the ring: nodes that only feed each other are dead. If several emitting nodes reach the same wire, it stays energized until the last one is gone.

### 5. Chunks that are not loaded

Working out the network never loads a chunk. Nothing connects into a block that is not loaded, so the line ends there. The result lists the places where this happened (the **unloaded frontier**), so that the network can be worked out again when those chunks load.

### 6. The order does not matter

The result is always the same for the same blocks, no matter in which order they were placed or loaded.

### 7. Range

Every energized node has a **hop count**. It is 0 for an emitting node and for a booster. For every other node it is one more than the smallest hop count among the nodes that feed it.

```text
[generator] >  >  >  [booster] >  >
     0      1  2  3      0     1  2
```

If there is a maximum range, a conducting node that would need a higher count is not energized. Two details:

- A booster can be placed directly behind the last wire in range, because its own count is always 0.
- A receiver has power whenever an energized node is connected into it. It does not count as a hop.

In the game, the maximum range is 64: power crosses 64 wires, and the 65th has none. This is the setting `maxWireRange` in the file `electricitypower-synced.toml` in the `config` folder, which can also be changed in the list of mods with **Config**. A maximum range of 0 means that power travels any distance. A change takes effect right away.

### 8. Timing

The network of a dimension is worked out at most once per game tick, at the end of the tick, and only if something changed.

A block can decide what it emits depending on its own powered inputs. Logic gates work like that. Such a block may change its output only in a **later tick**, never while the network is being worked out. That is why a gate connected to itself blinks instead of freezing the game.

### 9. Not part of these rules

There are no amounts of power here: a node has power or it does not. The mod also does not exchange power with other mods.

## The code

| Class | What it is for |
|---|---|
| `Face` | One side of a block. Sets of faces are an `int` with one bit per face: `Face.mask(...)`, `Face.allExcept(...)`, `Face.ALL` |
| `PackedPos` | Block positions packed into a `long`, in the same layout as Minecraft's `BlockPos.asLong()` |
| `NodeDescriptor` | What a node does. Create it with `emitter`, `conductor`, `booster` or `receiver` |
| `NodeLookup` | Tells the evaluator which node is at a position, and whether that position is loaded |
| `PowerEvaluator` | `evaluate(lookup, emitters, maxRange)` works out the network |
| `Evaluation` | The result: `isEnergized(pos)`, `hops(pos)`, `poweredInputs(pos)`, `energized()`, `withPoweredInputs()` and `unloadedFrontier()` |

The time an evaluation takes grows with the number of nodes that power reaches, not with the size of the world. 50,000 nodes take around 10 to 25 milliseconds.

### In the Minecraft world

These classes are in the package `power`, next to `power.core`:

| Class | What it is for |
|---|---|
| `PowerNode` | Interface for every block in the network. `describeNode(state)` returns its `NodeDescriptor` |
| `PowerListener` | A `PowerNode` that is told when its powered inputs change |
| `PowerNodeBlockEntity` | Tells the network where a block is that emits or listens. Wires do not have one |
| `PowerNetwork` | The network of one dimension. `PowerNetwork.get(level)` has the queries `isEnergized(pos)`, `poweredInputs(pos)` and `hops(pos)`, and `markDirty()` |
| `Faces` | Converts between `Direction` and `Face` |

At the end of a tick, a `PowerNetwork` that was marked dirty is worked out again from the loaded emitters. Then every listener whose powered inputs are different from last time is told once. If it changes its block, that is worked out in the next tick. Nothing is saved: after loading a world, everything is worked out again from the blocks.

A chunk that loads or unloads marks the network dirty only if power reached it, or would have.

## Finding out why something has no power

Wires do not show whether they have power. As an operator you can use:

- `/electricitypower probe <pos>` shows whether the block at a position is energized, and its inputs and outputs.
- `/electricitypower network` shows the totals of the dimension you are in and how long it took to work them out.

## How to add a new kind of block to the network

1. Decide what the block does and pick the matching `NodeDescriptor`:

   | The block... | Descriptor |
   |---|---|
   | makes power | `NodeDescriptor.emitter(outputs)`, and `idleEmitter(outputs)` while it is off |
   | passes power on | `NodeDescriptor.conductor(inputs, outputs)` |
   | passes power on and restarts the range | `NodeDescriptor.booster(inputs, outputs)` |
   | only uses power | `NodeDescriptor.receiver(inputs)` |

2. Extend `PowerNodeBlock`, which implements `PowerNode`, and return the descriptor from `describeNode(state)`. It may only depend on the block state. Create the descriptors once, for example in a map with one entry for each `facing`, because this method is called often. `Faces.mask(...)` and `Faces.allExcept(...)` build the sets of faces.

3. If the block only passes power on, you are done. `StraightWiringBlock` is an example.

4. If the block emits power or reacts to it, it needs a block entity, so implement `EntityBlock`:

   - If there is nothing else to store, return a `PowerNodeBlockEntity` and add the block to `ModBlocks.withPowerNodeBlockEntity()`. `CreativePowerSourceBlock` is an example.
   - Otherwise extend `PowerNodeBlockEntity` and register a block entity type of its own in `ModBlockEntityTypes`. `CoalGeneratorBlock` is an example.

5. If the block reacts to power, implement `PowerListener` too. `onPowerChanged` gets the faces that power arrives at. It is called when they change, and once after the block was placed or loaded, so set the state of your block from what you are given and do not count calls. `TestListenerBlock` in the game tests is an example.

You do not have to tell the network about changes: it notices when one of these blocks is placed, removed or changes its state. Commands and structure blocks in `strict` mode are the exception, because they skip all reactions to a change.

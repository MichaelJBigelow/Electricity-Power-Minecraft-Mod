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

A maximum range of 0 means that power travels any distance.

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

## How to add a new kind of block to the network

1. Decide what the block does and pick the matching `NodeDescriptor`:

   | The block... | Descriptor |
   |---|---|
   | makes power | `NodeDescriptor.emitter(outputs)` |
   | passes power on | `NodeDescriptor.conductor(inputs, outputs)` |
   | passes power on and restarts the range | `NodeDescriptor.booster(inputs, outputs)` |
   | only uses power | `NodeDescriptor.receiver(inputs)` |

2. If the block can be turned or switched, it has one descriptor for each of its states. Create them once and reuse them.

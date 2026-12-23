package io.github.michaeljbigelow.electricitypower.power.core;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;

/** Sorts nodes into circuits and adds up what each circuit supplies and uses. Every node has a number here. */
final class CircuitBuilder {
    /** The position of each node, by its number. */
    private final LongArrayList positions = new LongArrayList();
    /**
     * For each node, another one of the same circuit, or itself. Following these leads to the one node that stands for
     * the whole circuit (a "union-find" structure).
     */
    private final IntArrayList parents = new IntArrayList();
    /** The totals of each circuit, by the number of the node that stands for it. */
    private final Int2ObjectMap<Totals> totals = new Int2ObjectOpenHashMap<>();

    private static final class Totals {
        long supply;
        /** The part of the supply that does not come from storages. */
        long generated;
        long load;
        boolean hasSource;
        /** How many storages supply power if it is needed, and how many take in what is left over. */
        int suppliers;
        int takers;
        /** What each appliance was counted with, because one can be next to several receivers of the circuit. */
        final Long2LongOpenHashMap appliances = new Long2LongOpenHashMap();
    }

    /** Adds a node, which is a circuit of its own at first. Returns its number. */
    int add(long pos) {
        int number = parents.size();
        positions.add(pos);
        parents.add(number);
        return number;
    }

    /** Puts two nodes, and everything that is connected to them, into the same circuit. */
    void connect(int number, int otherNumber) {
        int first = representative(number);
        int second = representative(otherNumber);
        if (first != second) {
            parents.set(Math.max(first, second), Math.min(first, second));
        }
    }

    private int representative(int number) {
        while (parents.getInt(number) != number) {
            // Skip one node, so that the way is shorter next time.
            parents.set(number, parents.getInt(parents.getInt(number)));
            number = parents.getInt(number);
        }
        return number;
    }

    // Call the methods below only after everything is connected.

    /** Adds what an emitting node supplies. {@code isSource} is false if it takes the power from its own circuit. */
    void addSupply(int number, long supply, boolean isSource) {
        Totals circuit = totalsOf(number);
        circuit.hasSource |= isSource;
        circuit.supply = add(circuit.supply, supply);
        circuit.generated = add(circuit.generated, supply);
    }

    private static long add(long supply, long more) {
        return more > Circuit.UNLIMITED - supply ? Circuit.UNLIMITED : supply + more;
    }

    /** Adds a storage that has power. It supplies as much as the generators of the circuit are short of. */
    void addSupplier(int number, long supply) {
        Totals circuit = totalsOf(number);
        circuit.hasSource = true;
        circuit.supply = add(circuit.supply, supply);
        circuit.suppliers++;
    }

    /** Adds a storage that is not full and that the power of a generator reaches. */
    void addTaker(int number) {
        totalsOf(number).takers++;
    }

    /** Adds what an appliance at a receiver uses. If it uses more at a different one, only the bigger number counts. */
    void addLoad(int number, long appliance, long load) {
        Totals circuit = totalsOf(number);
        long counted = circuit.appliances.get(appliance);
        if (load > counted) {
            circuit.appliances.put(appliance, load);
            circuit.load += load - counted;
        }
    }

    // The two methods below need the totals, so call them last. All storages share the watts equally.

    /** The watts that a {@linkplain #addSupplier supplying} storage adds, at most {@code supply}. */
    double drawnFrom(int number, long supply) {
        Totals circuit = totalsOf(number);
        return circuit.load <= circuit.generated ? 0 : Math.min(supply, (double) (circuit.load - circuit.generated) / circuit.suppliers);
    }

    /** The watts that are left over for a storage that {@linkplain #addTaker takes them in}, at most {@code intake}. */
    double leftOverFor(int number, long intake) {
        Totals circuit = totalsOf(number);
        return circuit.load >= circuit.generated ? 0 : Math.min(intake, (double) (circuit.generated - circuit.load) / circuit.takers);
    }

    /** Returns a number that is the same for all nodes of a circuit, and different for other circuits. */
    int circuitOf(int number) {
        return representative(number);
    }

    /** How many nodes there are. */
    int size() {
        return parents.size();
    }

    long position(int number) {
        return positions.getLong(number);
    }

    private Totals totalsOf(int number) {
        return totals.computeIfAbsent(representative(number), key -> new Totals());
    }

    /** Returns the circuit of each node. */
    Long2ObjectOpenHashMap<Circuit> build() {
        Circuit[] circuits = new Circuit[parents.size()];
        Long2ObjectOpenHashMap<Circuit> result = new Long2ObjectOpenHashMap<>(parents.size());
        for (int i = 0; i < parents.size(); i++) {
            int number = representative(i);
            if (circuits[number] == null) {
                Totals circuit = totals.get(number);
                circuits[number] = circuit == null
                        ? new Circuit(0, 0, false) : new Circuit(circuit.supply, circuit.load, circuit.hasSource);
            }
            result.put(positions.getLong(i), circuits[number]);
        }
        return result;
    }
}

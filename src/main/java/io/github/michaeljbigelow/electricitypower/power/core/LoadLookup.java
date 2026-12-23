package io.github.michaeljbigelow.electricitypower.power.core;

/** Tells the evaluator how much power the nodes supply and use, in watts. */
public interface LoadLookup {
    /**
     * What the emitting node at this position supplies: 0 or more, or {@link Circuit#UNLIMITED}. For a storage, this is the
     * most that it can supply.
     */
    long supply(long emitter);

    /** The most watts that the storage at this position can take in right now. 0 if it is full. */
    long intake(long storage);

    /**
     * Passes everything that gets its power from the receiver at this position to {@code appliances}. That can be the
     * receiver itself.
     *
     * @param level the {@link PowerLevel} of the power that arrives, because dimmed lamps use less
     */
    void findAppliances(long receiver, int level, ApplianceConsumer appliances);

    /** Takes the position of an appliance and the watts it uses. */
    @FunctionalInterface
    interface ApplianceConsumer {
        void accept(long pos, long load);
    }
}

package io.github.michaeljbigelow.electricitypower.power.core;

import org.jspecify.annotations.Nullable;

/** Tells the evaluator what is at each position. */
public interface NodeLookup {
    /** Whether the position can be looked at. Nothing connects into a position that is not loaded. */
    boolean isLoaded(long pos);

    /** Returns the node at a loaded position, or {@code null} if the block there is not part of the network. */
    @Nullable
    NodeDescriptor node(long pos);
}

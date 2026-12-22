package io.github.michaeljbigelow.electricitypower.power.core;

/**
 * What a group of connected nodes has and needs, in watts.
 *
 * @param supply what all emitting nodes of the circuit supply together, or {@link #UNLIMITED}
 * @param load what all appliances at the receivers of the circuit use together, whether they are on or not
 */
public record Circuit(long supply, long load) {
    /** The supply of a circuit that can never be overloaded. */
    public static final long UNLIMITED = Long.MAX_VALUE;

    public boolean isUnlimited() {
        return supply == UNLIMITED;
    }

    public boolean isOverloaded() {
        return load > supply;
    }
}

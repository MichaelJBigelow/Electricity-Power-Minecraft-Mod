package io.github.michaeljbigelow.electricitypower.power.core;

/**
 * What a group of connected nodes has and needs, in watts.
 *
 * @param supply what all emitting nodes of the circuit supply together, or {@link #UNLIMITED}
 * @param load what all appliances at the receivers of the circuit use together, whether they are on or not
 * @param hasSource whether a node of the circuit makes power. If not, its power only comes from relays that have lost
 *     their supply and are about to turn off
 */
public record Circuit(long supply, long load, boolean hasSource) {
    /** The supply of a circuit that can never be overloaded. */
    public static final long UNLIMITED = Long.MAX_VALUE;

    public boolean isUnlimited() {
        return supply == UNLIMITED;
    }

    /** Whether there is power, but not enough of it. */
    public boolean isOverloaded() {
        return hasSource && load > supply;
    }

    /** Whether the appliances get the power that they need. */
    public boolean isSufficient() {
        return hasSource && load <= supply;
    }
}

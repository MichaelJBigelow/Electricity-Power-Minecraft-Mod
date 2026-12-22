package io.github.michaeljbigelow.electricitypower.power;

/**
 * Implemented by every block that uses power from an outlet next to it, such as a lamp. Appliances are not part of the
 * network themselves. The outlet notices when one is placed or removed.
 */
public interface Appliance {
    /** The watts that the block uses. They count even while it is off, or an overloaded circuit would turn on and off. */
    int load(PowerSettings settings);
}

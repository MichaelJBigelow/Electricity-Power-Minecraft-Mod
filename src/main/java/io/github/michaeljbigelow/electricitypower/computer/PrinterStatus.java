package io.github.michaeljbigelow.electricitypower.computer;

import java.util.Locale;

/** What a Computer knows about the place for a Printer on one of its sides. */
public enum PrinterStatus {
    /** There is no Printer. */
    NONE,
    /** Can print right now. */
    READY,
    PRINTING,
    NO_PAPER,
    NO_POWER,
    /** Power arrives, but the circuit has too little of it. */
    OVERLOADED;

    private static final PrinterStatus[] VALUES = values();

    /** The dialog only gets numbers. */
    public static PrinterStatus byNumber(int number) {
        return number >= 0 && number < VALUES.length ? VALUES[number] : NONE;
    }

    public String nameKey() {
        return "container.electricitypower.computer.printer." + name().toLowerCase(Locale.ROOT);
    }
}

package io.github.michaeljbigelow.electricitypower.radio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RadioProgramTest {
    @Test
    void everyChannelHasItsOwnProgram() {
        assertEquals(10, RadioProgram.values().length);
        assertEquals(RadioProgram.NIGHT_HAWK_BLUES, RadioProgram.onChannel(1));
        assertEquals(RadioProgram.NIGHT_BEFORE_CHRISTMAS, RadioProgram.onChannel(4));
        assertEquals(RadioProgram.TURN_ON_YOUR_RADIO, RadioProgram.onChannel(10));
    }
}

package me.rexsystems.rexKoth.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeFormatTest {

    @Test
    void clock() {
        assertEquals("00:00", TimeFormat.clock(-5));
        assertEquals("01:15", TimeFormat.clock(75));
        assertEquals("1:02:05", TimeFormat.clock(3725));
    }

    @Test
    void words() {
        assertEquals("0s", TimeFormat.words(0));
        assertEquals("1m 15s", TimeFormat.words(75));
        assertEquals("1h", TimeFormat.words(3600));
        assertEquals("1d 1h 1m 1s", TimeFormat.words(90061));
    }
}

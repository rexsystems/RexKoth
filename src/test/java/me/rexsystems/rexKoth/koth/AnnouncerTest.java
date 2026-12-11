package me.rexsystems.rexKoth.koth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnnouncerTest {

    @Test
    void announcesEachMarkOnce() {
        Announcer announcer = new Announcer(List.of(60, 300, 10, 300));
        assertEquals(List.of(300L, 60L, 10L), announcer.marks());
        assertEquals(-1, announcer.due(400));
        assertEquals(300, announcer.due(300));
        assertEquals(-1, announcer.due(299));
        assertEquals(60, announcer.due(59));
        assertEquals(10, announcer.due(10));
        assertEquals(-1, announcer.due(3));
    }

    @Test
    void lateStartSaysOnlyTheClosestMissedMark() {
        Announcer announcer = new Announcer(List.of(300, 60, 10));
        assertEquals(60, announcer.due(45));
        assertEquals(-1, announcer.due(44));
        announcer.reset();
        assertEquals(300, announcer.due(200));
    }
}

package me.rexsystems.rexKoth.koth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KothZoneTest {

    @Test
    void sortsCornersAndIncludesBothEdges() {
        KothZone zone = KothZone.of("Castle", "world", 10, 70, -5, 0, 64, 5);
        assertEquals("castle", zone.name());
        assertEquals(0, zone.minX());
        assertEquals(10, zone.maxX());
        assertEquals(64, zone.minY());
        assertEquals(-5, zone.minZ());
        assertEquals(11L * 7 * 11, zone.volume());

        assertTrue(zone.contains("world", 0.0, 64.0, -5.0));
        assertTrue(zone.contains("world", 10.99, 70.5, 5.99));
        assertFalse(zone.contains("world", 11.0, 65, 0));
        assertFalse(zone.contains("world", -0.01, 65, 0));
        assertFalse(zone.contains("world", 5, 63.9, 0));
        assertFalse(zone.contains("world_nether", 5, 65, 0));
        assertFalse(zone.contains(null, 5, 65, 0));
    }

    @Test
    void captureTimeFallsBackToDefault() {
        KothZone zone = KothZone.of("hill", "world", 0, 0, 0, 1, 1, 1);
        assertEquals(180, zone.captureSeconds(180));
        assertEquals(60, zone.withCaptureSeconds(60).captureSeconds(180));
        assertEquals("hill", zone.displayName());
        assertEquals("<gold>Hill", zone.withDisplayName("<gold>Hill").displayName());
    }

    @Test
    void centerIsMiddleOfBlocks() {
        KothZone zone = KothZone.of("hill", "world", 0, 0, 0, 9, 3, 3);
        assertEquals(5.0, zone.centerX());
        assertEquals(2.0, zone.centerZ());
    }
}

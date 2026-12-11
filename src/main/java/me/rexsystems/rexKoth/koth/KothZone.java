package me.rexsystems.rexKoth.koth;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/**
 * A capture area between two block corners, both included. No Bukkit types, so it can be tested on its own.
 *
 * @param captureSeconds 0 means the default from config.yml
 * @param money          {@code null} means the default reward from config.yml
 * @param commands       {@code null} means the default reward commands from config.yml
 */
public record KothZone(
        String name,
        String displayName,
        String world,
        int minX,
        int minY,
        int minZ,
        int maxX,
        int maxY,
        int maxZ,
        int captureSeconds,
        BigDecimal money,
        List<String> commands
) {

    public KothZone {
        name = name.toLowerCase(Locale.ROOT);
        int lowX = Math.min(minX, maxX);
        int lowY = Math.min(minY, maxY);
        int lowZ = Math.min(minZ, maxZ);
        int highX = Math.max(minX, maxX);
        int highY = Math.max(minY, maxY);
        int highZ = Math.max(minZ, maxZ);
        minX = lowX;
        minY = lowY;
        minZ = lowZ;
        maxX = highX;
        maxY = highY;
        maxZ = highZ;
        captureSeconds = Math.max(0, captureSeconds);
        commands = commands == null ? null : List.copyOf(commands);
        if (displayName == null || displayName.isBlank()) {
            displayName = name;
        }
    }

    public static KothZone of(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        return new KothZone(name, null, world, x1, y1, z1, x2, y2, z2, 0, null, null);
    }

    /**
     * True when an entity standing at these coordinates is inside. Coordinates are exact, so a player at
     * x = 10.7 is in block 10.
     */
    public boolean contains(String worldName, double x, double y, double z) {
        if (worldName == null || !worldName.equals(world)) {
            return false;
        }
        return x >= minX && x < maxX + 1
                && y >= minY && y < maxY + 1
                && z >= minZ && z < maxZ + 1;
    }

    public double centerX() {
        return (minX + maxX + 1) / 2.0;
    }

    public double centerZ() {
        return (minZ + maxZ + 1) / 2.0;
    }

    public long volume() {
        return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
    }

    public int captureSeconds(int fallback) {
        return captureSeconds > 0 ? captureSeconds : Math.max(1, fallback);
    }

    public KothZone withCaptureSeconds(int seconds) {
        return new KothZone(name, displayName, world, minX, minY, minZ, maxX, maxY, maxZ, seconds, money, commands);
    }

    public KothZone withDisplayName(String value) {
        return new KothZone(name, value, world, minX, minY, minZ, maxX, maxY, maxZ, captureSeconds, money, commands);
    }

    public KothZone withArea(String newWorld, int x1, int y1, int z1, int x2, int y2, int z2) {
        return new KothZone(name, displayName, newWorld, x1, y1, z1, x2, y2, z2, captureSeconds, money, commands);
    }
}

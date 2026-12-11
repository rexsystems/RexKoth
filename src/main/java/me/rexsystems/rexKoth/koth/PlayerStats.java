package me.rexsystems.rexKoth.koth;

import java.util.UUID;

/**
 * Lifetime KOTH numbers for one player.
 */
public final class PlayerStats {

    private final UUID id;
    private volatile String name;
    private volatile int captures;
    private volatile long secondsCapping;
    private volatile int events;
    private volatile long lastCapture;

    public PlayerStats(UUID id, String name) {
        this.id = id;
        this.name = name == null ? "?" : name;
    }

    public synchronized void restore(int captures, long secondsCapping, int events, long lastCapture) {
        this.captures = Math.max(0, captures);
        this.secondsCapping = Math.max(0, secondsCapping);
        this.events = Math.max(0, events);
        this.lastCapture = Math.max(0, lastCapture);
    }

    public synchronized void addCapture(long when) {
        captures++;
        lastCapture = when;
    }

    public synchronized void addSecondsCapping(long seconds) {
        secondsCapping += Math.max(0, seconds);
    }

    public synchronized void addEvent() {
        events++;
    }

    public void name(String value) {
        if (value != null && !value.isBlank()) {
            this.name = value;
        }
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public int captures() {
        return captures;
    }

    public long secondsCapping() {
        return secondsCapping;
    }

    /**
     * Events the player stood in a hill during.
     */
    public int events() {
        return events;
    }

    public long lastCapture() {
        return lastCapture;
    }
}

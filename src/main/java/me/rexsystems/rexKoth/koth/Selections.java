package me.rexsystems.rexKoth.koth;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Corners picked with the wand or /koth pos1 and pos2, per admin. Kept until the server stops.
 */
public final class Selections {

    public record Corner(String world, int x, int y, int z) {
    }

    private final Map<UUID, Corner> first = new ConcurrentHashMap<>();
    private final Map<UUID, Corner> second = new ConcurrentHashMap<>();

    public void set(UUID player, int index, Corner corner) {
        (index == 1 ? first : second).put(player, corner);
    }

    public Corner first(UUID player) {
        return first.get(player);
    }

    public Corner second(UUID player) {
        return second.get(player);
    }

    public void clear(UUID player) {
        first.remove(player);
        second.remove(player);
    }
}

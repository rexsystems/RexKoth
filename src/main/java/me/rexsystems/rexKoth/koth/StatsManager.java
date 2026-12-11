package me.rexsystems.rexKoth.koth;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds every player's stats in memory. Saving and loading is done by {@link StatsStore}.
 */
public final class StatsManager {

    private static final Comparator<PlayerStats> BY_CAPTURES = Comparator
            .comparingInt(PlayerStats::captures).reversed()
            .thenComparing(Comparator.comparingLong(PlayerStats::secondsCapping).reversed())
            .thenComparing(stats -> stats.name().toLowerCase(Locale.ROOT));

    private final Map<UUID, PlayerStats> stats = new ConcurrentHashMap<>();

    public void load(Collection<PlayerStats> values) {
        stats.clear();
        for (PlayerStats value : values) {
            stats.put(value.id(), value);
        }
    }

    public PlayerStats get(UUID id, String name) {
        PlayerStats value = stats.computeIfAbsent(id, key -> new PlayerStats(key, name));
        value.name(name);
        return value;
    }

    public PlayerStats getIfPresent(UUID id) {
        return id == null ? null : stats.get(id);
    }

    public PlayerStats byName(String name) {
        if (name == null) {
            return null;
        }
        for (PlayerStats value : stats.values()) {
            if (value.name().equalsIgnoreCase(name)) {
                return value;
            }
        }
        return null;
    }

    public Collection<PlayerStats> all() {
        return List.copyOf(stats.values());
    }

    /**
     * Players with at least one capture, most captures first.
     */
    public List<PlayerStats> top() {
        List<PlayerStats> sorted = new ArrayList<>();
        for (PlayerStats value : stats.values()) {
            if (value.captures() > 0) {
                sorted.add(value);
            }
        }
        sorted.sort(BY_CAPTURES);
        return sorted;
    }

    /**
     * 1 for the top player, 0 when the player has no captures.
     */
    public int rank(UUID id) {
        List<PlayerStats> sorted = top();
        for (int i = 0; i < sorted.size(); i++) {
            if (sorted.get(i).id().equals(id)) {
                return i + 1;
            }
        }
        return 0;
    }
}

package me.rexsystems.rexKoth.koth;

import net.kyori.adventure.bossbar.BossBar;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One running event. The capture state is only touched by the once-a-second tick. Player tasks read the volatile
 * copies below, so they never see the state halfway through an update.
 */
public final class ActiveKoth {

    private final KothZone zone;
    private final CaptureState state;
    private final long startedAt;
    private final long endsAt;
    private final BossBar bossBar;
    private final Set<UUID> inside = ConcurrentHashMap.newKeySet();
    private final Set<UUID> participants = ConcurrentHashMap.newKeySet();

    private volatile CaptureState.Type lastType = CaptureState.Type.IDLE;
    private volatile UUID capperId;
    private volatile String capperName;
    private volatile boolean contested;
    private volatile int secondsLeft;
    private volatile float fraction;

    ActiveKoth(KothZone zone, CaptureState state, long startedAt, long endsAt, BossBar bossBar) {
        this.zone = zone;
        this.state = state;
        this.startedAt = startedAt;
        this.endsAt = endsAt;
        this.bossBar = bossBar;
        this.secondsLeft = state.captureSeconds();
    }

    CaptureState state() {
        return state;
    }

    Set<UUID> inside() {
        return inside;
    }

    Set<UUID> participants() {
        return participants;
    }

    void snapshot(CaptureState.Type type, String name) {
        this.lastType = type;
        this.capperId = state.capper();
        this.capperName = state.capper() == null ? null : name;
        this.contested = type == CaptureState.Type.CONTESTED;
        this.secondsLeft = state.secondsLeft();
        this.fraction = state.fraction();
    }

    public KothZone zone() {
        return zone;
    }

    public long startedAt() {
        return startedAt;
    }

    /**
     * Epoch millis when the event ends with no winner, or 0 for no limit.
     */
    public long endsAt() {
        return endsAt;
    }

    public BossBar bossBar() {
        return bossBar;
    }

    public CaptureState.Type lastType() {
        return lastType;
    }

    public UUID capperId() {
        return capperId;
    }

    public String capperName() {
        return capperName;
    }

    public boolean contested() {
        return contested;
    }

    public int secondsLeft() {
        return secondsLeft;
    }

    public int captureSeconds() {
        return state.captureSeconds();
    }

    public float fraction() {
        return fraction;
    }

    public long eventSecondsLeft(long now) {
        if (endsAt <= 0) {
            return -1;
        }
        return Math.max(0, (endsAt - now + 999) / 1000);
    }

    public boolean isInside(UUID id) {
        return inside.contains(id);
    }
}

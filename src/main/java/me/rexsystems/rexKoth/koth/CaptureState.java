package me.rexsystems.rexKoth.koth;

import java.util.Collection;
import java.util.UUID;

/**
 * Who is capturing a hill and for how long. {@link #tick(Collection)} is called once a second with the players
 * standing in the zone. One player alone gains a second. Two or more players pause the capture.
 */
public final class CaptureState {

    public enum Type {
        /** Nobody in the zone and nobody was capturing. */
        IDLE,
        /** A player started capturing. */
        STARTED,
        /** The capper gained a second. */
        PROGRESS,
        /** More than one player is in the zone. */
        CONTESTED,
        /** The capper left the zone, or was pushed out of the lead while contested. */
        LOST,
        /** The capper held the zone long enough. */
        CAPTURED
    }

    /**
     * @param capper   who is capturing after this tick, or {@code null}
     * @param previous who was capturing before this tick, or {@code null}
     */
    public record Update(Type type, UUID capper, UUID previous) {
    }

    private final int captureSeconds;
    private final boolean resetOnLeave;
    private UUID capper;
    private UUID lastCapper;
    private int progress;
    private boolean captured;

    public CaptureState(int captureSeconds, boolean resetOnLeave) {
        this.captureSeconds = Math.max(1, captureSeconds);
        this.resetOnLeave = resetOnLeave;
    }

    public Update tick(Collection<UUID> inside) {
        UUID before = capper;
        if (captured) {
            return new Update(Type.CAPTURED, capper, before);
        }
        if (inside == null || inside.isEmpty()) {
            if (capper == null) {
                return new Update(Type.IDLE, null, null);
            }
            lose();
            return new Update(Type.LOST, null, before);
        }
        if (inside.size() > 1) {
            if (capper != null && !inside.contains(capper)) {
                lose();
                return new Update(Type.LOST, null, before);
            }
            return new Update(Type.CONTESTED, capper, before);
        }

        UUID alone = inside.iterator().next();
        if (alone.equals(capper)) {
            progress++;
        } else {
            if (capper != null || !alone.equals(lastCapper) || resetOnLeave) {
                progress = 0;
            }
            capper = alone;
            lastCapper = alone;
            progress++;
            if (progress >= captureSeconds) {
                captured = true;
                return new Update(Type.CAPTURED, capper, before);
            }
            return new Update(Type.STARTED, capper, before);
        }
        if (progress >= captureSeconds) {
            captured = true;
            return new Update(Type.CAPTURED, capper, before);
        }
        return new Update(Type.PROGRESS, capper, before);
    }

    private void lose() {
        capper = null;
        if (resetOnLeave) {
            progress = 0;
            lastCapper = null;
        }
    }

    public UUID capper() {
        return capper;
    }

    public int progress() {
        return progress;
    }

    public int captureSeconds() {
        return captureSeconds;
    }

    /**
     * Seconds the current capper still needs, or the full time when nobody is capturing.
     */
    public int secondsLeft() {
        if (capper == null) {
            return captureSeconds;
        }
        return Math.max(0, captureSeconds - progress);
    }

    /**
     * 0.0 to 1.0, for the boss bar.
     */
    public float fraction() {
        if (capper == null) {
            return 0f;
        }
        return Math.min(1f, Math.max(0f, progress / (float) captureSeconds));
    }

    public boolean captured() {
        return captured;
    }
}

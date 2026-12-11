package me.rexsystems.rexKoth.koth;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Decides when to say "KOTH starts in 5 minutes". Each mark is said once per event, and a server that lagged past
 * a mark says only the closest one it missed.
 */
public final class Announcer {

    private final List<Long> marks;
    private final Set<Long> done = new HashSet<>();

    public Announcer(Collection<? extends Number> secondsBefore) {
        List<Long> sorted = new ArrayList<>();
        if (secondsBefore != null) {
            for (Number number : secondsBefore) {
                if (number != null && number.longValue() > 0 && !sorted.contains(number.longValue())) {
                    sorted.add(number.longValue());
                }
            }
        }
        sorted.sort(Comparator.reverseOrder());
        this.marks = List.copyOf(sorted);
    }

    /**
     * @return the mark to announce now, or -1 when there is nothing to say.
     */
    public long due(long secondsUntil) {
        long found = -1;
        for (long mark : marks) {
            if (secondsUntil <= mark && !done.contains(mark)) {
                found = mark;
            }
        }
        if (found < 0) {
            return -1;
        }
        for (long mark : marks) {
            if (mark >= found) {
                done.add(mark);
            }
        }
        return found;
    }

    public void reset() {
        done.clear();
    }

    public List<Long> marks() {
        return marks;
    }
}

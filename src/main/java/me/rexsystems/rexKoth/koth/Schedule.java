package me.rexsystems.rexKoth.koth;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Event times from config.yml. Each entry names a zone (or "random"), the days it runs and the times of day.
 */
public final class Schedule {

    public static final String RANDOM = "random";

    public record Entry(String zone, Set<DayOfWeek> days, List<LocalTime> times, int durationMinutes) {

        public Entry {
            zone = zone == null ? RANDOM : zone.toLowerCase(Locale.ROOT);
            days = days == null || days.isEmpty() ? EnumSet.allOf(DayOfWeek.class) : EnumSet.copyOf(days);
            times = List.copyOf(times);
            durationMinutes = Math.max(0, durationMinutes);
        }
    }

    public record Occurrence(Entry entry, ZonedDateTime when) {
    }

    private final List<Entry> entries;

    public Schedule(List<Entry> entries) {
        this.entries = List.copyOf(entries);
    }

    public List<Entry> entries() {
        return entries;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /**
     * The first event strictly after {@code now}, or {@code null} when nothing is scheduled.
     */
    public Occurrence next(ZonedDateTime now) {
        Occurrence best = null;
        LocalDate today = now.toLocalDate();
        for (int offset = 0; offset <= 7; offset++) {
            LocalDate date = today.plusDays(offset);
            for (Entry entry : entries) {
                if (!entry.days().contains(date.getDayOfWeek())) {
                    continue;
                }
                for (LocalTime time : entry.times()) {
                    ZonedDateTime when = ZonedDateTime.of(date, time, now.getZone());
                    if (!when.isAfter(now)) {
                        continue;
                    }
                    if (best == null || when.isBefore(best.when())) {
                        best = new Occurrence(entry, when);
                    }
                }
            }
            if (best != null) {
                return best;
            }
        }
        return null;
    }

    /**
     * Reads "daily", "weekdays", "weekends", or day names like "monday" / "mon".
     */
    public static Set<DayOfWeek> parseDays(Collection<String> raw) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        if (raw == null) {
            return days;
        }
        for (String value : raw) {
            if (value == null) {
                continue;
            }
            String key = value.trim().toLowerCase(Locale.ROOT);
            switch (key) {
                case "daily", "everyday", "every-day", "all", "*" -> days.addAll(EnumSet.allOf(DayOfWeek.class));
                case "weekdays" -> days.addAll(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
                case "weekends", "weekend" -> days.addAll(EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));
                default -> {
                    DayOfWeek day = parseDay(key);
                    if (day != null) {
                        days.add(day);
                    }
                }
            }
        }
        return days;
    }

    private static DayOfWeek parseDay(String key) {
        for (DayOfWeek day : DayOfWeek.values()) {
            String full = day.name().toLowerCase(Locale.ROOT);
            if (full.equals(key) || (key.length() >= 3 && full.startsWith(key))) {
                return day;
            }
        }
        return null;
    }

    /**
     * Reads "18:00" or "9:30". Bad values are skipped.
     */
    public static List<LocalTime> parseTimes(Collection<String> raw) {
        List<LocalTime> times = new ArrayList<>();
        if (raw == null) {
            return times;
        }
        for (String value : raw) {
            LocalTime time = parseTime(value);
            if (time != null && !times.contains(time)) {
                times.add(time);
            }
        }
        return times;
    }

    public static LocalTime parseTime(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() == 4 && trimmed.charAt(1) == ':') {
            trimmed = "0" + trimmed;
        }
        try {
            return LocalTime.parse(trimmed);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }
}

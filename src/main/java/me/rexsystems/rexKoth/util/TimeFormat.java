package me.rexsystems.rexKoth.util;

/**
 * Turns seconds into text for messages, boss bars and placeholders.
 */
public final class TimeFormat {

    private TimeFormat() {
    }

    /**
     * 75 -> "01:15", 3725 -> "1:02:05".
     */
    public static String clock(long seconds) {
        long value = Math.max(0, seconds);
        long hours = value / 3600;
        long minutes = (value % 3600) / 60;
        long secs = value % 60;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, secs);
        }
        return String.format("%02d:%02d", minutes, secs);
    }

    /**
     * 75 -> "1m 15s", 3600 -> "1h", 90061 -> "1d 1h 1m 1s".
     */
    public static String words(long seconds) {
        long value = Math.max(0, seconds);
        if (value == 0) {
            return "0s";
        }
        long days = value / 86400;
        long hours = (value % 86400) / 3600;
        long minutes = (value % 3600) / 60;
        long secs = value % 60;
        StringBuilder out = new StringBuilder();
        append(out, days, "d");
        append(out, hours, "h");
        append(out, minutes, "m");
        append(out, secs, "s");
        return out.toString();
    }

    private static void append(StringBuilder out, long value, String unit) {
        if (value <= 0) {
            return;
        }
        if (!out.isEmpty()) {
            out.append(' ');
        }
        out.append(value).append(unit);
    }
}

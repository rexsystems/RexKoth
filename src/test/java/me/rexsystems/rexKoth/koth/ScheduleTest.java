package me.rexsystems.rexKoth.koth;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduleTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");

    @Test
    void picksTheNextTimeToday() {
        Schedule schedule = new Schedule(List.of(new Schedule.Entry("castle",
                Schedule.parseDays(List.of("daily")), Schedule.parseTimes(List.of("18:00", "9:30")), 0)));
        // 2026-12-11 is a Friday
        ZonedDateTime now = ZonedDateTime.of(2026, 12, 11, 12, 0, 0, 0, ZONE);
        Schedule.Occurrence next = schedule.next(now);
        assertEquals(ZonedDateTime.of(2026, 12, 11, 18, 0, 0, 0, ZONE), next.when());
        assertEquals("castle", next.entry().zone());
    }

    @Test
    void rollsToTomorrowAndSkipsExactNow() {
        Schedule schedule = new Schedule(List.of(new Schedule.Entry("castle",
                Set.of(), Schedule.parseTimes(List.of("18:00")), 0)));
        ZonedDateTime now = ZonedDateTime.of(2026, 12, 11, 18, 0, 0, 0, ZONE);
        assertEquals(ZonedDateTime.of(2026, 12, 12, 18, 0, 0, 0, ZONE), schedule.next(now).when());
    }

    @Test
    void respectsDaysAcrossEntries() {
        Schedule schedule = new Schedule(List.of(
                new Schedule.Entry("desert", Schedule.parseDays(List.of("mon")),
                        Schedule.parseTimes(List.of("20:00")), 15),
                new Schedule.Entry(null, Schedule.parseDays(List.of("weekends")),
                        Schedule.parseTimes(List.of("21:00")), 0)));
        ZonedDateTime friday = ZonedDateTime.of(2026, 12, 11, 22, 0, 0, 0, ZONE);
        Schedule.Occurrence next = schedule.next(friday);
        assertEquals(DayOfWeek.SATURDAY, next.when().getDayOfWeek());
        assertEquals(Schedule.RANDOM, next.entry().zone());

        ZonedDateTime sundayLate = ZonedDateTime.of(2026, 12, 13, 22, 0, 0, 0, ZONE);
        Schedule.Occurrence monday = schedule.next(sundayLate);
        assertEquals("desert", monday.entry().zone());
        assertEquals(15, monday.entry().durationMinutes());
    }

    @Test
    void parsesDaysAndTimes() {
        assertEquals(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), Schedule.parseDays(List.of("weekdays")));
        assertEquals(EnumSet.of(DayOfWeek.TUESDAY, DayOfWeek.SUNDAY), Schedule.parseDays(List.of("Tue", "sunday", "nope")));
        assertEquals(List.of(LocalTime.of(9, 5), LocalTime.of(23, 59)), Schedule.parseTimes(List.of("9:05", "23:59", "25:00", "x")));
        assertNull(Schedule.parseTime("noon"));
        assertTrue(new Schedule(List.of()).isEmpty());
        assertNull(new Schedule(List.of()).next(ZonedDateTime.now(ZONE)));
    }
}

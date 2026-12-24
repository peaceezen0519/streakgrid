package io.github.peaceezen0519.streakgrid;

import java.time.LocalDate;
import java.util.SortedSet;

/**
 * How many days in a row something was done.
 *
 * @param current the days up to today. Today itself may still be open
 * @param best the most days in a row so far
 */
record Streaks(int current, int best) {
    static Streaks of(SortedSet<LocalDate> done, LocalDate today) {
        int best = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate day : done) {
            run = previous != null && previous.plusDays(1).equals(day) ? run + 1 : 1;
            best = Math.max(best, run);
            previous = day;
        }

        int current = 0;
        LocalDate day = done.contains(today) ? today : today.minusDays(1);
        while (done.contains(day)) {
            current++;
            day = day.minusDays(1);
        }
        return new Streaks(current, best);
    }
}

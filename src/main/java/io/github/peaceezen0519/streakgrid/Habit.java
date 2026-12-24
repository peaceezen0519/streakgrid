package io.github.peaceezen0519.streakgrid;

import java.time.LocalDate;
import java.util.List;

/** A habit as the page shows it, with the most recent days from old to new. */
record Habit(long id, String name, Streaks streaks, List<Day> days) {
    record Day(LocalDate date, boolean done) {}
}

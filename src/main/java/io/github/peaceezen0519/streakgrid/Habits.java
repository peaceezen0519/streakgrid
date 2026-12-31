package io.github.peaceezen0519.streakgrid;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.IntStream;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Stores habits and the days on which they were done. */
@Service
class Habits {
    static final int DAYS_SHOWN = 14;
    static final int MAX_NAME_LENGTH = 60;

    private record Row(long id, String name) {}

    private final JdbcClient database;
    private final Clock clock;

    Habits(JdbcClient database, Clock clock) {
        this.database = database;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Habit> all() {
        return database.sql("select id, name from habit order by id")
                .query(Row.class)
                .list()
                .stream()
                .map(this::load)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<Habit> find(long id) {
        return database.sql("select id, name from habit where id = ?")
                .param(id)
                .query(Row.class)
                .optional()
                .map(this::load);
    }

    /** @throws IllegalArgumentException if the name is blank or too long, with the reason */
    @Transactional
    public void add(String name) {
        database.sql("insert into habit (name) values (?)").param(checked(name)).update();
    }

    /**
     * Changes the name of a habit and keeps its days.
     *
     * @return the changed habit, or empty if there is none with this id
     * @throws IllegalArgumentException if the name is blank or too long, with the reason
     */
    @Transactional
    public Optional<Habit> rename(long id, String name) {
        database.sql("update habit set name = ? where id = ?")
                .param(checked(name))
                .param(id)
                .update();
        return find(id);
    }

    private static String checked(String name) {
        String clean = name.strip();
        if (clean.isEmpty()) {
            throw new IllegalArgumentException("Give the habit a name.");
        }
        if (clean.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "The name can have up to " + MAX_NAME_LENGTH + " characters.");
        }
        return clean;
    }

    @Transactional
    public void delete(long id) {
        database.sql("delete from habit where id = ?").param(id).update();
    }

    /**
     * Marks a day as done, or takes that back. Nothing changes if the day already is that way.
     *
     * @return the changed habit, or empty if there is none with this id
     * @throws IllegalArgumentException if the day is in the future
     */
    @Transactional
    public Optional<Habit> mark(long id, LocalDate day, boolean done) {
        if (day.isAfter(LocalDate.now(clock))) {
            throw new IllegalArgumentException("This day is in the future.");
        }
        if (find(id).isEmpty()) {
            return Optional.empty();
        }
        database.sql(
                        done
                                ? "merge into done (habit_id, on_day) values (?, ?)"
                                : "delete from done where habit_id = ? and on_day = ?")
                .param(id)
                .param(day)
                .update();
        return find(id);
    }

    private Habit load(Row row) {
        SortedSet<LocalDate> done =
                new TreeSet<>(
                        database.sql("select on_day from done where habit_id = ?")
                                .param(row.id())
                                .query(LocalDate.class)
                                .list());
        LocalDate today = LocalDate.now(clock);
        List<Habit.Day> days =
                IntStream.range(0, DAYS_SHOWN)
                        .mapToObj(i -> today.minusDays(DAYS_SHOWN - 1L - i))
                        .map(date -> new Habit.Day(date, done.contains(date)))
                        .toList();
        return new Habit(row.id(), row.name(), Streaks.of(done, today), days);
    }
}

package io.github.peaceezen0519.streakgrid;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StreaksTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 2);

    @ParameterizedTest
    @CsvSource({
        // Days ago, current streak, best streak
        "'', 0, 0",
        "0, 1, 1",
        "1, 1, 1", // Today is still open
        "2, 0, 1",
        "0 1 2, 3, 3", // From February into March
        "1 2 3, 3, 3",
        "0 2 3 4, 1, 3",
        "2 3 4, 0, 3",
        "0 1 5 6 7 9, 2, 3"
    })
    void counts(String daysAgo, int current, int best) {
        TreeSet<LocalDate> done =
                Stream.of(daysAgo.split(" "))
                        .filter(text -> !text.isEmpty())
                        .map(text -> TODAY.minusDays(Long.parseLong(text)))
                        .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(new Streaks(current, best), Streaks.of(done, TODAY));
    }
}

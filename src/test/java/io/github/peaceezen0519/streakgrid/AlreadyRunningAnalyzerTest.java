package io.github.peaceezen0519.streakgrid;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.diagnostics.FailureAnalyzer;
import org.springframework.core.io.support.SpringFactoriesLoader;

class AlreadyRunningAnalyzerTest {
    private static Exception failure(int errorCode) {
        return new IllegalStateException(new SQLException("Database problem", "90000", errorCode));
    }

    @Test
    void explainsThatTheDatabaseIsInUse() {
        var analysis = new AlreadyRunningAnalyzer().analyze(failure(90020));
        assertTrue(analysis.getDescription().contains("running already"));
    }

    @Test
    void leavesOtherProblemsAlone() {
        assertNull(new AlreadyRunningAnalyzer().analyze(failure(90013)));
    }

    @Test
    void springFindsIt() {
        assertTrue(
                SpringFactoriesLoader.loadFactoryNames(FailureAnalyzer.class, null)
                        .contains(AlreadyRunningAnalyzer.class.getName()));
    }
}

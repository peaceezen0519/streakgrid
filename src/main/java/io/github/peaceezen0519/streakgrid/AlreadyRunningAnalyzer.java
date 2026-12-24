package io.github.peaceezen0519.streakgrid;

import java.sql.SQLException;
import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

/** Explains in a few lines why a second copy does not start, instead of a long stack trace. */
class AlreadyRunningAnalyzer extends AbstractFailureAnalyzer<SQLException> {
    /** H2's code for a database that another program has opened. */
    private static final int DATABASE_ALREADY_OPEN = 90020;

    @Override
    protected FailureAnalysis analyze(Throwable failure, SQLException cause) {
        if (cause.getErrorCode() != DATABASE_ALREADY_OPEN) {
            return null; // Leaves it to the usual report
        }
        return new FailureAnalysis(
                "The habits in this folder are in use. Streakgrid is probably running already.",
                "Open the page of the running copy, which is http://localhost:8080 by default. To"
                        + " keep a second list of habits, start Streakgrid from another folder.",
                cause);
    }
}

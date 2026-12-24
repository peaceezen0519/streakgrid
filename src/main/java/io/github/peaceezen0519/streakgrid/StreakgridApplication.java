package io.github.peaceezen0519.streakgrid;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class StreakgridApplication {
    public static void main(String[] args) {
        SpringApplication.run(StreakgridApplication.class, args);
    }

    /** Decides which day is today. Tests replace it. */
    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}

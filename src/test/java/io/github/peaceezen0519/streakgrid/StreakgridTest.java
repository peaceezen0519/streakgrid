package io.github.peaceezen0519.streakgrid;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Tests the whole application with a database in memory. Each test is rolled back. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:test")
@AutoConfigureMockMvc
@Transactional
class StreakgridTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 2);

    @TestConfiguration
    static class Today {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-03-02T12:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired private MockMvc web;
    @Autowired private Habits habits;

    private static MockHttpServletRequestBuilder htmx(MockHttpServletRequestBuilder request) {
        return request.header("HX-Request", "true");
    }

    private long add(String name) {
        habits.add(name);
        return habits.all().getLast().id();
    }

    @Test
    void startsEmpty() throws Exception {
        web.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No habits yet")))
                .andExpect(content().string(containsString("hx-post=\"/habits\"")));
    }

    @Test
    void pageLoadsItsFiles() throws Exception {
        web.perform(get("/webjars/htmx.org/dist/htmx.min.js")).andExpect(status().isOk());
        web.perform(get("/style.css")).andExpect(status().isOk());
    }

    @Test
    void addsAHabit() throws Exception {
        web.perform(htmx(post("/habits")).param("name", "  Read <b> "))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Read &lt;b&gt;</h2>")))
                .andExpect(content().string(not(containsString("<html"))))
                .andExpect(content().string(not(containsString("No habits yet"))));
        assertEquals("Read <b>", habits.all().getFirst().name());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "1234567890123456789012345678901234567890123456789012345678901"})
    void explainsWhatIsWrongWithAName(String name) throws Exception {
        web.perform(htmx(post("/habits")).param("name", name))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("role=\"alert\"")))
                .andExpect(content().string(containsString("value=\"" + name + "\"")));
        assertTrue(habits.all().isEmpty());
    }

    @Test
    void marksADayAndTakesItBack() throws Exception {
        long id = add("Read");
        String address = "/habits/" + id + "/days/2026-03-02";
        web.perform(htmx(post(address + "?done=true")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("hx-post=\"" + address + "?done=false\"")))
                .andExpect(content().string(containsString("hx-target=\"#habit-" + id + "\"")))
                .andExpect(content().string(containsString("aria-pressed=\"true\"")))
                .andExpect(content().string(not(containsString("id=\"list\""))));
        assertEquals(new Streaks(1, 1), habits.find(id).orElseThrow().streaks());

        web.perform(htmx(post(address + "?done=false")))
                .andExpect(content().string(containsString("hx-post=\"" + address + "?done=true\"")))
                .andExpect(content().string(not(containsString("aria-pressed=\"true\""))));
        assertEquals(new Streaks(0, 0), habits.find(id).orElseThrow().streaks());
    }

    @Test
    void markingADayTwiceKeepsIt() throws Exception {
        long id = add("Read");
        // As from two tabs that both show the day as open
        for (int i = 0; i < 2; i++) {
            web.perform(htmx(post("/habits/" + id + "/days/2026-03-02?done=true")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("aria-pressed=\"true\"")));
        }
        assertEquals(new Streaks(1, 1), habits.find(id).orElseThrow().streaks());
    }

    @Test
    void datesAreInEnglishLikeThePage() throws Exception {
        add("Read");
        web.perform(get("/").header("Accept-Language", "de"))
                .andExpect(content().string(containsString("title=\"Monday, 2 March\"")))
                .andExpect(content().string(containsString("aria-label=\"2 March\"")));
    }

    @Test
    void showsTwoWeeksUntilToday() {
        long id = add("Read");
        habits.mark(id, TODAY.minusDays(13), true);
        habits.mark(id, TODAY.minusDays(14), true);
        Habit habit = habits.find(id).orElseThrow();
        assertEquals(14, habit.days().size());
        assertEquals(new Habit.Day(TODAY.minusDays(13), true), habit.days().getFirst());
        assertEquals(new Habit.Day(TODAY, false), habit.days().getLast());
        assertEquals(new Streaks(0, 2), habit.streaks());
    }

    @Test
    void habitsAreIndependent() {
        long read = add("Read");
        long run = add("Run");
        habits.mark(read, TODAY, true);
        assertEquals(1, habits.find(read).orElseThrow().streaks().current());
        assertEquals(0, habits.find(run).orElseThrow().streaks().current());
    }

    @Test
    void deletesAHabitWithItsDays() throws Exception {
        long id = add("Read");
        long other = add("Run");
        habits.mark(id, TODAY, true);
        web.perform(htmx(delete("/habits/" + id)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Read"))))
                .andExpect(content().string(containsString("Run")));
        assertTrue(habits.find(id).isEmpty());
        assertFalse(habits.find(other).isEmpty());
    }

    @Test
    void renamesAHabitAndKeepsItsDays() throws Exception {
        long id = add("Raed");
        long other = add("Run");
        habits.mark(id, TODAY, true);
        web.perform(htmx(post("/habits/" + id + "/name")).param("name", "  Read <b> "))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Read &lt;b&gt;</h2>")))
                .andExpect(content().string(not(containsString("<details class=\"rename\" open"))))
                .andExpect(content().string(not(containsString("id=\"list\""))));
        Habit renamed = habits.find(id).orElseThrow();
        assertEquals("Read <b>", renamed.name());
        assertEquals(new Streaks(1, 1), renamed.streaks());
        assertEquals("Run", habits.find(other).orElseThrow().name());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "1234567890123456789012345678901234567890123456789012345678901"})
    void explainsWhatIsWrongWithANewName(String name) throws Exception {
        long id = add("Read");
        web.perform(htmx(post("/habits/" + id + "/name")).param("name", name))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Read</h2>")))
                .andExpect(content().string(containsString("<details class=\"rename\" open")))
                .andExpect(content().string(containsString("role=\"alert\"")))
                .andExpect(content().string(containsString("value=\"" + name + "\"")));
        assertEquals("Read", habits.find(id).orElseThrow().name());
    }

    @Test
    void cannotRenameAHabitThatIsGone() throws Exception {
        long id = add("Read");
        web.perform(htmx(post("/habits/" + (id + 1) + "/name")).param("name", "Run"))
                .andExpect(status().isNotFound());
        web.perform(htmx(post("/habits/" + (id + 1) + "/name")).param("name", ""))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsWrongDaysAndHabits() throws Exception {
        long id = add("Read");
        web.perform(htmx(post("/habits/" + id + "/days/2026-03-03?done=true")))
                .andExpect(status().isBadRequest());
        web.perform(htmx(post("/habits/" + id + "/days/today?done=true"))).andExpect(status().isBadRequest());
        web.perform(htmx(post("/habits/" + id + "/days/2026-03-02")))
                .andExpect(status().isBadRequest());
        web.perform(htmx(post("/habits/" + (id + 1) + "/days/2026-03-02?done=true")))
                .andExpect(status().isNotFound());
        assertEquals(new Streaks(0, 0), habits.find(id).orElseThrow().streaks());
    }

    @ParameterizedTest
    @ValueSource(strings = {"localhost", "LOCALHOST", "127.0.0.1"})
    void answersToLocalNames(String host) throws Exception {
        web.perform(get("http://" + host + ":8080/")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"evil.example", "localhost.evil.example", "192.168.0.2"})
    void doesNotAnswerToOtherNames(String host) throws Exception {
        add("Read");
        web.perform(get("http://" + host + ":8080/"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(not(containsString("Read"))));
        web.perform(htmx(post("http://" + host + ":8080/habits")).param("name", "Spam"))
                .andExpect(status().isForbidden());
        assertEquals(1, habits.all().size());
    }

    @Test
    void otherWebsitesCannotEmbedThePage() throws Exception {
        web.perform(get("/"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Content-Security-Policy", "frame-ancestors 'none'"));
    }

    @Test
    void otherWebsitesCannotChangeAnything() throws Exception {
        long id = add("Read");
        web.perform(post("/habits").param("name", "Spam")).andExpect(status().is4xxClientError());
        web.perform(delete("/habits/" + id)).andExpect(status().is4xxClientError());
        web.perform(post("/habits/" + id + "/name").param("name", "Spam"))
                .andExpect(status().is4xxClientError());
        web.perform(post("/habits/" + id + "/days/2026-03-02?done=true"))
                .andExpect(status().is4xxClientError());
        assertEquals(1, habits.all().size());
        assertEquals("Read", habits.find(id).orElseThrow().name());
        assertEquals(new Streaks(0, 0), habits.find(id).orElseThrow().streaks());
    }
}

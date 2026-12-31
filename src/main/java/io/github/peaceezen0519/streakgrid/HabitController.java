package io.github.peaceezen0519.streakgrid;

import io.github.wimdeblauwe.htmx.spring.boot.mvc.HxRequest;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

/**
 * The page, and the parts of it that htmx replaces.
 *
 * <p>Everything that changes data is marked with {@link HxRequest}, so it needs a header that only
 * this page sends. A browser does not let other websites add it, so they can't change anything.
 */
@Controller
class HabitController {
    private static final String LIST = "index :: list";
    private static final String HABIT = "index :: habit";

    private final Habits habits;

    HabitController(Habits habits) {
        this.habits = habits;
    }

    @GetMapping("/")
    String page(Model model) {
        model.addAttribute("habits", habits.all());
        return "index";
    }

    @HxRequest
    @PostMapping("/habits")
    String add(@RequestParam(defaultValue = "") String name, Model model) {
        try {
            habits.add(name);
        } catch (IllegalArgumentException e) {
            model.addAttribute("problem", e.getMessage());
            model.addAttribute("name", name);
        }
        model.addAttribute("habits", habits.all());
        return LIST;
    }

    @HxRequest
    @DeleteMapping("/habits/{id}")
    String delete(@PathVariable long id, Model model) {
        habits.delete(id);
        model.addAttribute("habits", habits.all());
        return LIST;
    }

    @HxRequest
    @PostMapping("/habits/{id}/name")
    String rename(
            @PathVariable long id, @RequestParam(defaultValue = "") String name, Model model) {
        Optional<Habit> habit;
        try {
            habit = habits.rename(id, name);
        } catch (IllegalArgumentException e) {
            model.addAttribute("renameProblem", e.getMessage());
            model.addAttribute("rejectedName", name);
            habit = habits.find(id);
        }
        model.addAttribute(
                "habit",
                habit.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        return HABIT;
    }

    @HxRequest
    @PostMapping("/habits/{id}/days/{day}")
    String mark(
            @PathVariable long id,
            @PathVariable LocalDate day,
            @RequestParam boolean done,
            Model model) {
        try {
            model.addAttribute(
                    "habit",
                    habits.mark(id, day, done)
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
        return HABIT;
    }
}

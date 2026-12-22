package ru.uniproject.project.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.uniproject.project.service.AcademicCalendar;
import ru.uniproject.project.service.TeamService;
import ru.uniproject.topic.service.TopicService;
import ru.uniproject.user.service.DirectoryService;

@Controller
public class TeamController {

    private final TeamService teams;
    private final TopicService topics;
    private final DirectoryService directory;
    private final AcademicCalendar calendar;

    public TeamController(TeamService teams, TopicService topics,
                          DirectoryService directory, AcademicCalendar calendar) {
        this.teams = teams;
        this.topics = topics;
        this.directory = directory;
        this.calendar = calendar;
    }

    @GetMapping("/student/topics")
    public String catalog(Principal principal, Model model) {
        String email = principal.getName();
        model.addAttribute("manage", false);
        model.addAttribute("topics", topics.published());
        model.addAttribute("selection", teams.current(email));
        model.addAttribute("period", teams.studentPeriod(email));
        model.addAttribute("choices", teams.choices(email));
        return "topics";
    }

    @PostMapping("/student/projects/{id}/enroll")
    public String enroll(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        try {
            teams.enroll(principal.getName(), id);
            redirect.addFlashAttribute("message", "Вы записаны на проект.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        }
        return "redirect:/student/topics";
    }

    @GetMapping("/coordinator/registration")
    public String registration(Model model) {
        short year = calendar.year(calendar.today());
        model.addAttribute("year", year);
        model.addAttribute("periodKinds", List.of("year", "spring"));
        model.addAttribute("mainWindow", calendar.window(year, false));
        model.addAttribute("springWindow", calendar.window(year, true));
        model.addAttribute("annual", calendar.period(year, "year"));
        model.addAttribute("spring", calendar.period(year, "spring"));
        model.addAttribute("unassigned", teams.unassigned());
        return "registration";
    }

    @PostMapping("/coordinator/registration/allocate")
    public String allocate(@RequestParam Long studentId, RedirectAttributes redirect) {
        try {
            redirect.addFlashAttribute("message", "Распределение выполнено. " + teams.allocate(studentId));
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        }
        return "redirect:/coordinator/registration";
    }

    @PostMapping("/coordinator/registration")
    public String configure(Principal principal, @RequestParam String kind,
                            @RequestParam LocalDate open, @RequestParam LocalDate close,
                            RedirectAttributes redirect) {
        try {
            calendar.configure(principal.getName(), kind, open, close);
            redirect.addFlashAttribute("message", "Сроки записи сохранены.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("problem", "Сроки уже изменены. Проверьте текущие даты.");
        }
        return "redirect:/coordinator/registration";
    }

    @GetMapping("/coordinator/projects/{id}/team")
    public String team(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("project", teams.project(id));
            model.addAttribute("members", teams.roster(id));
            model.addAttribute("places", teams.places(id));
            model.addAttribute("capacity", teams.capacity());
            model.addAttribute("students", directory.students());
            return "team";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
            return "redirect:/coordinator/projects";
        }
    }

    @PostMapping("/coordinator/projects/{id}/team")
    public String add(@PathVariable Long id, @RequestParam Long studentId, RedirectAttributes redirect) {
        try {
            teams.addStudent(id, studentId);
            redirect.addFlashAttribute("message", "Студент добавлен в команду.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        }
        return "redirect:/coordinator/projects/" + id + "/team";
    }

    @PostMapping("/coordinator/projects/{id}/team/{entryId}/remove")
    public String remove(@PathVariable Long id, @PathVariable Long entryId, RedirectAttributes redirect) {
        try {
            teams.remove(id, entryId);
            redirect.addFlashAttribute("message", "Участие завершено. Запись сохранена в истории.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        }
        return "redirect:/coordinator/projects/" + id + "/team";
    }
}

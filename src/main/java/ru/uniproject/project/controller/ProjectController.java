package ru.uniproject.project.controller;

import java.security.Principal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.uniproject.project.service.ProjectService;
import ru.uniproject.topic.service.TopicService;
import ru.uniproject.user.service.DirectoryService;

@Controller
public class ProjectController {

    private static final String PROJECTS = "redirect:/coordinator/projects";

    private final ProjectService projects;
    private final TopicService topics;
    private final DirectoryService directory;

    public ProjectController(ProjectService projects, TopicService topics, DirectoryService directory) {
        this.projects = projects;
        this.topics = topics;
        this.directory = directory;
    }

    @GetMapping("/coordinator/projects")
    public String manage(@RequestParam(required = false) Long selected, Model model) {
        if (selected != null) {
            model.addAttribute("selectedTopic", selected);
        }
        model.addAttribute("manage", true);
        model.addAttribute("projects", projects.all());
        model.addAttribute("topics", topics.published());
        model.addAttribute("supervisors", directory.supervisors());
        model.addAttribute("customers", directory.customers());
        model.addAttribute("loads", projects.loads());
        model.addAttribute("limit", projects.supervisorLimit());
        return "projects";
    }

    @GetMapping("/supervisor/projects")
    public String supervised(Principal principal, Model model) {
        model.addAttribute("manage", false);
        model.addAttribute("projects", projects.forSupervisor(principal.getName()));
        return "projects";
    }

    @GetMapping("/customer/projects")
    public String ordered(Principal principal, Model model) {
        model.addAttribute("manage", false);
        model.addAttribute("projects", projects.forCustomer(principal.getName()));
        return "projects";
    }

    @PostMapping("/coordinator/projects")
    public String create(Principal principal, @RequestParam Long topicId, @RequestParam String title,
                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
                         RedirectAttributes redirect) {
        try {
            projects.create(principal.getName(), topicId, title, start, end);
            redirect.addFlashAttribute("message", "Проект создан. Теперь назначьте руководителя.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
            redirect.addFlashAttribute("enteredTitle", title);
            redirect.addFlashAttribute("selectedTopic", topicId);
            redirect.addFlashAttribute("start", start);
            redirect.addFlashAttribute("end", end);
        }
        return PROJECTS;
    }

    @PostMapping("/coordinator/projects/{id}/assign")
    public String assign(@PathVariable Long id, @RequestParam Long supervisorId,
                         @RequestParam(required = false) Long customerId, RedirectAttributes redirect) {
        try {
            projects.assign(id, supervisorId, customerId);
            redirect.addFlashAttribute("message", "Назначения сохранены.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        }
        redirect.addFlashAttribute("changedId", id);
        return PROJECTS + "#project-" + id;
    }

    @PostMapping("/coordinator/projects/{id}/status")
    public String changeStatus(@PathVariable Long id, @RequestParam String target,
                               RedirectAttributes redirect) {
        try {
            projects.changeStatus(id, target);
            redirect.addFlashAttribute("message", "Статус проекта обновлён.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        }
        redirect.addFlashAttribute("changedId", id);
        return PROJECTS + "#project-" + id;
    }
}

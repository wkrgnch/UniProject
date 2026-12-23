package ru.uniproject.stage.controller;

import java.security.Principal;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.uniproject.stage.service.StageService;

@Controller
public class StageController {

    private final StageService stages;

    public StageController(StageService stages) {
        this.stages = stages;
    }

    @GetMapping("/supervisor/projects/{id}/stages")
    public String supervisor(@PathVariable Long id, Principal principal, Model model,
                             RedirectAttributes redirect) {
        try {
            model.addAttribute("plan", stages.forSupervisor(id, principal.getName()));
            return "stages";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
            return "redirect:/supervisor/projects";
        }
    }

    @GetMapping("/coordinator/projects/{id}/stages")
    public String coordinator(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("plan", stages.forCoordinator(id));
            return "stages";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
            return "redirect:/coordinator/projects";
        }
    }

    @GetMapping("/student/stages")
    public String student(Principal principal, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("plan", stages.forStudent(principal.getName()));
            return "stages";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
            return "redirect:/student/topics";
        }
    }

    @PostMapping("/supervisor/projects/{id}/stages")
    public String create(@PathVariable Long id, @RequestParam String title,
                         @RequestParam(required = false) LocalDate dueDate,
                         Principal principal, RedirectAttributes redirect) {
        try {
            stages.create(id, principal.getName(), title, dueDate);
            redirect.addFlashAttribute("message", "Этап добавлен.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
            redirect.addFlashAttribute("enteredTitle", title);
            redirect.addFlashAttribute("enteredDate", dueDate);
        }
        return "redirect:/supervisor/projects/" + id + "/stages";
    }

    @PostMapping("/supervisor/projects/{id}/stages/{stageId}/status")
    public String changeStatus(@PathVariable Long id, @PathVariable Long stageId,
                               @RequestParam String target, Principal principal,
                               RedirectAttributes redirect) {
        try {
            stages.changeStatus(id, stageId, principal.getName(), target);
            redirect.addFlashAttribute("message", "Статус этапа обновлён.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        }
        return "redirect:/supervisor/projects/" + id + "/stages";
    }
}

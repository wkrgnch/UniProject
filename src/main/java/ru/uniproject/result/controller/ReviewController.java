package ru.uniproject.result.controller;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.uniproject.result.service.ReviewService;

@Controller
public class ReviewController {

    private final ReviewService reviews;

    public ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @PostMapping("/supervisor/projects/{id}/results/{periodId}/grade")
    public String grade(@PathVariable Long id, @PathVariable Long periodId, Principal principal,
                        @RequestParam Long studentId, @RequestParam int score, RedirectAttributes redirect) {
        try {
            reviews.grade(id, periodId, principal.getName(), studentId, score);
            redirect.addFlashAttribute("message", "Оценка сохранена.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        }
        return "redirect:/supervisor/projects/" + id + "/results";
    }

    @PostMapping("/customer/projects/{id}/results/{periodId}/comment")
    public String comment(@PathVariable Long id, @PathVariable Long periodId, Principal principal,
                          @RequestParam String text, RedirectAttributes redirect) {
        try {
            reviews.comment(id, periodId, principal.getName(), text);
            redirect.addFlashAttribute("message", "Комментарий сохранён.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        }
        return "redirect:/customer/projects/" + id + "/results";
    }

    @PostMapping("/coordinator/assessments/{id}/close")
    public String close(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            reviews.close(id);
            redirect.addFlashAttribute("message", "Оценивание закрыто для всех проектов семестра.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        }
        return "redirect:/coordinator/assessments";
    }
}

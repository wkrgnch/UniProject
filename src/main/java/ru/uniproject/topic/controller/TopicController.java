package ru.uniproject.topic.controller;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.uniproject.topic.service.TopicService;

@Controller
public class TopicController {

    private final TopicService topics;

    public TopicController(TopicService topics) {
        this.topics = topics;
    }

    @GetMapping("/coordinator/topics")
    public String manage(Model model) {
        model.addAttribute("manage", true);
        model.addAttribute("topics", topics.all());
        return "topics";
    }

    @GetMapping("/student/topics")
    public String catalog(Model model) {
        model.addAttribute("manage", false);
        model.addAttribute("topics", topics.published());
        return "topics";
    }

    @PostMapping("/coordinator/topics")
    public String create(Principal principal, @RequestParam String title,
                         @RequestParam String description,
                         @RequestParam(defaultValue = "false") boolean publish,
                         RedirectAttributes redirect) {
        try {
            topics.create(principal.getName(), title, description, publish);
            redirect.addFlashAttribute("message", publish ? "Тема опубликована." : "Черновик сохранён.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
            redirect.addFlashAttribute("enteredTitle", title);
            redirect.addFlashAttribute("enteredDescription", description);
        }
        return "redirect:/coordinator/topics";
    }

    @PostMapping("/coordinator/topics/{id}/publish")
    public String publish(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            topics.publish(id);
            redirect.addFlashAttribute("message", "Тема опубликована.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        }
        return "redirect:/coordinator/topics";
    }
}

package ru.uniproject.user.controller;

import java.security.Principal;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import ru.uniproject.user.service.AccountService;

@Controller
public class AccountController {

    private final AccountService accounts;

    public AccountController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/login")
    public String login(Principal principal) {
        return principal == null ? "login" : "redirect:/";
    }

    @GetMapping("/")
    public String home(Authentication authentication) {
        for (var permission : authentication.getAuthorities()) {
            switch (permission.getAuthority()) {
                case "student": return "redirect:/student";
                case "supervisor": return "redirect:/supervisor";
                case "coordinator": return "redirect:/coordinator";
                case "customer": return "redirect:/customer";
            }
        }
        return "redirect:/forbidden";
    }

    @GetMapping("/student")
    public String student(Principal principal, Model model) {
        return profile(principal, model, "Студент");
    }

    @GetMapping("/supervisor")
    public String supervisor(Principal principal, Model model) {
        return profile(principal, model, "Руководитель проекта");
    }

    @GetMapping("/coordinator")
    public String coordinator(Principal principal, Model model) {
        return profile(principal, model, "Координатор");
    }

    @GetMapping("/customer")
    public String customer(Principal principal, Model model) {
        return profile(principal, model, "Внешний заказчик");
    }

    private String profile(Principal principal, Model model, String role) {
        String name = accounts.getFullName(principal.getName());
        String[] parts = name.strip().split("\\s+");
        String initials = parts[0].substring(0, 1);
        if (parts.length > 1) {
            initials += parts[1].substring(0, 1);
        }
        model.addAttribute("initials", initials.toUpperCase(Locale.ROOT));
        model.addAttribute("fullName", name);
        model.addAttribute("email", principal.getName());
        model.addAttribute("role", role);
        return "account";
    }

    @RequestMapping("/forbidden")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String forbidden(Model model) {
        model.addAttribute("status", 403);
        return "error";
    }
}

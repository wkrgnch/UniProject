package ru.uniproject.project.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import ru.uniproject.project.service.ProfileService;

@ControllerAdvice(basePackages = "ru.uniproject.user.controller")
public class StudentProjectAdvice {

    private final ProfileService profiles;

    public StudentProjectAdvice(ProfileService profiles) {
        this.profiles = profiles;
    }

    @ModelAttribute
    public void addStudent(Authentication authentication, HttpServletRequest request, Model model) {
        if (authentication == null || !request.getRequestURI().equals(request.getContextPath() + "/student")) {
            return;
        }
        model.addAttribute("student", profiles.student(authentication.getName()));
    }
}

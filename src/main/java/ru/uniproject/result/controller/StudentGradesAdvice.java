package ru.uniproject.result.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import ru.uniproject.result.service.ReviewService;
import ru.uniproject.result.service.SemesterGrades;

@ControllerAdvice(basePackages = "ru.uniproject.user.controller")
public class StudentGradesAdvice {

    private final ReviewService reviews;

    public StudentGradesAdvice(ReviewService reviews) {
        this.reviews = reviews;
    }

    @ModelAttribute
    public void addGrades(Authentication authentication, HttpServletRequest request, Model model) {
        if (!request.getRequestURI().equals(request.getContextPath() + "/student")) {
            return;
        }
        if (authentication == null || authentication.getAuthorities().stream()
                .noneMatch(authority -> "student".equals(authority.getAuthority()))) {
            return;
        }

        SemesterGrades grades = reviews.semesterGrades(authentication.getName());
        model.addAttribute("currentGrade", grades.current());
        model.addAttribute("previousGrade", grades.previous());
    }
}

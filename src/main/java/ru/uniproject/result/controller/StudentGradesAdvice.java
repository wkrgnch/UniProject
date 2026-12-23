package ru.uniproject.result.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import ru.uniproject.project.service.AcademicCalendar;
import ru.uniproject.result.repository.EvaluationRepository;
import ru.uniproject.user.service.DirectoryService;

@ControllerAdvice(basePackages = "ru.uniproject.user.controller")
public class StudentGradesAdvice {

    private final EvaluationRepository evaluations;
    private final AcademicCalendar calendar;
    private final DirectoryService directory;

    public StudentGradesAdvice(EvaluationRepository evaluations, AcademicCalendar calendar,
                               DirectoryService directory) {
        this.evaluations = evaluations;
        this.calendar = calendar;
        this.directory = directory;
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

        Long studentId = directory.userId(authentication.getName());
        LocalDate today = calendar.today();
        short year = calendar.year(today);
        boolean spring = calendar.spring(today);
        short previousYear = spring ? year : (short) (year - 1);

        model.addAttribute("currentGrade", grade(studentId, year, spring ? "spring" : "autumn"));
        model.addAttribute("previousGrade", grade(studentId, previousYear, spring ? "autumn" : "spring"));
    }

    private String grade(Long studentId, short year, String semester) {
        var scores = evaluations.scores(studentId, year, semester);
        return scores.isEmpty() ? "—" : scores.get(0).toString();
    }
}

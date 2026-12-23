package ru.uniproject.project.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Comparator;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import ru.uniproject.project.entity.Project;
import ru.uniproject.project.service.ProjectService;
import ru.uniproject.user.service.DirectoryService;

@ControllerAdvice(basePackages = "ru.uniproject.user.controller")
public class StaffProjectAdvice {

    private final ProjectService projects;
    private final DirectoryService directory;

    public StaffProjectAdvice(ProjectService projects, DirectoryService directory) {
        this.projects = projects;
        this.directory = directory;
    }

    @ModelAttribute
    public void addProjects(Authentication authentication, HttpServletRequest request, Model model) {
        if (authentication == null) {
            return;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String email = authentication.getName();
        List<Project> assigned;
        switch (path) {
            case "/supervisor" -> {
                assigned = projects.forSupervisor(email);
                model.addAttribute("limit", projects.supervisorLimit());
            }
            case "/customer" -> {
                assigned = projects.forCustomer(email);
                var customer = directory.customer(directory.userId(email));
                model.addAttribute("organization", customer.getOrganizationName());
            }
            case "/coordinator" -> assigned = projects.all();
            default -> {
                return;
            }
        }

        List<Project> active = assigned.stream()
                .filter(project -> !"completed".equals(project.getStatus().getCode()))
                .sorted(Comparator.comparing(Project::getPlannedEndDate).thenComparing(Project::getId))
                .toList();
        long forming = active.stream().filter(project -> "forming".equals(project.getStatus().getCode())).count();
        model.addAttribute("active", active.size());
        model.addAttribute("forming", forming);
        model.addAttribute("working", active.size() - forming);
        model.addAttribute("completed", assigned.size() - active.size());
        model.addAttribute("recentProjects", active.stream().limit(3).toList());
    }
}

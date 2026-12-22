package ru.uniproject.project.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import ru.uniproject.project.entity.ProjectMembership;
import ru.uniproject.project.service.TeamService;

@ControllerAdvice(basePackages = "ru.uniproject.user.controller")
public class StudentProjectAdvice {

    private final TeamService teams;

    public StudentProjectAdvice(TeamService teams) {
        this.teams = teams;
    }

    @ModelAttribute("selection")
    public ProjectMembership selection(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        for (var authority : authentication.getAuthorities()) {
            if ("student".equals(authority.getAuthority())) {
                return teams.current(authentication.getName());
            }
        }
        return null;
    }
}

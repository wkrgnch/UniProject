package ru.uniproject.common.web;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class NavigationAdvice {

    @ModelAttribute("roleCode")
    public String roleCode(Authentication authentication) {
        if (authentication == null) {
            return "";
        }

        for (var authority : authentication.getAuthorities()) {
            String code = authority.getAuthority();
            switch (code) {
                case "student", "coordinator", "supervisor", "customer":
                    return code;
            }
        }
        return "";
    }
}

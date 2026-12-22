package ru.uniproject.project.service;

import java.time.LocalDate;

public record TeamMember(Long id, String name, String groupNumber, LocalDate joined,
                         LocalDate end, String reason, boolean removable, boolean active) {
}

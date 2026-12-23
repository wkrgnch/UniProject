package ru.uniproject.project.service;

import java.time.LocalDate;

public record StudentOverview(String status, String groupNumber, String field, String specialization,
                              String level, int admissionYear, String duration, Integer course,
                              Integer semester, String project, String supervisor, LocalDate endDate,
                              String restriction) {
}

package ru.uniproject.project.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record RegistrationWindow(LocalDate first, LocalDate last) {

    public boolean accepts(LocalDate open, LocalDate close) {
        return open != null && close != null
                && !open.isBefore(first) && !close.isAfter(last)
                && !close.isBefore(open) && ChronoUnit.DAYS.between(open, close) < 4;
    }
}

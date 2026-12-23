package ru.uniproject.stage.service;

import java.time.LocalDate;
import java.util.List;
import ru.uniproject.stage.entity.Stage;

public record StagePlan(Long projectId, String title, LocalDate start, LocalDate end,
                        boolean completed, List<Stage> stages) {
}

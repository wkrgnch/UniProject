package ru.uniproject.result.service;

import java.time.LocalDateTime;
import java.util.Map;
import ru.uniproject.result.repository.FileInfo;

public record SubmissionCard(Long projectId, String projectTitle, Long periodId, String semester,
                             LocalDateTime deadline, boolean editable, String state,
                             Map<String, FileInfo> files, Review review) {
}

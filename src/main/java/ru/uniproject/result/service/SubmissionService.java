package ru.uniproject.result.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.uniproject.project.entity.Project;
import ru.uniproject.project.entity.ProjectMembership;
import ru.uniproject.project.service.AcademicCalendar;
import ru.uniproject.project.service.TeamService;
import ru.uniproject.result.entity.Assessment;
import ru.uniproject.result.entity.AssessmentPeriod;
import ru.uniproject.result.entity.Result;
import ru.uniproject.result.entity.ResultFile;
import ru.uniproject.result.repository.AssessmentPeriodRepository;
import ru.uniproject.result.repository.FileInfo;
import ru.uniproject.result.repository.ResultFileRepository;
import ru.uniproject.result.repository.ResultRepository;
import ru.uniproject.user.entity.Student;
import ru.uniproject.user.service.DirectoryService;

@Service
@Transactional(readOnly = true)
public class SubmissionService {

    private final ReviewService reviews;
    private final AssessmentService schedule;
    private final AssessmentPeriodRepository periods;
    private final ResultRepository results;
    private final ResultFileRepository files;
    private final TeamService teams;
    private final DirectoryService directory;
    private final AcademicCalendar calendar;

    public SubmissionService(AssessmentService schedule, AssessmentPeriodRepository periods,
                             ResultRepository results, ResultFileRepository files, TeamService teams,
                             DirectoryService directory, AcademicCalendar calendar, ReviewService reviews) {
        this.reviews = reviews;
        this.schedule = schedule;
        this.periods = periods;
        this.results = results;
        this.files = files;
        this.teams = teams;
        this.directory = directory;
        this.calendar = calendar;
    }

    private boolean participated(ProjectMembership entry, AssessmentPeriod period) {
        return entry.getPeriod().getAcademicYear() == period.getAcademicYear()
                && !"added_by_mistake".equals(entry.getLeaveReason())
                && !entry.getPeriod().getEndDate().isBefore(schedule.start(period))
                && !entry.getPeriod().getStartDate().isAfter(schedule.end(period))
                && !entry.getJoinedOn().isAfter(schedule.end(period))
                && (entry.getLeftOn() == null || entry.getLeftOn().isAfter(schedule.start(period)));
    }

    private boolean canUpload(ProjectMembership entry, AssessmentPeriod period, Instant now) {
        LocalDate date = now.atZone(AssessmentService.MOSCOW).toLocalDate();
        Project project = entry.getProject();
        return participated(entry, period) && schedule.covers(project, period)
                && "studying".equals(entry.getStudent().getStudyStatus())
                && entry.getLeftOn() == null && !date.isBefore(entry.getJoinedOn())
                && !date.isBefore(schedule.start(period)) && !date.isAfter(entry.getPeriod().getEndDate())
                && !date.isBefore(project.getStartDate()) && !date.isAfter(project.getPlannedEndDate())
                && !"completed".equals(project.getStatus().getCode())
                && period.getClosedAt() == null && now.isBefore(period.getSubmissionDeadline());
    }

    public List<SubmissionCard> studentCards(String email) {
        List<SubmissionCard> cards = new ArrayList<>();
        List<ProjectMembership> history = teams.history(email);
        for (AssessmentPeriod period : schedule.all()) {
            for (ProjectMembership entry : history) {
                if (participated(entry, period) && schedule.covers(entry.getProject(), period)) {
                    cards.add(card(entry.getProject(), period, canUpload(entry, period, calendar.now()),
                            "student", entry.getStudent().getId()));
                }
            }
        }
        cards.sort(Comparator.comparing(SubmissionCard::editable).reversed());
        return cards;
    }

    public List<SubmissionCard> projectCards(String role, String email, Long projectId) {
        Project project = teams.project(projectId);
        checkAccess(role, email, project, null);
        List<SubmissionCard> cards = new ArrayList<>();
        for (AssessmentPeriod period : schedule.all()) {
            if (schedule.covers(project, period)) {
                cards.add(card(project, period, false, role, null));
            }
        }
        return cards;
    }

    private SubmissionCard card(Project project, AssessmentPeriod period, boolean editable,
                                String role, Long studentId) {
        Map<String, FileInfo> materials = new HashMap<>();
        for (FileInfo file : files.describeFiles(project.getId(), period.getId())) {
            materials.put(file.getKind(), file);
        }
        String state = switch (materials.size()) {
            case 0 -> "Материалы не загружены";
            case 1 -> "Загружен один из двух файлов";
            default -> "Комплект сдан";
        };
        return new SubmissionCard(project.getId(), project.getTitle(), period.getId(),
                schedule.label(period), LocalDateTime.ofInstant(period.getSubmissionDeadline(),
                        AssessmentService.MOSCOW), editable, state, materials,
                reviews.view(project, period, role, studentId, materials.size() == 2));
    }

    private void checkAccess(String role, String email, Project project, AssessmentPeriod period) {
        Long userId = directory.userId(email);
        boolean allowed = switch (role) {
            case "coordinator" -> true;
            case "supervisor" -> project.getSupervisor() != null
                    && project.getSupervisor().getId().equals(userId);
            case "customer" -> project.getCustomer() != null
                    && project.getCustomer().getId().equals(userId);
            case "student" -> period != null && teams.history(email).stream()
                    .anyMatch(entry -> entry.getProject().getId().equals(project.getId())
                            && participated(entry, period));
            default -> false;
        };
        if (!allowed) {
            throw new AccessDeniedException("Материалы недоступны.");
        }
    }

    public ResultFile download(String role, String email, Long fileId) {
        ResultFile file = files.findById(fileId)
                .orElseThrow(() -> new AccessDeniedException("Материалы недоступны."));
        Assessment assessment = file.getResult().getAssessment();
        checkAccess(role, email, assessment.getProject(), assessment.getAssessmentPeriod());
        return file;
    }

    @Transactional
    public void upload(String email, Long projectId, Long periodId, Material material,
                       String name, byte[] data) {
        Project project = teams.lockForSubmission(projectId);
        AssessmentPeriod period = periods.findSharedById(periodId)
                .orElseThrow(() -> new IllegalArgumentException("Аттестация не найдена."));
        ProjectMembership entry = teams.current(email);
        if (entry == null || !entry.getProject().getId().equals(projectId)) {
            throw new AccessDeniedException("Вы не состоите в этой команде.");
        }
        Student student = entry.getStudent();
        Instant now = calendar.now();
        if (!canUpload(entry, period, now)) {
            throw new IllegalArgumentException("Загрузка для этой аттестации закрыта.");
        }

        Assessment assessment = schedule.assessment(project, period);
        Result result = results.findByAssessment_Id(assessment.getId()).orElseGet(Result::new);
        result.setAssessment(assessment);
        result.setSubmittedBy(student);
        result.setSubmittedAt(now);
        result.setContent("Материалы команды. " + schedule.label(period));
        results.save(result);

        ResultFile file = files.findByResult_IdAndFileKind(result.getId(), material.getCode())
                .orElseGet(ResultFile::new);
        file.setResult(result);
        file.setFileKind(material.getCode());
        file.setFileName(name);
        file.setFileType(material.getMime());
        file.setFileData(data);
        file.setUploadedAt(now);
        file.setUploadedBy(student);
        files.save(file);
    }
}

package ru.uniproject.result.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.uniproject.project.entity.Project;
import ru.uniproject.project.service.AcademicCalendar;
import ru.uniproject.project.service.ProjectService;
import ru.uniproject.result.entity.Assessment;
import ru.uniproject.result.entity.AssessmentPeriod;
import ru.uniproject.result.repository.AssessmentPeriodRepository;
import ru.uniproject.result.repository.AssessmentRepository;
import ru.uniproject.user.service.DirectoryService;

@Service
@Transactional(readOnly = true)
public class AssessmentService {

    public static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");

    private final AssessmentPeriodRepository periods;
    private final AssessmentRepository assessments;
    private final ProjectService projects;
    private final DirectoryService directory;
    private final AcademicCalendar calendar;

    public AssessmentService(AssessmentPeriodRepository periods, AssessmentRepository assessments,
                             ProjectService projects, DirectoryService directory, AcademicCalendar calendar) {
        this.periods = periods;
        this.assessments = assessments;
        this.projects = projects;
        this.directory = directory;
        this.calendar = calendar;
    }

    public List<AssessmentPeriod> all() {
        return periods.findAllByOrderBySubmissionDeadlineDesc();
    }

    public String label(AssessmentPeriod period) {
        int year = period.getAcademicYear();
        String season = "autumn".equals(period.getSemester()) ? "Зимняя" : "Летняя";
        return season + " аттестация · " + year + "/" + (year + 1);
    }

    public LocalDate start(AssessmentPeriod period) {
        int year = period.getAcademicYear();
        return "autumn".equals(period.getSemester())
                ? LocalDate.of(year, 9, 1) : LocalDate.of(year + 1, 2, 1);
    }

    public LocalDate end(AssessmentPeriod period) {
        int year = period.getAcademicYear() + 1;
        return "autumn".equals(period.getSemester())
                ? LocalDate.of(year, 1, 31) : LocalDate.of(year, 6, 30);
    }

    public boolean covers(Project project, AssessmentPeriod period) {
        return !project.getStartDate().isAfter(end(period))
                && !project.getPlannedEndDate().isBefore(start(period))
                && (project.getActualEndDate() == null || !project.getActualEndDate().isBefore(start(period)));
    }

    @Transactional
    public void schedule(String email, String semester, LocalDateTime deadline) {
        if (!"autumn".equals(semester) && !"spring".equals(semester)) {
            throw new IllegalArgumentException("Выберите семестр.");
        }
        short year = calendar.year(calendar.today());
        AssessmentPeriod period = periods.findLockedByAcademicYearAndSemester(year, semester)
                .orElseGet(AssessmentPeriod::new);
        if (period.getClosedAt() != null || (period.getId() != null
                && !calendar.now().isBefore(period.getSubmissionDeadline()))) {
            throw new IllegalArgumentException("Приём уже завершён. Срок изменить нельзя.");
        }
        period.setAcademicYear(year);
        period.setSemester(semester);
        if (deadline == null || deadline.toLocalDate().isBefore(start(period))
                || deadline.toLocalDate().isAfter(end(period))
                || !deadline.atZone(MOSCOW).toInstant().isAfter(calendar.now())) {
            throw new IllegalArgumentException("Выберите будущее время в пределах соответствующего семестра.");
        }
        period.setCoordinator(directory.coordinator(email));
        period.setSubmissionDeadline(deadline.atZone(MOSCOW).toInstant());
        periods.save(period);
        for (Project project : projects.all()) {
            if (covers(project, period) && !"completed".equals(project.getStatus().getCode())) {
                assessment(project, period);
            }
        }
    }

    // Проект могли создать после назначения общего срока.
    @Transactional
    public Assessment assessment(Project project, AssessmentPeriod period) {
        return assessments.findByProject_IdAndAssessmentPeriod_Id(project.getId(), period.getId())
                .orElseGet(() -> {
                    Assessment assessment = new Assessment();
                    assessment.setProject(project);
                    assessment.setAssessmentPeriod(period);
                    return assessments.save(assessment);
                });
    }
}

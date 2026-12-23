package ru.uniproject.result.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
import ru.uniproject.result.entity.Comment;
import ru.uniproject.result.entity.Evaluation;
import ru.uniproject.result.entity.Result;
import ru.uniproject.result.repository.AssessmentPeriodRepository;
import ru.uniproject.result.repository.AssessmentRepository;
import ru.uniproject.result.repository.CommentRepository;
import ru.uniproject.result.repository.EvaluationRepository;
import ru.uniproject.result.repository.ResultFileRepository;
import ru.uniproject.result.repository.ResultRepository;
import ru.uniproject.user.entity.Student;
import ru.uniproject.user.service.DirectoryService;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    private final AssessmentRepository assessments;
    private final AssessmentPeriodRepository periods;
    private final ResultRepository results;
    private final ResultFileRepository files;
    private final EvaluationRepository evaluations;
    private final CommentRepository comments;
    private final TeamService teams;
    private final DirectoryService directory;
    private final AcademicCalendar calendar;

    public ReviewService(AssessmentRepository assessments, AssessmentPeriodRepository periods,
                         ResultRepository results, ResultFileRepository files,
                         EvaluationRepository evaluations, CommentRepository comments,
                         TeamService teams, DirectoryService directory, AcademicCalendar calendar) {
        this.assessments = assessments;
        this.periods = periods;
        this.results = results;
        this.files = files;
        this.evaluations = evaluations;
        this.comments = comments;
        this.teams = teams;
        this.directory = directory;
        this.calendar = calendar;
    }

    public SemesterGrades semesterGrades(String email) {
        Long studentId = directory.userId(email);
        LocalDate today = calendar.today();
        short year = calendar.year(today);
        boolean spring = calendar.spring(today);
        short previousYear = spring ? year : (short) (year - 1);

        String previous = gradeForSemester(studentId, previousYear, spring ? "autumn" : "spring");
        String current = gradeForSemester(studentId, year, spring ? "spring" : "autumn");
        return new SemesterGrades(previous, current);
    }

    private String gradeForSemester(Long studentId, short year, String semester) {
        List<Short> scores = evaluations.scores(studentId, year, semester, calendar.now());
        return scores.isEmpty() ? "—" : scores.get(0).toString();
    }

    private String restriction(AssessmentPeriod period, boolean complete) {
        if (period.getClosedAt() != null) {
            return "Оценивание за семестр закрыто.";
        }
        if (calendar.now().isBefore(period.getSubmissionDeadline())) {
            return "Оценивание откроется после срока сдачи при наличии обоих файлов.";
        }
        if (!complete) {
            return "Оценивание недоступно. Команда не сдала оба файла в срок.";
        }
        return null;
    }

    // При проверке прошлых семестров важен состав на дату сдачи, а не на сегодня.
    private Map<Long, Student> participants(Long projectId, AssessmentPeriod period) {
        LocalDate day = period.getSubmissionDeadline().atZone(AssessmentService.MOSCOW).toLocalDate();
        Map<Long, Student> students = new LinkedHashMap<>();
        for (ProjectMembership entry : teams.projectHistory(projectId)) {
            if (entry.getPeriod().getStartDate().isAfter(day)
                    || entry.getPeriod().getEndDate().isBefore(day)
                    || entry.getJoinedOn().isAfter(day)
                    || (entry.getLeftOn() != null && !entry.getLeftOn().isAfter(day))
                    || "added_by_mistake".equals(entry.getLeaveReason())) {
                continue;
            }
            students.put(entry.getStudent().getId(), entry.getStudent());
        }
        return students;
    }

    private List<StudentGrade> roster(Long projectId, AssessmentPeriod period, Assessment assessment) {
        Map<Long, Short> scores = new HashMap<>();
        if (assessment != null) {
            for (Evaluation evaluation : evaluations.findByAssessment_Id(assessment.getId())) {
                scores.put(evaluation.getStudent().getId(), evaluation.getScore());
            }
        }
        List<StudentGrade> rows = new ArrayList<>();
        for (Student student : participants(projectId, period).values()) {
            rows.add(new StudentGrade(student.getId(), student.getUser().getFullName(),
                    student.getGroup().getGroupNumber(), scores.get(student.getId())));
        }
        rows.sort(Comparator.comparing(StudentGrade::name));
        return rows;
    }

    Review view(Project project, AssessmentPeriod period, String role, Long studentId, boolean complete) {
        String notice = restriction(period, complete);
        if (!complete || calendar.now().isBefore(period.getSubmissionDeadline())) {
            return new Review(false, false, notice, List.of(), null, null, null);
        }

        Assessment assessment = assessments.findByProject_IdAndAssessmentPeriod_Id(project.getId(), period.getId())
                .orElse(null);
        Short score = null;
        List<StudentGrade> grades = List.of();
        if ("supervisor".equals(role) || "coordinator".equals(role)) {
            grades = roster(project.getId(), period, assessment);
        } else if ("student".equals(role) && assessment != null) {
            score = evaluations.findByAssessment_IdAndStudent_Id(assessment.getId(), studentId)
                    .map(Evaluation::getScore).orElse(null);
        }

        Comment comment = assessment == null ? null : results.findByAssessment_Id(assessment.getId())
                .flatMap(result -> comments.findById(result.getId())).orElse(null);
        return new Review(notice == null, true, notice, grades, score,
                comment == null ? null : comment.getCommentText(),
                comment == null ? null : comment.getCustomer().getUser().getFullName());
    }

    private Assessment available(Long projectId, Long periodId) {
        AssessmentPeriod period = periods.findSharedById(periodId)
                .orElseThrow(() -> new IllegalArgumentException("Аттестация не найдена."));
        boolean complete = files.describeFiles(projectId, periodId).size() == 2;
        String reason = restriction(period, complete);
        if (reason != null) {
            throw new IllegalArgumentException(reason);
        }
        return assessments.findByProject_IdAndAssessmentPeriod_Id(projectId, periodId)
                .orElseThrow(() -> new IllegalArgumentException("У проекта нет такой аттестации."));
    }

    @Transactional
    public void grade(Long projectId, Long periodId, String email, Long studentId, int score) {
        Project project = teams.lockForSubmission(projectId);
        if (project.getSupervisor() == null || !project.getSupervisor().getId().equals(directory.userId(email))) {
            throw new AccessDeniedException("Проект назначен другому руководителю.");
        }
        Assessment assessment = available(projectId, periodId);
        Student student = participants(projectId, assessment.getAssessmentPeriod()).get(studentId);
        if (student == null) {
            throw new IllegalArgumentException("Студент не входил в команду на дату сдачи.");
        }
        if (score < 2 || score > 5) {
            throw new IllegalArgumentException("Выберите оценку от 2 до 5.");
        }
        Evaluation evaluation = evaluations.findByAssessment_IdAndStudent_Id(assessment.getId(), studentId)
                .orElseGet(Evaluation::new);
        evaluation.setAssessment(assessment);
        evaluation.setStudent(student);
        evaluation.setSupervisor(project.getSupervisor());
        evaluation.setScore((short) score);
        evaluation.setEvaluatedAt(calendar.now());
        evaluations.save(evaluation);
    }

    @Transactional
    public void comment(Long projectId, Long periodId, String email, String text) {
        Project project = teams.lockForSubmission(projectId);
        if (project.getCustomer() == null || !project.getCustomer().getId().equals(directory.userId(email))) {
            throw new AccessDeniedException("Проект не связан с этим заказчиком.");
        }
        Assessment assessment = available(projectId, periodId);
        if (text == null || text.isBlank() || text.strip().length() > 4000) {
            throw new IllegalArgumentException("Введите комментарий длиной от 1 до 4000 символов.");
        }
        Result result = results.findByAssessment_Id(assessment.getId())
                .orElseThrow(() -> new IllegalArgumentException("Результат не найден."));
        Comment comment = comments.findById(result.getId()).orElseGet(Comment::new);
        comment.setResult(result);
        comment.setCustomer(project.getCustomer());
        comment.setCommentText(text.strip());
        comment.setCommentedAt(calendar.now());
        comments.save(comment);
    }

    @Transactional
    public void close(Long periodId) {
        AssessmentPeriod period = periods.findLockedById(periodId)
                .orElseThrow(() -> new IllegalArgumentException("Аттестация не найдена."));
        var now = calendar.now();
        if (period.getClosedAt() != null || now.isBefore(period.getSubmissionDeadline())) {
            throw new IllegalArgumentException("Проверьте срок сдачи и состояние аттестации.");
        }
        period.setClosedAt(now);
    }
}

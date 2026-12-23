package ru.uniproject.project.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.uniproject.project.entity.Project;
import ru.uniproject.project.entity.ProjectMembership;
import ru.uniproject.project.entity.ProjectPeriod;
import ru.uniproject.project.repository.ProjectMembershipRepository;
import ru.uniproject.project.repository.ProjectRepository;
import ru.uniproject.user.entity.Student;
import ru.uniproject.user.service.DirectoryService;

@Service
@Transactional(readOnly = true)
public class TeamService {

    private final ProjectRepository projects;
    private final ProjectMembershipRepository memberships;
    private final DirectoryService directory;
    private final AcademicCalendar calendar;
    private final int capacity;

    public TeamService(ProjectRepository projects, ProjectMembershipRepository memberships,
                       DirectoryService directory, AcademicCalendar calendar,
                       @Value("${uniproject.max-team-size:30}") int capacity,
                       @Value("${uniproject.min-team-size:10}") int minimum) {
        this.projects = projects;
        this.memberships = memberships;
        this.directory = directory;
        this.calendar = calendar;
        if (minimum < 1 || capacity < minimum) {
            throw new IllegalArgumentException("Проверьте границы размера команды.");
        }
        this.capacity = capacity;
    }

    public long places(Long id) {
        return Math.max(0, capacity - occupied(id, calendar.today()));
    }

    public int capacity() {
        return capacity;
    }

    public Project project(Long id) {
        return projects.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Проект не найден."));
    }

    public List<ProjectMembership> projectHistory(Long projectId) {
        return memberships.findByProject_IdOrderByJoinedOnDescIdDesc(projectId);
    }

    public List<ProjectMembership> history(String email) {
        LocalDate today = calendar.today();
        return memberships.findByStudent_IdOrderByJoinedOnDesc(directory.userId(email)).stream()
                .filter(entry -> visibleOn(entry, today))
                .toList();
    }

    @Transactional
    public Project lockForSubmission(Long id) {
        return projects.findLockedById(id)
                .orElseThrow(() -> new IllegalArgumentException("Проект не найден."));
    }

    public ProjectMembership current(String email) {
        LocalDate today = calendar.today();
        ProjectMembership entry = reservation(directory.userId(email), today);
        return entry != null && visibleOn(entry, today) ? entry : null;
    }

    private boolean visibleOn(ProjectMembership entry, LocalDate today) {
        if (!entry.getJoinedOn().isAfter(today)) {
            return true;
        }

        // При августовской записи дата вступления в команду приходится на 1 сентября.
        ProjectPeriod period = entry.getPeriod();
        return today.getMonthValue() == 8
                && period.getAcademicYear() == calendar.year(today)
                && !"spring".equals(period.getPeriodKind())
                && period.getRegistrationOpen() != null
                && !today.isBefore(period.getRegistrationOpen())
                && entry.getJoinedOn().equals(period.getStartDate());
    }

    private ProjectMembership reservation(Long studentId, LocalDate today) {
        for (ProjectMembership entry : memberships.findByStudent_IdAndPeriod_AcademicYear(
                studentId, calendar.year(today))) {
            if (reserved(entry, today)) {
                return entry;
            }
        }
        return null;
    }

    // В августе место уже занято, хотя занятия начнутся в сентябре.
    private boolean reserved(ProjectMembership entry, LocalDate today) {
        return entry.getLeftOn() == null && !entry.getPeriod().getEndDate().isBefore(today);
    }

    private long occupied(Long id, LocalDate today) {
        return memberships.countReserved(id, calendar.year(today), today);
    }

    private ProjectPeriod periodFor(Student student, LocalDate today) {
        String kind = "year";
        if (calendar.spring(today)) {
            kind = "spring";
        } else if (calendar.semester(student, today) == student.getStudySemesters() - 1) {
            kind = "autumn";
        }
        return calendar.period(calendar.year(today), kind);
    }

    private String restriction(Student student, ProjectPeriod period, LocalDate today, boolean self) {
        String reason = calendar.restriction(student, today);
        if (reason != null) {
            return reason;
        }
        if (reservation(student.getId(), today) != null) {
            return "За студентом уже закреплён проект.";
        }
        if (self && calendar.spring(today) && calendar.semester(student, today) != 2) {
            return "Весенняя самостоятельная запись открывается для первого курса.";
        }
        if (period == null) {
            return "Координатор ещё не настроил период записи.";
        }
        if (today.isAfter(period.getEndDate())) {
            return "Учебный период завершён.";
        }
        if (self && (!calendar.validDates(period)
                || today.isBefore(period.getRegistrationOpen())
                || today.isAfter(period.getRegistrationClose()))) {
            return "Самостоятельная запись закрыта.";
        }
        return null;
    }

    private String projectRestriction(Project project, ProjectPeriod period, LocalDate today,
                                      long places, boolean self) {
        if (!project.getTopic().isPublished() || project.getSupervisor() == null) {
            return "Нужны опубликованная тема и назначенный руководитель.";
        }
        String status = project.getStatus().getCode();
        if ("completed".equals(status)) {
            return "Проект завершён.";
        }
        if (self && !"forming".equals(status) && !calendar.spring(today)) {
            return "Набор в проект завершён.";
        }
        if (project.getPlannedEndDate().isBefore(today)
                || project.getPlannedEndDate().isBefore(period.getStartDate())
                || project.getStartDate().isAfter(period.getEndDate())) {
            return "Сроки проекта не подходят для этого периода.";
        }
        return places <= 0 ? "Свободных мест нет." : null;
    }

    public Map<Long, List<ProjectChoice>> choices(String email) {
        LocalDate today = calendar.today();
        Student student = directory.student(email);
        ProjectPeriod period = periodFor(student, today);
        String problem = restriction(student, period, today, true);
        Map<Long, List<ProjectChoice>> result = new HashMap<>();
        for (Project project : projects.findAllByOrderByIdDesc()) {
            if (!project.getTopic().isPublished() || project.getSupervisor() == null
                    || "completed".equals(project.getStatus().getCode())) {
                continue;
            }
            long places = Math.max(0, capacity - occupied(project.getId(), today));
            String reason = problem == null
                    ? projectRestriction(project, period, today, places, true) : problem;
            ProjectChoice choice = new ProjectChoice(project.getId(), project.getTitle(),
                    project.getSupervisor().getUser().getFullName(), places, reason);
            result.computeIfAbsent(project.getTopic().getId(), key -> new ArrayList<>()).add(choice);
        }
        return result;
    }

    public ProjectPeriod studentPeriod(String email) {
        ProjectPeriod period = periodFor(directory.student(email), calendar.today());
        return calendar.validDates(period) ? period : null;
    }

    @Transactional
    public void enroll(String email, Long projectId) {
        add(projectId, directory.userId(email), true);
    }

    @Transactional
    public void addStudent(Long projectId, Long studentId) {
        add(projectId, studentId, false);
    }

    private void add(Long projectId, Long studentId, boolean self) {
        // Один порядок блокировок для обоих способов записи.
        Project project = lockProject(projectId);
        Student student = directory.lockStudent(studentId);
        LocalDate today = calendar.today();
        ProjectPeriod period = periodFor(student, today);
        String reason = restriction(student, period, today, self);
        if (reason == null) {
            reason = projectRestriction(project, period, today, capacity - occupied(projectId, today), self);
        }
        if (reason != null) {
            throw new IllegalArgumentException(reason);
        }

        saveMembership(project, student, period, today);
    }

    private void saveMembership(Project project, Student student, ProjectPeriod period, LocalDate today) {
        ProjectMembership entry = new ProjectMembership();
        entry.setStudent(student);
        entry.setProject(project);
        entry.setPeriod(period);
        entry.setJoinedOn(today.isBefore(period.getStartDate()) ? period.getStartDate() : today);
        memberships.save(entry);
    }

    private boolean missedRegistration(Student student, ProjectPeriod period, LocalDate today) {
        if (!calendar.validDates(period) || !today.isAfter(period.getRegistrationClose())) {
            return false;
        }
        if (calendar.spring(today) && calendar.semester(student, today) != 2) {
            return false;
        }
        return restriction(student, period, today, false) == null;
    }

    public List<Student> unassigned() {
        LocalDate today = calendar.today();
        List<Student> result = new ArrayList<>();
        for (Student student : directory.students()) {
            if (missedRegistration(student, periodFor(student, today), today)) {
                result.add(student);
            }
        }
        return result;
    }

    @Transactional
    public String allocate(Long studentId) {
        LocalDate today = calendar.today();
        // Как и при ручном добавлении, сначала блокируем проекты, затем студента.
        List<Project> candidates = new ArrayList<>();
        for (Long id : projects.findAllocationCandidates()) {
            projects.findLockedById(id).ifPresent(candidates::add);
        }
        Student student = directory.lockStudent(studentId);
        ProjectPeriod period = periodFor(student, today);
        if (!missedRegistration(student, period, today)) {
            throw new IllegalArgumentException(
                    "Распределение доступно после закрытия записи для студентов без проекта."
            );
        }
        Collections.shuffle(candidates);
        for (Project project : candidates) {
            long places = capacity - occupied(project.getId(), today);
            if (projectRestriction(project, period, today, places, false) == null) {
                saveMembership(project, student, period, today);
                return student.getUser().getFullName() + " — «" + project.getTitle() + "».";
            }
        }
        throw new IllegalArgumentException("Нет подходящих проектов со свободными местами.");
    }

    private Project lockProject(Long id) {
        Project project = projects.findLockedById(id)
                .orElseThrow(() -> new IllegalArgumentException("Проект не найден."));
        if ("completed".equals(project.getStatus().getCode())) {
            throw new IllegalArgumentException("Состав завершённого проекта менять нельзя.");
        }
        return project;
    }

    public List<TeamMember> roster(Long projectId) {
        LocalDate today = calendar.today();
        List<TeamMember> result = new ArrayList<>();
        for (ProjectMembership entry : memberships.findByProject_IdOrderByJoinedOnDescIdDesc(projectId)) {
            Student student = entry.getStudent();
            String reason = entry.getLeftOn() == null ? removalReason(student, today) : entry.getLeaveReason();
            boolean removable = entry.getLeftOn() == null && reason != null
                    && entry.getPeriod().getAcademicYear() == calendar.year(today);
            LocalDate end = entry.getLeftOn() == null ? entry.getPeriod().getEndDate() : entry.getLeftOn();
            result.add(new TeamMember(entry.getId(), student.getUser().getFullName(),
                    student.getGroup().getGroupNumber(), entry.getJoinedOn(), end,
                    reason, removable, reserved(entry, today)));
        }
        return result;
    }

    private String removalReason(Student student, LocalDate today) {
        if ("expelled".equals(student.getStudyStatus())) {
            return "expelled";
        }
        if (calendar.semester(student, today) == student.getStudySemesters()) {
            return "final_semester";
        }
        return null;
    }

    @Transactional
    public void remove(Long projectId, Long membershipId) {
        lockProject(projectId);
        ProjectMembership entry = memberships.findById(membershipId)
                .orElseThrow(() -> new IllegalArgumentException("Участник не найден."));
        LocalDate today = calendar.today();
        if (!entry.getProject().getId().equals(projectId) || entry.getLeftOn() != null
                || entry.getPeriod().getAcademicYear() != calendar.year(today)) {
            throw new IllegalArgumentException("Проверьте проект и период участия.");
        }
        Student student = directory.lockStudent(entry.getStudent().getId());
        String reason = removalReason(student, today);
        if (reason == null) {
            throw new IllegalArgumentException("Исключение возможно при отчислении или в выпускном семестре.");
        }
        entry.setLeftOn(today.isBefore(entry.getJoinedOn()) ? entry.getJoinedOn() : today);
        entry.setLeaveReason(reason);
    }
}

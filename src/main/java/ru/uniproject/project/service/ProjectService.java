package ru.uniproject.project.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.uniproject.project.entity.Project;
import ru.uniproject.project.repository.ProjectMembershipRepository;
import ru.uniproject.project.repository.ProjectRepository;
import ru.uniproject.project.repository.ProjectStatusRepository;
import ru.uniproject.project.repository.SupervisorLoad;
import ru.uniproject.topic.service.TopicService;
import ru.uniproject.user.entity.Supervisor;
import ru.uniproject.user.service.DirectoryService;

@Service
@Transactional(readOnly = true)
public class ProjectService {

    private final AcademicCalendar calendar;
    private final ProjectRepository projects;
    private final ProjectStatusRepository statuses;
    private final ProjectMembershipRepository memberships;
    private final TopicService topics;
    private final DirectoryService directory;

    @Value("${uniproject.max-supervisor-projects:3}")
    private int supervisorLimit;

    @Value("${uniproject.min-team-size:10}")
    private int minTeamSize;

    public ProjectService(ProjectRepository projects, ProjectStatusRepository statuses,
                          ProjectMembershipRepository memberships, TopicService topics,
                          DirectoryService directory, AcademicCalendar calendar) {
        this.calendar = calendar;
        this.projects = projects;
        this.statuses = statuses;
        this.memberships = memberships;
        this.topics = topics;
        this.directory = directory;
    }

    public List<Project> all() {
        return projects.findAllByOrderByIdDesc();
    }

    public List<Project> forSupervisor(String email) {
        return projects.findBySupervisor_Id(directory.userId(email));
    }

    public List<Project> forCustomer(String email) {
        return projects.findByCustomer_Id(directory.userId(email));
    }

    public Project supervisedProject(Long id, String email) {
        Project project = projects.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Проект не найден."));
        checkSupervisor(project, email);
        return project;
    }

    @Transactional
    public Project lockSupervisedProject(Long id, String email) {
        Project project = projects.findLockedById(id)
                .orElseThrow(() -> new IllegalArgumentException("Проект не найден."));
        checkSupervisor(project, email);
        if ("completed".equals(project.getStatus().getCode())) {
            throw new IllegalArgumentException("Проект завершён. Изменять этапы нельзя.");
        }
        return project;
    }

    private void checkSupervisor(Project project, String email) {
        if (project.getSupervisor() == null
                || !project.getSupervisor().getId().equals(directory.userId(email))) {
            throw new AccessDeniedException("Проект назначен другому руководителю.");
        }
    }

    public int supervisorLimit() {
        return supervisorLimit;
    }

    public Map<Long, Long> loads() {
        Map<Long, Long> counts = new HashMap<>();
        for (SupervisorLoad row : projects.currentLoads()) {
            counts.put(row.getSupervisorId(), row.getTotal());
        }
        return counts;
    }

    @Transactional
    public void create(String email, Long topicId, String title, LocalDate start, LocalDate end) {
        if (title.isBlank() || title.strip().length() > 250) {
            throw new IllegalArgumentException("Укажите название проекта до 250 символов.");
        }
        if (start == null || end == null || end.isBefore(start)) {
            throw new IllegalArgumentException("Укажите даты проекта. Проверьте порядок дат.");
        }

        Project project = new Project();
        project.setTitle(title.strip());
        project.setTopic(topics.publishedTopic(topicId));
        project.setCoordinator(directory.coordinator(email));
        project.setStartDate(start);
        project.setPlannedEndDate(end);
        project.setStatus(statuses.getReferenceById("forming"));
        projects.save(project);
    }

    @Transactional
    public void assign(Long id, Long supervisorId, Long customerId) {
        Project project = lockActiveProject(id);
        if (project.getSupervisor() == null || !supervisorId.equals(project.getSupervisor().getId())) {
            // До завершения транзакции другие назначения этому руководителю ждут.
            Supervisor supervisor = directory.lockSupervisor(supervisorId);
            long count = projects.countBySupervisor_IdAndStatus_CodeNot(supervisorId, "completed");
            if (count >= supervisorLimit) {
                throw new IllegalArgumentException(
                        "Руководитель уже достиг лимита активных проектов (" + supervisorLimit + ")."
                );
            }
            project.setSupervisor(supervisor);
        }
        project.setCustomer(customerId == null ? null : directory.customer(customerId));
    }

    @Transactional
    public void changeStatus(Long id, String target) {
        Project project = lockActiveProject(id);
        String current = project.getStatus().getCode();
        LocalDate today = calendar.today();

        if ("forming".equals(current) && "in_progress".equals(target)) {
            if (project.getSupervisor() == null) {
                throw new IllegalArgumentException("Сначала назначьте руководителя.");
            }
            long count = memberships.countActive(id, today);
            if (count < minTeamSize) {
                throw new IllegalArgumentException(
                        "Для начала работы нужно не менее " + minTeamSize + " студентов. Сейчас в команде " + count + "."
                );
            }
        } else if ("in_progress".equals(current) && "completed".equals(target)) {
            if (today.isBefore(project.getStartDate())) {
                throw new IllegalArgumentException("Дата начала проекта ещё не наступила.");
            }
            project.setActualEndDate(today);
        } else {
            throw new IllegalArgumentException("Недопустимый переход между статусами.");
        }
        project.setStatus(statuses.getReferenceById(target));
    }

    private Project lockActiveProject(Long id) {
        Project project = projects.findLockedById(id)
                .orElseThrow(() -> new IllegalArgumentException("Проект не найден."));
        if ("completed".equals(project.getStatus().getCode())) {
            throw new IllegalArgumentException("Проект уже завершён.");
        }
        return project;
    }
}

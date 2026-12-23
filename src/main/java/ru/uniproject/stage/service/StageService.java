package ru.uniproject.stage.service;

import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.uniproject.project.entity.Project;
import ru.uniproject.project.entity.ProjectMembership;
import ru.uniproject.project.service.AcademicCalendar;
import ru.uniproject.project.service.ProjectService;
import ru.uniproject.project.service.TeamService;
import ru.uniproject.stage.entity.Stage;
import ru.uniproject.stage.repository.StageRepository;
import ru.uniproject.stage.repository.StageStatusRepository;

@Service
@Transactional(readOnly = true)
public class StageService {

    private final StageRepository stages;
    private final StageStatusRepository statuses;
    private final ProjectService projects;
    private final TeamService teams;
    private final AcademicCalendar calendar;

    public StageService(StageRepository stages, StageStatusRepository statuses,
                        ProjectService projects, TeamService teams, AcademicCalendar calendar) {
        this.stages = stages;
        this.statuses = statuses;
        this.projects = projects;
        this.teams = teams;
        this.calendar = calendar;
    }

    public StagePlan forSupervisor(Long projectId, String email) {
        return plan(projects.supervisedProject(projectId, email));
    }

    public StagePlan forStudent(String email) {
        ProjectMembership membership = teams.current(email);
        if (membership == null) {
            throw new IllegalArgumentException("Сначала выберите проект.");
        }
        return plan(membership.getProject());
    }

    public StagePlan forCoordinator(Long projectId) {
        return plan(teams.project(projectId));
    }

    private StagePlan plan(Project project) {
        return new StagePlan(project.getId(), project.getTitle(),
                project.getStartDate(), project.getPlannedEndDate(),
                "completed".equals(project.getStatus().getCode()),
                stages.findByProject_IdOrderByDueDateAsc(project.getId()));
    }

    @Transactional
    public void create(Long projectId, String email, String title, LocalDate dueDate) {
        Project project = projects.lockSupervisedProject(projectId, email);
        if (title == null || title.isBlank() || title.strip().length() > 250) {
            throw new IllegalArgumentException("Укажите название этапа длиной до 250 символов.");
        }
        if (dueDate == null || dueDate.isBefore(project.getStartDate())
                || dueDate.isAfter(project.getPlannedEndDate())) {
            throw new IllegalArgumentException("Срок этапа должен попадать в период проекта.");
        }

        Stage stage = new Stage();
        stage.setProject(project);
        stage.setTitle(title.strip());
        stage.setDueDate(dueDate);
        stage.setStatus(statuses.getReferenceById("not_started"));
        stages.save(stage);
    }

    @Transactional
    public void changeStatus(Long projectId, Long stageId, String email, String target) {
        // Блокировка проекта также защищает от одновременной смены руководителя.
        projects.lockSupervisedProject(projectId, email);
        Stage stage = stages.findByIdAndProject_Id(stageId, projectId)
                .orElseThrow(() -> new IllegalArgumentException("Этап не найден в этом проекте."));
        String current = stage.getStatus().getCode();

        if ("in_progress".equals(current) && "completed".equals(target)) {
            stage.setCompletedOn(calendar.today());
        } else if (!"not_started".equals(current) || !"in_progress".equals(target)) {
            throw new IllegalArgumentException("Такой переход недоступен. Проверьте текущий статус этапа.");
        }
        stage.setStatus(statuses.getReferenceById(target));
    }
}

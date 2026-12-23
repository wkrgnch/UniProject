package ru.uniproject.project.service;

import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.uniproject.project.entity.ProjectMembership;
import ru.uniproject.user.entity.AcademicGroup;
import ru.uniproject.user.entity.Student;
import ru.uniproject.user.service.DirectoryService;

@Service
@Transactional(readOnly = true)
public class ProfileService {

    private final AcademicCalendar calendar;
    private final DirectoryService directory;
    private final TeamService teams;

    public ProfileService(AcademicCalendar calendar, DirectoryService directory, TeamService teams) {
        this.calendar = calendar;
        this.directory = directory;
        this.teams = teams;
    }

    public StudentOverview student(String email) {
        Student student = directory.student(email);
        AcademicGroup group = student.getGroup();
        LocalDate today = calendar.today();
        int semester = calendar.semester(student, today);
        boolean enrolled = "studying".equals(student.getStudyStatus())
                && semester > 0 && semester <= student.getStudySemesters();

        String title = null;
        String supervisor = null;
        LocalDate end = null;
        ProjectMembership membership = teams.current(email);
        if (membership != null) {
            var project = membership.getProject();
            title = project.getTitle();
            end = membership.getPeriod().getEndDate();
            if (project.getSupervisor() != null) {
                supervisor = project.getSupervisor().getUser().getFullName();
            }
        }

        return new StudentOverview(status(student.getStudyStatus()), group.getGroupNumber(),
                group.getFieldOfStudy(), group.getSpecialization(),
                "bachelor".equals(student.getEducationLevel()) ? "Бакалавриат" : "Специалитет",
                student.getAdmissionYear(), duration(student.getStudySemesters()),
                enrolled ? (semester + 1) / 2 : null, enrolled ? semester : null,
                title, supervisor, end, calendar.restriction(student, today));
    }

    private String status(String code) {
        return switch (code) {
            case "studying" -> "Учится";
            case "academic_leave" -> "Академический отпуск";
            case "expelled" -> "Отчисление";
            case "graduated" -> "Обучение завершено";
            default -> "Статус не указан";
        };
    }

    private String duration(int semesters) {
        int years = semesters / 2;
        String unit = switch (years) {
            case 1 -> " год";
            case 2, 3, 4 -> " года";
            default -> " лет";
        };
        return years + unit + (semesters % 2 == 0 ? "" : " 6 месяцев");
    }
}

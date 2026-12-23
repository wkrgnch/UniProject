package ru.uniproject.project.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.uniproject.project.entity.ProjectPeriod;
import ru.uniproject.project.repository.ProjectPeriodRepository;
import ru.uniproject.user.entity.Coordinator;
import ru.uniproject.user.entity.Student;
import ru.uniproject.user.service.DirectoryService;

@Service
public class AcademicCalendar {

    private final ProjectPeriodRepository periods;
    private final DirectoryService directory;
    private final LocalDate localDate;

    public AcademicCalendar(ProjectPeriodRepository periods, DirectoryService directory,
                            Environment environment) {
        this.periods = periods;
        this.directory = directory;
        String date = environment.getProperty("uniproject.local-date");
        this.localDate = environment.matchesProfiles("local") && date != null
                ? LocalDate.parse(date) : null;
    }

    public Instant now() {
        ZonedDateTime time = ZonedDateTime.now(ZoneId.of("Europe/Moscow"));
        return localDate == null ? time.toInstant() : time.with(localDate).toInstant();
    }

    public LocalDate today() {
        return localDate == null ? LocalDate.now(ZoneId.of("Europe/Moscow")) : localDate;
    }

    public short year(LocalDate date) {
        return (short) date.minusMonths(7).getYear();
    }

    public boolean spring(LocalDate date) {
        return date.getMonthValue() >= 2 && date.getMonthValue() <= 7;
    }

    public int semester(Student student, LocalDate date) {
        int completedYears = year(date) - student.getAdmissionYear();
        return 2 * completedYears + (spring(date) ? 2 : 1);
    }

    public String restriction(Student student, LocalDate date) {
        if (!"studying".equals(student.getStudyStatus())) {
            return "Для записи нужен статус «Учится».";
        }
        int semester = semester(student, date);
        if (semester < 1 || semester > student.getStudySemesters()) {
            return "Дата вне срока обучения.";
        }
        if (semester == 1) {
            return "Первокурсники участвуют в проектной деятельности со второго семестра.";
        }
        if (semester == student.getStudySemesters()) {
            return "В выпускном семестре участие в проектной деятельности недоступно.";
        }
        return null;
    }

    public ProjectPeriod period(short year, String kind) {
        return periods.findByAcademicYearAndPeriodKind(year, kind).orElse(null);
    }

    public RegistrationWindow window(short year, boolean spring) {
        if (spring) {
            return new RegistrationWindow(LocalDate.of(year + 1, 2, 1), LocalDate.of(year + 1, 2, 10));
        }
        return new RegistrationWindow(LocalDate.of(year, 8, 25), LocalDate.of(year, 9, 5));
    }

    public boolean validDates(ProjectPeriod period) {
        if (period == null) {
            return false;
        }
        boolean spring = "spring".equals(period.getPeriodKind());
        return window(period.getAcademicYear(), spring)
                .accepts(period.getRegistrationOpen(), period.getRegistrationClose());
    }

    @Transactional
    public void configure(String email, String kind, LocalDate open, LocalDate close) {
        short year = year(today());
        boolean spring = "spring".equals(kind);
        if (!spring && !"year".equals(kind)) {
            throw new IllegalArgumentException("Выберите период записи.");
        }
        if (!window(year, spring).accepts(open, close)) {
            throw new IllegalArgumentException(
                    "Выберите от одного до четырёх дней подряд в разрешённом диапазоне. Обе даты включены."
            );
        }

        Coordinator coordinator = directory.coordinator(email);
        LocalDate start = spring ? LocalDate.of(year + 1, 2, 1) : LocalDate.of(year, 9, 1);
        save(coordinator, year, kind, start, LocalDate.of(year + 1, 6, 30), open, close);
        if (!spring) {
            // Для выпускного курса участие заканчивается до начала последнего семестра.
            save(coordinator, year, "autumn", start, LocalDate.of(year + 1, 1, 31), open, close);
        }
    }

    private void save(Coordinator owner, short year, String kind, LocalDate start,
                      LocalDate end, LocalDate open, LocalDate close) {
        ProjectPeriod period = period(year, kind);
        if (period == null) {
            period = new ProjectPeriod();
            period.setCoordinator(owner);
            period.setAcademicYear(year);
            period.setPeriodKind(kind);
            period.setStartDate(start);
            period.setEndDate(end);
        }
        if (close.isAfter(period.getEndDate())) {
            throw new IllegalArgumentException("Запись не может закончиться позднее учебного периода.");
        }
        period.setRegistrationOpen(open);
        period.setRegistrationClose(close);
        periods.save(period);
    }
}

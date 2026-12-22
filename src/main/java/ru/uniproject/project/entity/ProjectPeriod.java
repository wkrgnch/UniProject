package ru.uniproject.project.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import ru.uniproject.user.entity.Coordinator;

@Entity
@Table(name = "project_periods", schema = "uniproject")
public class ProjectPeriod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "period_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coordinator_id", nullable = false)
    private Coordinator coordinator;

    @Column(name = "academic_year", nullable = false)
    private short academicYear;

    @Column(name = "period_kind", nullable = false, length = 20)
    private String periodKind;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "registration_open", nullable = false)
    private LocalDate registrationOpen;

    @Column(name = "registration_close", nullable = false)
    private LocalDate registrationClose;

    public Long getId() {
        return id;
    }

    public Coordinator getCoordinator() {
        return coordinator;
    }

    public void setCoordinator(Coordinator coordinator) {
        this.coordinator = coordinator;
    }

    public short getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(short academicYear) {
        this.academicYear = academicYear;
    }

    public String getPeriodKind() {
        return periodKind;
    }

    public void setPeriodKind(String periodKind) {
        this.periodKind = periodKind;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public LocalDate getRegistrationOpen() {
        return registrationOpen;
    }

    public void setRegistrationOpen(LocalDate registrationOpen) {
        this.registrationOpen = registrationOpen;
    }

    public LocalDate getRegistrationClose() {
        return registrationClose;
    }

    public void setRegistrationClose(LocalDate registrationClose) {
        this.registrationClose = registrationClose;
    }
}

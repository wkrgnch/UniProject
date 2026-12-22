package ru.uniproject.user.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "students", schema = "uniproject")
public class Student {

    @Id
    @Column(name = "user_id")
    private Long id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "admission_year", nullable = false)
    private short admissionYear;

    @Column(name = "education_level", nullable = false, length = 20)
    private String educationLevel;

    @Column(name = "study_semesters", nullable = false)
    private short studySemesters;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private AcademicGroup group;

    @Column(name = "study_status", nullable = false, length = 20)
    private String studyStatus = "studying";

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public short getAdmissionYear() {
        return admissionYear;
    }

    public void setAdmissionYear(short admissionYear) {
        this.admissionYear = admissionYear;
    }

    public String getEducationLevel() {
        return educationLevel;
    }

    public void setEducationLevel(String educationLevel) {
        this.educationLevel = educationLevel;
    }

    public short getStudySemesters() {
        return studySemesters;
    }

    public void setStudySemesters(short studySemesters) {
        this.studySemesters = studySemesters;
    }

    public AcademicGroup getGroup() {
        return group;
    }

    public void setGroup(AcademicGroup group) {
        this.group = group;
    }

    public String getStudyStatus() {
        return studyStatus;
    }

    public void setStudyStatus(String studyStatus) {
        this.studyStatus = studyStatus;
    }
}

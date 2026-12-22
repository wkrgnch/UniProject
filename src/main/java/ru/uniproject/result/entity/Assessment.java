package ru.uniproject.result.entity;

import jakarta.persistence.*;
import ru.uniproject.project.entity.Project;

@Entity
@Table(name = "assessments", schema = "uniproject")
public class Assessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assessment_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_period_id", nullable = false)
    private AssessmentPeriod assessmentPeriod;

    public Long getId() {
        return id;
    }

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
    }

    public AssessmentPeriod getAssessmentPeriod() {
        return assessmentPeriod;
    }

    public void setAssessmentPeriod(AssessmentPeriod assessmentPeriod) {
        this.assessmentPeriod = assessmentPeriod;
    }
}

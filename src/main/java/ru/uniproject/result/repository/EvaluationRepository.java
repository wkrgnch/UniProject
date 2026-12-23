package ru.uniproject.result.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.uniproject.result.entity.Evaluation;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {

    Optional<Evaluation> findByAssessment_IdAndStudent_Id(Long assessmentId, Long studentId);

    List<Evaluation> findByAssessment_Id(Long assessmentId);

    @Query("""
            select e.score from Evaluation e
            where e.student.id = :studentId
              and e.assessment.assessmentPeriod.academicYear = :year
              and e.assessment.assessmentPeriod.semester = :semester
              and e.assessment.assessmentPeriod.submissionDeadline <= :now
            order by e.evaluatedAt desc
            """)
    List<Short> scores(@Param("studentId") Long studentId, @Param("year") short year,
                       @Param("semester") String semester, @Param("now") Instant now);
}

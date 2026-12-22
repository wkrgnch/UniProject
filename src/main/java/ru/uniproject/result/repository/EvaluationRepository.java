package ru.uniproject.result.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.result.entity.Evaluation;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {

    Optional<Evaluation> findByAssessment_IdAndStudent_Id(Long assessmentId, Long studentId);
}

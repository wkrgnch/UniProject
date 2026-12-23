package ru.uniproject.result.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.result.entity.Assessment;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {

    List<Assessment> findByProject_Id(Long projectId);

    Optional<Assessment> findByProject_IdAndAssessmentPeriod_Id(Long projectId, Long periodId);
}

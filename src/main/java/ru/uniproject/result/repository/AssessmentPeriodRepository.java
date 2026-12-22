package ru.uniproject.result.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.result.entity.AssessmentPeriod;

public interface AssessmentPeriodRepository extends JpaRepository<AssessmentPeriod, Long> {
}

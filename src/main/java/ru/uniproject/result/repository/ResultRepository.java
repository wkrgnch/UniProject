package ru.uniproject.result.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.result.entity.Result;

public interface ResultRepository extends JpaRepository<Result, Long> {

    Optional<Result> findByAssessment_Id(Long assessmentId);
}

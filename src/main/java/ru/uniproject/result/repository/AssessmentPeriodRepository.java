package ru.uniproject.result.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import ru.uniproject.result.entity.AssessmentPeriod;

public interface AssessmentPeriodRepository extends JpaRepository<AssessmentPeriod, Long> {

    List<AssessmentPeriod> findAllByOrderBySubmissionDeadlineDesc();

    @Lock(LockModeType.PESSIMISTIC_READ)
    Optional<AssessmentPeriod> findSharedById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AssessmentPeriod> findLockedByAcademicYearAndSemester(short year, String semester);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AssessmentPeriod> findLockedById(Long id);
}

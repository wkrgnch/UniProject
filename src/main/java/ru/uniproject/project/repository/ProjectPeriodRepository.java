package ru.uniproject.project.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.project.entity.ProjectPeriod;

public interface ProjectPeriodRepository extends JpaRepository<ProjectPeriod, Long> {

    Optional<ProjectPeriod> findByAcademicYearAndPeriodKind(short year, String kind);
}

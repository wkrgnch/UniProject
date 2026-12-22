package ru.uniproject.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.project.entity.ProjectPeriod;

public interface ProjectPeriodRepository extends JpaRepository<ProjectPeriod, Long> {
}

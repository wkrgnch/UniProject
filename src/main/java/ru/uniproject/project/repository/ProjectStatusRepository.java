package ru.uniproject.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.project.entity.ProjectStatus;

public interface ProjectStatusRepository extends JpaRepository<ProjectStatus, String> {
}

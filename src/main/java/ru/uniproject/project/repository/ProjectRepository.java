package ru.uniproject.project.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.project.entity.Project;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findBySupervisor_Id(Long supervisorId);

    List<Project> findByCustomer_Id(Long customerId);
}

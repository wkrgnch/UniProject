package ru.uniproject.project.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.project.entity.ProjectMembership;

public interface ProjectMembershipRepository extends JpaRepository<ProjectMembership, Long> {

    List<ProjectMembership> findByStudent_IdOrderByJoinedOnDesc(Long studentId);

    List<ProjectMembership> findByProject_IdAndPeriod_Id(Long projectId, Long periodId);
}

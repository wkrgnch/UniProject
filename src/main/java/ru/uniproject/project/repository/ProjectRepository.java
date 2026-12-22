package ru.uniproject.project.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.uniproject.project.entity.Project;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @EntityGraph(attributePaths = {"topic", "status", "supervisor.user", "customer"})
    List<Project> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"topic", "status", "supervisor.user", "customer"})
    List<Project> findBySupervisor_Id(Long supervisorId);

    @EntityGraph(attributePaths = {"topic", "status", "supervisor.user", "customer"})
    List<Project> findByCustomer_Id(Long customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Project> findLockedById(Long id);

    long countBySupervisor_IdAndStatus_CodeNot(Long supervisorId, String code);

    @Query("""
            select p.supervisor.id as supervisorId, count(p) as total
            from Project p
            where p.supervisor is not null and p.status.code <> 'completed'
            group by p.supervisor.id
            """)
    List<SupervisorLoad> currentLoads();

    @Query("""
            select p.id from Project p
            where p.status.code in ('forming', 'in_progress')
              and p.topic.published = true
              and p.supervisor is not null
            order by p.id
            """)
    List<Long> findAllocationCandidates();
}

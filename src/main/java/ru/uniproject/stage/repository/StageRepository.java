package ru.uniproject.stage.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.stage.entity.Stage;

public interface StageRepository extends JpaRepository<Stage, Long> {

    @EntityGraph(attributePaths = "status")
    List<Stage> findByProject_IdOrderByDueDateAsc(Long projectId);

    Optional<Stage> findByIdAndProject_Id(Long id, Long projectId);
}

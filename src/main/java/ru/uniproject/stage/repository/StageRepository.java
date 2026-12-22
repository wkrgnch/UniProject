package ru.uniproject.stage.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.stage.entity.Stage;

public interface StageRepository extends JpaRepository<Stage, Long> {

    List<Stage> findByProject_IdOrderByDueDateAsc(Long projectId);
}

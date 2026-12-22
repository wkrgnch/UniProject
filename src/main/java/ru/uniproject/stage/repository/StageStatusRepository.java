package ru.uniproject.stage.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.stage.entity.StageStatus;

public interface StageStatusRepository extends JpaRepository<StageStatus, String> {
}

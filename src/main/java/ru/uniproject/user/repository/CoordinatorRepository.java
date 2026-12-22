package ru.uniproject.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.user.entity.Coordinator;

public interface CoordinatorRepository extends JpaRepository<Coordinator, Long> {
}

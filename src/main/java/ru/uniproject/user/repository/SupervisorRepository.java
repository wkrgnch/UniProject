package ru.uniproject.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.user.entity.Supervisor;

public interface SupervisorRepository extends JpaRepository<Supervisor, Long> {
}

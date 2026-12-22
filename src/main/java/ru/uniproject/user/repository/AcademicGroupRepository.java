package ru.uniproject.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.user.entity.AcademicGroup;

public interface AcademicGroupRepository extends JpaRepository<AcademicGroup, Long> {
}

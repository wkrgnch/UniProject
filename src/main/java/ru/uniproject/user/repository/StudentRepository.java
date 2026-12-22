package ru.uniproject.user.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import ru.uniproject.user.entity.Student;

public interface StudentRepository extends JpaRepository<Student, Long> {

    List<Student> findByStudyStatus(String studyStatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Student> findLockedById(Long id);

    @EntityGraph(attributePaths = {"user", "group"})
    List<Student> findAllByOrderByUser_FullNameAsc();
}

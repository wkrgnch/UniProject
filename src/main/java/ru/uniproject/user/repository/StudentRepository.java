package ru.uniproject.user.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.user.entity.Student;

public interface StudentRepository extends JpaRepository<Student, Long> {

    List<Student> findByStudyStatus(String studyStatus);
}

package ru.uniproject.result.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.result.entity.Comment;

public interface CommentRepository extends JpaRepository<Comment, Long> {
}

package ru.uniproject.result.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.result.entity.ResultFile;

public interface ResultFileRepository extends JpaRepository<ResultFile, Long> {

    Optional<ResultFile> findByResult_IdAndFileKind(Long resultId, String fileKind);
}

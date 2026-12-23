package ru.uniproject.result.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.uniproject.result.entity.ResultFile;

public interface ResultFileRepository extends JpaRepository<ResultFile, Long> {

    Optional<ResultFile> findByResult_IdAndFileKind(Long resultId, String fileKind);

    @Query("""
            select f.id as id, f.fileKind as kind, f.fileName as name,
                   f.fileSize as size, f.uploadedAt as uploadedAt,
                   f.uploadedBy.user.fullName as author
            from ResultFile f
            where f.result.assessment.project.id = :projectId
              and f.result.assessment.assessmentPeriod.id = :periodId
            """)
    List<FileInfo> describeFiles(@Param("projectId") Long projectId, @Param("periodId") Long periodId);
}

package ru.uniproject.project.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.uniproject.project.entity.ProjectMembership;

public interface ProjectMembershipRepository extends JpaRepository<ProjectMembership, Long> {

    List<ProjectMembership> findByStudent_IdOrderByJoinedOnDesc(Long studentId);

    List<ProjectMembership> findByProject_IdAndPeriod_Id(Long projectId, Long periodId);

    @Query("""
            select count(distinct m.student.id)
            from ProjectMembership m
            where m.project.id = :projectId
              and m.period.startDate <= :day and m.period.endDate >= :day
              and m.joinedOn <= :day and (m.leftOn is null or m.leftOn > :day)
              and m.student.studyStatus = 'studying'
              and (m.leaveReason is null or m.leaveReason <> 'added_by_mistake')
            """)
    long countActive(@Param("projectId") Long projectId, @Param("day") LocalDate day);

    @EntityGraph(attributePaths = {"student.user", "student.group", "period"})
    List<ProjectMembership> findByProject_IdOrderByJoinedOnDescIdDesc(Long projectId);

    @EntityGraph(attributePaths = {"project.topic", "period"})
    List<ProjectMembership> findByStudent_IdAndPeriod_AcademicYear(Long studentId, short year);

    @Query("""
            select count(m) from ProjectMembership m
            where m.project.id = :projectId
              and m.period.academicYear = :year
              and m.period.endDate >= :day
              and m.leftOn is null
            """)
    long countReserved(@Param("projectId") Long projectId, @Param("year") short year,
                       @Param("day") LocalDate day);
}

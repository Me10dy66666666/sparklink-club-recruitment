package com.sparklink.recruit.repository;

import com.sparklink.recruit.domain.Recruitment;
import com.sparklink.recruit.domain.RecruitmentStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecruitmentRepository extends JpaRepository<Recruitment, Long> {

    @EntityGraph(attributePaths = "club")
    List<Recruitment> findByStatusOrderByDeadlineAsc(RecruitmentStatus status);

    @EntityGraph(attributePaths = "club")
    List<Recruitment> findByClubIdOrderByDeadlineAsc(Long clubId);

    @EntityGraph(attributePaths = "club")
    @Query("select r from Recruitment r order by r.deadline asc, r.id asc")
    List<Recruitment> findAllWithClub();

    @EntityGraph(attributePaths = "club")
    @Query("select r from Recruitment r where r.id = :id")
    Optional<Recruitment> findWithClubById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "club")
    @Query("select r from Recruitment r where r.id = :id")
    Optional<Recruitment> findByIdForUpdate(@Param("id") Long id);

    long countByStatus(RecruitmentStatus status);
}

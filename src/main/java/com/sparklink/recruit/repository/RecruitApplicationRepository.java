package com.sparklink.recruit.repository;

import com.sparklink.recruit.domain.ApplicationStatus;
import com.sparklink.recruit.domain.RecruitApplication;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecruitApplicationRepository extends JpaRepository<RecruitApplication, Long> {

    @EntityGraph(attributePaths = {"recruitment", "recruitment.club"})
    List<RecruitApplication> findByApplicantIdOrderByUpdatedAtDesc(Long applicantId);

    @EntityGraph(attributePaths = {"recruitment", "recruitment.club"})
    Optional<RecruitApplication> findByRecruitmentIdAndApplicantId(Long recruitmentId, Long applicantId);

    @Query("""
            select a from RecruitApplication a
            join fetch a.recruitment r
            join fetch r.club c
            join fetch a.applicant
            where c.id = :clubId
            order by a.updatedAt desc, a.id desc
            """)
    List<RecruitApplication> findAllForClub(@Param("clubId") Long clubId);

    @Query("""
            select a from RecruitApplication a
            join fetch a.recruitment r
            join fetch r.club c
            join fetch a.applicant
            where a.id = :id
            """)
    Optional<RecruitApplication> findDetailById(@Param("id") Long id);

    boolean existsByRecruitmentId(Long recruitmentId);

    long countByRecruitmentIdAndStatus(Long recruitmentId, ApplicationStatus status);

    @Query("""
            select a.recruitment.id, a.status, count(a)
            from RecruitApplication a
            where a.recruitment.id in :recruitmentIds
            group by a.recruitment.id, a.status
            """)
    List<Object[]> countByRecruitmentIds(@Param("recruitmentIds") Collection<Long> recruitmentIds);
}

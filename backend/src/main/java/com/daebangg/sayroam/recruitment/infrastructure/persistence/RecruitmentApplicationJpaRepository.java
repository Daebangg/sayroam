package com.daebangg.sayroam.recruitment.infrastructure.persistence;

import com.daebangg.sayroam.recruitment.domain.RecruitmentApplication;
import com.daebangg.sayroam.recruitment.domain.RecruitmentApplicationRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RecruitmentApplicationJpaRepository
        extends RecruitmentApplicationRepository, JpaRepository<RecruitmentApplication, Long> {
    @Override
    <S extends RecruitmentApplication> S save(S application);

    @Override
    @Query("""
            select r.id from RecruitmentApplication a join a.chat c
            join Recruitment r on r.id = c.recruitmentId
            where a.id = :applicationId and r.deleted = false and (r.hostId = :userId or c.guestId = :userId)
            """)
    Optional<Long> findRecruitmentId(long userId, long applicationId);

    @Override
    @Query("select a from RecruitmentApplication a join fetch a.chat where a.id = :applicationId")
    Optional<RecruitmentApplication> findById(Long applicationId);

    @Override
    @Query("""
            select a from RecruitmentApplication a join fetch a.chat c
            where c.recruitmentId = :recruitmentId and a.status = PENDING
            order by a.id
            """)
    List<RecruitmentApplication> findPendingByRecruitmentId(long recruitmentId);
}

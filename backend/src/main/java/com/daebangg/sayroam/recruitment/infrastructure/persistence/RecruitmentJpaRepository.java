package com.daebangg.sayroam.recruitment.infrastructure.persistence;

import com.daebangg.sayroam.recruitment.domain.Recruitment;
import com.daebangg.sayroam.recruitment.domain.RecruitmentRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RecruitmentJpaRepository extends RecruitmentRepository, JpaRepository<Recruitment, Long> {
    @Override
    <S extends Recruitment> S save(S recruitment);

    @Override
    Optional<Recruitment> findById(Long recruitmentId);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Recruitment r where r.id = :recruitmentId")
    Optional<Recruitment> findByIdForUpdate(@Param("recruitmentId") Long recruitmentId);
}

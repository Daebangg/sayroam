package com.daebangg.sayroam.recruitment.infrastructure.persistence;

import com.daebangg.sayroam.recruitment.domain.RecruitmentMember;
import com.daebangg.sayroam.recruitment.domain.RecruitmentMemberRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RecruitmentMemberJpaRepository extends RecruitmentMemberRepository, JpaRepository<RecruitmentMember, Long> {
    @Override
    <S extends RecruitmentMember> S save(S member);

    @Override
    @Query("select m from RecruitmentMember m where m.userId = :userId and m.recruitment.id = :recruitmentId")
    Optional<RecruitmentMember> findByUserIdAndRecruitmentId(@Param("userId") Long userId,
                                                             @Param("recruitmentId") Long recruitmentId);

    @Override
    @Query("select m from RecruitmentMember m where m.recruitment.id = :recruitmentId and m.status = :status order by m.id")
    List<RecruitmentMember> findAllByRecruitmentIdAndStatus(@Param("recruitmentId") Long recruitmentId,
                                                           @Param("status") RecruitmentMember.Status status);
}

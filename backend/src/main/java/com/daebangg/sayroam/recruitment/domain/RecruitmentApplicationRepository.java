package com.daebangg.sayroam.recruitment.domain;

import java.util.List;
import java.util.Optional;

public interface RecruitmentApplicationRepository {
    <S extends RecruitmentApplication> S save(S application);

    // 신청 상태를 읽기 전에 모집글부터 잠근다.
    Optional<Long> findRecruitmentId(long userId, long applicationId);

    Optional<RecruitmentApplication> findById(Long applicationId);

    List<RecruitmentApplication> findPendingByRecruitmentId(long recruitmentId);
}

package com.daebangg.sayroam.recruitment.domain;

import java.util.Optional;

public interface RecruitmentRepository {
    <S extends Recruitment> S save(S recruitment);

    Optional<Recruitment> findById(Long recruitmentId);

    // 모집글 수정·삭제·여행 확정과 멤버 변경은 같은 모집글을 먼저 잠근다.
    Optional<Recruitment> findByIdForUpdate(Long recruitmentId);
}

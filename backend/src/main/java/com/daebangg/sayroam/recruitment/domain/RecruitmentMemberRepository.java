package com.daebangg.sayroam.recruitment.domain;

import java.util.List;
import java.util.Optional;

public interface RecruitmentMemberRepository {
    <S extends RecruitmentMember> S save(S member);

    // 재참여 가능 여부를 판단할 수 있도록 자진 탈퇴와 퇴출 이력도 조회한다.
    Optional<RecruitmentMember> findByUserIdAndRecruitmentId(Long userId, Long recruitmentId);

    // 여행 확정 시 방장 외에 현재 참여 중인 멤버만 조회한다.
    List<RecruitmentMember> findAllByRecruitmentIdAndStatus(Long recruitmentId, RecruitmentMember.Status status);
}

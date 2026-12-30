package com.daebangg.sayroam.recruitment.domain;

import java.util.Optional;

public interface RecruitmentChatRepository {
    <S extends RecruitmentChat> S saveAndFlush(S chat);

    Optional<RecruitmentChat> findById(Long roomId);

    Optional<RecruitmentChat> findByRecruitmentIdAndGuestId(long recruitmentId, long guestId);
}

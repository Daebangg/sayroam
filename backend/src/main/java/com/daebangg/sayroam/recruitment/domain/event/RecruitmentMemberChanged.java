package com.daebangg.sayroam.recruitment.domain.event;

import com.daebangg.sayroam.recruitment.domain.RecruitmentMember;

import java.util.UUID;

public record RecruitmentMemberChanged(long recruitmentId, long hostId, long userId,
                                       RecruitmentMember.Status status, String title, UUID eventId) {
    // 같은 회원이 재참여 후 다시 나갈 수 있으므로 상태 변경마다 별도의 식별자를 발급한다.
    public RecruitmentMemberChanged(long recruitmentId, long hostId, long userId,
                                    RecruitmentMember.Status status, String title) {
        this(recruitmentId, hostId, userId, status, title, UUID.randomUUID());
    }
}

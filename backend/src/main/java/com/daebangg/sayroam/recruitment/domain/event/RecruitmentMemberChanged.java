package com.daebangg.sayroam.recruitment.domain.event;

import com.daebangg.sayroam.recruitment.domain.RecruitmentMember;

public record RecruitmentMemberChanged(long recruitmentId, long hostId, long userId, RecruitmentMember.Status status) {
}

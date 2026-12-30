package com.daebangg.sayroam.recruitment.application.dto;

import org.jspecify.annotations.Nullable;

/** 방장이 1:1 대화에서 나가도 모집 멤버는 명단에 남는다. */
public record RecruitmentMemberResult(RecruitmentProfileResult member, @Nullable Long roomId) {
}

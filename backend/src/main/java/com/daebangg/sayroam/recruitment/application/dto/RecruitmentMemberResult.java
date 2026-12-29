package com.daebangg.sayroam.recruitment.application.dto;

/** 방장 전용 명단에서 수락된 멤버와 해당 멤버의 1:1 대화를 연결한다. */
public record RecruitmentMemberResult(RecruitmentProfileResult member, long roomId) {
}

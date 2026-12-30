package com.daebangg.sayroam.recruitment.application.dto;

import org.jspecify.annotations.Nullable;

// 모집에서 공개할 수 있는 정보만 전달한다.
public record RecruitmentProfileResult(long userId, String nickname, @Nullable String profileImageUrl) {
}

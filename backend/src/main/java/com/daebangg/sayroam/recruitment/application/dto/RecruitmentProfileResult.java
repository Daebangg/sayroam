package com.daebangg.sayroam.recruitment.application.dto;

import com.daebangg.sayroam.user.domain.Gender;
import org.jspecify.annotations.Nullable;

// 모집에서 공개할 수 있는 정보만 전달한다.
public record RecruitmentProfileResult(long userId, String nickname, @Nullable String profileImageUrl,
                                       @Nullable Integer ageDecade, @Nullable Gender gender) {
    public RecruitmentProfileResult(long userId, String nickname, @Nullable String profileImageUrl) {
        this(userId, nickname, profileImageUrl, null, null);
    }
}

package com.daebangg.sayroam.recruitment.domain.event;

import java.util.List;

public record RecruitmentConfirmed(long recruitmentId, long tripId, List<Long> memberIds, String title) {
    public RecruitmentConfirmed {
        memberIds = List.copyOf(memberIds);
    }
}

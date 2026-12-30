package com.daebangg.sayroam.recruitment.application.dto;

import java.util.List;

public record RecruitmentPageResult(List<RecruitmentSummaryResult> recruitments, boolean hasNext) {
}

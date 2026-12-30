package com.daebangg.sayroam.recruitment.domain;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.travelstyle.domain.TravelStyleItem;
import com.daebangg.sayroam.travelstyle.domain.UserTravelStyle;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Map;

@Embeddable
record RecruitmentStyle(
        @Column(name = "style_planning", nullable = false) int planning,
        @Column(name = "style_daily_pace", nullable = false) int dailyPace,
        @Column(name = "style_time_together", nullable = false) int timeTogether,
        @Column(name = "style_spending", nullable = false) int spending
) {
    static RecruitmentStyle from(Map<String, Integer> answers) {
        if (answers == null || answers.size() != TravelStyleItem.MATCHING_CODES.size()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        for (String code : TravelStyleItem.MATCHING_CODES) {
            Integer score = answers.get(code);
            if (score == null || score < UserTravelStyle.MIN_SCORE || score > UserTravelStyle.MAX_SCORE) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
        }
        return new RecruitmentStyle(answers.get("planning"), answers.get("daily-pace"),
                answers.get("time-together"), answers.get("spending"));
    }

    Map<String, Integer> answers() {
        return Map.of("planning", planning, "daily-pace", dailyPace,
                "time-together", timeTogether, "spending", spending);
    }
}

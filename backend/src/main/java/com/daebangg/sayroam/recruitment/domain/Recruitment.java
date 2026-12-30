package com.daebangg.sayroam.recruitment.domain;

import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.recruitment.domain.error.RecruitmentErrorCode;
import com.daebangg.sayroam.travelstyle.domain.TravelStyleItem;
import com.daebangg.sayroam.travelstyle.domain.UserTravelStyle;
import com.daebangg.sayroam.user.domain.Gender;
import lombok.Builder;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Recruitment {
    public static final int MIN_CAPACITY = 2;

    @Getter
    private final Long id;

    @Getter
    private final long hostId;

    @Getter
    private long destinationId;

    @Getter
    private TravelPeriod period;

    @Getter
    private int capacity;

    // 방장도 한 자리로 계산한다. 방장에게는 별도 멤버 행이 없다.
    @Getter
    private int memberCount = 1;

    @Getter
    private Integer preferredMinAge;

    @Getter
    private Integer preferredMaxAge;

    @Getter
    private Gender preferredGender;

    @Getter
    private String title;

    @Getter
    private String description;

    @Getter
    private Map<String, Integer> travelStyle;

    @Getter
    private Long tripId;

    @Getter
    private boolean deleted;

    @Builder
    private Recruitment(@Nullable Long id, long hostId, long destinationId, TravelPeriod period, int capacity,
                        @Nullable Integer preferredMinAge, @Nullable Integer preferredMaxAge,
                        @Nullable Gender preferredGender, String title, String description,
                        Map<String, Integer> travelStyle, LocalDate today) {
        if ((id != null && id <= 0) || hostId <= 0) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        this.id = id;
        this.hostId = hostId;
        setPost(destinationId, period, capacity, preferredMinAge, preferredMaxAge, preferredGender,
                title, description, travelStyle, today);
    }

    /** 대기 신청을 취소해야 하는 여행지·기간 변경 여부를 반환한다. */
    public boolean update(long userId, long destinationId, TravelPeriod period, int capacity,
                          @Nullable Integer preferredMinAge, @Nullable Integer preferredMaxAge,
                          @Nullable Gender preferredGender, String title, String description,
                          @Nullable Map<String, Integer> travelStyle, LocalDate today) {
        requireOwner(userId);
        ensureMutable(today);
        boolean planChanged = this.destinationId != destinationId || !this.period.equals(period);
        if (planChanged && memberCount > 1) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_PLAN_LOCKED);
        }
        setPost(destinationId, period, capacity, preferredMinAge, preferredMaxAge, preferredGender,
                title, description, travelStyle == null ? this.travelStyle : travelStyle, today);
        return planChanged;
    }

    public void delete(long userId, LocalDate today) {
        requireOwner(userId);
        ensureNotConfirmed();
        if (!isExpired(today) && memberCount > 1) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_PLAN_LOCKED);
        }
        deleted = true;
    }

    public void confirm(long userId, long tripId, LocalDate today) {
        ensureConfirmable(userId, today);
        if (tripId <= 0) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        this.tripId = tripId;
    }

    // 여행을 생성하기 전에 확인하고, 생성된 여행을 연결할 때 다시 검증한다.
    public void ensureConfirmable(long userId, LocalDate today) {
        requireOwner(userId);
        ensureMutable(today);
        if (memberCount < MIN_CAPACITY) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_MEMBER_REQUIRED);
        }
    }

    // 모집 인원에는 방장이 포함되지만 여행에 추가할 멤버 목록에는 포함되지 않는다.
    public void requireCurrentMembers(List<Long> memberIds) {
        if (memberIds.size() != memberCount - 1 || memberIds.contains(hostId)
                || Set.copyOf(memberIds).size() != memberIds.size()) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_MEMBER_UNAVAILABLE);
        }
    }

    public boolean isRecruiting(LocalDate today) {
        return !deleted && tripId == null && !isExpired(today) && memberCount < capacity;
    }

    public boolean isExpired(LocalDate today) {
        if (today == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return tripId == null && period.endDate().isBefore(today);
    }

    public void requireHost(long userId) {
        ensureVisible();
        if (hostId != userId) {
            throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
        }
    }

    void reserveSeat(long memberUserId, LocalDate today) {
        ensureMutable(today);
        if (memberUserId <= 0 || memberUserId == hostId) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (memberCount >= capacity) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_FULL);
        }
        memberCount++;
    }

    void releaseSeat(LocalDate today) {
        ensureMutable(today);
        memberCount--;
    }

    private void setPost(long destinationId, TravelPeriod period, int capacity, Integer minAge, Integer maxAge,
                         Gender gender, String title, String description, Map<String, Integer> style, LocalDate today) {
        if (destinationId <= 0 || period == null || today == null || capacity < MIN_CAPACITY
                || title == null || title.isBlank() || description == null || description.isBlank()
                || (minAge != null && minAge < 0) || (maxAge != null && maxAge < 0)
                || (minAge != null && maxAge != null && minAge > maxAge)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (period.endDate().isBefore(today)) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_EXPIRED);
        }
        if (capacity < memberCount) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_FULL);
        }
        this.travelStyle = copyStyle(style);
        this.destinationId = destinationId;
        this.period = period;
        this.capacity = capacity;
        preferredMinAge = minAge;
        preferredMaxAge = maxAge;
        preferredGender = gender;
        this.title = title.strip();
        this.description = description.strip();
    }

    private static Map<String, Integer> copyStyle(Map<String, Integer> style) {
        if (style == null || style.size() != TravelStyleItem.MATCHING_CODES.size()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        for (String code : TravelStyleItem.MATCHING_CODES) {
            Integer score = style.get(code);
            if (score == null || score < UserTravelStyle.MIN_SCORE || score > UserTravelStyle.MAX_SCORE) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
        }
        return Map.copyOf(style);
    }

    public void requireOwner(long userId) {
        ensureVisible();
        if (hostId != userId) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND);
        }
    }

    public void ensureVisible() {
        if (deleted) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND);
        }
    }

    private void ensureMutable(LocalDate today) {
        ensureVisible();
        ensureNotConfirmed();
        if (isExpired(today)) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_EXPIRED);
        }
    }

    private void ensureNotConfirmed() {
        if (tripId != null) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_CONFIRMED);
        }
    }
}

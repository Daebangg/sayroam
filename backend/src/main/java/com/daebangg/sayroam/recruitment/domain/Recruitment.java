package com.daebangg.sayroam.recruitment.domain;

import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.global.entity.BaseTimeEntity;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.recruitment.domain.error.RecruitmentErrorCode;
import com.daebangg.sayroam.user.domain.Gender;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Recruitment extends BaseTimeEntity {
    public static final int MIN_CAPACITY = 2;

    @Getter
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Getter
    @Column(nullable = false, updatable = false)
    private long hostId;

    @Getter
    @Column(nullable = false)
    private long destinationId;

    @Getter
    @Embedded
    private TravelPeriod period;

    @Getter
    @Column(nullable = false)
    private int capacity;

    // 방장도 한 자리로 계산한다. 방장에게는 별도 멤버 행이 없다.
    @Getter
    @Column(nullable = false)
    private int memberCount = 1;

    @Getter
    private Integer preferredMinAge;

    @Getter
    private Integer preferredMaxAge;

    @Getter
    @Enumerated(EnumType.STRING)
    private Gender preferredGender;

    @Getter
    @Column(nullable = false, columnDefinition = "TEXT")
    private String title;

    @Getter
    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Embedded
    private RecruitmentStyle travelStyle;

    @Getter
    @Column(unique = true)
    private Long tripId;

    @Getter
    @Column(nullable = false)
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

    /** 대기 신청을 취소해야 하는 여행지·기간·나이·성별 조건 변경 여부를 반환한다. */
    public boolean update(long userId, long destinationId, TravelPeriod period, int capacity,
                          @Nullable Integer preferredMinAge, @Nullable Integer preferredMaxAge,
                          @Nullable Gender preferredGender, String title, String description,
                          @Nullable Map<String, Integer> travelStyle, LocalDate today) {
        requireOwner(userId);
        ensureMutable(today);
        boolean planChanged = this.destinationId != destinationId || !this.period.equals(period);
        boolean requirementsChanged = !Objects.equals(this.preferredMinAge, preferredMinAge)
                || !Objects.equals(this.preferredMaxAge, preferredMaxAge)
                || this.preferredGender != preferredGender;
        if (planChanged && memberCount > 1) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_PLAN_LOCKED);
        }
        setPost(destinationId, period, capacity, preferredMinAge, preferredMaxAge, preferredGender,
                title, description, travelStyle == null ? getTravelStyle() : travelStyle, today);
        return planChanged || requirementsChanged;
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

    public void ensureRecruiting(LocalDate today) {
        ensureMutable(today);
        if (memberCount >= capacity) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_FULL);
        }
    }

    void reserveSeat(long memberUserId, LocalDate today) {
        ensureRecruiting(today);
        if (memberUserId <= 0 || memberUserId == hostId) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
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
        this.travelStyle = RecruitmentStyle.from(style);
        this.destinationId = destinationId;
        this.period = period;
        this.capacity = capacity;
        preferredMinAge = minAge;
        preferredMaxAge = maxAge;
        preferredGender = gender;
        this.title = title.strip();
        this.description = description.strip();
    }

    public Map<String, Integer> getTravelStyle() {
        return travelStyle.answers();
    }

    public boolean hasParticipationConditions() {
        return preferredMinAge != null || preferredMaxAge != null || preferredGender != null;
    }

    public void requireParticipationConditions(@Nullable LocalDate birthDate, @Nullable Gender gender, LocalDate today) {
        if (!matchesAge(birthDate, today)) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_CHAT_AGE_MISMATCH);
        }
        if (!matchesGender(gender)) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_CHAT_GENDER_MISMATCH);
        }
    }

    public boolean matchesAge(@Nullable LocalDate birthDate, LocalDate today) {
        if (preferredMinAge == null && preferredMaxAge == null) {
            return true;
        }
        if (birthDate == null) {
            return false;
        }
        int age = Period.between(birthDate, today).getYears();
        return (preferredMinAge == null || age >= preferredMinAge)
                && (preferredMaxAge == null || age <= preferredMaxAge);
    }

    public boolean matchesGender(@Nullable Gender gender) {
        return preferredGender == null || preferredGender == gender;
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

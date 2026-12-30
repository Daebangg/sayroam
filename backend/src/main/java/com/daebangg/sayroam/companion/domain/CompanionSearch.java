package com.daebangg.sayroam.companion.domain;

import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.companion.domain.error.CompanionSearchErrorCode;
import com.daebangg.sayroam.global.entity.BaseTimeEntity;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.user.domain.Gender;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.Map;

@Entity
@Table(name = "companion_search")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CompanionSearch extends BaseTimeEntity {
    public static final int MAX_TITLE_LENGTH = 80;
    public static final int MAX_INTRODUCTION_LENGTH = 200;
    public static final int MAX_ACTIVE_SEARCHES = 3;

    // 저장 상태는 유지하고, 동행 확정을 제외한 모집은 종료일 다음 날부터 만료로 표시한다.
    public enum CurrentStatus { ACTIVE, CLOSED, CONFIRMED, EXPIRED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter
    private Long id;

    @Getter
    @Column(nullable = false)
    private long matchingRevision;

    @Getter
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Getter
    @Column(name = "destination_id")
    private Long destinationId;

    @Getter
    @Column(length = 50)
    private String region;

    @Getter
    @Embedded
    @AttributeOverride(name = "startDate", column = @Column(name = "start_date", nullable = false))
    @AttributeOverride(name = "endDate", column = @Column(name = "end_date", nullable = false))
    private TravelPeriod period;

    // NULL이면 무관
    @Getter
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Gender preferredGender;

    // NULL이면 나이 제한 없음
    @Getter
    @Embedded
    @AttributeOverride(name = "minAge", column = @Column(name = "preferred_min_age"))
    @AttributeOverride(name = "maxAge", column = @Column(name = "preferred_max_age"))
    private AgeRange preferredAgeRange;

    @Getter
    @Column(length = MAX_TITLE_LENGTH)
    private String title;

    @Getter
    @Column(columnDefinition = "TEXT")
    private String introduction;

    @Getter
    @Column(name = "show_age", nullable = false)
    private boolean showAge;

    @Getter
    @Column(name = "show_gender", nullable = false)
    private boolean showGender;

    @Embedded
    private RecruitmentTravelStyle travelStyle;

    @Getter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CompanionSearchStatus status;

    @Column(nullable = false)
    private boolean deleted;

    @Builder
    private CompanionSearch(Long userId, Long destinationId, TravelPeriod period, Gender preferredGender,
                            AgeRange preferredAgeRange, String title, @Nullable String introduction,
                            @Nullable Boolean showAge, @Nullable Boolean showGender, LocalDate today) {
        if (userId == null || userId <= 0) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        this.userId = userId;
        this.status = CompanionSearchStatus.ACTIVE;
        update(destinationId, period, preferredGender, preferredAgeRange, title, introduction, showAge, showGender, today);
    }

    public CompanionRequest requestTo(long userId, CompanionSearch other, LocalDate today) {
        requireOwnedBy(userId);
        ensureRequestableWith(other, today);
        return new CompanionRequest(this, other);
    }

    private void requireOwnedBy(long userId) {
        if (this.userId != userId) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_NOT_FOUND);
        }
    }

    private void ensureRequestableWith(CompanionSearch other, LocalDate today) {
        if (other == null || !canMatch(today) || !other.canMatch(today)
                || !destinationId.equals(other.destinationId) || !period.overlaps(other.period)) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_CANDIDATE_UNAVAILABLE);
        }
    }

    public void update(Long destinationId, TravelPeriod period, Gender preferredGender, AgeRange preferredAgeRange,
                       String title, @Nullable String introduction, @Nullable Boolean showAge,
                       @Nullable Boolean showGender, LocalDate today) {
        ensureNotConfirmed();
        if (destinationId == null || destinationId <= 0 || period == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        requireValidPeriod(period, today);
        boolean expired = this.period != null && currentStatus(today) == CurrentStatus.EXPIRED;
        String normalizedTitle = normalizeText(title, MAX_TITLE_LENGTH);
        if (introduction != null) {
            this.introduction = normalizeText(introduction, MAX_INTRODUCTION_LENGTH);
        }
        if (showAge != null) {
            this.showAge = showAge;
        }
        if (showGender != null) {
            this.showGender = showGender;
        }
        // 만료된 모집은 날짜를 고쳐도 한도 확인과 명시적인 재개가 필요하다.
        if (expired) status = CompanionSearchStatus.CLOSED;
        this.title = normalizedTitle;
        this.destinationId = destinationId;
        this.region = null;
        this.period = period;
        this.preferredGender = preferredGender;
        this.preferredAgeRange = preferredAgeRange == null ? new AgeRange(null, null) : preferredAgeRange;
        matchingRevision++;
    }

    private String normalizeText(@Nullable String text, int maxLength) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.strip();
        if (normalized.codePointCount(0, normalized.length()) > maxLength) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return normalized;
    }

    public void updateTravelStyle(Map<String, Integer> answers) {
        ensureNotConfirmed();
        this.travelStyle = new RecruitmentTravelStyle(answers);
        matchingRevision++;
    }

    private static void requireValidPeriod(TravelPeriod period, LocalDate today) {
        if (today == null) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        if (period.endDate().isBefore(today)) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_EXPIRED);
        }
    }

    public boolean isPeriodOver(LocalDate today) {
        return period.endDate().isBefore(today);
    }

    public CurrentStatus currentStatus(LocalDate today) {
        if (status != CompanionSearchStatus.CONFIRMED && isPeriodOver(today)) return CurrentStatus.EXPIRED;
        return switch (status) {
            case ACTIVE -> CurrentStatus.ACTIVE;
            case CLOSED -> CurrentStatus.CLOSED;
            case CONFIRMED -> CurrentStatus.CONFIRMED;
        };
    }

    public void delete(LocalDate today) {
        CurrentStatus current = currentStatus(today);
        if (current != CurrentStatus.CLOSED && current != CurrentStatus.EXPIRED) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_NOT_ENDED);
        }
        deleted = true;
        status = CompanionSearchStatus.CLOSED;
        matchingRevision++;
    }

    public void changeStatus(CompanionSearchStatus status, LocalDate today) {
        if (status == null || status == CompanionSearchStatus.CONFIRMED) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        ensureNotConfirmed();
        requireValidPeriod(period, today);
        if (isReopening(status, today)) {
            if (destinationId == null) {
                throw new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_DESTINATION_REQUIRED);
            }
            requireCompleteTravelStyle();
        }
        if (this.status != status) {
            matchingRevision++;
        }
        this.status = status;
    }

    void confirm(LocalDate today) {
        validateCandidateSearch(today);
        status = CompanionSearchStatus.CONFIRMED;
        matchingRevision++;
    }

    void validateCancellation() {
        if (status != CompanionSearchStatus.CONFIRMED) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_CANCELLATION_UNAVAILABLE);
        }
    }

    void closeAfterCancellation() {
        validateCancellation();
        status = CompanionSearchStatus.CLOSED;
        matchingRevision++;
    }

    public boolean isReopening(@Nullable CompanionSearchStatus targetStatus, LocalDate today) {
        return targetStatus == CompanionSearchStatus.ACTIVE && currentStatus(today) == CurrentStatus.CLOSED;
    }

    public boolean canMatch(LocalDate today) {
        return currentStatus(today) == CurrentStatus.ACTIVE && destinationId != null;
    }

    public boolean canMatch(long revision, LocalDate today) {
        return matchingRevision == revision && canMatch(today);
    }

    public Map<String, Integer> travelStyleAnswers() {
        return travelStyle == null ? Map.of() : travelStyle.answers();
    }

    public CompanionMatchingStatus matchingStatus(@Nullable CompanionMatchingJob job, LocalDate today) {
        if (!canMatch(today)) {
            return CompanionMatchingStatus.SKIPPED;
        }
        if (job == null || job.getSearchId() != id || job.getMatchingRevision() != matchingRevision) {
            return CompanionMatchingStatus.NOT_REQUESTED;
        }
        return CompanionMatchingStatus.from(job.getStatus());
    }

    public void validateCandidateSearch(LocalDate today) {
        ensureNotConfirmed();
        requireValidPeriod(period, today);
        if (status != CompanionSearchStatus.ACTIVE) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_CLOSED);
        }
        if (destinationId == null) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_DESTINATION_REQUIRED);
        }
    }

    public void requireCompleteTravelStyle() {
        if (!TravelStyleMatch.isComplete(travelStyleAnswers())) {
            throw new BusinessException(CompanionSearchErrorCode.TRAVEL_STYLE_REQUIRED);
        }
    }

    public static void validateActiveSearchCount(long activeCount) {
        if (activeCount >= MAX_ACTIVE_SEARCHES) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_LIMIT_EXCEEDED);
        }
    }

    private void ensureNotConfirmed() {
        if (status == CompanionSearchStatus.CONFIRMED) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_CONFIRMED);
        }
    }
}

package com.daebangg.sayroam.companion.domain;

import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.companion.domain.error.CompanionSearchErrorCode;
import com.daebangg.sayroam.global.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CompanionSearchExpiryTest {
    private final LocalDate end = LocalDate.of(2030, 11, 25);
    private final LocalDate tomorrow = end.plusDays(1);
    private final TravelPeriod period = new TravelPeriod(end.minusDays(2), end);

    @Test
    void expiresAfterTheLastDayWithoutChangingStoredStatusOrRevision() {
        CompanionSearch search = search(1L, period);
        long revision = search.getMatchingRevision();
        assertThat(search.currentStatus(period.startDate().minusDays(1))).isEqualTo(CompanionSearch.CurrentStatus.ACTIVE);
        assertThat(search.currentStatus(end)).isEqualTo(CompanionSearch.CurrentStatus.ACTIVE);
        assertThat(search.currentStatus(tomorrow)).isEqualTo(CompanionSearch.CurrentStatus.EXPIRED);
        assertThat(search.canMatch(tomorrow)).isFalse();
        assertThat(search.getStatus()).isEqualTo(CompanionSearchStatus.ACTIVE);
        assertThat(search.getMatchingRevision()).isEqualTo(revision);
    }

    @Test
    void rejectsPastRegistrationAndEditsWithoutChangingTheRecruitment() {
        assertExpired(() -> CompanionSearch.builder().today(tomorrow).userId(1L).destinationId(1L).period(period).build());
        CompanionSearch search = search(1L, period);
        long revision = search.getMatchingRevision();
        assertExpired(() -> search.update(1L, period, null, null, "수정", null, null, null, tomorrow));
        assertThat(search.getMatchingRevision()).isEqualTo(revision);
        assertThat(search.getTitle()).isNull();
    }

    @Test
    void expiredRecruitmentsCannotBeClosedOrReopened() {
        CompanionSearch search = search(1L, period);
        assertExpired(() -> search.changeStatus(CompanionSearchStatus.ACTIVE, tomorrow));
        assertExpired(() -> search.changeStatus(CompanionSearchStatus.CLOSED, tomorrow));
        assertThat(search.canMatch(tomorrow)).isFalse();
        assertThat(search.getStatus()).isEqualTo(CompanionSearchStatus.ACTIVE);
        search.changeStatus(CompanionSearchStatus.CLOSED, end);
        assertThat(search.currentStatus(end)).isEqualTo(CompanionSearch.CurrentStatus.CLOSED);
        assertThat(search.currentStatus(tomorrow)).isEqualTo(CompanionSearch.CurrentStatus.EXPIRED);
        assertExpired(() -> search.validateCandidateSearch(tomorrow));
        assertExpired(() -> search.changeStatus(CompanionSearchStatus.CLOSED, tomorrow));
        assertExpired(() -> search.changeStatus(CompanionSearchStatus.ACTIVE, tomorrow));
        assertThat(search.getStatus()).isEqualTo(CompanionSearchStatus.CLOSED);
    }

    @Test
    void extendingExpiredDatesRequiresExplicitReopening() {
        CompanionSearch search = search(1L, period);
        search.update(1L, new TravelPeriod(tomorrow, tomorrow), null, null, null, null, null, null, tomorrow);
        assertThat(search.currentStatus(tomorrow)).isEqualTo(CompanionSearch.CurrentStatus.CLOSED);
        assertThat(search.canMatch(tomorrow)).isFalse();
        search.changeStatus(CompanionSearchStatus.ACTIVE, tomorrow);
        assertThat(search.canMatch(tomorrow)).isTrue();
    }

    @Test
    void expiredOverlapCannotBeAcceptedEvenWithAnOutdatedEligibilityCheck() {
        CompanionSearch sender = search(1L, period);
        CompanionSearch receiver = search(2L, new TravelPeriod(end, tomorrow));
        CompanionRequest request = sender.requestTo(1L, receiver, end);
        assertThat(request.respond(2L, CompanionRequest.Decision.ACCEPTED, null, tomorrow, tomorrow.atStartOfDay()))
                .isFalse();
        assertThat(request.getStatus()).isEqualTo(CompanionRequestStatus.EXPIRED);
        assertThat(request.getRoomId()).isNull();
        assertThat(receiver.canMatch(tomorrow)).isTrue();
    }

    @Test
    void confirmedRecruitmentsAndRoomSurviveTheEndDate() {
        CompanionSearch sender = search(1L, period);
        CompanionSearch receiver = search(2L, period);
        CompanionRequest request = sender.requestTo(1L, receiver, end);
        request.respond(2L, CompanionRequest.Decision.ACCEPTED, null, end, end.atStartOfDay());
        request.linkRoom(9L);
        assertThat(sender.currentStatus(tomorrow)).isEqualTo(CompanionSearch.CurrentStatus.CONFIRMED);
        assertThat(receiver.currentStatus(tomorrow)).isEqualTo(CompanionSearch.CurrentStatus.CONFIRMED);
        assertThat(request.currentStatus(ExpirationReason.MATCH_CONFIRMED)).isEqualTo(CompanionRequestStatus.ACCEPTED);
        assertThat(request.getRoomId()).isEqualTo(9L);
    }

    private CompanionSearch search(long userId, TravelPeriod dates) {
        CompanionSearch search = CompanionSearch.builder().today(end).userId(userId).destinationId(1L).period(dates).build();
        search.updateTravelStyle(Map.of("planning", 3, "daily-pace", 3, "time-together", 3, "spending", 3));
        return search;
    }

    private void assertExpired(Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(BusinessException.class, exception ->
                assertThat(exception.getErrorCode()).isEqualTo(CompanionSearchErrorCode.COMPANION_SEARCH_EXPIRED));
    }
}

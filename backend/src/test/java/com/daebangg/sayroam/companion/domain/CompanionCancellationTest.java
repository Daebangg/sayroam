package com.daebangg.sayroam.companion.domain;

import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.companion.domain.error.CompanionSearchErrorCode;
import com.daebangg.sayroam.global.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CompanionCancellationTest {
    private final LocalDate today = LocalDate.of(2030, 11, 20);
    private final LocalDate lastSharedDay = today.plusDays(5);
    private final LocalDateTime now = today.atTime(10, 0);
    private final CompanionSearch sender = search(1L, lastSharedDay.plusDays(2));
    private final CompanionSearch receiver = search(2L, lastSharedDay);
    private final CompanionRequest request = sender.requestTo(1L, receiver, today);

    @ParameterizedTest
    @ValueSource(longs = {1L, 2L})
    void eitherParticipantCanCancelBeforeDeparture(long userId) {
        accept();
        long senderRevision = sender.getMatchingRevision();
        long receiverRevision = receiver.getMatchingRevision();

        assertThat(request.cancel(userId, today, now)).isTrue();

        assertThat(request.getStatus()).isEqualTo(CompanionRequestStatus.CANCELLED);
        assertThat(request.getCancelledBy()).isEqualTo(userId);
        assertThat(request.getCancelledAt()).isEqualTo(now);
        assertThat(request.getRoomId()).isEqualTo(9L);
        assertThat(request.expirationReason(today)).isNull();
        assertThat(sender.getMatchingRevision()).isEqualTo(senderRevision + 1);
        assertThat(receiver.getMatchingRevision()).isEqualTo(receiverRevision + 1);
        for (CompanionSearch search : new CompanionSearch[]{sender, receiver}) {
            assertThat(search.getStatus()).isEqualTo(CompanionSearchStatus.CLOSED);
            assertThat(search.canMatch(today)).isFalse();
        }
    }

    @Test
    void retryAfterReopeningDoesNotCloseTheSearchOrOverwriteTheOriginalCancellation() {
        accept();
        request.cancel(1L, today, now);
        sender.changeStatus(CompanionSearchStatus.ACTIVE, today);
        long revision = sender.getMatchingRevision();
        assertThat(request.cancel(2L, today, now.plusMinutes(1))).isFalse();
        assertThat(request.getCancelledBy()).isEqualTo(1L);
        assertThat(request.getCancelledAt()).isEqualTo(now);
        assertThat(sender.getStatus()).isEqualTo(CompanionSearchStatus.ACTIVE);
        assertThat(sender.getMatchingRevision()).isEqualTo(revision);
        assertThat(receiver.getStatus()).isEqualTo(CompanionSearchStatus.CLOSED);
        assertError(() -> request.cancel(3L, today, now), CompanionSearchErrorCode.COMPANION_REQUEST_NOT_FOUND);
    }

    @Test
    void lastSharedDayIsStillCancellable() {
        accept();
        assertThat(request.cancel(2L, lastSharedDay, lastSharedDay.atTime(14, 59))).isTrue();
    }

    @Test
    void earlierEndDateClosesCancellationForBothParticipants() {
        accept();
        assertError(() -> request.cancel(1L, lastSharedDay.plusDays(1), lastSharedDay.atTime(15, 0)),
                CompanionSearchErrorCode.COMPANION_PERIOD_ENDED);
        assertStillConfirmed();
    }

    @Test
    void outsiderCannotCancel() {
        accept();
        assertError(() -> request.cancel(3L, today, now), CompanionSearchErrorCode.COMPANION_REQUEST_NOT_FOUND);
        assertStillConfirmed();
    }

    @Test
    void pendingAndRejectedRequestsCannotBeCancelled() {
        assertError(() -> request.cancel(1L, today, now), CompanionSearchErrorCode.COMPANION_CANCELLATION_UNAVAILABLE);
        request.respond(2L, CompanionRequest.Decision.REJECTED, null, today, now);
        assertError(() -> request.cancel(2L, today, now), CompanionSearchErrorCode.COMPANION_CANCELLATION_UNAVAILABLE);
        assertThat(request.getStatus()).isEqualTo(CompanionRequestStatus.REJECTED);
    }

    @Test
    void cancellationDoesNotRestoreOtherExpiredRequests() {
        CompanionRequest other = sender.requestTo(1L, search(3L, lastSharedDay), today);
        accept();
        other.expireIfUnavailable(ExpirationReason.MATCH_CONFIRMED);
        request.cancel(1L, today, now);
        assertError(() -> other.cancel(1L, today, now), CompanionSearchErrorCode.COMPANION_CANCELLATION_UNAVAILABLE);
        assertThat(other.expirationReason(today)).isEqualTo(ExpirationReason.MATCH_CONFIRMED);
    }

    @Test
    void checksBothSearchesBeforeClosingEither() {
        accept();
        receiver.closeAfterCancellation();
        assertError(() -> request.cancel(1L, today, now), CompanionSearchErrorCode.COMPANION_CANCELLATION_UNAVAILABLE);
        assertThat(sender.getStatus()).isEqualTo(CompanionSearchStatus.CONFIRMED);
        assertThat(request.getStatus()).isEqualTo(CompanionRequestStatus.ACCEPTED);
    }

    private void accept() {
        request.respond(2L, CompanionRequest.Decision.ACCEPTED, null, today, now.minusMinutes(1));
        request.linkRoom(9L);
    }

    private void assertStillConfirmed() {
        assertThat(request.getStatus()).isEqualTo(CompanionRequestStatus.ACCEPTED);
        assertThat(request.getCancelledBy()).isNull();
        assertThat(request.getCancelledAt()).isNull();
        assertThat(sender.getStatus()).isEqualTo(CompanionSearchStatus.CONFIRMED);
        assertThat(receiver.getStatus()).isEqualTo(CompanionSearchStatus.CONFIRMED);
    }

    private CompanionSearch search(long userId, LocalDate end) {
        CompanionSearch search = CompanionSearch.builder().today(today).userId(userId).destinationId(1L)
                .period(new TravelPeriod(today.plusDays(1), end)).build();
        search.updateTravelStyle(Map.of("planning", 3, "daily-pace", 3, "time-together", 3, "spending", 3));
        return search;
    }

    private void assertError(Runnable action, CompanionSearchErrorCode expected) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(BusinessException.class,
                exception -> assertThat(exception.getErrorCode()).isEqualTo(expected));
    }
}

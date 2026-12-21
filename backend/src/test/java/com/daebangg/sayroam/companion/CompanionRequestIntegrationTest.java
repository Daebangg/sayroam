package com.daebangg.sayroam.companion;

import com.daebangg.sayroam.auth.application.port.out.AccessTokenIssuer;
import com.daebangg.sayroam.companion.application.dto.CompanionRequestResult;
import com.daebangg.sayroam.companion.application.dto.SaveCompanionSearchCommand;
import com.daebangg.sayroam.companion.application.service.CompanionService;
import com.daebangg.sayroam.companion.domain.CompanionRequest;
import com.daebangg.sayroam.companion.domain.ExpirationReason;
import com.daebangg.sayroam.companion.domain.CompanionRequestStatus;
import com.daebangg.sayroam.companion.domain.CompanionSearch;
import com.daebangg.sayroam.companion.domain.CompanionSearchStatus;
import com.daebangg.sayroam.companion.domain.error.CompanionSearchErrorCode;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.notification.application.dto.NotificationListQuery;
import com.daebangg.sayroam.notification.application.dto.NotificationResult;
import com.daebangg.sayroam.notification.application.service.NotificationService;
import com.daebangg.sayroam.notification.domain.NotificationType;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.user.domain.Role;
import com.daebangg.sayroam.user.domain.User;
import com.daebangg.sayroam.user.domain.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class CompanionRequestIntegrationTest extends DatabaseIntegrationTest {
    @Autowired CompanionService companionService;
    @Autowired NotificationService notificationService;
    @Autowired TransactionTemplate transactionTemplate;
    @Autowired UserRepository users;
    @Autowired AccessTokenIssuer tokens;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private User sender;
    private User receiver;
    private User outsider;
    private long source;
    private long target;
    private long destination;
    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

    @BeforeEach
    void setUp() {
        sender = member("보낸 회원");
        receiver = member("받은 회원");
        outsider = member("다른 회원");
        destination = jdbc.queryForObject("SELECT id FROM destination WHERE name = '서울'", Long.class);
        source = companionService.create(sender.getId(), conditions(today)).id();
        target = companionService.create(receiver.getId(), conditions(today)).id();
    }

    private User member(String name) {
        return users.saveNewAccount(User.builder().nickname(name).role(Role.USER).build());
    }

    private SaveCompanionSearchCommand conditions(LocalDate start) {
        return new SaveCompanionSearchCommand(destination, start, start.plusDays(2), null, null, null,
                "동행 모집", null, false, false,
                Map.of("planning", 3, "daily-pace", 3, "time-together", 3, "spending", 3));
    }

    @AfterEach
    void cleanUp() {
        List<Long> roomIds = jdbc.queryForList("""
                SELECT room_id FROM companion_request
                WHERE sender_id IN (?, ?) AND room_id IS NOT NULL
                """, Long.class, sender.getId(), receiver.getId());
        jdbc.update("DELETE FROM companion_request WHERE sender_id IN (?, ?)", sender.getId(), receiver.getId());
        for (Long roomId : roomIds) {
            jdbc.update("DELETE FROM chat_message WHERE room_id = ?", roomId);
            jdbc.update("DELETE FROM room_member WHERE room_id = ?", roomId);
            jdbc.update("DELETE FROM room WHERE id = ?", roomId);
        }
        for (User member : List.of(sender, receiver, outsider)) {
            jdbc.update("DELETE FROM notification WHERE receiver_id = ?", member.getId());
            jdbc.update("DELETE FROM companion_search WHERE user_id = ?", member.getId());
            jdbc.update("DELETE FROM users WHERE id = ?", member.getId());
        }
    }

    @Test
    void cannotSendARequestUsingAnotherMembersRecruitment() throws Exception {
        String path = "/api/companion-searches/" + source + "/requests";
        mvc.perform(post(path).servletPath(path).header("Authorization", bearer(outsider))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"candidateSearchId\":" + target + "}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COMPANION_SEARCH_NOT_FOUND"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM companion_request WHERE sender_search_id = ?",
                Long.class, source)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE receiver_id = ? AND type = 'COMPANION_REQUEST'",
                Long.class, receiver.getId())).isZero();
    }

    @ParameterizedTest
    @EnumSource(CompanionRequest.Decision.class)
    void bothMembersSeeOneDecisionAndOneNotification(CompanionRequest.Decision decision) throws Exception {
        String collection = "/api/companion-searches/" + source + "/requests";
        String body = mvc.perform(post(collection).servletPath(collection).header("Authorization", bearer(sender))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"candidateSearchId\":" + target + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.direction").value("SENT"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(body).path("requestId").asLong();
        String detail = "/api/companion-requests/" + id;
        String reply = "{\"status\":\"" + decision.name() + "\"}";
        String candidates = "/api/companion-searches/" + target + "/candidates";
        mvc.perform(get(candidates).servletPath(candidates).param("q", "동행 모집").header("Authorization", bearer(receiver)))
                .andExpect(jsonPath("$.candidates[?(@.requestId == " + id + ")].direction")
                        .value(org.hamcrest.Matchers.contains("RECEIVED")));
        mvc.perform(get(detail).servletPath(detail).header("Authorization", bearer(outsider))).andExpect(status().isNotFound());
        mvc.perform(patch(detail).servletPath(detail).header("Authorization", bearer(sender))
                .contentType(MediaType.APPLICATION_JSON).content(reply)).andExpect(status().isForbidden());
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(patch(detail).servletPath(detail).header("Authorization", bearer(receiver))
                    .contentType(MediaType.APPLICATION_JSON).content(reply))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value(decision.name()));
        }
        String opposite = decision == CompanionRequest.Decision.ACCEPTED ? "REJECTED" : "ACCEPTED";
        mvc.perform(patch(detail).servletPath(detail).header("Authorization", bearer(receiver))
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + opposite + "\"}"))
                .andExpect(status().isConflict());
        mvc.perform(get(detail).servletPath(detail).header("Authorization", bearer(sender)))
                .andExpect(jsonPath("$.status").value(decision.name()))
                .andExpect(jsonPath("$.candidate.nickname").value(receiver.getNickname()))
                .andExpect(jsonPath("$.candidate.age").isEmpty());
        for (User viewer : List.of(sender, receiver)) {
            String path = "/api/companion-searches/" + (viewer == sender ? source : target) + "/requests";
            mvc.perform(get(path).servletPath(path).header("Authorization", bearer(viewer)).param("status", decision.name()))
                    .andExpect(jsonPath("$[0].requestId").value(id));
            String inbox = "/api/notifications";
            mvc.perform(get(inbox).servletPath(inbox).header("Authorization", bearer(viewer)))
                    .andExpect(jsonPath("$.notifications.length()").value(1))
                    .andExpect(jsonPath("$.notifications[0].targetId").value(id))
                    .andExpect(jsonPath("$.notifications[0].type").value(
                            viewer == sender ? "COMPANION_" + decision.name() : "COMPANION_REQUEST"));
        }
        if (decision == CompanionRequest.Decision.REJECTED) {
            assertThat(companionService.send(receiver.getId(), target, source).status()).isEqualTo(CompanionRequestStatus.REJECTED);
            long alternative = companionService.create(sender.getId(), conditions(today)).id();
            mvc.perform(get(candidates).servletPath(candidates).header("Authorization", bearer(receiver)))
                    .andExpect(jsonPath("$.candidates[?(@.searchId == " + source + ")]").isEmpty())
                    .andExpect(jsonPath("$.candidates[?(@.searchId == " + alternative + ")].canRequest")
                            .value(org.hamcrest.Matchers.contains(true)));
        } else {
            CompanionRequestResult accepted = companionService.find(sender.getId(), id);
            assertThat(accepted.roomId()).isNotNull();
            for (User viewer : List.of(sender, receiver)) {
                User other = viewer == sender ? receiver : sender;
                mvc.perform(get("/api/rooms").servletPath("/api/rooms").header("Authorization", bearer(viewer)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.rooms.length()").value(1))
                        .andExpect(jsonPath("$.rooms[0].roomId").value(accepted.roomId()))
                        .andExpect(jsonPath("$.rooms[0].roomStatus").value("ACTIVE"))
                        .andExpect(jsonPath("$.rooms[0].roomType").value("COMPANION"))
                        .andExpect(jsonPath("$.rooms[0].companionNickname").value(other.getNickname()))
                        .andExpect(jsonPath("$.rooms[0].lastMessageAt").isEmpty())
                        .andExpect(jsonPath("$.rooms[0].unreadCount").value(0));
            }
            mvc.perform(get("/api/rooms").servletPath("/api/rooms").header("Authorization", bearer(outsider)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.rooms").isEmpty());
            assertThat(companionService.send(sender.getId(), source, target).roomId()).isEqualTo(accepted.roomId());
            assertThat(companionService.send(receiver.getId(), target, source).roomId()).isEqualTo(accepted.roomId());
            assertThat(jdbc.queryForList("SELECT status FROM companion_search WHERE id IN (?, ?)",
                    String.class, source, target)).containsOnly("CONFIRMED");
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM room_member WHERE room_id = ? AND status = 'JOINED'",
                    Long.class, accepted.roomId())).isEqualTo(2);
        }
    }

    private String bearer(User member) {
        return "Bearer " + tokens.issue(member.getId(), member.getAuthVersion()).accessToken();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void revalidatesBothMembersAgePreferencesBeforeAccepting(boolean senderProfileChanged) {
        jdbc.update("UPDATE users SET gender = 'MALE', birth_date = ? WHERE id = ?", today.minusYears(30), sender.getId());
        jdbc.update("UPDATE users SET gender = 'FEMALE', birth_date = ? WHERE id = ?", today.minusYears(25), receiver.getId());
        jdbc.update("UPDATE companion_search SET preferred_gender = 'FEMALE', preferred_min_age = 25, preferred_max_age = 25 WHERE id = ?", source);
        jdbc.update("UPDATE companion_search SET preferred_gender = 'MALE', preferred_min_age = 30, preferred_max_age = 30 WHERE id = ?", target);
        long requestId = companionService.send(sender.getId(), source, target).requestId();

        User changed = senderProfileChanged ? sender : receiver;
        LocalDate changedBirthDate = today.minusYears(senderProfileChanged ? 31 : 26);
        jdbc.update("UPDATE users SET birth_date = ? WHERE id = ?", changedBirthDate, changed.getId());

        assertThat(companionService.find(sender.getId(), requestId).status()).isEqualTo(CompanionRequestStatus.EXPIRED);
        assertThat(companionService.find(receiver.getId(), requestId).status()).isEqualTo(CompanionRequestStatus.EXPIRED);
        assertThat(jdbc.queryForObject("SELECT status FROM companion_request WHERE id = ?", String.class, requestId))
                .isEqualTo("PENDING");
        CompanionRequestResult response = companionService.respond(receiver.getId(), requestId, CompanionRequest.Decision.ACCEPTED);
        assertThat(response.status()).isEqualTo(CompanionRequestStatus.EXPIRED);
        assertThat(response.roomId()).isNull();
        assertThat(jdbc.queryForObject("SELECT status FROM companion_request WHERE id = ?", String.class, requestId))
                .isEqualTo("EXPIRED");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE receiver_id = ? AND type = 'COMPANION_ACCEPTED'",
                Long.class, sender.getId())).isZero();
    }

    @Test
    void cancelMatchRequiresParticipantAndReturnsSameRoomOnRetry() throws Exception {
        CompanionRequestResult accepted = acceptRequest();
        String path = "/api/companion-requests/" + accepted.requestId() + "/cancel";
        mvc.perform(post(path).servletPath(path)).andExpect(status().isUnauthorized());
        mvc.perform(post(path).servletPath(path).header("Authorization", bearer(outsider)))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("COMPANION_REQUEST_NOT_FOUND"));
        for (User actor : List.of(receiver, sender)) {
            mvc.perform(post(path).servletPath(path).header("Authorization", bearer(actor)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.requestId").value(accepted.requestId()))
                    .andExpect(jsonPath("$.status").value("CANCELLED"))
                    .andExpect(jsonPath("$.direction").value(actor == receiver ? "RECEIVED" : "SENT"))
                    .andExpect(jsonPath("$.roomId").value(accepted.roomId()));
            mvc.perform(get("/api/rooms").servletPath("/api/rooms").header("Authorization", bearer(actor)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.rooms[0].roomId").value(accepted.roomId()))
                    .andExpect(jsonPath("$.rooms[0].roomStatus").value("CLOSED"));
        }
        assertThat(cancellationNotifications(sender.getId())).containsExactly(accepted.requestId());
        assertThat(cancellationNotifications(receiver.getId())).isEmpty();
    }

    @Test
    void pendingRequestCannotBeCancelledAsMatch() throws Exception {
        long id = companionService.send(sender.getId(), source, target).requestId();
        String path = "/api/companion-requests/" + id + "/cancel";
        mvc.perform(post(path).servletPath(path).header("Authorization", bearer(sender)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COMPANION_CANCELLATION_UNAVAILABLE"));
    }

    private CompanionRequestResult acceptRequest() {
        long id = companionService.send(sender.getId(), source, target).requestId();
        return companionService.respond(receiver.getId(), id, CompanionRequest.Decision.ACCEPTED);
    }

    private List<Long> cancellationNotifications(long userId) {
        return notificationService.findAll(new NotificationListQuery(userId, null, 20, false)).stream()
                .filter(item -> item.type() == NotificationType.COMPANION_CANCELLED)
                .map(NotificationResult::targetId).toList();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void cancellationClosesBothSearchesAndRoomAndNotifiesOnlyTheOtherMember(boolean bySender) {
        CompanionRequestResult accepted = acceptRequest();
        long id = accepted.requestId();
        long actor = bySender ? sender.getId() : receiver.getId();
        long other = bySender ? receiver.getId() : sender.getId();

        assertThat(companionService.cancel(actor, id).status()).isEqualTo(CompanionRequestStatus.CANCELLED);
        assertThat(companionService.find(other, id).status()).isEqualTo(CompanionRequestStatus.CANCELLED);
        assertThat(jdbc.queryForList("SELECT status FROM companion_search WHERE id IN (?, ?)", String.class, source, target))
                .containsExactly("CLOSED", "CLOSED");
        assertThat(jdbc.queryForObject("SELECT status FROM room WHERE id = ?", String.class, accepted.roomId()))
                .isEqualTo("CLOSED");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM room_member WHERE room_id = ? AND status = 'JOINED'",
                Integer.class, accepted.roomId())).isEqualTo(2);

        companionService.changeStatus(sender.getId(), source, CompanionSearchStatus.ACTIVE);
        companionService.cancel(other, id);
        assertThat(jdbc.queryForObject("SELECT status FROM companion_search WHERE id = ?", String.class, source))
                .isEqualTo("ACTIVE");
        assertThat(jdbc.queryForObject("SELECT cancelled_by FROM companion_request WHERE id = ? AND cancelled_at IS NOT NULL",
                Long.class, id)).isEqualTo(actor);
        assertThat(cancellationNotifications(actor)).isEmpty();
        assertThat(cancellationNotifications(other)).containsExactly(id);
    }

    @Test
    void cancellationByOutsiderIsHiddenAndRollbackRestoresAllChanges() {
        CompanionRequestResult accepted = acceptRequest();
        long id = accepted.requestId();
        assertThatThrownBy(() -> companionService.cancel(outsider.getId(), id))
                .isInstanceOfSatisfying(BusinessException.class, error ->
                        assertThat(error.getErrorCode()).isEqualTo(CompanionSearchErrorCode.COMPANION_REQUEST_NOT_FOUND));

        transactionTemplate.executeWithoutResult(transaction -> {
            companionService.cancel(sender.getId(), id);
            assertThat(cancellationNotifications(receiver.getId())).containsExactly(id);
            transaction.setRollbackOnly();
        });
        assertThat(companionService.find(sender.getId(), id).status()).isEqualTo(CompanionRequestStatus.ACCEPTED);
        assertThat(jdbc.queryForList("SELECT status FROM companion_search WHERE id IN (?, ?)", String.class, source, target))
                .containsExactly("CONFIRMED", "CONFIRMED");
        assertThat(jdbc.queryForObject("SELECT status FROM room WHERE id = ?", String.class, accepted.roomId()))
                .isEqualTo("ACTIVE");
        assertThat(cancellationNotifications(receiver.getId())).isEmpty();
    }

    @Test
    void concurrentCancellationsNotifyOnce() throws Exception {
        long id = acceptRequest().requestId();
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<CompanionRequestResult> first = pool.submit(() -> {
                start.await();
                return companionService.cancel(sender.getId(), id);
            });
            Future<CompanionRequestResult> second = pool.submit(() -> {
                start.await();
                return companionService.cancel(receiver.getId(), id);
            });
            start.countDown();
            assertThat(first.get(15, TimeUnit.SECONDS).status()).isEqualTo(CompanionRequestStatus.CANCELLED);
            assertThat(second.get(15, TimeUnit.SECONDS).status()).isEqualTo(CompanionRequestStatus.CANCELLED);
        }
        assertThat(cancellationNotifications(sender.getId()).size() + cancellationNotifications(receiver.getId()).size())
                .isOne();
    }

    @Test
    void oppositeConcurrentRequestsKeepTheOriginalDirection() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<CompanionRequestResult> one = pool.submit(() -> {
                start.await();
                return companionService.send(sender.getId(), source, target);
            });
            Future<CompanionRequestResult> two = pool.submit(() -> {
                start.await();
                return companionService.send(receiver.getId(), target, source);
            });
            start.countDown();
            CompanionRequestResult first = one.get(15, TimeUnit.SECONDS);
            CompanionRequestResult second = two.get(15, TimeUnit.SECONDS);
            assertThat(first.requestId()).isEqualTo(second.requestId());
            assertThat(first.direction()).isNotEqualTo(second.direction());
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE target_type = 'COMPANION_REQUEST' AND target_id = ?",
                    Long.class, first.requestId())).isOne();
        }
    }

    @Test
    void inactiveDestinationIsReportedToBothSides() {
        long id = companionService.send(sender.getId(), source, target).requestId();
        jdbc.update("UPDATE destination SET is_active = FALSE WHERE id = ?", destination);
        try {
            assertThat(companionService.find(sender.getId(), id).expirationReason())
                    .isEqualTo(ExpirationReason.DESTINATION_UNAVAILABLE);
            assertThat(companionService.respond(receiver.getId(), id, CompanionRequest.Decision.ACCEPTED)
                    .expirationReason()).isEqualTo(ExpirationReason.DESTINATION_UNAVAILABLE);
        } finally {
            jdbc.update("UPDATE destination SET is_active = TRUE WHERE id = ?", destination);
        }
        assertThat(companionService.find(receiver.getId(), id).expirationReason())
                .isEqualTo(ExpirationReason.DESTINATION_UNAVAILABLE);
    }

    @Test
    void elapsedOverlapExpiresAtReadTimeWithoutARecruitmentEdit() throws Exception {
        long id = companionService.send(sender.getId(), source, target).requestId();
        jdbc.update("UPDATE companion_search SET start_date = ?, end_date = ? WHERE id IN (?, ?)",
                today.minusDays(4), today.minusDays(1), source, target);
        assertThat(companionService.list(receiver.getId(), target, CompanionRequestStatus.EXPIRED))
                .extracting(CompanionRequestResult::requestId).containsExactly(id);
        assertThat(companionService.list(receiver.getId(), target, CompanionRequestStatus.PENDING)).isEmpty();
        assertThat(companionService.find(sender.getId(), id).status()).isEqualTo(CompanionRequestStatus.EXPIRED);
        assertThat(companionService.find(sender.getId(), id).expirationReason()).isEqualTo(ExpirationReason.PERIOD_EXPIRED);
        String path = "/api/companion-requests/" + id;
        mvc.perform(get(path).servletPath(path).header("Authorization", bearer(receiver)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.expirationReason").value("PERIOD_EXPIRED"));
        // 조회는 현재 유효성으로 상태를 계산하고, 저장된 상태는 변경하지 않는다.
        assertThat(jdbc.queryForObject("SELECT status FROM companion_request WHERE id = ?", String.class, id))
                .isEqualTo("PENDING");
        assertThat(companionService.respond(receiver.getId(), id, CompanionRequest.Decision.ACCEPTED).status())
                .isEqualTo(CompanionRequestStatus.EXPIRED);
        assertThat(jdbc.queryForObject("SELECT status FROM companion_request WHERE id = ?", String.class, id))
                .isEqualTo("EXPIRED");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE target_type = 'COMPANION_REQUEST' AND target_id = ?",
                Long.class, id)).isOne();
    }

    @Test
    void editingAnExpiredRecruitmentRequiresReopeningAndDoesNotRevivePendingRequests() {
        long id = companionService.send(sender.getId(), source, target).requestId();
        jdbc.update("UPDATE companion_search SET start_date = ?, end_date = ? WHERE id = ?",
                today.minusDays(4), today.minusDays(1), target);

        assertThat(companionService.update(receiver.getId(), target, conditions(today)).status())
                .isEqualTo(CompanionSearch.CurrentStatus.CLOSED);
        companionService.changeStatus(receiver.getId(), target, CompanionSearchStatus.ACTIVE);

        assertThat(companionService.find(sender.getId(), id).status()).isEqualTo(CompanionRequestStatus.EXPIRED);
        assertThat(companionService.find(receiver.getId(), id).status()).isEqualTo(CompanionRequestStatus.EXPIRED);
        assertThat(companionService.find(receiver.getId(), id).expirationReason()).isEqualTo(ExpirationReason.PERIOD_EXPIRED);
    }

    @Test
    void acceptingPreservesEarlierExpiryAndExplainsOtherPendingRequests() {
        long accepted = companionService.send(sender.getId(), source, target).requestId();
        long second = companionService.create(sender.getId(), conditions(today)).id();
        long third = companionService.create(sender.getId(), conditions(today)).id();
        long pending = companionService.send(sender.getId(), second, target).requestId();
        long expired = companionService.send(sender.getId(), third, target).requestId();
        jdbc.update("UPDATE companion_search SET start_date = ?, end_date = ? WHERE id = ?",
                today.minusDays(4), today.minusDays(1), third);

        assertThat(companionService.respond(receiver.getId(), accepted, CompanionRequest.Decision.ACCEPTED)
                .expirationReason()).isNull();
        assertThat(companionService.find(sender.getId(), pending).expirationReason()).isEqualTo(ExpirationReason.MATCH_CONFIRMED);
        assertThat(companionService.find(sender.getId(), expired).expirationReason()).isEqualTo(ExpirationReason.PERIOD_EXPIRED);
    }

    @Test
    void invalidatedRequestsStayExpiredAfterConditionsAreRestored() throws Exception {
        long id = companionService.send(sender.getId(), source, target).requestId();
        companionService.update(receiver.getId(), target, conditions(today.plusMonths(1)));
        companionService.update(receiver.getId(), target, conditions(today));
        assertThat(companionService.respond(receiver.getId(), id, CompanionRequest.Decision.ACCEPTED).status())
                .isEqualTo(CompanionRequestStatus.EXPIRED);

        assertThat(companionService.find(sender.getId(), id).expirationReason()).isEqualTo(ExpirationReason.CONDITIONS_CHANGED);
        String path = "/api/companion-searches/" + source + "/candidates";
        mvc.perform(get(path).servletPath(path).header("Authorization", bearer(sender)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidates[?(@.requestId == " + id + ")].expirationReason")
                        .value(org.hamcrest.Matchers.contains("CONDITIONS_CHANGED")));
        long another = companionService.create(sender.getId(), conditions(today)).id();
        long closed = companionService.send(sender.getId(), another, target).requestId();
        companionService.changeStatus(receiver.getId(), target, CompanionSearchStatus.CLOSED);
        companionService.changeStatus(receiver.getId(), target, CompanionSearchStatus.ACTIVE);
        assertThat(companionService.find(sender.getId(), closed).expirationReason()).isEqualTo(ExpirationReason.RECRUITMENT_CLOSED);
        assertThat(companionService.find(sender.getId(), closed).status()).isEqualTo(CompanionRequestStatus.EXPIRED);
    }
}

package com.daebangg.sayroam.recruitment.application;

import com.daebangg.sayroam.destination.infrastructure.persistence.DestinationJpaRepository;
import com.daebangg.sayroam.notification.application.dto.NotificationListQuery;
import com.daebangg.sayroam.notification.application.dto.NotificationResult;
import com.daebangg.sayroam.notification.application.service.NotificationService;
import com.daebangg.sayroam.notification.domain.NotificationTargetType;
import com.daebangg.sayroam.notification.domain.NotificationType;
import com.daebangg.sayroam.recruitment.application.dto.SaveRecruitmentCommand;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentService;
import com.daebangg.sayroam.recruitment.domain.RecruitmentMember;
import com.daebangg.sayroam.recruitment.domain.event.RecruitmentConfirmed;
import com.daebangg.sayroam.recruitment.domain.event.RecruitmentMemberChanged;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.user.domain.Role;
import com.daebangg.sayroam.user.domain.User;
import com.daebangg.sayroam.user.infrastructure.persistence.UserJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@AutoConfigureMockMvc
@Transactional
class RecruitmentNotificationTest extends DatabaseIntegrationTest {
    @Autowired
    UserJpaRepository users;
    @Autowired
    DestinationJpaRepository destinations;
    @Autowired
    RecruitmentService recruitments;
    @Autowired
    NotificationService notifications;
    @Autowired
    ApplicationEventPublisher events;

    private long host;
    private long guest;
    private long postId;

    @BeforeEach
    void setUp() {
        host = user("방장");
        guest = user("동행");
        long destinationId = destinations.findActiveByName("제주").getFirst().getId();
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        SaveRecruitmentCommand command = new SaveRecruitmentCommand(destinationId, today.plusDays(3), today.plusDays(5),
                5, null, null, null, "함께 가요", "제주 여행",
                Map.of("planning", 1, "daily-pace", 2, "time-together", 3, "spending", 4));
        postId = recruitments.create(host, command).recruitment().recruitmentId();
        recruitments.addMember(host, postId, guest);
    }

    @Test
    void 자진_탈퇴할_때마다_방장에게만_해당_모집글_알림을_보낸다() {
        recruitments.leave(guest, postId);
        recruitments.addMember(host, postId, guest);
        recruitments.leave(guest, postId);

        assertThat(inbox(host)).hasSize(2).allSatisfy(alert -> {
            assertThat(alert.context()).isEqualTo("함께 가요");
            assertThat(alert.type()).isEqualTo(NotificationType.RECRUITMENT_MEMBER_LEFT);
            assertThat(alert.targetType()).isEqualTo(NotificationTargetType.RECRUITMENT);
            assertThat(alert.targetId()).isEqualTo(postId);
        });
        assertThat(inbox(guest)).isEmpty();
    }

    @Test
    void 내보낸_멤버만_모집글_알림을_받고_읽을_수_있다() {
        recruitments.removeMember(host, postId, guest);

        assertThat(inbox(host)).isEmpty();
        assertThat(inbox(guest)).singleElement().satisfies(alert -> {
            assertThat(alert.context()).isEqualTo("함께 가요");
            assertThat(alert.type()).isEqualTo(NotificationType.RECRUITMENT_MEMBER_REMOVED);
            assertThat(alert.targetType()).isEqualTo(NotificationTargetType.RECRUITMENT);
            assertThat(alert.targetId()).isEqualTo(postId);
            assertThat(notifications.getSummary(guest).unreadCount()).isOne();
            notifications.read(guest, alert.id());
        });
        assertThat(notifications.getSummary(guest).unreadCount()).isZero();
    }

    @Test
    void 여행_확정은_현재_멤버에게만_생성한_여행으로_한_번씩_안내한다() {
        long other = user("참여자");
        long former = user("탈퇴자");
        recruitments.addMember(host, postId, other);
        recruitments.addMember(host, postId, former);
        recruitments.leave(former, postId);

        long tripId = recruitments.confirm(host, postId);
        assertThat(inbox(guest)).hasSize(1);
        events.publishEvent(new RecruitmentConfirmed(postId, tripId, List.of(guest, other), "함께 가요"));

        for (long member : List.of(guest, other)) {
            assertThat(inbox(member)).singleElement().satisfies(alert -> {
                assertThat(alert.context()).isEqualTo("함께 가요");
                assertThat(alert.type()).isEqualTo(NotificationType.RECRUITMENT_TRIP_CONFIRMED);
                assertThat(alert.targetType()).isEqualTo(NotificationTargetType.TRIP);
                assertThat(alert.targetId()).isEqualTo(tripId);
            });
        }
        assertThat(inbox(former)).isEmpty();
        assertThat(inbox(host)).extracting(NotificationResult::type).containsExactly(NotificationType.RECRUITMENT_MEMBER_LEFT);
    }

    @Test
    void 같은_멤버_변경_이벤트를_다시_받아도_삭제한_알림을_되살리지_않는다() {
        RecruitmentMemberChanged event = new RecruitmentMemberChanged(postId, host, guest, RecruitmentMember.Status.LEFT, "함께 가요");
        events.publishEvent(event);
        notifications.delete(host, inbox(host).getFirst().id());

        events.publishEvent(event);

        assertThat(inbox(host)).isEmpty();
    }

    private long user(String nickname) {
        return users.save(User.builder().nickname(nickname).role(Role.USER).build()).getId();
    }

    private List<NotificationResult> inbox(long receiver) {
        return notifications.findAll(new NotificationListQuery(receiver, null, 20, false));
    }
}

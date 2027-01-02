package com.daebangg.sayroam.recruitment.application.listener;

import com.daebangg.sayroam.notification.application.dto.CreateNotificationCommand;
import com.daebangg.sayroam.notification.application.service.NotificationService;
import com.daebangg.sayroam.notification.domain.NotificationTargetType;
import com.daebangg.sayroam.notification.domain.NotificationType;
import com.daebangg.sayroam.recruitment.domain.event.RecruitmentConfirmed;
import com.daebangg.sayroam.recruitment.domain.event.RecruitmentMemberChanged;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.recruitment.enabled", havingValue = "true")
@RequiredArgsConstructor
public class RecruitmentNotificationListener {
    private final NotificationService notificationService;

    @EventListener
    public void onMemberChanged(RecruitmentMemberChanged event) {
        String eventKey = "recruitment-member:" + event.eventId();
        switch (event.status()) {
            case LEFT -> notificationService.createIfAbsent(new CreateNotificationCommand(
                    event.hostId(), NotificationType.RECRUITMENT_MEMBER_LEFT,
                    NotificationTargetType.RECRUITMENT, event.recruitmentId(), eventKey,
                    "A member left your recruitment. A spot is now available.", event.title()));
            case REMOVED -> notificationService.createIfAbsent(new CreateNotificationCommand(
                    event.userId(), NotificationType.RECRUITMENT_MEMBER_REMOVED,
                    NotificationTargetType.RECRUITMENT, event.recruitmentId(), eventKey,
                    "The host removed you from the recruitment.", event.title()));
            case JOINED -> {
                // 신청 수락 알림은 RecruitmentApplicationService에서 보낸다.
            }
        }
    }

    @EventListener
    public void onConfirmed(RecruitmentConfirmed event) {
        for (long memberId : event.memberIds()) {
            notificationService.createIfAbsent(new CreateNotificationCommand(
                    memberId, NotificationType.RECRUITMENT_TRIP_CONFIRMED,
                    NotificationTargetType.TRIP, event.tripId(), "recruitment-trip:" + event.tripId(),
                    "Your trip is confirmed. Open the trip to start planning together.", event.title()));
        }
    }
}

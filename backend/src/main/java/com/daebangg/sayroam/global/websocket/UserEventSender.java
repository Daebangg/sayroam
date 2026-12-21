package com.daebangg.sayroam.global.websocket;

import com.daebangg.sayroam.global.logging.SafeLog;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.Collection;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventSender {
    private static final String EVENT_QUEUE = "/queue/events";

    private final SimpMessagingTemplate messagingTemplate;

    public void send(Collection<Long> userIds, UserEvent event) {
        userIds.forEach(userId -> sendQuietly(userId, event));
    }

    private void sendQuietly(Long userId, UserEvent event) {
        try {
            messagingTemplate.convertAndSendToUser(userId.toString(), EVENT_QUEUE, event);
        } catch (RuntimeException exception) {
            SafeLog.atWarn(log, exception)
                    .addKeyValue("event", "user_event_send_failed")
                    .addKeyValue("userId", userId)
                    .addKeyValue("type", event.type())
                    .log("Failed to send user event");
        }
    }
}

package com.daebangg.sayroam.chat.presentation.event;

import com.daebangg.sayroam.chat.domain.event.ChatMessageSent;
import com.daebangg.sayroam.chat.presentation.dto.ChatMessageResponse;
import com.daebangg.sayroam.global.logging.SafeLog;
import com.daebangg.sayroam.global.websocket.EventType;
import com.daebangg.sayroam.global.websocket.UserEvent;
import com.daebangg.sayroam.global.websocket.UserEventSender;
import com.daebangg.sayroam.room.application.service.RoomService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChatMessagePushListener {
    private final RoomService roomService;
    private final UserEventSender sender;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSent(ChatMessageSent event) {
        try {
            List<Long> recipients = roomService.findJoinedUserIds(event.roomId());
            sender.send(recipients, new UserEvent(EventType.MESSAGE_CREATED, ChatMessageResponse.from(event)));
        } catch (RuntimeException exception) {
            SafeLog.atWarn(log, exception)
                    .addKeyValue("event", "chat_message_push_failed")
                    .addKeyValue("roomId", event.roomId())
                    .addKeyValue("messageId", event.messageId())
                    .log("Failed to push chat message");
        }
    }
}

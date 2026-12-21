package com.daebangg.sayroam.room.presentation.event;

import com.daebangg.sayroam.global.logging.SafeLog;
import com.daebangg.sayroam.global.websocket.EventType;
import com.daebangg.sayroam.global.websocket.UserEvent;
import com.daebangg.sayroam.global.websocket.UserEventSender;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.room.domain.event.RoomMemberJoined;
import com.daebangg.sayroam.room.domain.event.RoomMemberLeft;
import com.daebangg.sayroam.room.presentation.dto.RoomLeftPayload;
import com.daebangg.sayroam.room.presentation.dto.RoomMemberChangedPayload;
import com.daebangg.sayroam.user.domain.event.UserProfileChanged;
import com.daebangg.sayroam.user.domain.event.UserWithdrawn;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoomMemberPushListener {
    private final RoomService roomService;
    private final UserEventSender sender;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onJoined(RoomMemberJoined event) {
        pushMemberChanged(event.roomId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onProfileChanged(UserProfileChanged event) {
        pushMemberChangedInEveryRoomOf(event.userId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWithdrawn(UserWithdrawn event) {
        pushMemberChangedInEveryRoomOf(event.userId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onLeft(RoomMemberLeft event) {
        pushMemberChanged(event.roomId());
        sender.send(List.of(event.userId()),
                new UserEvent(EventType.ROOM_LEFT, new RoomLeftPayload(event.roomId())));
    }

    private void pushMemberChangedInEveryRoomOf(long userId) {
        try {
            roomService.findRoomIds(userId).forEach(this::pushMemberChanged);
        } catch (RuntimeException exception) {
            SafeLog.atWarn(log, exception)
                    .addKeyValue("event", "member_change_rooms_failed")
                    .addKeyValue("userId", userId)
                    .log("Failed to find rooms for member change");
        }
    }

    private void pushMemberChanged(Long roomId) {
        try {
            sender.send(roomService.findJoinedUserIds(roomId),
                    new UserEvent(EventType.MEMBER_CHANGED, new RoomMemberChangedPayload(roomId)));
        } catch (RuntimeException exception) {
            SafeLog.atWarn(log, exception)
                    .addKeyValue("event", "member_change_push_failed")
                    .addKeyValue("roomId", roomId)
                    .log("Failed to push member change");
        }
    }
}

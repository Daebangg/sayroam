package com.daebangg.sayroam.chat.application.service;

import com.daebangg.sayroam.chat.application.dto.ChatMessageResult;
import com.daebangg.sayroam.chat.application.dto.ChatMessageSummaryResult;
import com.daebangg.sayroam.chat.domain.ChatMessageRepository;
import com.daebangg.sayroam.chat.domain.error.ChatErrorCode;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.room.application.dto.ReadPositionResult;
import com.daebangg.sayroam.room.application.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatMessageService {
    private final ChatMessageWriter chatMessageWriter;
    private final ChatMessageRepository chatMessageRepository;
    private final RoomService roomService;

    public ChatMessageResult send(Long roomId, Long senderId, String clientMessageId, String content) {
        try {
            return chatMessageWriter.write(roomId, senderId, clientMessageId, content);
        } catch (DataIntegrityViolationException exception) {
            return chatMessageWriter.findWritten(senderId, clientMessageId)
                    .orElseThrow(() -> exception);
        }
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResult> findAfter(Long roomId, Long userId, Long afterId, int size) {
        LocalDateTime joinedAt = roomService.getJoinedAt(roomId, userId);

        return chatMessageRepository.findVisibleAfter(roomId, afterId, joinedAt, size)
                .stream()
                .map(ChatMessageResult::from)
                .toList();
    }

    @Transactional
    public void advanceLastRead(Long roomId, Long userId, Long messageId) {
        roomService.ensureJoined(roomId, userId);
        if (!chatMessageRepository.existsByIdAndRoomId(messageId, roomId)) {
            throw new BusinessException(ChatErrorCode.CHAT_MESSAGE_NOT_FOUND);
        }
        roomService.advanceLastRead(roomId, userId, messageId);
    }

    @Transactional(readOnly = true)
    public ChatMessageSummaryResult getSummary(Long roomId, Long userId) {
        ReadPositionResult position = roomService.getReadPosition(roomId, userId);
        long lastMessageId = chatMessageRepository.findLastMessageId(roomId);
        long unreadCount = chatMessageRepository.countUnread(
                roomId, userId, position.lastReadMessageId(), lastMessageId, position.joinedAt());
        return new ChatMessageSummaryResult(unreadCount, lastMessageId);
    }

}

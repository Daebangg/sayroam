package com.daebangg.sayroam.chat.application.service;

import com.daebangg.sayroam.chat.application.dto.ChatMessageResult;
import com.daebangg.sayroam.chat.domain.ChatMessage;
import com.daebangg.sayroam.chat.domain.ChatMessageRepository;
import com.daebangg.sayroam.chat.domain.event.ChatMessageSent;
import com.daebangg.sayroam.room.application.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ChatMessageWriter {
    private final ChatMessageRepository chatMessageRepository;
    private final RoomService roomService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ChatMessageResult write(Long roomId, Long senderId, String clientMessageId, String content) {
        Optional<ChatMessage> existing = chatMessageRepository.findBySenderIdAndClientMessageId(senderId, clientMessageId);
        if (existing.isPresent()) {
            roomService.ensureJoined(roomId, senderId);
            return ChatMessageResult.from(existing.get());
        }
        roomService.ensureWritable(roomId, senderId);
        ChatMessage message = chatMessageRepository.save(ChatMessage.text(roomId, senderId, clientMessageId, content));
        eventPublisher.publishEvent(ChatMessageSent.from(message));
        return ChatMessageResult.from(message);
    }

    @Transactional(readOnly = true)
    public Optional<ChatMessageResult> findWritten(Long senderId, String clientMessageId) {
        return chatMessageRepository.findBySenderIdAndClientMessageId(senderId, clientMessageId)
                .map(ChatMessageResult::from);
    }
}

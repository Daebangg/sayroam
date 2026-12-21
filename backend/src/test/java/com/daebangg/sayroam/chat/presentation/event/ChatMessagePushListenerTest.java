package com.daebangg.sayroam.chat.presentation.event;

import com.daebangg.sayroam.chat.application.service.ChatMessageService;
import com.daebangg.sayroam.chat.infrastructure.persistence.ChatMessageJpaRepository;
import com.daebangg.sayroam.chat.presentation.dto.ChatMessageResponse;
import com.daebangg.sayroam.global.websocket.EventType;
import com.daebangg.sayroam.global.websocket.UserEvent;
import com.daebangg.sayroam.global.websocket.UserEventSender;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.room.infrastructure.persistence.RoomJpaRepository;
import com.daebangg.sayroam.room.infrastructure.persistence.RoomMemberJpaRepository;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.user.domain.Role;
import com.daebangg.sayroam.user.domain.User;
import com.daebangg.sayroam.user.infrastructure.persistence.UserJpaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Collection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.clearInvocations;

class ChatMessagePushListenerTest extends DatabaseIntegrationTest {
    private static final String CLIENT_MESSAGE_ID = "6f1c2b6e-8a57-4b7a-9d3e-2f4a1c7e9b10";

    @MockitoBean
    UserEventSender sender;

    @Autowired
    ChatMessageService chatMessageService;

    @Autowired
    ChatMessageJpaRepository chatMessageRepository;

    @Autowired
    RoomService roomService;

    @Autowired
    RoomJpaRepository roomRepository;

    @Autowired
    RoomMemberJpaRepository roomMemberRepository;

    @Autowired
    UserJpaRepository userRepository;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Autowired
    SimpMessagingTemplate messagingTemplate;

    @Autowired
    JsonMapper jsonMapper;

    @AfterEach
    void cleanUp() {
        chatMessageRepository.deleteAllInBatch();
        roomMemberRepository.deleteAllInBatch();
        roomRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Test
    void 커밋되면_방에_참여_중인_회원에게만_메시지를_보낸다() {
        // given
        Long senderId = saveUser();
        Long memberId = saveUser();
        Long leftId = saveUser();
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, senderId);
        roomService.join(roomId, memberId);
        roomService.join(roomId, leftId);
        roomService.leave(roomId, leftId);
        clearInvocations(sender);

        // when
        chatMessageService.send(roomId, senderId, CLIENT_MESSAGE_ID, "안녕");

        // then
        ArgumentCaptor<Collection<Long>> recipients = ArgumentCaptor.captor();
        ArgumentCaptor<UserEvent> event = ArgumentCaptor.forClass(UserEvent.class);
        then(sender).should().send(recipients.capture(), event.capture());
        assertThat(recipients.getValue()).containsExactlyInAnyOrder(senderId, memberId);
        assertThat(event.getValue().type()).isEqualTo(EventType.MESSAGE_CREATED);
        assertThat(event.getValue().payload()).isInstanceOfSatisfying(ChatMessageResponse.class, message -> {
            assertThat(message.roomId()).isEqualTo(roomId);
            assertThat(message.senderId()).isEqualTo(senderId);
            assertThat(message.clientMessageId()).isEqualTo(CLIENT_MESSAGE_ID);
            assertThat(message.content()).isEqualTo("안녕");
        });
    }

    @Test
    void 저장이_롤백되면_메시지를_보내지_않는다() {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        clearInvocations(sender);

        // when
        transactionTemplate.executeWithoutResult(status -> {
            chatMessageService.send(roomId, userId, CLIENT_MESSAGE_ID, "안녕");
            status.setRollbackOnly();
        });

        // then
        then(sender).shouldHaveNoInteractions();
        assertThat(chatMessageRepository.count()).isZero();
    }

    @Test
    void 메시지를_보내지_못해도_저장은_성공한다() {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        willThrow(new MessageDeliveryException("broker down")).given(sender).send(any(), any());

        // when & then
        assertThatCode(() -> chatMessageService.send(roomId, userId, CLIENT_MESSAGE_ID, "안녕"))
                .doesNotThrowAnyException();
        assertThat(chatMessageRepository.count()).isEqualTo(1);
    }

    // 클라이언트는 REST로 받은 메시지와 실시간으로 받은 메시지를 같은 코드로 읽는다.
    @Test
    void 실시간으로_보내는_메시지_본문은_REST_메시지_응답과_같은_형태다() {
        // given
        ChatMessageResponse message = new ChatMessageResponse(101L, 7L, 1L, CLIENT_MESSAGE_ID, "안녕",
                Instant.parse("2026-11-07T10:00:00Z"));
        UserEvent event = new UserEvent(EventType.MESSAGE_CREATED, message);

        // when
        Message<?> wire = messagingTemplate.getMessageConverter().toMessage(event, null);
        JsonNode payload = jsonMapper.readTree((byte[]) wire.getPayload()).get("payload");

        // then
        assertThat(payload).isEqualTo(jsonMapper.readTree(jsonMapper.writeValueAsString(message)));
    }

    private Long saveUser() {
        User user = User.builder().nickname("여행자").role(Role.USER).build();
        return userRepository.save(user).getId();
    }

    private Long createRoomJoinedBy(Long userId) {
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, userId);
        return roomId;
    }
}

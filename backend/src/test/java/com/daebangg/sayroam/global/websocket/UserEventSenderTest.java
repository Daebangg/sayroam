package com.daebangg.sayroam.global.websocket;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;

class UserEventSenderTest {
    private static final UserEvent EVENT = new UserEvent(EventType.ROOM_LEFT, new SamplePayload(7L));

    private final SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    private final UserEventSender sender = new UserEventSender(messagingTemplate);

    @Test
    void 회원마다_개인_이벤트_큐로_이벤트를_보낸다() {
        // when
        sender.send(List.of(1L, 3L), EVENT);

        // then
        then(messagingTemplate).should().convertAndSendToUser("1", "/queue/events", EVENT);
        then(messagingTemplate).should().convertAndSendToUser("3", "/queue/events", EVENT);
    }

    @Test
    void 한_회원에게_보내지_못해도_나머지_회원에게는_보낸다() {
        // given
        willThrow(new MessageDeliveryException("broker down"))
                .given(messagingTemplate).convertAndSendToUser("1", "/queue/events", EVENT);

        // when
        sender.send(List.of(1L, 3L), EVENT);

        // then
        then(messagingTemplate).should().convertAndSendToUser("3", "/queue/events", EVENT);
    }

    // 커밋 뒤 리스너에서 부르므로 예외가 나가면 이미 성공한 요청이 실패로 바뀐다.
    @Test
    void 보내지_못해도_예외를_던지지_않는다() {
        // given
        willThrow(new MessageDeliveryException("broker down"))
                .given(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any(Object.class));

        // when & then
        assertThatCode(() -> sender.send(List.of(1L), EVENT)).doesNotThrowAnyException();
    }

    private record SamplePayload(Long roomId) implements EventPayload {
    }
}

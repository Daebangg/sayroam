package com.daebangg.sayroam.global.websocket;

import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

// 실제 브로커로 보낼 때 쓰는 변환기로 직렬화해 클라이언트가 받는 형태를 고정한다.
class UserEventSerializationTest extends DatabaseIntegrationTest {

    @Autowired
    SimpMessagingTemplate messagingTemplate;

    @Autowired
    JsonMapper jsonMapper;

    @Test
    void 이벤트는_종류와_본문만_담아_보낸다() {
        // given
        UserEvent event = new UserEvent(EventType.ROOM_LEFT, new SamplePayload(7L));

        // when
        JsonNode wire = toWire(event);

        // then
        assertThat(wire).isEqualTo(jsonMapper.readTree("{\"type\":\"ROOM_LEFT\",\"payload\":{\"roomId\":7}}"));
    }

    private JsonNode toWire(UserEvent event) {
        Message<?> message = messagingTemplate.getMessageConverter().toMessage(event, null);
        return jsonMapper.readTree((byte[]) message.getPayload());
    }

    private record SamplePayload(Long roomId) implements EventPayload {
    }
}

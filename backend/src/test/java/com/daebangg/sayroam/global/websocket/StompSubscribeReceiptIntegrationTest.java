package com.daebangg.sayroam.global.websocket;

import com.daebangg.sayroam.auth.application.port.out.AccessTokenIssuer;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.user.domain.Role;
import com.daebangg.sayroam.user.domain.User;
import com.daebangg.sayroam.user.infrastructure.persistence.UserJpaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.ArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;

// 클라이언트는 개인 이벤트 큐 구독의 RECEIPT를 받은 뒤 REST로 화면을 조회해 그 사이의 이벤트를 놓치지 않는다.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StompSubscribeReceiptIntegrationTest extends DatabaseIntegrationTest {
    private static final String EVENT_QUEUE = "/user/queue/events";
    private static final ThreadPoolTaskScheduler RECEIPT_SCHEDULER = receiptScheduler();

    @LocalServerPort
    int port;

    @Autowired
    AccessTokenIssuer accessTokenIssuer;

    @Autowired
    UserEventSender userEventSender;

    @Autowired
    UserJpaRepository userRepository;

    private final List<WebSocketStompClient> clients = new ArrayList<>();
    private final List<CompletableFuture<StompSession>> connections = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        closeConnections();
        userRepository.deleteAllInBatch();
    }

    @Test
    void 개인_이벤트_큐를_receipt와_함께_구독하면_RECEIPT를_받는다() throws Exception {
        // given
        Long userId = saveUser();
        StompSession session = connect(userId).get(5, TimeUnit.SECONDS);

        // when
        CompletableFuture<Void> receipt = subscribeWithReceipt(session, new ReceivedFrames());

        // then
        assertThat(receipt).succeedsWithin(Duration.ofSeconds(5));
        session.disconnect();
    }

    // RECEIPT가 구독 등록보다 먼저 나가면 이 이벤트를 놓친다.
    @Test
    void RECEIPT를_받은_직후_보낸_이벤트를_받는다() throws Exception {
        // given
        Long userId = saveUser();
        StompSession session = connect(userId).get(5, TimeUnit.SECONDS);
        ReceivedFrames frames = new ReceivedFrames();
        subscribeWithReceipt(session, frames).get(5, TimeUnit.SECONDS);

        // when
        userEventSender.send(List.of(userId), new UserEvent(EventType.ROOM_LEFT, new SamplePayload(7L)));

        // then
        assertThat(frames.messages.poll(5, TimeUnit.SECONDS)).containsEntry("type", "ROOM_LEFT");
        session.disconnect();
    }

    private CompletableFuture<Void> subscribeWithReceipt(StompSession session, ReceivedFrames frames) {
        StompHeaders headers = new StompHeaders();
        headers.setDestination(EVENT_QUEUE);
        headers.setReceipt(UUID.randomUUID().toString());
        CompletableFuture<Void> receipt = new CompletableFuture<>();
        session.subscribe(headers, frames).addReceiptTask(() -> receipt.complete(null));
        return receipt;
    }

    private CompletableFuture<StompSession> connect(Long userId) {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        clients.add(client);
        client.setMessageConverter(new JacksonJsonMessageConverter());
        // 클라이언트가 RECEIPT를 추적하려면 스케줄러가 있어야 한다. 하트비트는 끈다.
        client.setTaskScheduler(RECEIPT_SCHEDULER);
        client.setDefaultHeartbeat(new long[]{0, 0});
        StompHeaders headers = new StompHeaders();
        headers.add("Authorization", "Bearer " + accessTokenIssuer.issue(userId, 0).accessToken());
        CompletableFuture<StompSession> connection = client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), headers,
                new StompSessionHandlerAdapter() {
                });
        connections.add(connection);
        return connection;
    }

    private Long saveUser() {
        User user = User.builder().nickname("회원").role(Role.USER).build();
        return userRepository.save(user).getId();
    }

    private static ThreadPoolTaskScheduler receiptScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setDaemon(true);
        scheduler.setThreadNamePrefix("stomp-receipt-test-");
        scheduler.initialize();
        return scheduler;
    }

    private record SamplePayload(Long roomId) implements EventPayload {
    }

    // 테스트가 만든 연결을 모두 닫는다. 실패한 연결 시도는 닫을 세션이 없고, 아직 끝나지 않은 시도는 연결되는 대로 닫는다.
    private void closeConnections() {
        for (CompletableFuture<StompSession> connection : connections) {
            try {
                disconnect(connection.get(5, TimeUnit.SECONDS));
            } catch (ExecutionException exception) {
                // 연결이 거절됐다.
            } catch (TimeoutException exception) {
                connection.thenAccept(this::disconnect);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }
        clients.forEach(WebSocketStompClient::stop);
    }

    private void disconnect(StompSession session) {
        if (session.isConnected()) {
            session.disconnect();
        }
    }

    private static class ReceivedFrames extends StompSessionHandlerAdapter {
        final BlockingQueue<Map<String, Object>> messages = new LinkedBlockingQueue<>();

        @Override
        public Type getPayloadType(StompHeaders headers) {
            return Map.class;
        }

        @Override
        @SuppressWarnings("unchecked")
        public void handleFrame(StompHeaders headers, Object payload) {
            messages.add((Map<String, Object>) payload);
        }
    }
}
